// AudioPlayer.kt
package cn.andrew.digitalhealth.presentation.view.chat

import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import cn.andrew.digitalhealth.core.logging.AppLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.IOException

class AudioPlayer {
    private companion object {
        const val TAG = "AudioPlayer"
    }

    private var mediaPlayer: MediaPlayer? = null
    private var progressHandler: Handler? = null
    private var progressRunnable: Runnable? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentProgress = MutableStateFlow(0f)
    val currentProgress: StateFlow<Float> = _currentProgress.asStateFlow()

    private var currentPlayingPath: String? = null

    fun play(
        file: File,
        onProgress: (Float) -> Unit = {},
        onComplete: () -> Unit = {},
        onError: (Exception) -> Unit = {}
    ) {
        if (currentPlayingPath == file.absolutePath && _isPlaying.value) {
            stop()
            return
        }

        stop()

        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()

                val duration = duration.toFloat()
                progressHandler = Handler(Looper.getMainLooper())
                progressRunnable = object : Runnable {
                    override fun run() {
                        try {
                            if (isPlaying) {
                                val progress = currentPosition / duration
                                _currentProgress.value = progress
                                onProgress(progress)
                                progressHandler?.postDelayed(this, 100)
                            }
                        } catch (e: Exception) {
                            // MediaPlayer 鍙兘宸查噴鏀?
                        }
                    }
                }

                setOnCompletionListener {
                    _isPlaying.value = false
                    _currentProgress.value = 0f
                    stopProgressUpdate()
                    onComplete()
                }

                setOnErrorListener { _, what, extra ->
                    _isPlaying.value = false
                    stopProgressUpdate()
                    onError(Exception("MediaPlayer error: what=$what, extra=$extra"))
                    true
                }

                start()
                _isPlaying.value = true
                currentPlayingPath = file.absolutePath
                progressHandler?.post(progressRunnable!!)
            }
        } catch (e: IOException) {
            AppLogger.e(TAG, "Failed to play audio", e)
            onError(e)
        }
    }

    fun stop() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) {
                    stop()
                }
                release()
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to stop audio", e)
        }
        mediaPlayer = null
        _isPlaying.value = false
        _currentProgress.value = 0f
        currentPlayingPath = null
        stopProgressUpdate()
    }

    private fun stopProgressUpdate() {
        progressRunnable?.let { progressHandler?.removeCallbacks(it) }
        progressRunnable = null
        progressHandler = null
    }

    /**
     * 鑾峰彇闊抽鏃堕暱锛堟绉掞級- 淇鐗堟湰
     */
    fun getDuration(file: File): Int {
        return try {
            MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
            }.let { player ->  // 鉁?浣跨敤 let 姝ｇ‘杩斿洖 Int
                val duration = player.duration
                player.release()
                duration
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to get audio duration", e)
            0
        }
    }

    fun release() {
        stop()
    }
}

