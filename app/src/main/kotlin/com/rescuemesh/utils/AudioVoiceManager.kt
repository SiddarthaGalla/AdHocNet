package com.rescuemesh.utils

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class VoiceMemoPayload(
    val durationSeconds: Int,
    val encodedMessage: String
)

/**
 * Push-to-Talk Offline Voice Note Recorder & Player
 * Uses compact AAC/MPEG-4 audio encoded to Base64 so memos fit cleanly in ad-hoc mesh packets.
 */
class AudioVoiceManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    companion object {
        private const val TAG = "AudioVoiceManager"
        const val VOICE_PREFIX = "VOICE:"
        const val MAX_RECORD_SECONDS = 10

        fun isVoicePayload(content: String): Boolean {
            return content.startsWith(VOICE_PREFIX)
        }

        fun parseVoiceDuration(content: String): Int {
            if (!content.startsWith(VOICE_PREFIX)) return 0
            val parts = content.split(":", limit = 3)
            return if (parts.size == 3) parts[1].toIntOrNull() ?: 1 else 1
        }
    }

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()

    private val _playingMessageId = MutableStateFlow<String?>(null)
    val playingMessageId: StateFlow<String?> = _playingMessageId.asStateFlow()

    private var recorder: MediaRecorder? = null
    private var currentRecordFile: File? = null
    private var recordTimerJob: Job? = null
    private var recordStartMs: Long = 0L

    private var mediaPlayer: MediaPlayer? = null
    private var currentPlayFile: File? = null

    fun startRecording(onMaxDurationReached: (VoiceMemoPayload?) -> Unit): Boolean {
        if (_isRecording.value) return false
        stopPlayback()

        return try {
            val file = File(context.cacheDir, "ptt_${System.currentTimeMillis()}.m4a")
            currentRecordFile = file

            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(16000)
                setAudioEncodingBitRate(16000)
                setMaxDuration(MAX_RECORD_SECONDS * 1000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }

            recorder = mr
            recordStartMs = System.currentTimeMillis()
            _recordingSeconds.value = 0
            _isRecording.value = true

            recordTimerJob?.cancel()
            recordTimerJob = scope.launch(Dispatchers.Main) {
                while (isActive && _isRecording.value) {
                    val elapsed = ((System.currentTimeMillis() - recordStartMs) / 1000L).toInt()
                    _recordingSeconds.value = elapsed.coerceAtMost(MAX_RECORD_SECONDS)
                    if (elapsed >= MAX_RECORD_SECONDS) {
                        val payload = stopRecording()
                        onMaxDurationReached(payload)
                        break
                    }
                    delay(250)
                }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start voice recording", e)
            cleanupRecorder()
            false
        }
    }

    fun stopRecording(): VoiceMemoPayload? {
        if (!_isRecording.value) return null
        recordTimerJob?.cancel()
        val elapsedSec = (((System.currentTimeMillis() - recordStartMs) / 1000L).toInt()).coerceIn(1, MAX_RECORD_SECONDS)

        return try {
            recorder?.apply {
                stop()
                release()
            }
            recorder = null
            _isRecording.value = false
            _recordingSeconds.value = 0

            val file = currentRecordFile
            currentRecordFile = null
            if (file != null && file.exists() && file.length() > 0) {
                val bytes = file.readBytes()
                file.delete()
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                VoiceMemoPayload(elapsedSec, "$VOICE_PREFIX$elapsedSec:$b64")
            } else {
                file?.delete()
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping voice recording", e)
            cleanupRecorder()
            null
        }
    }

    fun cancelRecording() {
        cleanupRecorder()
    }

    private fun cleanupRecorder() {
        recordTimerJob?.cancel()
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        currentRecordFile?.delete()
        currentRecordFile = null
        _isRecording.value = false
        _recordingSeconds.value = 0
    }

    fun togglePlayback(messageId: String, rawContent: String) {
        if (_playingMessageId.value == messageId) {
            stopPlayback()
            return
        }
        stopPlayback()

        if (!rawContent.startsWith(VOICE_PREFIX)) return
        val parts = rawContent.split(":", limit = 3)
        if (parts.size != 3) return

        try {
            val audioBytes = Base64.decode(parts[2], Base64.NO_WRAP)
            val tempFile = File(context.cacheDir, "play_${messageId.take(12)}.m4a")
            tempFile.writeBytes(audioBytes)
            currentPlayFile = tempFile

            val player = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                setOnCompletionListener {
                    stopPlayback()
                }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            _playingMessageId.value = messageId
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play voice memo $messageId", e)
            stopPlayback()
        }
    }

    fun stopPlayback() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        currentPlayFile?.delete()
        currentPlayFile = null
        _playingMessageId.value = null
    }
}
