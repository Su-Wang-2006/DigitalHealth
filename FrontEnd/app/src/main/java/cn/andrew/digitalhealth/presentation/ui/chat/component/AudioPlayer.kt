package cn.andrew.digitalhealth.presentation.ui.chat.component

import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.util.Patterns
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
        source: String,
        onProgress: (Float) -> Unit = {},
        onComplete: () -> Unit = {},
        onError: (Exception) -> Unit = {}
    ) {
        if (currentPlayingPath == source && _isPlaying.value) {
            stop()
            return
        }

        stop()

        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(source)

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

                setOnPreparedListener { player ->
                    val durationValue = player.duration.toFloat().takeIf { it > 0f } ?: 1f
                    progressHandler = Handler(Looper.getMainLooper())
                    progressRunnable = object : Runnable {
                        override fun run() {
                            try {
                                if (player.isPlaying) {
                                    val progress = player.currentPosition / durationValue
                                    _currentProgress.value = progress
                                    onProgress(progress)
                                    progressHandler?.postDelayed(this, 100)
                                }
                            } catch (_: Exception) {
                            }
                        }
                    }

                    player.start()
                    _isPlaying.value = true
                    currentPlayingPath = source
                    progressHandler?.post(progressRunnable!!)
                }

                prepareAsync()
            }
        } catch (e: IOException) {
            AppLogger.e(TAG, "Failed to play audio", e)
            onError(e)
        }
    }

    fun canPlay(source: String?): Boolean {
        if (source.isNullOrBlank()) return false
        if (Patterns.WEB_URL.matcher(source).matches()) return true
        return File(source).exists()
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

    fun getDuration(file: File): Int {
        return try {
            MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
            }.let { player ->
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
