package cn.andrew.digitalhealth.viewmodel

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.chat.AudioPlayer
import cn.andrew.digitalhealth.data.network.RetrofitClient
import cn.andrew.digitalhealth.data.model.ChatTextRequest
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

// ChatViewModel.kt
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val imageUrl: String? = null,
    val isImage: Boolean = false,
    val isVoice: Boolean = false,
    val voiceDuration: Int = 0,
    val voiceFilePath: String? = null,      // 新增：本地音频文件路径
    val isPlaying: Boolean = false,          // 新增：是否正在播放
    val playProgress: Float = 0f             // 新增：播放进度 0.0-1.0
)

class ChatViewModel : ViewModel() {

    private val baseUrl = RetrofitClient.BASE_URL

    var currentSessionId = UUID.randomUUID().toString()
        private set

    val messages = mutableStateListOf(
        ChatMessage(
            text = "您好！我是数康宝智能健康助手，请问有什么健康问题我可以帮您解答？",
            isUser = false
        )
    )

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    // 录音状态
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()
    private val audioPlayer = AudioPlayer()

    // 当前播放的消息ID
    private val _playingMessageId = MutableStateFlow<String?>(null)
    val playingMessageId: StateFlow<String?> = _playingMessageId.asStateFlow()

    fun switchSession(sessionId: String = UUID.randomUUID().toString(), welcomeText: String) {
        currentSessionId = sessionId
        messages.clear()
        messages.add(ChatMessage(text = welcomeText, isUser = false))
    }

    fun sendTextMessage(text: String) {
        if (text.isBlank()) return
        messages.add(ChatMessage(text = text, isUser = true))

        viewModelScope.launch {
            _isAiThinking.value = true
            try {
                val request = ChatTextRequest(sessionId = currentSessionId, message = text)
                val response = RetrofitClient.apiService.sendChatText(request)

                if (response.code == 200 && response.data != null) {
                    messages.add(ChatMessage(text = response.data.reply, isUser = false))
                } else {
                    messages.add(ChatMessage(text = "服务异常：${response.message}", isUser = false))
                }
            } catch (e: Exception) {
                e.printStackTrace()
                messages.add(ChatMessage(text = "网络请求失败，请检查网络设置。", isUser = false))
            } finally {
                _isAiThinking.value = false
            }
        }
    }

    /**
     * 发送语音消息（上传音频文件）
     */
    fun sendVoiceMessage(context: Context, audioFile: File, duration: Int) {
        // 添加语音消息到列表（显示语音气泡）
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
                // 构建 Multipart 表单上传音频
                val requestFile = audioFile.asRequestBody("audio/m4a".toMediaTypeOrNull())
                val body = MultipartBody.Part.createFormData("file", audioFile.name, requestFile)
                val sessionBody = currentSessionId.toRequestBody("text/plain".toMediaTypeOrNull())

                // 调用后端语音接口
                val response = RetrofitClient.apiService.sendChatVoiceFile(sessionBody, body)

                if (response.code == 200 && response.data != null) {
                    // 显示转文字结果
                    val transcript = response.data.transcript ?: "语音识别失败"
                    messages.add(ChatMessage(
                        text = "🎤 \"$transcript\"",
                        isUser = true
                    ))

                    // 添加 AI 回复
                    messages.add(ChatMessage(
                        text = response.data.reply,
                        isUser = false
                    ))
                } else {
                    messages.add(ChatMessage(
                        text = "语音识别失败：${response.message}",
                        isUser = false
                    ))
                }
            } catch (e: Exception) {
                e.printStackTrace()
                messages.add(ChatMessage(
                    text = "语音上传失败，请检查网络。",
                    isUser = false
                ))
            } finally {
                _isAiThinking.value = false
            }
        }
    }

    // 图片发送方法（保持之前实现）
    fun sendImageMessage(context: Context, uri: Uri, reportType: String = "检验报告") {
        // 生成临时的本地图片路径用于预览
        val tempImageUrl = uri.toString()

        // 1. 立即添加用户图片消息到列表（显示图片预览）
        val userImageMessage = ChatMessage(
            text = "[$reportType]",
            isUser = true,
            imageUrl = tempImageUrl,
            isImage = true
        )
        messages.add(userImageMessage)

        viewModelScope.launch {
            _isAiThinking.value = true
            try {
                // 2. 把系统的 Uri 转换为可以上传的 File
                val file = uriToFile(context, uri)
                if (file == null) {
                    updateMessage(userImageMessage, "[$reportType] 图片读取失败，请重试。")
                    return@launch
                }

                // 3. 构建 Multipart 表单数据
                val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                val body = MultipartBody.Part.createFormData("file", file.name, requestFile)
                val sessionBody = currentSessionId.toRequestBody("text/plain".toMediaTypeOrNull())
                val typeBody = reportType.toRequestBody("text/plain".toMediaTypeOrNull())

                // 4. 提交给后端 /api/chat/photo 接口
                val response = RetrofitClient.apiService.sendChatPhoto(sessionBody, typeBody, body)

                if (response.code == 200 && response.data != null) {
                    // 5. 关键修复：拼接完整 URL
                    val serverImageUrl = response.data.imageUrl
                    if (serverImageUrl != null) {
                        val fullImageUrl = buildFullImageUrl(serverImageUrl)
                        updateMessage(userImageMessage, "[$reportType]", fullImageUrl)
                    }

                    // 6. 添加 AI 回复消息
                    messages.add(ChatMessage(
                        text = response.data.reply,
                        isUser = false
                    ))
                } else {
                    updateMessage(userImageMessage, "[$reportType] 解读失败: ${response.message}")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                updateMessage(userImageMessage, "[$reportType] 图片上传失败，请检查网络或图片格式。")
            } finally {
                _isAiThinking.value = false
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
        if (!file.exists()) {
            // 如果是服务器返回的语音，需要先下载
            // TODO: 下载逻辑
            return
        }

        // 如果当前正在播放这条消息，则停止
        if (_playingMessageId.value == message.id) {
            audioPlayer.stop()
            updateMessagePlayingState(message.id, false, 0f)
            _playingMessageId.value = null
            return
        }

        // 停止之前的播放
        audioPlayer.stop()
        _playingMessageId.value?.let { prevId ->
            updateMessagePlayingState(prevId, false, 0f)
        }

        // 开始播放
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

    /**
     * 更新消息播放状态
     */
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
        clearVoiceFiles()  // 页面关闭时再清理
    }

}
