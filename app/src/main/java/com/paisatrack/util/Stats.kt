package com.paisatrack.util

import com.paisatrack.data.TYPE_CREDIT
import com.paisatrack.data.TYPE_DEBIT
import com.paisatrack.data.Txn
import com.paisatrack.sms.Categories

data class MonthSummary(val key: String, val spent: Long, val received: Long, val count: Int)

object Stats {
    fun isSpend(t: Txn): Boolean = t.type == TYPE_DEBIT && t.category != Categories.TRANSFER
    fun isIncome(t: Txn): Boolean = t.type == TYPE_CREDIT && t.category != Categories.TRANSFER

    fun spent(list: List<Txn>): Long = list.filter { isSpend(it) }.sumOf { it.amountPaise }
    fun received(list: List<Txn>): Long = list.filter { isIncome(it) }.sumOf { it.amountPaise }

    fun inMonth(list: List<Txn>, monthKey: String): List<Txn> =
        list.filter { Dates.monthKey(it.timestamp) == monthKey }

    /** Newest month first. */
    fun months(list: List<Txn>): List<MonthSummary> =
        list.groupBy { Dates.monthKey(it.timestamp) }
            .map { (key, items) ->
                MonthSummary(
                    key = key,
                    spent = spent(items),
                    received = received(items),
                    count = items.count { it.category != Categories.TRANSFER },
                )
            }
            .sortedByDescending { it.key }

    /** Spending per category, biggest first. */
    fun byCategory(list: List<Txn>): List<Pair<String, Long>> =
        list.filter { isSpend(it) }
            .groupBy { it.category }
            .map { (cat, items) -> cat to items.sumOf { it.amountPaise } }
            .sortedByDescending { it.second }
}
