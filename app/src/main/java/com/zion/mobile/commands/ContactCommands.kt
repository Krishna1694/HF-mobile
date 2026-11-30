package com.zion.mobile.commands

import android.Manifest
import android.content.Intent
import android.content.Context
import android.provider.CallLog
import com.zion.mobile.core.ContactData
import android.content.pm.PackageManager
import com.zion.mobile.core.speechmanager.STTManager
import com.zion.mobile.core.speechmanager.TTSManager

class ContactCommands(
    private val context: Context,
    private val sttManager: STTManager,
    private val ttsManager: TTSManager,
    private val contactData: ContactData,
    private val onFinished: () -> Unit
) {

    private val allContacts = contactData.loadContacts()

    private var pendingContacts: Map<String, List<ContactMatch>> = emptyMap()

    fun callContact(target: String?, recent: Boolean = false) {
        if (
            context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(android.Manifest.permission.CALL_PHONE)
                != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            ttsManager.speak("I don't have permission to access contacts or make calls boss.") {
                onFinished()
            }
            return
        }

        val matches = allContacts

        val normalizedTarget = normalizeText(target ?: "")

        val exactMatches = matches.filter {
            normalizeText(it.name) == normalizedTarget
        }

        val filteredMatches = if (exactMatches.isNotEmpty()) {
            exactMatches
        } else {
            val partialMatches = matches.filter {
                normalizeText(it.name).contains(normalizedTarget)
            }

            if (partialMatches.isNotEmpty()) {
                partialMatches
            } else {
                matches.filter { contact ->
                    val contactWords = contact.name
                        .lowercase()
                        .trim()
                        .split(Regex("\\s+"))

                    val targetWords = target
                        ?.lowercase()
                        ?.trim()
                        ?.split(Regex("\\s+"))
                        ?: emptyList()

                    targetWords.all { targetWord ->
                        contactWords.any { contactWord ->
                            levenshteinDistance(targetWord, contactWord) <= 2
                        }
                    }
                }
            }
        }

        val contacts = filteredMatches
            .distinctBy {
                "${it.name}|${normalizePhoneNumber(it.number)}"
            }
            .groupBy { it.name }

        pendingContacts = contacts

        if (contacts.isEmpty()) {
            ttsManager.speak("I couldn't find that contact boss."){
                onFinished()
            }
            return
        }

        if (recent) {
            recentCalls(contacts.values.flatten())
            return
        }

        if (contacts.size == 1) {
            val contact = contacts.values.first()
            val name = contact.first().name

            if (contact.size == 1) {
                ttsManager.speak("I found $name. Would you like me to call?") {
                    sttManager.listen(
                        onResult = { text ->
                            placeCall(text, contact.first(), 0)
                        }
                    )
                }
                return
            }

            val endings = contact.joinToString(", ") {
                speakableDigits(it.number)
            }

            ttsManager.speak("Boss there are ${contact.size} numbers for $name ending with $endings. Which one would you like to call?") {
                sttManager.listen(
                    onResult = { text ->
                        handleNumberChoice(text)
                    }
                )
            }

            return
        }

        if (contacts.size > 1) {
            val names = contacts.keys.joinToString(", ")

            ttsManager.speak("Found multiple contacts: $names. Whom to call boss?") {
                sttManager.listen(
                    onResult = { text ->
                        handleContactChoice(text)
                    }
                )
            }
        }
    }

    private fun recentCalls(contacts: List<ContactMatch>) {
        if (
            context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            ttsManager.speak("I don't have permission to access contacts or recent calls boss.") {
                onFinished()
            }
            return
        }

        if (contacts.isEmpty()) {
            ttsManager.speak("I couldn't find any recent call for that contact."){
                onFinished()
            }
            return
        }

        var latestNumber: String? = null
        var latestName: String? = null

        val cursor = context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(
                CallLog.Calls.NUMBER,
                CallLog.Calls.DATE
            ),
            null,
            null,
            "${CallLog.Calls.DATE} DESC"
        )

        cursor?.use {
            val numberIndex =
                it.getColumnIndexOrThrow(CallLog.Calls.NUMBER)

            while (it.moveToNext()) {
                val callNumber = it.getString(numberIndex)

                val contact = contacts.firstOrNull {
                    normalizePhoneNumber(it.number).takeLast(10) ==
                        normalizePhoneNumber(callNumber).takeLast(10)
                }

                if (contact != null) {
                    latestNumber = contact.number
                    latestName = contact.name
                    break
                }
            }
        }

        if (latestNumber == null) {
            ttsManager.speak("I couldn't find a recent call for that name boss."){
                onFinished()
            }
            return
        }

        ttsManager.speak("I found $latestName ending with ${speakableDigits(latestNumber!!)}. Would you like me to call?") {
            sttManager.listen(
                onResult = { text ->
                    placeCall(text, contacts.first {it.number == latestNumber && it.name == latestName}, 0)
                }
            )
        }
    }

    fun handleContactChoice(input: String) {
        val normalized = normalizeText(input)

        val exactMatches = pendingContacts.filterKeys {
            normalizeText(it) == normalized
        }

        val matches = if (exactMatches.isNotEmpty()) {
            exactMatches
        } else {
            val partialMatches = pendingContacts.filterKeys {
                normalizeText(it).contains(normalized)
            }

            if (partialMatches.isNotEmpty()) {
                partialMatches
            } else {
                pendingContacts.filterKeys {
                    levenshteinDistance(
                        normalizeText(it),
                        normalized
                    ) <= 2
                }
            }
        }

        if (matches.size == 1) {
            val contact = matches.values.first()
            val name = matches.keys.first()

            if (contact.size == 1) {
                ttsManager.speak("I found $name. Would you like me to call?") {
                    sttManager.listen(
                        onResult = { text ->
                            placeCall(text, contact.first(), 0)
                        }
                    )
                }
            } else {
                val endings = contact.joinToString(", ") {
                    speakableDigits(it.number)
                }

                ttsManager.speak("Boss there are ${contact.size} numbers for $name ending with $endings. Which one would you like to call?") {
                    sttManager.listen(
                        onResult = { text ->
                            handleNumberChoice(text)
                        }
                    )
                }
            }

            return
        }

        if (matches.size > 1) {
            val names = matches.keys.joinToString(", ")

            ttsManager.speak("Found multiple contacts: $names. Whom to call boss?") {
                sttManager.listen(
                    onResult = { text ->
                        handleContactChoice(text)
                    }
                )
            }

            return
        }

        ttsManager.speak("Couldn't find that contact boss. Please try again."){
            onFinished()
        }
    }

    fun handleNumberChoice(input: String) {
        val normalized = normalizeText(input)

        val contact = pendingContacts.values.firstOrNull()

        if (contact == null) {
            ttsManager.speak("I couldn't find those numbers boss."){
                onFinished()
            }
            return
        }

        val index = when {
            normalized == "first" ||
            normalized == "one" ||
            normalized == "1" -> 0

            normalized == "second" ||
            normalized == "two" ||
            normalized == "2" -> 1

            normalized == "third" ||
            normalized == "three" ||
            normalized == "3" -> 2

            else -> -1
        }

        if (index >= 0 && index < contact.size) {
            val selected = contact[index]

            ttsManager.speak("Calling the number ending in ${speakableDigits(selected.number)}.") {
                placeCall("yes", selected, 0)
            }

            return
        }

        val digits = normalized
            .split(" ")
            .filter { it.all { char -> char.isDigit() } }
            .joinToString("")

        val matches = contact.filter {
            normalizePhoneNumber(it.number).endsWith(digits)
        }

        if (matches.size == 1) {
            val selected = matches.first()

            ttsManager.speak("Calling the number ending in ${speakableDigits(selected.number)}.") {
                placeCall("yes", selected, 0)
            }

            return
        }

        if (matches.size > 1) {
            ttsManager.speak("Found more than one number matching that boss. Please try again."){
                onFinished()
            }
            return
        }

        ttsManager.speak("I couldn't identify that number boss. Please try again."){
            onFinished()
        }
    }

    private fun placeCall(
        confirmation: String,
        contact: ContactMatch,
        retryCount: Int = 0
    ) {
        val input = normalizeText(confirmation)

        when {
            input.contains("yes") ||
            input.contains("yeah") ||
            input.contains("yep") -> {

                val intent = Intent(
                    Intent.ACTION_CALL,
                    android.net.Uri.parse("tel:${contact.number}")
                )

                if (
                    context.checkSelfPermission(
                        Manifest.permission.CALL_PHONE
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    context.startActivity(intent)
                    onFinished()
                } else {
                    ttsManager.speak("Boss I don't have permission to make calls."){
                        onFinished()
                    }
                }
            }

            input.contains("no") ||
            input.contains("cancel") -> {
                ttsManager.speak("Okay boss, call cancelled."){
                    onFinished()
                }
            }

            else -> {
                if (retryCount == 0) {
                    ttsManager.speak("Please say yes or no.") {
                        sttManager.listen(
                            onResult = { text ->
                                placeCall(text, contact, 1)
                            }
                        )
                    }
                } else {
                    ttsManager.speak("Can't understand boss, try again.") {
                        onFinished()
                    }
                }
            }
        }
    }

    private fun speakableDigits(number: String): String {
        return number
            .takeLast(3)
            .map { it.toString() }
            .joinToString(" ")
    }

    private fun normalizePhoneNumber(number: String): String {
        return number.filter { it.isDigit() }
    }

    private fun normalizeText(text: String): String {
        return text.lowercase()
            .replace(Regex("[^a-z0-9 ]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun levenshteinDistance(
        a: String,
        b: String
    ): Int {
        val dp = Array(a.length + 1) {
            IntArray(b.length + 1)
        }

        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j

        for (i in 1..a.length) {
            for (j in 1..b.length) {
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] +
                        if (a[i - 1] == b[j - 1]) 0 else 1
                )
            }
        }

        return dp[a.length][b.length]
    }
}