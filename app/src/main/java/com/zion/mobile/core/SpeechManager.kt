package com.zion.mobile.core

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener

class SpeechManager(
    private val context: Context
) {
    private lateinit var textToSpeech: TextToSpeech
    private lateinit var speechRecognizer: SpeechRecognizer

    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val mainHandler =
        Handler(Looper.getMainLooper())

    private var speechErrorCallback: ((Int) -> Unit)? = null
    private var speechCallback: ((String) -> Unit)? = null

    var isListening: Boolean = false
        private set

    fun initialize() {

        textToSpeech = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {

                textToSpeech.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(
                            AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY
                        )
                        .setContentType(
                            AudioAttributes.CONTENT_TYPE_SPEECH
                        )
                        .build()
                )
            }
        }

        speechRecognizer =
            SpeechRecognizer.createSpeechRecognizer(context)

        speechRecognizer.setRecognitionListener(
            object : RecognitionListener {

                override fun onResults(results: Bundle?) {

                    isListening = false
                    releaseBluetoothMic()

                    val text =
                        results
                            ?.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION
                            )
                            ?.firstOrNull()

                    if (!text.isNullOrBlank()) {
                        speechCallback?.invoke(text)
                    }

                    speechCallback = null
                }

                override fun onError(error: Int) {

                    isListening = false
                    releaseBluetoothMic()

                    speechErrorCallback?.invoke(error)

                    speechCallback = null
                }

                override fun onReadyForSpeech(
                    params: Bundle?
                ) {}

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(
                    rmsdB: Float
                ) {}

                override fun onBufferReceived(
                    buffer: ByteArray?
                ) {}

                override fun onEndOfSpeech() {}

                override fun onPartialResults(
                    partialResults: Bundle?
                ) {}

                override fun onEvent(
                    eventType: Int,
                    params: Bundle?
                ) {}
            }
        )
    }

    fun speak(
        text: String,
        onDone: (() -> Unit)? = null
    ) {
        textToSpeech.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {

                override fun onStart(
                    utteranceId: String?
                ) {}

                override fun onDone(
                    utteranceId: String?
                ) {
                    mainHandler.post {
                        onDone?.invoke()
                    }
                }

                override fun onError(
                    utteranceId: String?
                ) {}
            }
        )

        textToSpeech.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "zion"
        )
    }

    fun listen(
        callback: (String) -> Unit
    ) {
        if (isListening) return

        speechCallback = callback

        if (textToSpeech.isSpeaking) {
            textToSpeech.stop()
        }

        acquireBluetoothMic()

        val intent = Intent(
            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
        ).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
        }

        isListening = true

        speechRecognizer.startListening(intent)
    }

    private fun acquireBluetoothMic() {

        val bluetoothDevice =
            audioManager.availableCommunicationDevices
                .firstOrNull {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
                }

        if (bluetoothDevice != null) {

            audioManager.mode =
                AudioManager.MODE_IN_COMMUNICATION

            audioManager.setCommunicationDevice(
                bluetoothDevice
            )
        }
    }

    private fun releaseBluetoothMic() {

        audioManager.clearCommunicationDevice()

        audioManager.mode =
            AudioManager.MODE_NORMAL
    }

    fun setSpeechErrorCallback(callback: (Int) -> Unit) {
        speechErrorCallback = callback
    }

    fun shutdown() {

        if (isListening) {
            speechRecognizer.stopListening()
        }

        isListening = false
        speechCallback = null
        speechErrorCallback = null

        releaseBluetoothMic()

        speechRecognizer.destroy()
        textToSpeech.shutdown()
    }
}