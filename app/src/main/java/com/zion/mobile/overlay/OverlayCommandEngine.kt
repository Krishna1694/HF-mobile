package com.zion.mobile.overlay

import android.content.Context
import com.zion.mobile.core.AppData
import com.zion.mobile.core.ContactData
import com.zion.mobile.core.speechmanager.TTSManager
import com.zion.mobile.core.speechmanager.STTManager
import com.zion.mobile.commands.AppCommands
import com.zion.mobile.commands.CommandParser
import com.zion.mobile.commands.CommandIntent
import com.zion.mobile.commands.ContactCommands

class OverlayCommandEngine(
    private val context: Context,
    private val sttManager: STTManager,
    private val ttsManager: TTSManager,
    private val onFinished: () -> Unit,
    private val onStatus: (String) -> Unit
) {
    
    private val appdata = AppData(context)
    private val contactdata = ContactData(context)

    private lateinit var installedApps: Map<String, String>

    private lateinit var parser: CommandParser
    private lateinit var appCommands: AppCommands
    private lateinit var contactCommands: ContactCommands

    fun initialize() {
        installedApps = appdata.loadInstalledApps()

        parser = CommandParser(installedApps)
        appCommands = AppCommands(
            context,
            ttsManager,
            installedApps
        )
        contactCommands = ContactCommands(
            context,
            sttManager,
            ttsManager,
            contactdata,
            onFinished,
            onStatus
        )
    }

    fun handle(text: String) {
        val command = parser.parseCommand(text)

        when (command.intent) {
            CommandIntent.GREETING ->
                speakAndFinish("Hello boss.")

            CommandIntent.GET_NAME ->
                speakAndFinish("My name is Zion.")

            CommandIntent.REFRESH_APPS -> {
                installedApps = appdata.loadInstalledApps()
                speakAndFinish("Apps refreshed.")
            }

            CommandIntent.OPEN_APP -> {
                appCommands.openApp(command.target)
            }

            CommandIntent.CALL -> {
                contactCommands.callContact(command.target, command.recent)
            }

            CommandIntent.UNKNOWN ->
                speakAndFinish("I don't understand that yet boss.")
        }
    }

    private fun speakAndFinish(text: String) {
        ttsManager.speak(text) {
            onFinished()
        }
    }

    private fun listenForInput(
        onResult: (String) -> Unit
    ) {
        onStatus("Listening...")

        sttManager.listen(
            onResult = { text ->
                onStatus(text)
                onResult(text)
            },
            onError = {
                onStatus("No input boss.")
                ttsManager.speak("No input boss.") {
                    onFinished()
                }
            }
        )
    }
}