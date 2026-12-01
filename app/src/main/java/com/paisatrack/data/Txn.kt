package com.paisatrack.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

const val SOURCE_SMS = "SMS"
const val SOURCE_MANUAL = "MANUAL"
const val TYPE_DEBIT = "DEBIT"
const val TYPE_CREDIT = "CREDIT"

@Entity(
    tableName = "txns",
    indices = [Index(value = ["dedupeKey"], unique = true), Index(value = ["ref"])],
)
data class Txn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Hash of the SMS text (or "manual-<uuid>") so the same SMS is never saved twice. */
    val dedupeKey: String,
    val timestamp: Long,
    val amountPaise: Long,
    /** DEBIT or CREDIT */
    val type: String,
    val merchant: String,
    val merchantKey: String,
    val category: String,
    val bank: String?,
    val account: String?,
    val mode: String,
    val payee: String?,
    val ref: String?,
    val note: String?,
    val rawSms: String?,
    /** SMS or MANUAL */
    val source: String,
    /** Deleted SMS payments are hidden (not removed) so a re-scan does not bring them back. */
    val hidden: Boolean = false,
)

@Entity(tableName = "rules")
data class MerchantRule(
    /** "DEBIT:swiggy" */
    @PrimaryKey val ruleKey: String,
    val category: String,
)

fun Txn.isDebit(): Boolean = type == TYPE_DEBIT

/** "SBI ••1234", or "Cash" for manual entries. Used to turn accounts on/off. */
fun Txn.accountKey(): String = when {
    source == SOURCE_MANUAL -> "Cash"
    bank != null && account != null -> "$bank ••$account"
    bank != null -> bank
    account != null -> "A/c ••$account"
    else -> "Other"
}
