package com.paisatrack.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.paisatrack.PaisaApp
import kotlinx.coroutines.launch

/** Saves new bank payments the moment the SMS arrives. */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return
        val sender = messages[0].originatingAddress ?: return
        val body = messages.joinToString("") { it.messageBody ?: "" }
        val time = System.currentTimeMillis()

        val app = context.applicationContext as PaisaApp
        val pending = goAsync()
        app.appScope.launch {
            try {
                app.repository.addFromSms(sender, body, time)
            } finally {
                pending.finish()
            }
        }
    }
}
