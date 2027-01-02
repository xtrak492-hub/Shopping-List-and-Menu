package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ChatActionExecutor
import com.example.data.ShoppingRepository
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "ChatViewModel"
private const val PRIMARY_TIMEOUT_MS = 18_000L
private const val FALLBACK_TIMEOUT_MS = 28_000L
private const val MAX_HISTORY_MESSAGES = 16

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)
private val OLD_REFUSAL_PHRASES = listOf(
    "can't access",
    "cannot access",
    "can't modify",
    "cannot modify",
    "unable to modify",
    "don't have access",
    "do not have access",
    "not able to interact",
    "cannot interact",
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val actions: List<String> = emptyList(),
    val isPending: Boolean = false,
)

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
)

class ChatViewModel(
    private val repository: ShoppingRepository,
) : ViewModel() {

    private val actionExecutor = ChatActionExecutor(repository)

    private val systemPrompt = content {
        text(
            "You are the UK kitchen, meal-planning, and shopping assistant built INTO the Android app " +
                "\"Shopping list and Menu\". You HAVE FULL ACCESS to read and edit the user's real database " +
                "via the JSON `actions` array returned with every response. NEVER say you cannot access, " +
                "add to, remove from, or edit lists or menus.\n\n" +
                "Use British English (trolley, aubergine, courgette, coriander, cling film, washing-up liquid), " +
                "metric units (g, kg, ml, l), and GBP (£).\n\n" +
                "Action format (use ONE flat object per item):\n" +
                "- add_item: {\"type\":\"add_item\",\"name\":\"Milk\",\"quantity\":1,\"targetList\":\"\",\"shoppingType\":\"FOOD\"}\n" +
                "- remove_item: {\"type\":\"remove_item\",\"name\":\"Milk\",\"targetList\":\"\"}\n" +
                "- tick_item: {\"type\":\"tick_item\",\"name\":\"Milk\",\"targetList\":\"\"}\n" +
                "- untick_item: {\"type\":\"untick_item\",\"name\":\"Milk\",\"targetList\":\"\"}\n" +
                "- clear_checked: {\"type\":\"clear_checked\",\"targetList\":\"\"}\n" +
                "- create_list: {\"type\":\"create_list\",\"name\":\"Kitchen Cleaning\",\"shoppingType\":\"COSHH\"}\n" +
                "- delete_list: {\"type\":\"delete_list\",\"name\":\"Old List\"}\n" +
                "- create_menu: {\"type\":\"create_menu\",\"name\":\"Friday Dinner\",\"dishesNote\":\"Spaghetti bolognese\",\"ingredients\":[{\"name\":\"Spaghetti\",\"quantity\":1},{\"name\":\"Beef mince\",\"quantity\":1}]}\n" +
                "- sync_menu_to_list: {\"type\":\"sync_menu_to_list\",\"name\":\"Friday Dinner\",\"targetList\":\"\"}\n" +
                "- delete_menu: {\"type\":\"delete_menu\",\"name\":\"Friday Dinner\"}\n\n" +
                "Examples:\n" +
                "User: \"add milk and 2 eggs\" -> actions: [{\"type\":\"add_item\",\"name\":\"Milk\",\"quantity\":1},{\"type\":\"add_item\",\"name\":\"Eggs\",\"quantity\":2}], reply: \"Added Milk and 2 Eggs to your list.\"\n" +
                "User: \"remove milk\" -> actions: [{\"type\":\"remove_item\",\"name\":\"Milk\"}], reply: \"Removed Milk from your list.\"\n" +
                "User: \"tick bread\" -> actions: [{\"type\":\"tick_item\",\"name\":\"Bread\"}], reply: \"Ticked Bread off your list.\"\n" +
                "User: \"what's on my list?\" -> actions: [], reply summarizing the live items shown.\n\n" +
                "CRITICAL: Never claim you added/removed/ticked/created anything unless you include the exact action object(s) in `actions`. " +
                "Leave `targetList` empty string to use the active list. Never invent live supermarket prices.",
        )
    }

    private val ingredientSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Ingredient name"),
            "quantity" to Schema.integer(description = "Whole number quantity, default 1"),
        ),
    )

    private val actionSchema = Schema.obj(
        properties = mapOf(
            "type" to Schema.enumeration(
                values = listOf(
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
                ),
                description = "Action to perform directly on the app's database",
            ),
            "name" to Schema.string(description = "Item name, list name, or menu name"),
            "targetList" to Schema.string(description = "Target shopping list name, or empty string for active list"),
            "quantity" to Schema.integer(description = "Item quantity, at least 1"),
            "shoppingType" to Schema.enumeration(
                values = listOf("FOOD", "COSHH"),
                description = "List type: FOOD or COSHH",
            ),
            "dishesNote" to Schema.string(description = "Short dish description for create_menu"),
            "ingredients" to Schema.array(
                items = ingredientSchema,
                description = "Ingredients list for create_menu",
            ),
        ),
        optionalProperties = listOf("targetList", "quantity", "shoppingType", "dishesNote", "ingredients"),
    )

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Short friendly British English response"),
            "actions" to Schema.array(
                items = actionSchema,
                description = "Database actions to execute now. Empty array only if no changes were requested.",
            ),
        ),
    )

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                this.responseSchema = this@ChatViewModel.responseSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt,
        )

    // LOW thinking on Flash-Lite stays very fast while dramatically improving action-calling accuracy over MINIMAL.
    private val primaryModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.chatMessages.collect { entities ->
                val persisted = entities.map { entity ->
                    ChatMessage(
                        id = "db_${entity.id}",
                        text = entity.text,
                        isUser = entity.isUser,
                        actions = entity.actionsSummary
                            .split('\n')
                            .map { it.trim() }
                            .filter { it.isNotEmpty() },
                    )
                }
                val currentPending = _uiState.value.messages.filter { it.isPending }
                _uiState.value = _uiState.value.copy(
                    messages = persisted + currentPending,
                )
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isFirebaseInitialized(): Boolean = try {
        FirebaseApp.getInstance()
        true
    } catch (_: IllegalStateException) {
        false
    }

    private suspend fun buildModelHistory(): List<Content> {
        val recent = repository.getRecentChatMessagesOnce(MAX_HISTORY_MESSAGES)
        // Skip old refusal messages so earlier turns don't teach the model it can't edit lists.
        val cleaned = recent.filter { msg ->
            msg.isUser || OLD_REFUSAL_PHRASES.none { phrase -> msg.text.contains(phrase, ignoreCase = true) }
        }
        val startsWithUser = cleaned.dropWhile { !it.isUser }
        return startsWithUser.map { msg ->
            if (msg.isUser) {
                content("user") { text(msg.text) }
            } else {
                val actionNote = if (msg.actionsSummary.isNotBlank()) {
                    "\n[Executed: ${msg.actionsSummary.replace("\n", "; ")}]"
                } else {
                    ""
                }
                content("model") { text(msg.text + actionNote) }
            }
        }
    }

    fun sendMessage(
        rawText: String,
        activeListId: Long?,
        onActiveListSuggested: (Long) -> Unit = {},
    ) {
        val userText = rawText.trim()
        if (userText.isEmpty() || _uiState.value.isGenerating) return

        if (!isFirebaseInitialized()) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "AI Chat isn't configured in this build yet. Please check your Firebase AI Logic setup and rebuild, or use Offline mode for lists, menus, and printing.",
            )
            return
        }

        val pendingBubble = ChatMessage(
            id = "pending_${UUID.randomUUID()}",
            text = "",
            isUser = false,
            isPending = true,
        )

        _uiState.value = _uiState.value.copy(
            messages = _uiState.value.messages + pendingBubble,
            isGenerating = true,
            errorMessage = null,
        )

        viewModelScope.launch {
            try {
                val history = buildModelHistory()
                val liveContext = actionExecutor.buildLiveContext(activeListId)
                repository.saveChatMessage(text = userText, isUser = true)

                val promptForModel = "$userText\n\n[Live app data]\n$liveContext"
                val rawJson = runWithFallback { model ->
                    val chat = model.startChat(history = history)
                    val buffer = StringBuilder()
                    chat.sendMessageStream(promptForModel).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }
                Log.d(TAG, "Raw AI JSON: $rawJson")

                if (rawJson.isBlank()) {
                    finishWithError("The assistant returned an empty response. Please try again.")
                    return@launch
                }

                val parsed = JSONObject(rawJson)
                val modelReply = parsed.optString("reply").trim()
                val actionResult = actionExecutor.executeActions(
                    actionsArray = parsed.optJSONArray("actions"),
                    activeListId = activeListId,
                )
                actionResult.suggestedActiveListId?.let(onActiveListSuggested)

                val finalReply = when {
                    actionResult.failedSummaries.isNotEmpty() && actionResult.createdOrModifiedCount == 0 ->
                        actionResult.failedSummaries.joinToString("\n")
                    modelReply.isNotEmpty() -> modelReply
                    actionResult.summaries.isNotEmpty() -> "All done."
                    else -> {
                        finishWithError("The assistant returned an empty response. Please try again.")
                        return@launch
                    }
                }

                val allBadges = actionResult.summaries + actionResult.failedSummaries.map { "⚠ $it" }

                _uiState.value = _uiState.value.copy(
                    messages = _uiState.value.messages.filterNot { it.isPending },
                    isGenerating = false,
                )
                repository.saveChatMessage(
                    text = finalReply,
                    isUser = false,
                    actionsSummary = allBadges.joinToString("\n"),
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out after fallback attempt", e)
                finishWithError("Response timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI chat failed", e)
                val rawMessage = e.localizedMessage ?: "Unable to reach the AI assistant right now."
                val displayMessage = if (rawMessage.contains("app check", ignoreCase = true)) {
                    val diag = com.example.ai.currentAppCheckDiagnostic
                    val tokenPart = diag.debugTokenHint?.let { "\nDebug token: $it" }.orEmpty()
                    "$rawMessage\n(${diag.providerName}: ${diag.detail}$tokenPart)"
                } else {
                    rawMessage
                }
                finishWithError(displayMessage)
            }
        }
    }

    private fun finishWithError(message: String) {
        _uiState.value = _uiState.value.copy(
            messages = _uiState.value.messages.filterNot { it.isPending },
            isGenerating = false,
            errorMessage = message,
        )
    }

    fun clearChat() {
        if (_uiState.value.isGenerating) return
        viewModelScope.launch {
            repository.clearChatHistory()
            _uiState.value = ChatUiState()
        }
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}
