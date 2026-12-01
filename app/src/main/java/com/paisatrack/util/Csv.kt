package com.paisatrack.util

import com.paisatrack.data.Txn

object Csv {
    fun build(list: List<Txn>): String = buildString {
        append("Date,Time,Type,Amount,Merchant,Category,Bank,Account,Mode,Reference,Note\n")
        for (t in list.sortedBy { it.timestamp }) {
            val row = listOf(
                Dates.csvDate(t.timestamp),
                Dates.csvTime(t.timestamp),
                if (t.type == "DEBIT") "Spent" else "Received",
                Money.plain(t.amountPaise),
                t.merchant,
                t.category,
                t.bank,
                t.account,
                t.mode,
                t.ref,
                t.note,
            )
            append(row.joinToString(",") { escape(it) })
            append('\n')
        }
    }

    private fun escape(value: String?): String {
        val v = value ?: ""
        return if (v.any { it == ',' || it == '"' || it == '\n' }) "\"" + v.replace("\"", "\"\"") + "\"" else v
    }
}
