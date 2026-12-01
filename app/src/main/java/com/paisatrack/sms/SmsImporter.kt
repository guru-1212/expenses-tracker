package com.paisatrack.sms

import android.content.Context
import android.net.Uri
import com.paisatrack.data.Repository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads every SMS already in the phone's inbox (oldest first) and saves the bank payments. */
class SmsImporter(private val context: Context, private val repo: Repository) {

    data class Progress(val checked: Int, val total: Int, val found: Int)

    suspend fun importAll(onProgress: (Progress) -> Unit): Progress = withContext(Dispatchers.IO) {
        val cursor = try {
            context.contentResolver.query(
                Uri.parse("content://sms/inbox"),
                arrayOf("address", "body", "date"),
                null,
                null,
                "date ASC",
            )
        } catch (e: SecurityException) {
            null
        } ?: return@withContext Progress(0, 0, 0)

        var checked = 0
        var found = 0
        var total = 0
        cursor.use { c ->
            total = c.count
            val iAddress = c.getColumnIndexOrThrow("address")
            val iBody = c.getColumnIndexOrThrow("body")
            val iDate = c.getColumnIndexOrThrow("date")
            onProgress(Progress(0, total, 0))
            while (c.moveToNext()) {
                val address = c.getString(iAddress) ?: ""
                val body = c.getString(iBody) ?: ""
                val date = c.getLong(iDate)
                if (repo.addFromSms(address, body, date)) found++
                checked++
                if (checked % 25 == 0 || checked == total) onProgress(Progress(checked, total, found))
            }
        }
        Progress(checked, total, found)
    }
}
