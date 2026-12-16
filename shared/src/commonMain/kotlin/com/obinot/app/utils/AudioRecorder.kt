package com.obinot.app.utils

import kotlinx.coroutines.flow.StateFlow

/**
 * Recording contract used by `RecordViewModel`. Implemented by
 * [AudioRecorderManager] on Android (MediaRecorder + SpeechRecognizer).
 */
interface AudioRecorder {
    val isRecording: StateFlow<Boolean>
    val amplitude: StateFlow<Float>
    val recognizedText: StateFlow<String>

    fun startRecording(
        isEmulator: Boolean = false,
        mode: Int = 0,
        liveTranscriptEnabled: Boolean = false
    )

    fun stopRecording(): String?
    fun pauseRecording()
    fun resumeRecording()
}
