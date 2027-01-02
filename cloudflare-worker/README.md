# Cloudflare Worker AI Proxy

This keeps your `GEMINI_API_KEY` completely off the Android app and out of your public GitHub releases. The app talks only to your Worker URL (public, non-secret), and the Worker securely forwards valid Shopping List & Menu requests to Gemini with rate limiting.

## 1. Deploy (choose Dashboard OR CLI)

### Option A: Browser only (no CLI needed)
1. Log in to the [Cloudflare Dashboard](https://dash.cloudflare.com/) (free plan is fine).
2. Go to **Workers & Pages → Create → Create Worker**.
3. Name it `shopping-list-menu-proxy` and click **Deploy**.
4. Click **Edit code**, replace the contents with `cloudflare-worker/worker.js`, and click **Deploy**.
5. Go to **Settings → Variables and Secrets → Add**, choose **Secret**, name it `GEMINI_API_KEY`, paste your **new** Gemini API key (rotate any key previously put in a public APK!), and click **Deploy**.

### Option B: Command line
```bash
cd cloudflare-worker
npx wrangler login
npx wrangler secret put GEMINI_API_KEY
npx wrangler deploy
```

## 2. Test it
Open `https://shopping-list-menu-proxy.<your-subdomain>.workers.dev/health` in your browser. You should see:
```json
{"ok":true,"service":"shopping-list-menu-proxy"}
```

## 3. Connect it to your GitHub APK builds
1. In your GitHub repo go to **Settings → Secrets and variables → Actions → Variables** (not Secrets — this URL is safe to be public!).
2. Create a new repository **variable** named `AI_PROXY_URL` with your Worker URL, e.g.:
   `https://shopping-list-menu-proxy.<your-subdomain>.workers.dev`
3. Delete any old `GEMINI_API_KEY` or `GOOGLE_SERVICES_JSON` secrets from GitHub.
4. Push a commit (or re-run **Build Shopping list and Menu APK** in Actions) and install the new release.

## Optional: Stronger Global Rate Limiting
The Worker includes an automatic per-isolate IP rate limit (20 requests/minute). For global protection across all Cloudflare regions, add a free **WAF Rate Limiting rule** targeting `/chat` in your Cloudflare dashboard.
