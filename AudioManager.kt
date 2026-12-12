package com.mohammedyousuf.aahix.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.speech.tts.TextToSpeech
import android.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

class AudioManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var audioRecord: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var captureJob: Job? = null

    private var audioTrack: AudioTrack? = null
    private var playbackJob: Job? = null
    private val playbackQueue = ConcurrentLinkedQueue<ByteArray>()
    private val isCapturing = AtomicBoolean(false)
    private val isPlaying = AtomicBoolean(false)

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _inputAmplitude = MutableStateFlow(0f)
    val inputAmplitude: StateFlow<Float> = _inputAmplitude.asStateFlow()

    private val _outputAmplitude = MutableStateFlow(0f)
    val outputAmplitude: StateFlow<Float> = _outputAmplitude.asStateFlow()

    private val _isSpeakingAudio = MutableStateFlow(false)
    val isSpeakingAudio: StateFlow<Boolean> = _isSpeakingAudio.asStateFlow()

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                ttsReady = true
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startMicrophoneCapture(onPcm16Base64: (String) -> Unit) {
        if (isCapturing.get()) return
        val minBuf = AudioRecord.getMinBufferSize(
            INPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(INPUT_CHUNK_BYTES * 2)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            INPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return
        }

        if (AcousticEchoCanceler.isAvailable()) {
            echoCanceler = AcousticEchoCanceler.create(recorder.audioSessionId)?.apply {
                enabled = true
            }
        }
        if (NoiseSuppressor.isAvailable()) {
            noiseSuppressor = NoiseSuppressor.create(recorder.audioSessionId)?.apply {
                enabled = true
            }
        }

        audioRecord = recorder
        isCapturing.set(true)
        recorder.startRecording()

        captureJob = scope.launch {
            val buffer = ByteArray(INPUT_CHUNK_BYTES)
            while (isActive && isCapturing.get()) {
                val readBytes = recorder.read(buffer, 0, buffer.size)
                if (readBytes > 0) {
                    val slice = if (readBytes == buffer.size) buffer else buffer.copyOf(readBytes)
                    _inputAmplitude.value = computeNormalizedRms(slice)
                    val base64 = Base64.encodeToString(slice, Base64.NO_WRAP)
                    onPcm16Base64(base64)
                }
            }
        }
    }

    suspend fun stopMicrophoneCapture() {
        isCapturing.set(false)
        captureJob?.cancelAndJoin()
        captureJob = null
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
        runCatching { echoCanceler?.release() }
        runCatching { noiseSuppressor?.release() }
        echoCanceler = null
        noiseSuppressor = null
        _inputAmplitude.value = 0f
    }

    fun enqueuePlaybackPcm24Base64(base64Audio: String) {
        val bytes = runCatching { Base64.decode(base64Audio, Base64.DEFAULT) }.getOrNull() ?: return
        if (bytes.isEmpty()) return
        ensurePlaybackTrackStarted()
        playbackQueue.add(bytes)
    }

    private fun ensurePlaybackTrackStarted() {
        if (isPlaying.get()) return
        val minBuf = AudioTrack.getMinBufferSize(
            OUTPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(OUTPUT_SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        track.play()
        isPlaying.set(true)

        playbackJob = scope.launch {
            var idleTicks = 0
            while (isActive && isPlaying.get()) {
                val chunk = playbackQueue.poll()
                if (chunk != null) {
                    idleTicks = 0
                    _isSpeakingAudio.value = true
                    _outputAmplitude.value = computeNormalizedRms(chunk)
                    track.write(chunk, 0, chunk.size)
                } else {
                    idleTicks++
                    if (idleTicks > 12) {
                        _isSpeakingAudio.value = false
                        _outputAmplitude.value = 0f
                    }
                    delay(15)
                }
            }
        }
    }

    fun interruptPlaybackImmediately() {
        playbackQueue.clear()
        _isSpeakingAudio.value = false
        _outputAmplitude.value = 0f
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.play()
        }
        runCatching { tts?.stop() }
    }

    fun speakFallbackTts(text: String) {
        if (ttsReady && text.isNotBlank()) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aahix_tts_${System.currentTimeMillis()}")
        }
    }

    fun releaseAll() {
        isCapturing.set(false)
        isPlaying.set(false)
        captureJob?.cancel()
        playbackJob?.cancel()
        playbackQueue.clear()
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        runCatching {
            audioTrack?.stop()
            audioTrack?.release()
        }
        runCatching { echoCanceler?.release() }
        runCatching { noiseSuppressor?.release() }
        runCatching { tts?.shutdown() }
    }

    private fun computeNormalizedRms(pcm16: ByteArray): Float {
        if (pcm16.size < 2) return 0f
        var sumSq = 0.0
        val sampleCount = pcm16.size / 2
        var i = 0
        while (i + 1 < pcm16.size) {
            val lo = pcm16[i].toInt() and 0xFF
            val hi = pcm16[i + 1].toInt()
            val sample = ((hi shl 8) or lo).toShort().toDouble()
            sumSq += sample * sample
            i += 2
        }
        val rms = sqrt(sumSq / sampleCount.coerceAtLeast(1))
        return (rms / 12000.0).toFloat().coerceIn(0f, 1f)
    }

    companion object {
        const val INPUT_SAMPLE_RATE = 16000
        const val OUTPUT_SAMPLE_RATE = 24000
        const val INPUT_CHUNK_BYTES = 2048
    }
}
