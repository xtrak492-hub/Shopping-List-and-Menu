package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ChatActionExecutor
import com.example.ai.GeminiProxyClient
import com.example.ai.ProxyChatTurn
import com.example.data.ShoppingRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "ChatViewModel"
private const val REQUEST_TIMEOUT_MS = 32_000L
private const val MAX_HISTORY_MESSAGES = 16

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

    private suspend fun buildModelHistory(): List<ProxyChatTurn> {
        val recent = repository.getRecentChatMessagesOnce(MAX_HISTORY_MESSAGES)
        val cleaned = recent.filter { msg ->
            msg.isUser || OLD_REFUSAL_PHRASES.none { phrase -> msg.text.contains(phrase, ignoreCase = true) }
        }
        val startsWithUser = cleaned.dropWhile { !it.isUser }
        return startsWithUser.map { msg ->
            if (msg.isUser) {
                ProxyChatTurn(role = "user", text = msg.text)
            } else {
                val actionNote = if (msg.actionsSummary.isNotBlank()) {
                    "\n[Executed: ${msg.actionsSummary.replace("\n", "; ")}]"
                } else {
                    ""
                }
                ProxyChatTurn(role = "model", text = msg.text + actionNote)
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

        if (!GeminiProxyClient.isConfigured()) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "AI proxy URL isn't set in this build yet. Deploy cloudflare-worker/worker.js and add AI_PROXY_URL under GitHub Actions → Variables, then rebuild.",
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
                val rawJson = withTimeout(REQUEST_TIMEOUT_MS) {
                    GeminiProxyClient.sendChat(
                        history = history,
                        userPrompt = promptForModel,
                    )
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
                Log.e(TAG, "Chat timed out", e)
                finishWithError("Response timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI proxy chat failed", e)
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
