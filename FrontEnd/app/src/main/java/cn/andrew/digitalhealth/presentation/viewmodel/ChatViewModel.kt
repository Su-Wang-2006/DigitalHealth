package cn.andrew.digitalhealth.presentation.viewmodel

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.presentation.view.chat.AudioPlayer
import cn.andrew.digitalhealth.di.AppGraph
import cn.andrew.digitalhealth.data.model.ChatSessionSummary
import cn.andrew.digitalhealth.data.model.ChatTextRequest
import cn.andrew.digitalhealth.core.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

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
    val playProgress: Float = 0f
)

class ChatViewModel : ViewModel() {

    private val observeChatSessionsUseCase = AppGraph.observeChatSessionsUseCase
    private val getChatSessionMessagesUseCase = AppGraph.getChatSessionMessagesUseCase
    private val ensureChatSessionUseCase = AppGraph.ensureChatSessionUseCase
    private val saveChatMessageUseCase = AppGraph.saveChatMessageUseCase
    private val sendChatTextUseCase = AppGraph.sendChatTextUseCase
    private val sendChatVoiceFileUseCase = AppGraph.sendChatVoiceFileUseCase
    private val sendChatPhotoUseCase = AppGraph.sendChatPhotoUseCase
    private val baseUrl = RetrofitClient.BASE_URL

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
            switchSession(
                sessionId = currentSessionId,
                welcomeText = DEFAULT_WELCOME_TEXT
            )
        }
    }

    fun switchSession(
        sessionId: String = UUID.randomUUID().toString(),
        welcomeText: String = DEFAULT_WELCOME_TEXT
    ) {
        currentSessionId = sessionId
        viewModelScope.launch {
            val cached = getChatSessionMessagesUseCase(sessionId)
            messages.clear()
            if (cached.isEmpty()) {
                val welcomeMessage = ChatMessage(text = welcomeText, isUser = false)
                messages.add(welcomeMessage)
                ensureChatSessionUseCase(sessionId, DEFAULT_SESSION_TITLE)
                saveChatMessageUseCase(sessionId, welcomeMessage)
            } else {
                messages.addAll(cached)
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
                saveChatMessageUseCase(currentSessionId, userMessage)
                val request = ChatTextRequest(sessionId = currentSessionId, message = text)
                val response = sendChatTextUseCase(request)

                if (response.code == 200 && response.data != null) {
                    val replyMessage = ChatMessage(text = response.data.reply, isUser = false)
                    messages.add(replyMessage)
                    saveChatMessageUseCase(currentSessionId, replyMessage)
                } else {
                    val errorMessage = ChatMessage(
                        text = "服务异常：${response.message}",
                        isUser = false
                    )
                    messages.add(errorMessage)
                    saveChatMessageUseCase(currentSessionId, errorMessage)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                val errorMessage = ChatMessage(
                    text = "网络请求失败，请检查网络设置。",
                    isUser = false
                )
                messages.add(errorMessage)
                saveChatMessageUseCase(currentSessionId, errorMessage)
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
                saveChatMessageUseCase(currentSessionId, userVoiceMessage)

                val requestFile = audioFile.asRequestBody("audio/m4a".toMediaTypeOrNull())
                val body = MultipartBody.Part.createFormData("file", audioFile.name, requestFile)
                val sessionBody = currentSessionId.toRequestBody("text/plain".toMediaTypeOrNull())
                val response = sendChatVoiceFileUseCase(sessionBody, body)

                if (response.code == 200 && response.data != null) {
                    val transcript = response.data.transcript ?: "语音识别失败"
                    val transcriptMessage = ChatMessage(
                        text = "\"$transcript\"",
                        isUser = true
                    )
                    messages.add(transcriptMessage)
                    saveChatMessageUseCase(currentSessionId, transcriptMessage)

                    val replyMessage = ChatMessage(
                        text = response.data.reply,
                        isUser = false
                    )
                    messages.add(replyMessage)
                    saveChatMessageUseCase(currentSessionId, replyMessage)
                } else {
                    val errorMessage = ChatMessage(
                        text = "语音识别失败：${response.message}",
                        isUser = false
                    )
                    messages.add(errorMessage)
                    saveChatMessageUseCase(currentSessionId, errorMessage)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                val errorMessage = ChatMessage(
                    text = "语音上传失败，请检查网络。",
                    isUser = false
                )
                messages.add(errorMessage)
                saveChatMessageUseCase(currentSessionId, errorMessage)
            } finally {
                _isAiThinking.value = false
            }
        }
    }

    fun sendImageMessage(context: Context, uri: Uri, reportType: String = "检验报告") {
        val userImageMessage = ChatMessage(
            text = "[$reportType]",
            isUser = true,
            imageUrl = uri.toString(),
            isImage = true
        )
        messages.add(userImageMessage)

        viewModelScope.launch {
            _isAiThinking.value = true
            try {
                saveChatMessageUseCase(currentSessionId, userImageMessage)

                val file = uriToFile(context, uri)
                if (file == null) {
                    updateMessage(userImageMessage, "[$reportType] 图片读取失败，请重试。")
                    return@launch
                }

                val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                val body = MultipartBody.Part.createFormData("file", file.name, requestFile)
                val sessionBody = currentSessionId.toRequestBody("text/plain".toMediaTypeOrNull())
                val typeBody = reportType.toRequestBody("text/plain".toMediaTypeOrNull())
                val response = sendChatPhotoUseCase(sessionBody, typeBody, body)

                if (response.code == 200 && response.data != null) {
                    response.data.imageUrl?.let { serverImageUrl ->
                        val fullImageUrl = buildFullImageUrl(serverImageUrl)
                        updateMessage(userImageMessage, "[$reportType]", fullImageUrl)
                    }

                    val replyMessage = ChatMessage(
                        text = response.data.reply,
                        isUser = false
                    )
                    messages.add(replyMessage)
                    saveChatMessageUseCase(currentSessionId, replyMessage)
                } else {
                    updateMessage(userImageMessage, "[$reportType] 解读失败：${response.message}")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                updateMessage(userImageMessage, "[$reportType] 图片上传失败，请检查网络或图片格式。")
            } finally {
                _isAiThinking.value = false
            }
        }
    }

    private fun observeSessions() {
        viewModelScope.launch {
            observeChatSessionsUseCase().collect { sessions ->
                _sessionSummaries.value = sessions
            }
        }
    }

    private fun buildFullImageUrl(serverImageUrl: String): String {
        return when {
            serverImageUrl.startsWith("http://") || serverImageUrl.startsWith("https://") -> serverImageUrl
            serverImageUrl.startsWith("/") -> baseUrl + serverImageUrl
            else -> "$baseUrl/$serverImageUrl"
        }
    }

    private fun updateMessage(oldMessage: ChatMessage, text: String, imageUrl: String? = null) {
        val index = messages.indexOf(oldMessage)
        if (index != -1) {
            messages[index] = oldMessage.copy(
                text = text,
                imageUrl = imageUrl ?: oldMessage.imageUrl
            )
            viewModelScope.launch {
                saveChatMessageUseCase(currentSessionId, messages[index])
            }
        }
    }

    private fun uriToFile(context: Context, uri: Uri): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val fileName = "chat_upload_${System.currentTimeMillis()}.jpg"
            val file = File(context.cacheDir, fileName)
            val outputStream = FileOutputStream(file)
            inputStream.copyTo(outputStream)
            inputStream.close()
            outputStream.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun playVoiceMessage(message: ChatMessage) {
        val filePath = message.voiceFilePath ?: return
        val file = File(filePath)
        if (!file.exists()) return

        if (_playingMessageId.value == message.id) {
            audioPlayer.stop()
            updateMessagePlayingState(message.id, false, 0f)
            _playingMessageId.value = null
            return
        }

        audioPlayer.stop()
        _playingMessageId.value?.let { prevId ->
            updateMessagePlayingState(prevId, false, 0f)
        }

        _playingMessageId.value = message.id
        updateMessagePlayingState(message.id, true, 0f)

        audioPlayer.play(
            file = file,
            onProgress = { progress ->
                updateMessagePlayingState(message.id, true, progress)
            },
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
            val oldMessage = messages[index]
            messages[index] = oldMessage.copy(
                isPlaying = isPlaying,
                playProgress = progress
            )
        }
    }

    fun clearVoiceFiles() {
        messages.filter { it.isVoice && it.voiceFilePath != null }
            .forEach { message ->
                message.voiceFilePath?.let { path ->
                    File(path).delete()
                }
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
