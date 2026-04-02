package cn.andrew.digitalhealth.presentation.view.chat

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.annotation.RequiresPermission
import cn.andrew.digitalhealth.core.logging.AppLogger
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import kotlin.concurrent.thread

class AudioRecorder(private val context: Context) {
    private companion object {
        const val TAG = "AudioRecorder"
        const val SAMPLE_RATE = 16000        // 16kHz
        const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        const val BITS_PER_SAMPLE = 16
        const val CHANNELS = 1
    }

    private var audioRecord: AudioRecord? = null
    private var outputFile: File? = null
    private var isRecording = false
    private var recordingThread: Thread? = null

    private val bufferSize: Int by lazy {
        AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
    }

    @RequiresPermission(android.Manifest.permission.RECORD_AUDIO)
    fun startRecording(): File? {
        if (isRecording) return null

        outputFile = File(context.cacheDir, "voice_${System.currentTimeMillis()}.wav")

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            AUDIO_FORMAT,
            bufferSize
        )

        if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
            return null
        }

        isRecording = true
        audioRecord?.startRecording()

        recordingThread = thread(name = "AudioRecordThread") {
            writeAudioDataToFile()
        }

        return outputFile
    }

    private fun writeAudioDataToFile() {
        val data = ByteArray(bufferSize)
        var outputStream: FileOutputStream? = null

        try {
            outputStream = FileOutputStream(outputFile)

            // 鍐欏叆鍗犱綅 WAV 澶达紙44瀛楄妭锛屽悗闈㈡洿鏂版暟鎹ぇ灏忥級
            writeWavHeader(outputStream, 0)

            while (isRecording) {
                val read = audioRecord?.read(data, 0, bufferSize) ?: 0
                if (read > 0) {
                    outputStream.write(data, 0, read)
                }
            }

            outputStream.close()

            // 鏇存柊 WAV 澶翠腑鐨勬暟鎹ぇ灏?
            val totalAudioLen = outputFile!!.length() - 44
            updateWavHeader(outputFile!!, totalAudioLen)

        } catch (e: IOException) {
            AppLogger.e(TAG, "Failed to write audio data", e)
        }
    }

    fun stopRecording(): File? {
        if (!isRecording) return outputFile

        isRecording = false

        try {
            audioRecord?.stop()
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to stop recording", e)
        }

        audioRecord?.release()
        audioRecord = null

        // 绛夊緟褰曞埗绾跨▼缁撴潫
        recordingThread?.join(1000)

        return outputFile
    }

    fun cancelRecording() {
        stopRecording()
        outputFile?.delete()
        outputFile = null
    }

    fun isRecording(): Boolean = isRecording

    /**
     * 鑾峰彇瀹炴椂闊抽噺锛?.0 - 1.0锛?
     */
    fun getMaxAmplitude(): Float {
        // AudioRecord 娌℃湁鐩存帴鑾峰彇鎸箙鐨勬柟娉?
        // 绠€鍖栬繑鍥炰竴涓ā鎷熷€硷紝瀹為檯椤圭洰涓彲璁＄畻 PCM 鏁版嵁鐨?RMS
        return if (isRecording) 0.5f else 0f
    }

    // 鍐欏叆 WAV 鏂囦欢澶达紙44瀛楄妭鏍囧噯澶达級
    private fun writeWavHeader(out: FileOutputStream, totalAudioLen: Long) {
        val totalDataLen = totalAudioLen + 36
        val byteRate = (SAMPLE_RATE * CHANNELS * BITS_PER_SAMPLE / 8).toLong()

        val header = ByteArray(44)

        // RIFF chunk descriptor
        "RIFF".toByteArray().copyInto(header, 0)
        intToByteArray(totalDataLen.toInt()).copyInto(header, 4, 0, 4)
        "WAVE".toByteArray().copyInto(header, 8)

        // fmt sub-chunk
        "fmt ".toByteArray().copyInto(header, 12)
        intToByteArray(16).copyInto(header, 16, 0, 4)           // Subchunk1Size (16 for PCM)
        shortToByteArray(1).copyInto(header, 20, 0, 2)           // AudioFormat (1 = PCM)
        shortToByteArray(CHANNELS.toShort()).copyInto(header, 22, 0, 2)  // NumChannels
        intToByteArray(SAMPLE_RATE).copyInto(header, 24, 0, 4)   // SampleRate
        intToByteArray(byteRate.toInt()).copyInto(header, 28, 0, 4)      // ByteRate
        shortToByteArray((CHANNELS * BITS_PER_SAMPLE / 8).toShort()).copyInto(header, 32, 0, 2) // BlockAlign
        shortToByteArray(BITS_PER_SAMPLE.toShort()).copyInto(header, 34, 0, 2)  // BitsPerSample

        // data sub-chunk
        "data".toByteArray().copyInto(header, 36)
        intToByteArray(totalAudioLen.toInt()).copyInto(header, 40, 0, 4)

        out.write(header)
    }

    // 鏇存柊 WAV 澶翠腑鐨勫ぇ灏忓瓧娈?
    private fun updateWavHeader(file: File, totalAudioLen: Long) {
        val totalDataLen = totalAudioLen + 36

        try {
            RandomAccessFile(file, "rw").use { raf ->
                // 鏇存柊 RIFF chunk 澶у皬锛堜綅缃?锛?
                raf.seek(4)
                raf.write(intToByteArray(totalDataLen.toInt()))

                // 鏇存柊 data chunk 澶у皬锛堜綅缃?0锛?
                raf.seek(40)
                raf.write(intToByteArray(totalAudioLen.toInt()))
            }
        } catch (e: IOException) {
            AppLogger.e(TAG, "Failed to update wav header", e)
        }
    }

    // 灏忕搴?int 杞?byte 鏁扮粍
    private fun intToByteArray(value: Int): ByteArray {
        return byteArrayOf(
            (value and 0xFF).toByte(),
            ((value shr 8) and 0xFF).toByte(),
            ((value shr 16) and 0xFF).toByte(),
            ((value shr 24) and 0xFF).toByte()
        )
    }

    // 灏忕搴?short 杞?byte 鏁扮粍
    private fun shortToByteArray(value: Short): ByteArray {
        return byteArrayOf(
            (value.toInt() and 0xFF).toByte(),
            ((value.toInt() shr 8) and 0xFF).toByte()
        )
    }
}

