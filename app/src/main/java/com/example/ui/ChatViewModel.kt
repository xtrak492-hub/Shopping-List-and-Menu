package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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
import java.util.UUID

private const val TAG = "ChatViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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
    val isStreaming: Boolean = false,
)

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
)

class ChatViewModel : ViewModel() {

    private val systemPrompt = content {
        text(
            "You are a helpful UK kitchen, meal-planning, and shopping assistant inside the app " +
                "\"Shopping list and Menu\". Use British English (trolley, aubergine, courgette, " +
                "coriander, cling film, washing-up liquid), metric measurements (g, kg, ml, l), " +
                "and GBP (£). Help users plan daily menus, generate ingredient lists, suggest " +
                "budget swaps across Tesco, ASDA, Lidl, Morrisons, and ALDI, and plan COSHH " +
                "cleaning/kitchen safety shopping lists. Keep replies concise and practical. " +
                "Never invent live supermarket prices — remind users to check store links for today's exact price.",
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt,
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val history = mutableListOf<Content>()

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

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

    fun sendMessage(
        rawText: String,
        activeListContext: String? = null,
    ) {
        val userText = rawText.trim()
        if (userText.isEmpty() || _uiState.value.isGenerating) return

        if (!isFirebaseInitialized()) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "AI Chat isn't configured in this build yet. Please check your Firebase AI Logic setup and rebuild, or use Offline mode for lists, menus, and printing.",
            )
            return
        }

        val promptForModel = if (!activeListContext.isNullOrBlank()) {
            "$userText\n\n[Current shopping list context: $activeListContext]"
        } else {
            userText
        }

        val userBubble = ChatMessage(text = userText, isUser = true)
        val assistantBubbleId = UUID.randomUUID().toString()
        val pendingAssistant = ChatMessage(
            id = assistantBubbleId,
            text = "",
            isUser = false,
            isStreaming = true,
        )

        _uiState.value = _uiState.value.copy(
            messages = _uiState.value.messages + userBubble + pendingAssistant,
            isGenerating = true,
            errorMessage = null,
        )

        viewModelScope.launch {
            try {
                val replyText = runWithFallback { model ->
                    val chat = model.startChat(history = history.toList())
                    val buffer = StringBuilder()
                    chat.sendMessageStream(promptForModel).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            updateAssistantBubble(
                                id = assistantBubbleId,
                                newText = buffer.toString(),
                                isStreaming = true,
                            )
                        }
                    }
                    buffer.toString()
                }

                if (replyText.isNotBlank()) {
                    history.add(content("user") { text(promptForModel) })
                    history.add(content("model") { text(replyText) })
                    updateAssistantBubble(
                        id = assistantBubbleId,
                        newText = replyText,
                        isStreaming = false,
                    )
                    _uiState.value = _uiState.value.copy(isGenerating = false)
                } else {
                    removeAssistantBubble(assistantBubbleId)
                    _uiState.value = _uiState.value.copy(
                        isGenerating = false,
                        errorMessage = "The assistant returned an empty response. Please try again.",
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out after fallback attempt", e)
                removeAssistantBubble(assistantBubbleId)
                _uiState.value = _uiState.value.copy(
                    isGenerating = false,
                    errorMessage = "Response timed out. Please check your connection and try again.",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI chat failed", e)
                removeAssistantBubble(assistantBubbleId)
                _uiState.value = _uiState.value.copy(
                    isGenerating = false,
                    errorMessage = e.localizedMessage ?: "Unable to reach the AI assistant right now.",
                )
            }
        }
    }

    fun clearChat() {
        if (_uiState.value.isGenerating) return
        history.clear()
        _uiState.value = ChatUiState()
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    private fun updateAssistantBubble(id: String, newText: String, isStreaming: Boolean) {
        _uiState.value = _uiState.value.copy(
            messages = _uiState.value.messages.map { msg ->
                if (msg.id == id) msg.copy(text = newText, isStreaming = isStreaming) else msg
            },
        )
    }

    private fun removeAssistantBubble(id: String) {
        _uiState.value = _uiState.value.copy(
            messages = _uiState.value.messages.filterNot { it.id == id },
        )
    }
}
