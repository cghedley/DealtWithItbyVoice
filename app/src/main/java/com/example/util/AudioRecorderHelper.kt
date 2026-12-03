package com.example.util

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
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
import java.io.IOException

class AudioRecorderHelper(private val context: Context) {
    private val TAG = "AudioRecorderHelper"

    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentOutputFile: File? = null
    private var amplitudeJob: Job? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0)
    val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

    private val _amplitudes = MutableStateFlow<List<Float>>(emptyList())
    val amplitudes: StateFlow<List<Float>> = _amplitudes.asStateFlow()

    fun startRecording(scope: CoroutineScope): Boolean {
        try {
            stopPlaying()

            val audioDir = File(context.filesDir, "audio_incidents").apply { mkdirs() }
            val file = File(audioDir, "incident_${System.currentTimeMillis()}.m4a")
            currentOutputFile = file

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder
            _isRecording.value = true
            _elapsedSeconds.value = 0
            _amplitudes.value = emptyList()

            amplitudeJob = scope.launch(Dispatchers.Main) {
                var secondsCounter = 0
                while (isActive && _isRecording.value) {
                    delay(100)
                    val amp = try {
                        val maxAmp = mediaRecorder?.maxAmplitude ?: 0
                        (maxAmp.toFloat() / 32767f).coerceIn(0.1f, 1.0f)
                    } catch (e: Exception) {
                        (0.2f + Math.random().toFloat() * 0.6f)
                    }

                    val currentList = _amplitudes.value.toMutableList()
                    currentList.add(amp)
                    if (currentList.size > 40) currentList.removeAt(0)
                    _amplitudes.value = currentList

                    secondsCounter++
                    if (secondsCounter % 10 == 0) {
                        _elapsedSeconds.value += 1
                    }
                }
            }
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start MediaRecorder", e)
            _isRecording.value = false
            return false
        }
    }

    fun stopRecording(): String? {
        amplitudeJob?.cancel()
        amplitudeJob = null
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping recorder", e)
        }
        mediaRecorder = null
        _isRecording.value = false

        return currentOutputFile?.absolutePath
    }

    fun playAudio(filePath: String, onCompletion: () -> Unit = {}) {
        stopPlaying()
        val file = File(filePath)
        if (!file.exists()) {
            onCompletion()
            return
        }

        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                setOnCompletionListener {
                    _isPlaying.value = false
                    onCompletion()
                }
                start()
            }
            _isPlaying.value = true
        } catch (e: IOException) {
            Log.e(TAG, "Failed to play audio", e)
            _isPlaying.value = false
            onCompletion()
        }
    }

    fun stopPlaying() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping player", e)
        }
        mediaPlayer = null
        _isPlaying.value = false
    }
}
