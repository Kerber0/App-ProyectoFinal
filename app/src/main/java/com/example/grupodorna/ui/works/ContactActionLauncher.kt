package com.example.grupodorna.ui.works

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

internal class ContactActionLauncher(private val start: (Intent) -> Unit) {
    constructor(context: Context) : this({ context.applicationContext.startActivity(it) })

    fun dial(value: String): Boolean {
        val phone = value.trim()
        if (!validContactPhone(phone)) return false
        return launch(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)))
    }

    fun email(value: String): Boolean {
        val email = value.trim()
        if (!validContactEmail(email)) return false
        return launch(Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", email, null)))
    }

    private fun launch(intent: Intent): Boolean = try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        start(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

internal fun validContactPhone(value: String): Boolean {
    val phone = value.trim()
    return phone.length in 3..40 && Regex("\\+?[0-9() .-]+").matches(phone) &&
        phone.count(Char::isDigit) >= 3
}

internal fun validContactEmail(value: String): Boolean {
    val email = value.trim()
    return email.length in 3..254 && !email.any(Char::isWhitespace) &&
        Regex("[^@]+@[^@]+").matches(email)
}
