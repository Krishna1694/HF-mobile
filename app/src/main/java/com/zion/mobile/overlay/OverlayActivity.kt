package com.zion.mobile.overlay

import android.os.Bundle
import android.app.Activity
import android.view.Gravity
import android.graphics.Color
import android.widget.TextView
import com.zion.mobile.core.SpeechManager
import com.zion.mobile.core.PermissionManager

class OverlayActivity : Activity() {

    private lateinit var speechManager: SpeechManager
    private lateinit var commandEngine: OverlayCommandEngine
    private lateinit var permissionManager: PermissionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        permissionManager = PermissionManager(this)
        if (!permissionManager.hasAllPermissions()) {
            speechManager = SpeechManager(this)

            speechManager.initialize()
                speechManager.speak("Permissions are required boss.") {
                    closeOverlay()
                }
            return
        }

        speechManager = SpeechManager(this)
        speechManager.initialize()

        speechManager.setSpeechErrorCallback {
            speechManager.speak("No input boss.") {
                    closeOverlay()
                }
        }

        commandEngine = OverlayCommandEngine(this, speechManager){
            finish()
        }
        commandEngine.initialize()

        val text = TextView(this).apply {
            text = "Zion\nListening..."
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
        }

        setContentView(text)

        window.setGravity(Gravity.BOTTOM)

        speechManager.listen { input ->
            commandEngine.handle(input)
        }
    }

    private fun closeOverlay() {
        finish()
    }

    override fun onDestroy() {
        if (::speechManager.isInitialized) {
            speechManager.shutdown()
        }

        super.onDestroy()
    }

}