package com.zion.mobile.core.speechmanager

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class TTSManager(
    context: Context
) {
    private var tts: TextToSpeech? = null
    private var ready = false

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                ready = true
            }
        }
    }

    fun speak(text: String, onComplete: (() -> Unit)? = null) {

        if (!ready) {
            onComplete?.invoke()
            return
        }

        tts?.setOnUtteranceProgressListener(
            object : android.speech.tts.UtteranceProgressListener() {

                override fun onStart(utteranceId: String?) {}

                override fun onDone(utteranceId: String?) {
                    onComplete?.invoke()
                }

                override fun onError(utteranceId: String?) {
                    onComplete?.invoke()
                }
            }
        )

        tts?.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "ZION_TTS"
        )
    }

    fun stop() {
        tts?.stop()
    }

    fun destroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}