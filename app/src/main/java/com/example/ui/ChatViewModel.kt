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
private const val PRIMARY_TIMEOUT_MS = 15_000L
private const val FALLBACK_TIMEOUT_MS = 25_000L
private const val MAX_HISTORY_MESSAGES = 20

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
            "You are the fast, practical UK kitchen, meal-planning, and shopping assistant inside " +
                "\"Shopping list and Menu\". Use British English (trolley, aubergine, courgette, " +
                "coriander, cling film, washing-up liquid), metric units (g, kg, ml, l), and GBP (£). " +
                "Every user message includes a live snapshot of their shopping lists and menus. " +
                "You CAN directly update the app by returning actions in the JSON `actions` array:\n" +
                "- create_list: {type:\"create_list\", listName, shoppingType:\"FOOD\"|\"COSHH\"}\n" +
                "- add_items: {type:\"add_items\", listName (optional, defaults to active list), shoppingType:\"FOOD\"|\"COSHH\", items:[{name, quantity}]}\n" +
                "- toggle_item: {type:\"toggle_item\", listName (optional), itemName, checked:true|false}\n" +
                "- remove_item: {type:\"remove_item\", listName (optional), itemName}\n" +
                "- clear_checked: {type:\"clear_checked\", listName (optional)}\n" +
                "- create_menu: {type:\"create_menu\", menuName, dishesNote (optional), items:[{name, quantity}]} " +
                "(automatically creates a Food shopping list with the exact same name and copies all ingredients)\n" +
                "- sync_menu_to_list: {type:\"sync_menu_to_list\", menuName, listName (optional)}\n" +
                "- delete_menu: {type:\"delete_menu\", menuName}\n" +
                "- delete_list: {type:\"delete_list\", listName}\n" +
                "Rules: Only return actions the user actually asked for (otherwise return actions: []). " +
                "Keep `reply` concise and friendly. Never invent live supermarket prices — remind users " +
                "to tap the store links (Tesco, ASDA, Lidl, Morrisons, ALDI) for today's exact £ price.",
        )
    }

    private val actionItemSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Short item or ingredient name"),
            "quantity" to Schema.integer(description = "Whole number quantity, at least 1"),
        ),
    )

    private val actionSchema = Schema.obj(
        properties = mapOf(
            "type" to Schema.enumeration(
                values = listOf(
                    "create_list",
                    "add_items",
                    "toggle_item",
                    "remove_item",
                    "clear_checked",
                    "create_menu",
                    "sync_menu_to_list",
                    "delete_menu",
                    "delete_list",
                ),
                description = "Action to run on the user's shopping lists or menus",
            ),
            "listName" to Schema.string(description = "Target shopping list name"),
            "menuName" to Schema.string(description = "Target menu name"),
            "dishesNote" to Schema.string(description = "Short description of dishes in a menu"),
            "shoppingType" to Schema.enumeration(
                values = listOf("FOOD", "COSHH"),
                description = "Whether the list is FOOD or COSHH",
            ),
            "itemName" to Schema.string(description = "Item name for toggle_item or remove_item"),
            "checked" to Schema.boolean(description = "True to tick off, false to untick"),
            "items" to Schema.array(
                items = actionItemSchema,
                description = "Items or ingredients to add",
            ),
        ),
        optionalProperties = listOf(
            "listName",
            "menuName",
            "dishesNote",
            "shoppingType",
            "itemName",
            "checked",
            "items",
        ),
    )

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Concise, helpful British English reply"),
            "actions" to Schema.array(
                items = actionSchema,
                description = "Actions to execute immediately against the user's lists and menus",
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

    // Use ultra-fast Flash-Lite as primary for snappy chat; fall back to Hydrogen on transient errors.
    private val primaryModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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
        // Ensure history starts with a user turn.
        val trimmed = recent.dropWhile { !it.isUser }
        return trimmed.map { msg ->
            if (msg.isUser) {
                content("user") { text(msg.text) }
            } else {
                val actionNote = if (msg.actionsSummary.isNotBlank()) {
                    "\n[Done: ${msg.actionsSummary.replace("\n", "; ")}]"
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

                if (rawJson.isBlank()) {
                    finishWithError("The assistant returned an empty response. Please try again.")
                    return@launch
                }

                val parsed = JSONObject(rawJson)
                val replyText = parsed.optString("reply").trim()
                val actionResult = actionExecutor.executeActions(
                    actionsArray = parsed.optJSONArray("actions"),
                    activeListId = activeListId,
                )
                actionResult.suggestedActiveListId?.let(onActiveListSuggested)

                val finalReply = if (replyText.isNotEmpty()) {
                    replyText
                } else if (actionResult.summaries.isNotEmpty()) {
                    "All done."
                } else {
                    finishWithError("The assistant returned an empty response. Please try again.")
                    return@launch
                }

                _uiState.value = _uiState.value.copy(
                    messages = _uiState.value.messages.filterNot { it.isPending },
                    isGenerating = false,
                )
                repository.saveChatMessage(
                    text = finalReply,
                    isUser = false,
                    actionsSummary = actionResult.summaries.joinToString("\n"),
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out after fallback attempt", e)
                finishWithError("Response timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI chat failed", e)
                finishWithError(e.localizedMessage ?: "Unable to reach the AI assistant right now.")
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
