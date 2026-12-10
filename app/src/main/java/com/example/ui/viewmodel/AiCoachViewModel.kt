package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.runWithAiFallback
import com.example.appContainer
import com.example.data.local.AppLanguage
import com.example.data.local.PreferencesManager
import com.example.data.repository.ChannelRepository
import com.example.util.NetworkErrorHelper
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "AiCoachViewModel"

enum class CoachRole(
    val labelEn: String,
    val labelHi: String,
    val instruction: String,
    val preferFastModel: Boolean
) {
    STRATEGIST(
        labelEn = "5-Channel Strategist",
        labelHi = "5-चैनल स्ट्रैटेजिस्ट",
        instruction = "You are Cast5 Studio's YouTube Multi-Channel Strategist. Help creators plan content distribution, avoid duplicate-content pitfalls, tailor metadata, and grow up to 5 YouTube channels efficiently. Be concise, practical, and match the user's language (Hindi or English).",
        preferFastModel = false
    ),
    SEO_WRITER(
        labelEn = "Title & SEO Coach",
        labelHi = "टाइटल और SEO कोच",
        instruction = "You are a YouTube CTR Title, Hook, Description, and SEO Tag specialist. Give punchy clickable title variations, structured video descriptions, and high-intent search tags. Match the user's language (Hindi or English).",
        preferFastModel = false
    ),
    QUICK_HELPER(
        labelEn = "Fast Helper",
        labelHi = "त्वरित सहायक",
        instruction = "You are a fast, concise YouTube creator assistant. Give direct, actionable bulleted answers about uploading, privacy settings, tags, and Shorts/long-form formatting. Match the user's language (Hindi or English).",
        preferFastModel = true
    )
}

@Immutable
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface ChatSendState {
    data object Idle : ChatSendState
    data object Loading : ChatSendState
    data object Streaming : ChatSendState
    data class Error(val message: String) : ChatSendState
}

@Immutable
data class AiCoachUiState(
    val language: AppLanguage = AppLanguage.HINDI,
    val selectedRole: CoachRole = CoachRole.STRATEGIST,
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val sendState: ChatSendState = ChatSendState.Idle,
    val connectedChannelNames: List<String> = emptyList()
)

private data class ChatDraft(
    val selectedRole: CoachRole = CoachRole.STRATEGIST,
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val sendState: ChatSendState = ChatSendState.Idle
)

class AiCoachViewModel @JvmOverloads constructor(
    application: Application,
    private val channelRepository: ChannelRepository = application.appContainer().channelRepository,
    private val preferencesManager: PreferencesManager = application.appContainer().preferencesManager
) : AndroidViewModel(application) {

    private val chatHistory = mutableListOf<Content>()
    private val draft = MutableStateFlow(ChatDraft())

    val uiState: StateFlow<AiCoachUiState> = combine(
        preferencesManager.languageFlow,
        channelRepository.connectedChannels,
        draft
    ) { lang, channels, current ->
        AiCoachUiState(
            language = lang,
            selectedRole = current.selectedRole,
            messages = current.messages,
            inputText = current.inputText,
            sendState = current.sendState,
            connectedChannelNames = channels.map { "${it.slotIndex}. ${it.title}" }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AiCoachUiState()
    )

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        role: CoachRole,
        channelNames: List<String>
    ): GenerativeModel {
        val channelContext = if (channelNames.isEmpty()) {
            "The creator has not linked any YouTube channels yet."
        } else {
            "The creator currently has these YouTube channels connected: ${channelNames.joinToString(", ")}."
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text("${role.instruction}\n$channelContext")
            }
        )
    }

    private val primaryStrategist by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, CoachRole.STRATEGIST, uiState.value.connectedChannelNames)
    }
    private val fallbackStrategist by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, CoachRole.STRATEGIST, uiState.value.connectedChannelNames)
    }

    private fun createPrimaryForRole(role: CoachRole, channelNames: List<String>): GenerativeModel {
        return if (role == CoachRole.STRATEGIST && channelNames == uiState.value.connectedChannelNames) {
            primaryStrategist
        } else if (role.preferFastModel) {
            buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, role, channelNames)
        } else {
            buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, role, channelNames)
        }
    }

    private fun createFallbackForRole(role: CoachRole, channelNames: List<String>): GenerativeModel {
        return if (role == CoachRole.STRATEGIST && channelNames == uiState.value.connectedChannelNames) {
            fallbackStrategist
        } else {
            buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, role, channelNames)
        }
    }

    fun selectRole(role: CoachRole) {
        draft.update { it.copy(selectedRole = role, sendState = ChatSendState.Idle) }
    }

    fun updateInput(text: String) {
        draft.update { it.copy(inputText = text) }
    }

    fun clearChat() {
        chatHistory.clear()
        draft.update {
            it.copy(
                messages = emptyList(),
                sendState = ChatSendState.Idle
            )
        }
    }

    fun sendMessage(overridePrompt: String? = null) {
        val prompt = (overridePrompt ?: draft.value.inputText).trim()
        if (prompt.isEmpty() ||
            draft.value.sendState is ChatSendState.Loading ||
            draft.value.sendState is ChatSendState.Streaming
        ) {
            return
        }

        val lang = uiState.value.language
        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            draft.update {
                it.copy(sendState = ChatSendState.Error(NetworkErrorHelper.offlineMessage(lang)))
            }
            return
        }

        val role = draft.value.selectedRole
        val channelNames = uiState.value.connectedChannelNames
        val userMsg = ChatMessage(isUser = true, text = prompt)
        val assistantMsgId = UUID.randomUUID().toString()

        draft.update {
            it.copy(
                messages = it.messages + userMsg + ChatMessage(
                    id = assistantMsgId,
                    isUser = false,
                    text = "",
                    isStreaming = true
                ),
                inputText = if (overridePrompt == null) "" else it.inputText,
                sendState = ChatSendState.Loading
            )
        }

        viewModelScope.launch {
            try {
                val historySnapshot = chatHistory.toList()
                val primary = createPrimaryForRole(role, channelNames)
                val fallback = createFallbackForRole(role, channelNames)

                val fullReply = runWithAiFallback(primary, fallback) { model ->
                    val chat = model.startChat(history = historySnapshot)
                    val buffer = StringBuilder()
                    chat.sendMessageStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            val partial = buffer.toString()
                            draft.update { current ->
                                current.copy(
                                    sendState = ChatSendState.Streaming,
                                    messages = current.messages.map { msg ->
                                        if (msg.id == assistantMsgId) {
                                            msg.copy(text = partial, isStreaming = true)
                                        } else msg
                                    }
                                )
                            }
                        }
                    }
                    buffer.toString()
                }

                if (fullReply.isNotBlank()) {
                    chatHistory.add(content("user") { text(prompt) })
                    chatHistory.add(content("model") { text(fullReply) })
                    draft.update { current ->
                        current.copy(
                            sendState = ChatSendState.Idle,
                            messages = current.messages.map { msg ->
                                if (msg.id == assistantMsgId) {
                                    msg.copy(text = fullReply, isStreaming = false)
                                } else msg
                            }
                        )
                    }
                } else {
                    draft.update { current ->
                        current.copy(
                            sendState = ChatSendState.Error("Gemini returned an empty response."),
                            messages = current.messages.filterNot { it.id == assistantMsgId }
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out after fallback attempt", e)
                draft.update { current ->
                    current.copy(
                        sendState = ChatSendState.Error(NetworkErrorHelper.toFriendlyErrorMessage(e, lang)),
                        messages = current.messages.filterNot { it.id == assistantMsgId && it.text.isBlank() }
                            .map { if (it.id == assistantMsgId) it.copy(isStreaming = false) else it }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini chat failed", e)
                draft.update { current ->
                    current.copy(
                        sendState = ChatSendState.Error(NetworkErrorHelper.toFriendlyErrorMessage(e, lang)),
                        messages = current.messages.filterNot { it.id == assistantMsgId && it.text.isBlank() }
                            .map { if (it.id == assistantMsgId) it.copy(isStreaming = false) else it }
                    )
                }
            }
        }
    }
}
