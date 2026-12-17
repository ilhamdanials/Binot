@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.obinot.app.utils

import com.obinot.app.data.platformNowMillis
import com.obinot.app.platform.IosPlatformContext
import com.obinot.app.platform.audioRecordsDirPath
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioQualityHigh
import platform.AVFAudio.AVAudioRecorder
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayAndRecord
import platform.AVFAudio.AVEncoderAudioQualityKey
import platform.AVFAudio.AVFormatIDKey
import platform.AVFAudio.AVNumberOfChannelsKey
import platform.AVFAudio.AVSampleRateKey
import platform.AVFAudio.setActive
import platform.CoreAudioTypes.kAudioFormatMPEG4AAC
import platform.Foundation.NSError
import platform.Foundation.NSURL

/**
 * iOS implementation of [AudioRecorder] used by the shared Compose RecordScreen.
 *
 * Records AAC/M4A into `Documents/audio_records` with AVAudioRecorder, exposes
 * the metering amplitude for the live waveform, and leaves transcription to the
 * AI provider (ResultScreen auto-transcribes the pending note). Live on-device
 * speech recognition is not wired yet, so recognizedText stays empty.
 */
class IosAudioRecorder : AudioRecorder {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var recorder: AVAudioRecorder? = null
    private var currentPath: String? = null
    private var meterJob: Job? = null
    private var startJob: Job? = null
    private var paused = false

    private val _isRecording = MutableStateFlow(false)
    override val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    override val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _recognizedText = MutableStateFlow("")
    override val recognizedText: StateFlow<String> = _recognizedText.asStateFlow()

    override fun startRecording(isEmulator: Boolean, mode: Int, liveTranscriptEnabled: Boolean) {
        if (_isRecording.value) return
        val dir = audioRecordsDirPath(IosPlatformContext)
        val path = "$dir/RECORD_${platformNowMillis()}.m4a"
        currentPath = path
        paused = false
        _amplitude.value = 0f
        _recognizedText.value = ""
        // Flip the state immediately so the UI (button + timer) responds on the
        // same frame; AVAudioSession activation and AVAudioRecorder setup are
        // comparatively slow and run on a background dispatcher.
        _isRecording.value = true
        startMetering()
        startJob?.cancel()
        startJob = scope.launch {
            val created = try {
                createRecorder(path)
            } catch (_: Exception) {
                null
            }
            if (created == null || !_isRecording.value) {
                if (created != null) {
                    try {
                        created.stop()
                    } catch (_: Exception) {
                        // ignore
                    }
                }
                if (_isRecording.value) {
                    _isRecording.value = false
                    currentPath = null
                    stopMetering()
                }
                return@launch
            }
            recorder = created
        }
    }

    private fun createRecorder(path: String): AVAudioRecorder? {
        val session = AVAudioSession.sharedInstance()
        val err: CPointer<ObjCObjectVar<NSError?>>? = null
        session.setCategory(AVAudioSessionCategoryPlayAndRecord, err)
        session.setActive(true, err)

        val settings: Map<Any?, Any?> = mapOf(
            AVFormatIDKey to kAudioFormatMPEG4AAC.toInt(),
            AVSampleRateKey to 44100.0,
            AVNumberOfChannelsKey to 1,
            AVEncoderAudioQualityKey to AVAudioQualityHigh
        )
        val created: AVAudioRecorder? = AVAudioRecorder(
            NSURL.fileURLWithPath(path),
            settings,
            err
        ) ?: return null
        created.meteringEnabled = true
        created.prepareToRecord()
        if (!created.record()) return null
        return created
    }

    override fun stopRecording(): String? {
        _isRecording.value = false
        startJob?.cancel()
        startJob = null
        stopMetering()
        val path = currentPath
        val rec = recorder
        recorder = null
        currentPath = null
        paused = false
        try {
            rec?.stop()
        } catch (_: Exception) {
            // ignore
        }
        try {
            AVAudioSession.sharedInstance().setActive(false, null)
        } catch (_: Exception) {
            // ignore
        }
        _amplitude.value = 0f
        return path
    }

    override fun pauseRecording() {
        if (!_isRecording.value || paused) return
        paused = true
        try {
            recorder?.pause()
        } catch (_: Exception) {
            // ignore
        }
        _amplitude.value = 0f
    }

    override fun resumeRecording() {
        if (!_isRecording.value || !paused) return
        paused = false
        try {
            recorder?.record()
        } catch (_: Exception) {
            // ignore
        }
    }

    private fun startMetering() {
        stopMetering()
        meterJob = scope.launch {
            while (isActive && _isRecording.value) {
                val rec = recorder
                if (rec != null && !paused) {
                    try {
                        rec.updateMeters()
                        val db = rec.averagePowerForChannel(0u)
                        // -50 dB (quiet) .. 0 dB (loud) normalised to 0..1.
                        _amplitude.value = ((db + 50f) / 50f).coerceIn(0f, 1f)
                    } catch (_: Exception) {
                        // ignore transient metering errors
                    }
                }
                delay(60)
            }
        }
    }

    private fun stopMetering() {
        meterJob?.cancel()
        meterJob = null
    }
}
