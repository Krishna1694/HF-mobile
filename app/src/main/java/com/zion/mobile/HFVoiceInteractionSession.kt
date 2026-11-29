package com.zion.mobile

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.service.voice.VoiceInteractionSession

import com.zion.mobile.core.SpeechManager
import com.zion.mobile.overlay.OverlayCommandEngine

class HFVoiceInteractionSession(
    context: android.content.Context
) : VoiceInteractionSession(context) {

    private lateinit var statusText: TextView
    private lateinit var speechText: TextView

    private lateinit var speechManager: SpeechManager
    private lateinit var commandEngine: OverlayCommandEngine

    override fun onCreate() {
        super.onCreate()

        speechManager = SpeechManager(context)
        speechManager.initialize()

        commandEngine = OverlayCommandEngine(
            context,
            speechManager
        ) {
            finish()
        }

        commandEngine.initialize()

        val titleText = TextView(context).apply {
            text = "Zion"
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        statusText = TextView(context).apply {
            text = "Listening..."
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        speechText = TextView(context).apply {
            text = ""
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
            setPadding(40, 32, 40, 32)

            addView(
                titleText,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )

            addView(
                statusText,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = 16
                }
            )

            addView(
                speechText,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = 12
                }
            )
        }

        setContentView(layout)

        window?.window?.apply {
            setGravity(Gravity.BOTTOM)

            attributes = attributes.apply {
                width = ViewGroup.LayoutParams.MATCH_PARENT
                height = ViewGroup.LayoutParams.WRAP_CONTENT
            }
        }

        speechManager.setSpeechErrorCallback {
            speechManager.speak("No input boss.") {
                finish()
            }
        }

        speechManager.listen { text ->

            speechText.text = "\"$text\""
            statusText.text = "Processing..."

            commandEngine.handle(text)
        }
    }

    override fun onDestroy() {

        if (::speechManager.isInitialized) {
            speechManager.shutdown()
        }

        super.onDestroy()
    }
}