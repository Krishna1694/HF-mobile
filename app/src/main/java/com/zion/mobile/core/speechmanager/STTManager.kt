package com.zion.mobile.core.speechmanager

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.content.Context
import android.content.Intent
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class STTManager(
    private val context: Context
) {
    private var recognizer: SpeechRecognizer? = null

    fun listen(
        onResult: (String) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        Handler(Looper.getMainLooper()).post {

            recognizer?.cancel()
            recognizer?.destroy()

            recognizer = SpeechRecognizer.createSpeechRecognizer(context)

            recognizer?.setRecognitionListener(object : RecognitionListener {

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()

                    if (text != null) {
                        onResult(text)
                    }
                }

                override fun onError(error: Int) {
                    onError(error.toString())
                }

                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(
                RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            ).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
            }

            recognizer?.startListening(intent)
        }
    }

    fun destroy() {
        recognizer?.destroy()
        recognizer = null
    }
}