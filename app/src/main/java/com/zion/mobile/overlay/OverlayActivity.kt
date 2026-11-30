package com.zion.mobile.overlay

import android.os.Bundle
import android.app.Activity
import android.view.Gravity
import android.graphics.Color
import android.widget.TextView
import com.zion.mobile.core.speechmanager.STTManager
import com.zion.mobile.core.speechmanager.TTSManager

import com.zion.mobile.core.PermissionManager

class OverlayActivity : Activity() {

    private lateinit var sttManager: STTManager
    private lateinit var ttsManager: TTSManager
    private lateinit var commandEngine: OverlayCommandEngine
    private lateinit var permissionManager: PermissionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        permissionManager = PermissionManager(this)
        if (!permissionManager.hasAllPermissions()) {
            ttsManager = TTSManager(this)

            android.os.Handler(mainLooper).postDelayed({
                ttsManager.speak("No permissions boss.") {
                    closeOverlay()
                }
            }, 300)
                
            return
        }

        sttManager = STTManager(this)
        ttsManager = TTSManager(this)

        val text = TextView(this).apply {
            text = "Zion\nListening..."
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
        }

        commandEngine = OverlayCommandEngine(
            this,
            sttManager,
            ttsManager,
            { finish() },
            { status ->
                text.text = status
            }
        )

        commandEngine.initialize()

        setContentView(text)

        window.setGravity(Gravity.BOTTOM)

        sttManager.listen(
            onResult = { input ->
                text.text = input
                commandEngine.handle(input)
            },
            onError = {
                ttsManager.speak("No input boss."){
                    closeOverlay()
                }
            }
        )
    }

    private fun closeOverlay() {
        finish()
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