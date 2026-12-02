package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID

private const val TAG = "MrVoiceController"

enum class VoiceAmplitudeSource {
    NONE,
    MIC_RMS,
    TTS_PCM_PLAYBACK,
    APPROXIMATE_SPEECH_ENVELOPE
}

class MrVoiceController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val envelope = AudioEnvelopeProcessor()
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var activeTrack: AudioTrack? = null
    private var playbackJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _amplitudeSource = MutableStateFlow(VoiceAmplitudeSource.NONE)
    val amplitudeSource: StateFlow<VoiceAmplitudeSource> = _amplitudeSource.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    var sensitivity: Float = 1.15f
    var speechRate: Float = 1.0f
    var speechPitch: Float = 1.0f

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                tts?.language = Locale("hi", "IN")
            } else {
                Log.w(TAG, "System TextToSpeech failed to initialize (status=$status)")
            }
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(
        languageTag: String,
        onPartial: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        mainHandler.post {
            stopSpeaking()
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onError("Speech recognition service is not installed on this device. You can type using the keyboard button.")
                return@post
            }

            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            envelope.reset()
                            _amplitudeSource.value = VoiceAmplitudeSource.MIC_RMS
                        }

                        override fun onBeginningOfSpeech() = Unit

                        override fun onRmsChanged(rmsdB: Float) {
                            _amplitude.value = envelope.processRecognizerRmsDb(rmsdB, sensitivity)
                        }

                        override fun onBufferReceived(buffer: ByteArray?) = Unit

                        override fun onEndOfSpeech() {
                            _amplitude.value = 0f
                        }

                        override fun onError(error: Int) {
                            _amplitude.value = 0f
                            _amplitudeSource.value = VoiceAmplitudeSource.NONE
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error. Another app may be using the mic."
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required to listen."
                                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                    "Speech recognition needs a network connection or offline Hindi/English pack."
                                SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that clearly. Please try speaking again."
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Retrying soon."
                                else -> "Voice capture interrupted (code $error)."
                            }
                            onError(msg)
                        }

                        override fun onResults(results: Bundle?) {
                            _amplitude.value = 0f
                            _amplitudeSource.value = VoiceAmplitudeSource.NONE
                            val best = results
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                ?.trim()
                                .orEmpty()
                            _partialTranscript.value = ""
                            if (best.isNotEmpty()) {
                                onFinalResult(best)
                            } else {
                                onError("No speech recognized. Please try again.")
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val partial = partialResults
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                .orEmpty()
                            if (partial.isNotBlank()) {
                                _partialTranscript.value = partial
                                onPartial(partial)
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) = Unit
                    })
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                onError(e.localizedMessage ?: "Unable to start microphone listening.")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
            _amplitude.value = 0f
            _partialTranscript.value = ""
            if (_amplitudeSource.value == VoiceAmplitudeSource.MIC_RMS) {
                _amplitudeSource.value = VoiceAmplitudeSource.NONE
            }
        }
    }

    /**
     * Synthesizes speech via TextToSpeech to a temporary WAV file and streams PCM through
     * an app-owned AudioTrack so MrOrb reacts to actual playback PCM RMS amplitude.
     * Falls back transparently to APPROXIMATE_SPEECH_ENVELOPE if synthesis-to-file fails.
     */
    fun speak(
        text: String,
        langTag: String,
        onStarted: () -> Unit,
        onCompleted: () -> Unit
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty() || !ttsReady) {
            onCompleted()
            return
        }

        stopSpeaking()
        requestAssistantAudioFocus()

        val engine = tts ?: run { onCompleted(); return }
        val locale = if (langTag.startsWith("hi", ignoreCase = true)) Locale("hi", "IN") else Locale("en", "IN")
        engine.language = locale
        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.8f))
        engine.setPitch(speechPitch.coerceIn(0.6f, 1.6f))

        val utteranceId = "mr_utt_${UUID.randomUUID()}"
        val wavFile = File(context.cacheDir, "$utteranceId.wav")

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {
                if (id == "${utteranceId}_fallback") {
                    _amplitudeSource.value = VoiceAmplitudeSource.APPROXIMATE_SPEECH_ENVELOPE
                    onStarted()
                }
            }

            override fun onRangeStart(id: String?, start: Int, end: Int, frame: Int) {
                if (id == "${utteranceId}_fallback") {
                    _amplitude.value = envelope.processApproximateRangeStep(end - start, sensitivity)
                }
            }

            override fun onDone(id: String?) {
                if (id == utteranceId) {
                    playWavWithRealRms(wavFile, onStarted, onCompleted)
                } else if (id == "${utteranceId}_fallback") {
                    _amplitude.value = 0f
                    _amplitudeSource.value = VoiceAmplitudeSource.NONE
                    abandonAudioFocus()
                    onCompleted()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                handleTtsError(id, utteranceId, wavFile, cleanText, engine, onStarted, onCompleted)
            }

            override fun onError(id: String?, errorCode: Int) {
                handleTtsError(id, utteranceId, wavFile, cleanText, engine, onStarted, onCompleted)
            }
        })

        val result = engine.synthesizeToFile(cleanText, null, wavFile, utteranceId)
        if (result != TextToSpeech.SUCCESS) {
            speakDirectFallback(engine, cleanText, utteranceId, onStarted)
        }
    }

    private fun handleTtsError(
        id: String?,
        utteranceId: String,
        wavFile: File,
        cleanText: String,
        engine: TextToSpeech,
        onStarted: () -> Unit,
        onCompleted: () -> Unit
    ) {
        wavFile.delete()
        if (id == utteranceId) {
            speakDirectFallback(engine, cleanText, utteranceId, onStarted)
        } else {
            _amplitude.value = 0f
            _amplitudeSource.value = VoiceAmplitudeSource.NONE
            abandonAudioFocus()
            onCompleted()
        }
    }

    private fun speakDirectFallback(
        engine: TextToSpeech,
        cleanText: String,
        utteranceId: String,
        onStarted: () -> Unit
    ) {
        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
        }
        _amplitudeSource.value = VoiceAmplitudeSource.APPROXIMATE_SPEECH_ENVELOPE
        onStarted()
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, "${utteranceId}_fallback")
    }

    private fun playWavWithRealRms(
        wavFile: File,
        onStarted: () -> Unit,
        onCompleted: () -> Unit
    ) {
        playbackJob?.cancel()
        playbackJob = scope.launch(Dispatchers.IO) {
            try {
                if (!wavFile.exists() || wavFile.length() <= 44) {
                    withContext(Dispatchers.Main) { onCompleted() }
                    return@launch
                }
                val bytes = wavFile.readBytes()
                val header = ByteBuffer.wrap(bytes, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
                val channels = header.getShort(22).toInt().coerceIn(1, 2)
                val sampleRate = header.getInt(24).coerceIn(8000, 48000)
                val channelConfig = if (channels == 2) AudioFormat.CHANNEL_OUT_STEREO else AudioFormat.CHANNEL_OUT_MONO
                val minBuf = AudioTrack.getMinBufferSize(sampleRate, channelConfig, AudioFormat.ENCODING_PCM_16BIT)
                    .coerceAtLeast(2048)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(channelConfig)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                activeTrack = track
                envelope.reset()
                _amplitudeSource.value = VoiceAmplitudeSource.TTS_PCM_PLAYBACK
                withContext(Dispatchers.Main) { onStarted() }

                track.play()
                // Chunk size ~32ms of 16-bit audio
                val chunkBytes = ((sampleRate * channels * 2) / 30).coerceAtLeast(640)
                var offset = 44
                while (offset < bytes.size && isActive) {
                    val count = (bytes.size - offset).coerceAtMost(chunkBytes)
                    val slice = bytes.copyOfRange(offset, offset + count)
                    _amplitude.value = envelope.processPcm16(slice, count, sensitivity)
                    track.write(slice, 0, count)
                    offset += count
                }
                track.stop()
                track.release()
                activeTrack = null
            } catch (e: Exception) {
                Log.w(TAG, "AudioTrack PCM playback stopped or failed", e)
            } finally {
                wavFile.delete()
                _amplitude.value = 0f
                _amplitudeSource.value = VoiceAmplitudeSource.NONE
                abandonAudioFocus()
                withContext(Dispatchers.Main) { onCompleted() }
            }
        }
    }

    fun stopSpeaking() {
        playbackJob?.cancel()
        playbackJob = null
        try {
            activeTrack?.pause()
            activeTrack?.flush()
            activeTrack?.stop()
            activeTrack?.release()
        } catch (_: Exception) {
        }
        activeTrack = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _amplitude.value = 0f
        if (_amplitudeSource.value != VoiceAmplitudeSource.MIC_RMS) {
            _amplitudeSource.value = VoiceAmplitudeSource.NONE
        }
        abandonAudioFocus()
    }

    fun stopAll() {
        stopListening()
        stopSpeaking()
    }

    fun release() {
        stopAll()
        mainHandler.post {
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
        tts?.shutdown()
        tts = null
    }

    private fun requestAssistantAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req)
        }
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            focusRequest = null
        }
    }
}
