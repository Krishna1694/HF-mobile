package com.zion.mobile

import android.content.Intent
import android.service.voice.VoiceInteractionService
import com.zion.mobile.overlay.OverlayActivity

class HFVoiceInteractionService : VoiceInteractionService() {

    override fun onReady() {
        super.onReady()

        android.widget.Toast.makeText(
            this,
            "Zion VoiceInteractionService ready",
            android.widget.Toast.LENGTH_LONG
        ).show()
    }

    override fun onLaunchVoiceAssistFromKeyguard() {
        val intent = Intent(this, OverlayActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        startActivity(intent)
    }
}