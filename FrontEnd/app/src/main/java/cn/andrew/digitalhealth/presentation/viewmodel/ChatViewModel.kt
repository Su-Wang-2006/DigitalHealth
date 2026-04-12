package cn.andrew.digitalhealth.presentation.viewmodel

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.core.network.NetworkConfig
import cn.andrew.digitalhealth.core.util.FileUploadHelper
import cn.andrew.digitalhealth.domain.request.ChatPhotoCommand
import cn.andrew.digitalhealth.domain.request.ChatTextCommand
import cn.andrew.digitalhealth.domain.request.ChatVoiceFileCommand
import cn.andrew.digitalhealth.domain.usecase.chat.GetChatSessionMessagesUseCase
import cn.andrew.digitalhealth.domain.usecase.chat.ObserveChatSessionsUseCase
import cn.andrew.digitalhealth.domain.usecase.chat.RefreshChatSessionMessagesUseCase
import cn.andrew.digitalhealth.domain.usecase.chat.RefreshChatSessionsUseCase
import cn.andrew.digitalhealth.domain.usecase.chat.SaveChatMessageUseCase
import cn.andrew.digitalhealth.domain.usecase.chat.SendChatPhotoUseCase
import cn.andrew.digitalhealth.domain.usecase.chat.SendChatTextUseCase
import cn.andrew.digitalhealth.domain.usecase.chat.SendChatVoiceFileUseCase
import cn.andrew.digitalhealth.presentation.mapper.toUiModel
import cn.andrew.digitalhealth.presentation.model.ChatSessionSummary
import cn.andrew.digitalhealth.presentation.ui.chat.component.AudioPlayer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val imageUrl: String? = null,
    val isImage: Boolean = false,
    val isVoice: Boolean = false,
    val voiceDuration: Int = 0,
    val voiceFilePath: String? = null,
    val isPlaying: Boolean = false,
    val playProgress: Float = 0f,
    val createdAt: Long = System.currentTimeMillis()
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val observeChatSessionsUseCase: ObserveChatSessionsUseCase,
    private val getChatSessionMessagesUseCase: GetChatSessionMessagesUseCase,
    private val refreshChatSessionsUseCase: RefreshChatSessionsUseCase,
    private val refreshChatSessionMessagesUseCase: RefreshChatSessionMessagesUseCase,
    private val saveChatMessageUseCase: SaveChatMessageUseCase,
    private val sendChatTextUseCase: SendChatTextUseCase,
    private val sendChatVoiceFileUseCase: SendChatVoiceFileUseCase,
    private val sendChatPhotoUseCase: SendChatPhotoUseCase
) : ViewModel() {

    private val baseUrl = NetworkConfig.BASE_URL

    var currentSessionId = UUID.randomUUID().toString()
        private set

    val messages = mutableStateListOf<ChatMessage>()

    private val _sessionSummaries = MutableStateFlow<List<ChatSessionSummary>>(emptyList())
    val sessionSummaries: StateFlow<List<ChatSessionSummary>> = _sessionSummaries.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val audioPlayer = AudioPlayer()

    private val _playingMessageId = MutableStateFlow<String?>(null)
    val playingMessageId: StateFlow<String?> = _playingMessageId.asStateFlow()

    init {
        observeSessions()
        viewModelScope.launch {
            runCatching { refreshChatSessionsUseCase() }
        }
        viewModelScope.launch {
            switchSession(currentSessionId, DEFAULT_WELCOME_TEXT)
        }
    }

    fun switchSession(
        sessionId: String = UUID.randomUUID().toString(),
        welcomeText: String = DEFAULT_WELCOME_TEXT
    ) {
        currentSessionId = sessionId
        viewModelScope.launch {
            val cached = getChatSessionMessagesUseCase(sessionId).map { it.toPresentation() }
            messages.clear()
            if (cached.isEmpty()) {
                // Keep the welcome copy in-memory only so untouched draft sessions
                // do not appear in recent conversations.
                messages.add(ChatMessage(text = welcomeText, isUser = false))
            } else {
                messages.addAll(cached)
            }

            runCatching { refreshChatSessionMessagesUseCase(sessionId) }
                .getOrNull()
                ?.map { it.toPresentation() }
                ?.takeIf { it.isNotEmpty() }
                ?.let { remoteMessages ->
                    messages.clear()
                    messages.addAll(remoteMessages)
                }
        }
    }

    fun sendTextMessage(text: String) {
        if (text.isBlank()) return
        val userMessage = ChatMessage(text = text, isUser = true)
        messages.add(userMessage)

        viewModelScope.launch {
            _isAiThinking.value = true
            try {
                saveChatMessageUseCase(currentSessionId, userMessage.toDomain())
                val response = sendChatTextUseCase(
                    ChatTextCommand(sessionId = currentSessionId, message = text)
                )
                if (response.code == 200 && !response.reply.isNullOrBlank()) {
                    val replyMessage = ChatMessage(text = response.reply, isUser = false)
                    messages.add(replyMessage)
                    saveChatMessageUseCase(currentSessionId, replyMessage.toDomain())
                } else {
                    val errorMessage = ChatMessage(
                        text = "服务异常：${response.message}",
                        isUser = false
                    )
                    messages.add(errorMessage)
                    saveChatMessageUseCase(currentSessionId, errorMessage.toDomain())
                }
            } catch (_: Exception) {
                val errorMessage = ChatMessage(
                    text = "网络请求失败，请检查网络设置。",
                    isUser = false
                )
                messages.add(errorMessage)
                saveChatMessageUseCase(currentSessionId, errorMessage.toDomain())
            } finally {
                _isAiThinking.value = false
            }
        }
    }

    fun sendVoiceMessage(context: Context, audioFile: File, duration: Int) {
        val userVoiceMessage = ChatMessage(
            text = "语音消息",
            isUser = true,
            isVoice = true,
            voiceDuration = duration,
            voiceFilePath = audioFile.absolutePath
        )
        messages.add(userVoiceMessage)

        viewModelScope.launch {
            _isAiThinking.value = true
            try {
                saveChatMessageUseCase(currentSessionId, userVoiceMessage.toDomain())
                val payload = FileUploadHelper.fileToPayload(audioFile, "file", "audio/m4a")
                    ?: throw IllegalStateException("语音文件读取失败")
                val response = sendChatVoiceFileUseCase(
                    ChatVoiceFileCommand(sessionId = currentSessionId, duration = duration, file = payload)
                )

                if (response.code == 200 && !response.reply.isNullOrBlank()) {
                    response.audioUrl
                        ?.takeIf { it.isNotBlank() }
                        ?.let { serverAudioUrl ->
                            persistVoiceMessagePath(userVoiceMessage, serverAudioUrl)
                        }
                    val transcript = response.transcript ?: "语音识别失败"

                    val replyMessage = ChatMessage(text = response.reply, isUser = false)
                    messages.add(replyMessage)
                    saveChatMessageUseCase(currentSessionId, replyMessage.toDomain())
                } else {
                    val errorMessage = ChatMessage(
                        text = "语音识别失败：${response.message}",
                        isUser = false
                    )
                    messages.add(errorMessage)
                    saveChatMessageUseCase(currentSessionId, errorMessage.toDomain())
                }
            } catch (_: Exception) {
                val errorMessage = ChatMessage(
                    text = "语音上传失败，请检查网络。",
                    isUser = false
                )
                messages.add(errorMessage)
                saveChatMessageUseCase(currentSessionId, errorMessage.toDomain())
            } finally {
                _isAiThinking.value = false
            }
        }
    }

    fun sendImageMessage(context: Context, uri: Uri, reportType: String = "图片") {
        val localImageFile = FileUploadHelper.copyUriToCacheFile(context, uri)
        val userImageMessage = ChatMessage(
            text = "[$reportType]",
            isUser = true,
            imageUrl = localImageFile?.absolutePath ?: uri.toString(),
            isImage = true
        )
        messages.add(userImageMessage)

        viewModelScope.launch {
            _isAiThinking.value = true
            try {
                saveChatMessageUseCase(currentSessionId, userImageMessage.toDomain())
                val payload = FileUploadHelper.uriToFilePayload(context, uri, "file")
                if (payload == null) {
                    updateMessage(userImageMessage, "[$reportType] 图片读取失败，请重试。")
                    return@launch
                }

                val response = sendChatPhotoUseCase(
                    ChatPhotoCommand(
                        sessionId = currentSessionId,
                        reportType = reportType,
                        file = payload
                    )
                )

                if (response.code == 200 && !response.reply.isNullOrBlank()) {
                    val replyMessage = ChatMessage(text = response.reply, isUser = false)
                    messages.add(replyMessage)
                    saveChatMessageUseCase(currentSessionId, replyMessage.toDomain())
                } else {
                    updateMessage(userImageMessage, "[$reportType] 解读失败：${response.message}")
                }
            } catch (_: Exception) {
                updateMessage(userImageMessage, "[$reportType] 图片上传失败，请检查网络或图片格式。")
            } finally {
                _isAiThinking.value = false
            }
        }
    }

    private fun observeSessions() {
        viewModelScope.launch {
            observeChatSessionsUseCase().collect { sessions ->
                _sessionSummaries.value = sessions.map { it.toUiModel() }
            }
        }
    }

    private fun buildFullImageUrl(serverImageUrl: String): String = buildFullMediaUrl(serverImageUrl)

    private fun buildFullMediaUrl(serverPath: String): String {
        return when {
            serverPath.startsWith("http://") || serverPath.startsWith("https://") -> serverPath
            File(serverPath).isAbsolute -> serverPath
            serverPath.startsWith("/") -> baseUrl + serverPath
            else -> "$baseUrl/$serverPath"
        }
    }

    private fun updateMessage(oldMessage: ChatMessage, text: String, imageUrl: String? = null) {
        val index = messages.indexOf(oldMessage)
        if (index != -1) {
            messages[index] = oldMessage.copy(text = text, imageUrl = imageUrl ?: oldMessage.imageUrl)
            viewModelScope.launch {
                saveChatMessageUseCase(currentSessionId, messages[index].toDomain())
            }
        }
    }

    private fun persistVoiceMessagePath(oldMessage: ChatMessage, voiceFilePath: String) {
        val persistedMessage = oldMessage.copy(voiceFilePath = buildFullMediaUrl(voiceFilePath))
        viewModelScope.launch {
            saveChatMessageUseCase(currentSessionId, persistedMessage.toDomain())
        }
    }

    private fun updateVoiceMessagePath(oldMessage: ChatMessage, voiceFilePath: String) {
        val index = messages.indexOf(oldMessage)
        if (index != -1) {
            messages[index] = oldMessage.copy(voiceFilePath = buildFullMediaUrl(voiceFilePath))
            viewModelScope.launch {
                saveChatMessageUseCase(currentSessionId, messages[index].toDomain())
            }
        }
    }

    fun playVoiceMessage(message: ChatMessage) {
        val source = buildFullMediaUrl(message.voiceFilePath ?: return)
        if (!audioPlayer.canPlay(source)) {
            viewModelScope.launch {
                val refreshedMessages = runCatching { refreshChatSessionMessagesUseCase(currentSessionId) }
                    .getOrNull()
                    ?.map { it.toPresentation() }
                    .orEmpty()
                if (refreshedMessages.isNotEmpty()) {
                    messages.clear()
                    messages.addAll(refreshedMessages)
                    val refreshedMessage = refreshedMessages.firstOrNull {
                        it.isVoice && it.createdAt == message.createdAt && it.isUser == message.isUser
                    } ?: refreshedMessages.firstOrNull { it.isVoice }
                    refreshedMessage?.let { playVoiceMessage(it) }
                }
            }
            return
        }

        if (_playingMessageId.value == message.id) {
            audioPlayer.stop()
            updateMessagePlayingState(message.id, false, 0f)
            _playingMessageId.value = null
            return
        }

        audioPlayer.stop()
        _playingMessageId.value?.let { updateMessagePlayingState(it, false, 0f) }
        _playingMessageId.value = message.id
        updateMessagePlayingState(message.id, true, 0f)

        audioPlayer.play(
            source = source,
            onProgress = { progress -> updateMessagePlayingState(message.id, true, progress) },
            onComplete = {
                updateMessagePlayingState(message.id, false, 0f)
                _playingMessageId.value = null
            },
            onError = {
                updateMessagePlayingState(message.id, false, 0f)
                _playingMessageId.value = null
            }
        )
    }

    private fun updateMessagePlayingState(messageId: String, isPlaying: Boolean, progress: Float) {
        val index = messages.indexOfFirst { it.id == messageId }
        if (index != -1) {
            messages[index] = messages[index].copy(isPlaying = isPlaying, playProgress = progress)
        }
    }

    fun clearVoiceFiles() {
        messages.filter { it.isVoice && it.voiceFilePath != null }.forEach { message ->
            message.voiceFilePath
                ?.takeIf { File(it).isAbsolute }
                ?.let { File(it).delete() }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
        clearVoiceFiles()
    }

    companion object {
        const val DEFAULT_SESSION_TITLE = "新的健康问答"
        const val DEFAULT_WELCOME_TEXT = "新的对话已开启，请随时提问。"
    }
}

private fun cn.andrew.digitalhealth.domain.entity.ChatMessage.toPresentation(): ChatMessage = ChatMessage(
    id = id,
    text = text,
    isUser = isUser,
    imageUrl = imageUrl,
    isImage = isImage,
    isVoice = isVoice,
    voiceDuration = voiceDuration,
    voiceFilePath = voiceFilePath,
    isPlaying = isPlaying,
    playProgress = playProgress,
    createdAt = createdAt
)

private fun ChatMessage.toDomain(): cn.andrew.digitalhealth.domain.entity.ChatMessage =
    cn.andrew.digitalhealth.domain.entity.ChatMessage(
        id = id,
        text = text,
        isUser = isUser,
        imageUrl = imageUrl,
        isImage = isImage,
        isVoice = isVoice,
        voiceDuration = voiceDuration,
        voiceFilePath = voiceFilePath,
        isPlaying = isPlaying,
        playProgress = playProgress,
        createdAt = createdAt
    )
