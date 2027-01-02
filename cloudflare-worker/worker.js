/**
 * Cloudflare Worker proxy for "Shopping list and Menu" Android app.
 *
 * Keeps GEMINI_API_KEY strictly on Cloudflare's servers so public APKs
 * contain zero secrets and require no Firebase or App Check tokens.
 *
 * Required secret (set in Cloudflare Dashboard -> Settings -> Variables and Secrets,
 * or via `npx wrangler secret put GEMINI_API_KEY`):
 *   GEMINI_API_KEY
 */

const GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models";
const PRIMARY_MODEL = "gemini-3.5-flash-lite";
const FALLBACK_MODEL = "gemini-flash-latest";
const ALLOWED_MODELS = new Set([PRIMARY_MODEL, FALLBACK_MODEL]);

const MAX_BODY_BYTES = 64 * 1024;
const MAX_HISTORY_TURNS = 20;
const MAX_TURN_CHARS = 4000;
const MAX_PROMPT_CHARS = 12000;

// Best-effort per-isolate sliding-window rate limit per IP (pair with Cloudflare WAF Rate Limiting rule for global limits).
const RATE_LIMIT_WINDOW_MS = 60_000;
const RATE_LIMIT_MAX_REQUESTS = 20;
const ipHits = new Map();

const SYSTEM_INSTRUCTION =
  'You are the UK kitchen, meal-planning, and shopping assistant built INTO the Android app ' +
  '"Shopping list and Menu". You HAVE FULL ACCESS to read and edit the user\'s real database ' +
  'via the JSON `actions` array returned with every response. NEVER say you cannot access, ' +
  'add to, remove from, or edit lists or menus.\n\n' +
  'Use British English (trolley, aubergine, courgette, coriander, cling film, washing-up liquid), ' +
  'metric units (g, kg, ml, l), and GBP (£).\n\n' +
  'Action format (use ONE flat object per item):\n' +
  '- add_item: {"type":"add_item","name":"Milk","quantity":1,"targetList":"","shoppingType":"FOOD"}\n' +
  '- remove_item: {"type":"remove_item","name":"Milk","targetList":""}\n' +
  '- tick_item: {"type":"tick_item","name":"Milk","targetList":""}\n' +
  '- untick_item: {"type":"untick_item","name":"Milk","targetList":""}\n' +
  '- clear_checked: {"type":"clear_checked","targetList":""}\n' +
  '- create_list: {"type":"create_list","name":"Kitchen Cleaning","shoppingType":"COSHH"}\n' +
  '- delete_list: {"type":"delete_list","name":"Old List"}\n' +
  '- create_menu: {"type":"create_menu","name":"Friday Dinner","dishesNote":"Spaghetti bolognese","ingredients":[{"name":"Spaghetti","quantity":1},{"name":"Beef mince","quantity":1}]}\n' +
  '- sync_menu_to_list: {"type":"sync_menu_to_list","name":"Friday Dinner","targetList":""}\n' +
  '- delete_menu: {"type":"delete_menu","name":"Friday Dinner"}\n\n' +
  'Examples:\n' +
  'User: "add milk and 2 eggs" -> actions: [{"type":"add_item","name":"Milk","quantity":1},{"type":"add_item","name":"Eggs","quantity":2}], reply: "Added Milk and 2 Eggs to your list."\n' +
  'User: "remove milk" -> actions: [{"type":"remove_item","name":"Milk"}], reply: "Removed Milk from your list."\n' +
  'User: "tick bread" -> actions: [{"type":"tick_item","name":"Bread"}], reply: "Ticked Bread off your list."\n' +
  'User: "what\'s on my list?" -> actions: [], reply summarizing the live items shown.\n\n' +
  'CRITICAL: Never claim you added/removed/ticked/created anything unless you include the exact action object(s) in `actions`. ' +
  'Leave `targetList` empty string to use the active list. Never invent live supermarket prices.';

const RESPONSE_SCHEMA = {
  type: "OBJECT",
  properties: {
    reply: {
      type: "STRING",
      description: "Short friendly British English response",
    },
    actions: {
      type: "ARRAY",
      description: "Database actions to execute now. Empty array only if no changes were requested.",
      items: {
        type: "OBJECT",
        properties: {
          type: {
            type: "STRING",
            enum: [
              "add_item",
              "remove_item",
              "tick_item",
              "untick_item",
              "clear_checked",
              "create_list",
              "delete_list",
              "create_menu",
              "sync_menu_to_list",
              "delete_menu",
            ],
            description: "Action to perform directly on the app's database",
          },
          name: {
            type: "STRING",
            description: "Item name, list name, or menu name",
          },
          targetList: {
            type: "STRING",
            description: "Target shopping list name, or empty string for active list",
          },
          quantity: {
            type: "INTEGER",
            description: "Item quantity, at least 1",
          },
          shoppingType: {
            type: "STRING",
            enum: ["FOOD", "COSHH"],
            description: "List type: FOOD or COSHH",
          },
          dishesNote: {
            type: "STRING",
            description: "Short dish description for create_menu",
          },
          ingredients: {
            type: "ARRAY",
            description: "Ingredients list for create_menu",
            items: {
              type: "OBJECT",
              properties: {
                name: { type: "STRING", description: "Ingredient name" },
                quantity: { type: "INTEGER", description: "Whole number quantity, default 1" },
              },
              required: ["name"],
            },
          },
        },
        required: ["type", "name"],
      },
    },
  },
  required: ["reply", "actions"],
};

function jsonResponse(body, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=UTF-8",
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff",
      ...extraHeaders,
    },
  });
}

function isRateLimited(ip) {
  const now = Date.now();
  const windowStart = now - RATE_LIMIT_WINDOW_MS;
  const recent = (ipHits.get(ip) || []).filter((ts) => ts > windowStart);

  if (recent.length >= RATE_LIMIT_MAX_REQUESTS) {
    ipHits.set(ip, recent);
    return true;
  }

  recent.push(now);
  ipHits.set(ip, recent);

  // Periodically prune stale entries so memory stays bounded.
  if (ipHits.size > 2000) {
    for (const [key, timestamps] of ipHits.entries()) {
      const kept = timestamps.filter((ts) => ts > windowStart);
      if (kept.length === 0) ipHits.delete(key);
      else ipHits.set(key, kept);
    }
  }
  return false;
}

function isFallbackEligibleStatus(status) {
  return status === 404 || status === 429 || status === 500 || status === 503 || status === 504;
}

async function callGemini(apiKey, modelName, contents) {
  const endpoint = `${GEMINI_BASE_URL}/${encodeURIComponent(modelName)}:generateContent`;
  const upstream = await fetch(endpoint, {
    method: "POST",
    headers: {
      "Content-Type": "application/json; charset=UTF-8",
      "x-goog-api-key": apiKey,
    },
    body: JSON.stringify({
      system_instruction: {
        parts: [{ text: SYSTEM_INSTRUCTION }],
      },
      contents,
      generationConfig: {
        responseMimeType: "application/json",
        responseSchema: RESPONSE_SCHEMA,
        maxOutputTokens: 4096,
        temperature: 0.2,
      },
    }),
  });

  if (!upstream.ok) {
    const err = new Error(`Upstream HTTP ${upstream.status}`);
    err.status = upstream.status;
    throw err;
  }

  const data = await upstream.json();
  const candidates = data?.candidates;
  if (!Array.isArray(candidates) || candidates.length === 0) {
    const blockReason = data?.promptFeedback?.blockReason;
    const err = new Error(
      blockReason ? `Request blocked (${blockReason}).` : "Empty response from Gemini.",
    );
    err.status = 502;
    throw err;
  }

  const parts = candidates[0]?.content?.parts;
  if (!Array.isArray(parts)) {
    return "";
  }

  return parts
    .filter((p) => p && !p.thought && typeof p.text === "string")
    .map((p) => p.text)
    .join("")
    .trim();
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (request.method === "GET" && url.pathname === "/health") {
      return jsonResponse({ ok: true, service: "shopping-list-menu-proxy" });
    }

    if (request.method !== "POST" || url.pathname !== "/chat") {
      return jsonResponse({ error: "Not found." }, 404);
    }

    const apiKey = typeof env.GEMINI_API_KEY === "string" ? env.GEMINI_API_KEY.trim() : "";
    if (!apiKey) {
      return jsonResponse({ error: "Server AI key is not configured." }, 503);
    }

    const clientIp = request.headers.get("CF-Connecting-IP") || "unknown";
    if (isRateLimited(clientIp)) {
      return jsonResponse(
        { error: "Too many requests. Please wait a minute and try again." },
        429,
        { "Retry-After": "60" },
      );
    }

    const contentLengthHeader = request.headers.get("Content-Length");
    if (contentLengthHeader && Number(contentLengthHeader) > MAX_BODY_BYTES) {
      return jsonResponse({ error: "Request is too large." }, 413);
    }

    const rawBody = await request.text();
    if (rawBody.length > MAX_BODY_BYTES) {
      return jsonResponse({ error: "Request is too large." }, 413);
    }

    let payload;
    try {
      payload = JSON.parse(rawBody);
    } catch {
      return jsonResponse({ error: "Invalid JSON body." }, 400);
    }

    if (!payload || typeof payload !== "object") {
      return jsonResponse({ error: "Invalid request payload." }, 400);
    }

    const userPrompt = typeof payload.userPrompt === "string" ? payload.userPrompt.trim() : "";
    if (!userPrompt) {
      return jsonResponse({ error: "userPrompt is required." }, 400);
    }
    if (userPrompt.length > MAX_PROMPT_CHARS) {
      return jsonResponse({ error: "Message is too long." }, 400);
    }

    const rawHistory = Array.isArray(payload.history) ? payload.history : [];
    const safeHistory = rawHistory.slice(-MAX_HISTORY_TURNS).map((turn) => {
      if (!turn || typeof turn !== "object") return null;
      const role = turn.role === "model" ? "model" : turn.role === "user" ? "user" : null;
      const text = typeof turn.text === "string" ? turn.text.trim() : "";
      if (!role || !text || text.length > MAX_TURN_CHARS) return null;
      return { role, parts: [{ text }] };
    }).filter(Boolean);

    // Ensure history begins with a user turn as required by Gemini API.
    while (safeHistory.length > 0 && safeHistory[0].role !== "user") {
      safeHistory.shift();
    }

    const contents = [
      ...safeHistory,
      { role: "user", parts: [{ text: userPrompt }] },
    ];

    const requestedModel = typeof payload.model === "string" && ALLOWED_MODELS.has(payload.model)
      ? payload.model
      : PRIMARY_MODEL;

    try {
      let jsonText;
      try {
        jsonText = await callGemini(apiKey, requestedModel, contents);
      } catch (err) {
        if (requestedModel !== FALLBACK_MODEL && isFallbackEligibleStatus(err.status)) {
          jsonText = await callGemini(apiKey, FALLBACK_MODEL, contents);
        } else {
          throw err;
        }
      }

      if (!jsonText) {
        return jsonResponse({ error: "The assistant returned an empty response." }, 502);
      }

      let parsed;
      try {
        parsed = JSON.parse(jsonText);
      } catch {
        return jsonResponse({ error: "The assistant returned an unreadable response." }, 502);
      }

      const reply = typeof parsed?.reply === "string" ? parsed.reply.trim() : "";
      const actions = Array.isArray(parsed?.actions) ? parsed.actions : [];

      return jsonResponse({ reply, actions }, 200);
    } catch (err) {
      if (err.status === 429) {
        return jsonResponse(
          { error: "AI service is temporarily busy. Please try again in a moment." },
          429,
          { "Retry-After": "30" },
        );
      }
      return jsonResponse({ error: "Unable to reach the AI assistant right now." }, 502);
    }
  },
};
