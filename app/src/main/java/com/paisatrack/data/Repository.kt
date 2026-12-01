package com.paisatrack.data

import com.paisatrack.sms.Categories
import com.paisatrack.sms.Categorizer
import com.paisatrack.sms.SmsParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

class Repository(db: AppDatabase) {
    private val txns = db.txnDao()
    private val rules = db.ruleDao()
    private val mutex = Mutex()

    val all: Flow<List<Txn>> = txns.observeAll()

    fun observe(id: Long): Flow<Txn?> = txns.observe(id)

    /** Parses one SMS and saves it. Returns true if a new payment was saved. */
    suspend fun addFromSms(sender: String, body: String, timestamp: Long): Boolean = mutex.withLock {
        val p = SmsParser.parse(sender, body) ?: return@withLock false
        val type = p.type.name

        // Same payment reported twice (e.g. two SMS for one UPI payment)?
        val ref = p.ref
        if (ref != null && txns.countByRef(ref, type, p.amountPaise) > 0) return@withLock false
        if (ref == null &&
            txns.countNear(type, p.amountPaise, timestamp - DUPLICATE_WINDOW, timestamp + DUPLICATE_WINDOW, p.account) > 0
        ) {
            return@withLock false
        }

        val ruleMap = rules.all().associate { it.ruleKey to it.category }
        val category = Categorizer.categorize(p.type, p.merchant, p.merchantKey, p.payee, p.mode, body, ruleMap)
        val txn = Txn(
            dedupeKey = SmsParser.dedupeKey(body),
            timestamp = timestamp,
            amountPaise = p.amountPaise,
            type = type,
            merchant = p.merchant,
            merchantKey = p.merchantKey,
            category = category,
            bank = p.bank,
            account = p.account,
            mode = p.mode,
            payee = p.payee,
            ref = p.ref,
            note = null,
            rawSms = body,
            source = SOURCE_SMS,
        )
        val id = txns.insert(txn)
        if (id == -1L) return@withLock false
        if (category != Categories.TRANSFER) linkSelfTransfer(txn.copy(id = id))
        true
    }

    /**
     * Money leaving one of your accounts and the same amount arriving in another of your
     * accounts within a few minutes is a self transfer, not spending or income.
     */
    private suspend fun linkSelfTransfer(t: Txn) {
        val account = t.account ?: return
        val opposite = if (t.type == TYPE_DEBIT) TYPE_CREDIT else TYPE_DEBIT
        val match = txns.findOpposite(
            opposite, t.amountPaise, t.timestamp - TRANSFER_WINDOW, t.timestamp + TRANSFER_WINDOW, account,
        ).firstOrNull() ?: return
        txns.update(match.copy(category = Categories.TRANSFER))
        txns.update(t.copy(category = Categories.TRANSFER))
    }

    suspend fun addManual(amountPaise: Long, isSpend: Boolean, note: String, category: String, timestamp: Long) {
        val name = note.trim().ifEmpty { category }
        txns.insert(
            Txn(
                dedupeKey = "manual-" + UUID.randomUUID().toString(),
                timestamp = timestamp,
                amountPaise = amountPaise,
                type = if (isSpend) TYPE_DEBIT else TYPE_CREDIT,
                merchant = name,
                merchantKey = "",
                category = category,
                bank = null,
                account = null,
                mode = "Cash",
                payee = null,
                ref = null,
                note = note.trim().ifEmpty { null },
                rawSms = null,
                source = SOURCE_MANUAL,
            ),
        )
    }

    suspend fun setCategory(t: Txn, category: String, always: Boolean) {
        txns.update(t.copy(category = category))
        if (always && t.merchantKey.isNotEmpty()) {
            rules.upsert(MerchantRule(Categorizer.ruleKey(t.type, t.merchantKey), category))
            txns.setCategoryForMerchant(t.merchantKey, t.type, category)
        }
    }

    suspend fun delete(t: Txn) {
        if (t.source == SOURCE_MANUAL) txns.deleteById(t.id) else txns.update(t.copy(hidden = true))
    }

    private companion object {
        const val DUPLICATE_WINDOW = 3 * 60 * 1000L
        const val TRANSFER_WINDOW = 15 * 60 * 1000L
    }
}
