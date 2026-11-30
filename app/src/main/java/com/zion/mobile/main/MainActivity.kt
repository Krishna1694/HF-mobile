package com.zion.mobile.main

import android.os.Bundle
import android.app.Activity
import android.widget.Button
import android.widget.TextView
import android.widget.LinearLayout
import com.zion.mobile.core.speechmanager.STTManager
import com.zion.mobile.core.speechmanager.TTSManager

import com.zion.mobile.core.PermissionManager

class MainActivity : Activity() {

    private lateinit var resultText: TextView

    private lateinit var sttManager: STTManager
    private lateinit var ttsManager: TTSManager
    private lateinit var commandEngine: MainCommandEngine
    private lateinit var permissionManager: PermissionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        permissionManager = PermissionManager(this)

        if (!permissionManager.hasAllPermissions()) {
            showPermissionExplanation()
            return
        }

        initializeApp()
    }

    private fun initializeApp() {

        sttManager = STTManager(this)
        ttsManager = TTSManager(this)

        resultText = TextView(this).apply {
            text = "Tap to speak..."
            textSize = 24f
        }

        commandEngine = MainCommandEngine(
            this,
            sttManager,
            ttsManager
        ) { status ->
            resultText.text = status
        }

        commandEngine.initialize()

        val button = Button(this).apply {
            text = "🎤 Speak"

            setOnClickListener {
                resultText.text = "Listening..."

                sttManager.listen(
                    onResult = { text ->
                        resultText.text = text
                        commandEngine.handle(text)
                    },
                    onError = {
                        ttsManager.speak("No input boss.")
                    }
                )
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 100, 40, 40)
            addView(resultText)
            addView(button)
        }

        setContentView(layout)
    }

    private fun showPermissionExplanation() {
        android.app.AlertDialog.Builder(this)
            .setTitle("Zion needs permissions")
            .setMessage(
                "Zion needs microphone access for voice commands.\n\n" +
                "Contacts and call history access are used for contact and recent-call commands.\n\n" +
                "Phone permission is used when Zion needs to make a call.\n\n" +
                "Note: If app auto closes after continue, kindly go to setting and allow permissions."
            )
            .setPositiveButton("Continue") { _, _ ->
                permissionManager.requestMissingPermissions()
            }
            .setNegativeButton("Not now") { _, _ ->
                finish()
            }
            .show()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == PermissionManager.REQUEST_CODE) {

            if (permissionManager.hasAllPermissions()) {
                initializeApp()
            } else {
                finish()
            }
        }
    }

    override fun onDestroy() {
        if (::sttManager.isInitialized) {
            sttManager.destroy()
        }

        if (::ttsManager.isInitialized) {
            ttsManager.destroy()
        }

        super.onDestroy()
    }
}