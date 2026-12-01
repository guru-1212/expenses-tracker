package com.paisatrack.sms

import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest

enum class TxnType { DEBIT, CREDIT }

/** One payment pulled out of a bank SMS. Amounts are in paise (₹1 = 100 paise). */
data class ParsedSms(
    val amountPaise: Long,
    val type: TxnType,
    val bank: String?,
    val account: String?,
    /** Display name, e.g. "Swiggy". Falls back to e.g. "UPI payment" when no name is found. */
    val merchant: String,
    /** Lower-case key used for "always use this category" rules. Empty when no real name was found. */
    val merchantKey: String,
    /** UPI ID of the other side, if the SMS has one. */
    val payee: String?,
    /** UPI, Card, ATM, IMPS, NEFT, RTGS or Bank. */
    val mode: String,
    val ref: String?,
)

/**
 * Reads Indian bank SMS. Pure Kotlin (no Android code) so it can be unit-tested.
 * Bank formats differ and change; add new patterns with a test in SmsParserTest.
 */
object SmsParser {

    private val I = RegexOption.IGNORE_CASE

    // ---- Messages to skip ----
    private val otp = Regex("""\bOTP\b|one[- ]?time password|verification code""", I)
    private val realTxnWord = Regex("""\b(debited|credited|spent|withdrawn|received|sent)\b""", I)
    private val notATxn = Regex(
        """will be debited|to be debited|is due|due on|due date|amount due|has requested|requested money|""" +
            """collect request|\bfailed\b|declined|unsuccessful|could not be|pre-?approved|\beligible\b|\boffer\b|""" +
            """apply now|congratulations|\bwin\b|limited period|hurry|up ?to rs""",
        I,
    )
    private val txnMarker = Regex("""a/c|acct|account|card|upi|vpa|\bref|[x*]{2,}\d{3,4}|wallet|bank""", I)

    // ---- Debit or credit ----
    private val debitWord = Regex(
        """\b(debited|debit|spent|paid|sent|withdrawn|withdrawal|purchased?|deducted|transferred|trf|dr)\b""", I,
    )
    private val creditWord = Regex("""\b(credited|received|deposited|refunded|refund|reversed|cr)\b""", I)

    // ---- Amount ----
    private const val NUM = """([0-9][0-9,]*(?:\.[0-9]{1,2})?)"""
    private val amountPatterns = listOf(
        Regex("""(?<![A-Za-z])(?:rs\.?|inr|₹)\s*$NUM""", I),
        Regex("""\b(?:debited|credited|withdrawn|spent|paid|received|deposited)\s+(?:by|with|for|of)?\s*(?:rs\.?|inr|₹)?\s*$NUM""", I),
    )
    private val ignoreAmountAfter = Regex("""(bal|balance|limit|avl|available|due|outstanding)[\s.:]*$""", I)

    // ---- Account, reference, mode ----
    private val accountRegex = Regex(
        """(?:a/c|acct|account|card)(?:\s*no\.?)?\s*(?:ending\s*(?:with)?\s*)?[:\s]*[x*]*\s*(\d{3,4})""", I,
    )
    private val maskedNumber = Regex("""[x*]{2,}(\d{3,4})""", I)
    private val upiLine = Regex("""UPI/(?:P2[AM]|CR|DR|CREDIT|DEBIT)/(\d{6,})(?:/([^\n/]+))?""", I)
    private val refRegex = Regex(
        """(?:ref(?:erence)?\s*(?:no|number)?|refno|utr|rrn|upi(?:\s*ref)?)\s*[:.#-]?\s*(\d{9,14})""", I,
    )

    // ---- Merchant ----
    private val vpaRegex = Regex("""(?:\bto|\bfrom|\bvpa|\bby)\s+(?:vpa\s+)?([a-z0-9._-]+@[a-z]+)""", I)
    private val leadRegex = Regex(
        """\b(?:trf to|transfer(?:red)? to|paid to|sent to|credited to a/c of|to a/c of|towards)\s+""", I,
    )
    private val iciciRegex = Regex(""";\s*([^;.\n]+?)\s+credited""", I)
    private val dateLine = Regex("""\d{2}-\d{2}-\d{2,4}[ ,]+\d{2}:\d{2}(?::\d{2})?(?:\s*IST)?\s*\n([^\n]+)""", I)
    private val genericLead = Regex("""\b(?:at|to|from|by|on)\s+""", I)
    private val honorific = Regex("""^(?:mr|mrs|ms|m/s|shri|smt)\.?\s+""", I)
    private val cutter = Regex(
        """\s+(?:on|ref|refno|upi|avl|bal|thru|via|from|if|not|info|utr|dated|using|for|is|has|and|with)\b|[;,(]|\.\s|\.$|\s-""",
        I,
    )
    private val badStart = Regex("""^(?:a/c|ac\b|acct|account|your|ur\b|rs\.?\s*\d|rs\d|inr|card|xx|date\b|the\b|you\b|a\b)""", I)
    private val badWord = Regex("""a/c|acct|account|\bcard\b""", I)

    private val bankCodes: List<Pair<String, List<String>>> = listOf(
        "SBI" to listOf("SBI", "STATE BANK"),
        "Axis" to listOf("AXIS"),
        "IPPB" to listOf("IPPB", "IPBMSG", "INDIA POST PAYMENTS"),
        "HDFC" to listOf("HDFC"),
        "ICICI" to listOf("ICICI"),
        "Kotak" to listOf("KOTAK"),
        "PNB" to listOf("PNB", "PUNJAB NATIONAL"),
        "Bank of Baroda" to listOf("BOB", "BARODA"),
        "Canara" to listOf("CANBNK", "CANARA"),
        "Union Bank" to listOf("UNIONB", "UBOI", "UNION BANK"),
        "IDFC First" to listOf("IDFC"),
        "Paytm Bank" to listOf("PAYTM", "PYTM"),
        "Yes Bank" to listOf("YESBNK", "YES BANK"),
        "IndusInd" to listOf("INDUS"),
        "Federal" to listOf("FEDBNK", "FEDERAL BANK"),
        "AU Bank" to listOf("AUBANK", "AU SMALL"),
        "Bank of India" to listOf("BOIIND", "BANK OF INDIA"),
        "Indian Bank" to listOf("INDBNK", "INDIAN BANK"),
        "IOB" to listOf("IOBCHN", "IOBANK", "INDIAN OVERSEAS"),
        "Central Bank" to listOf("CENTBK", "CENTRAL BANK"),
    )

    /** Returns null when the SMS is not a completed bank payment. */
    fun parse(sender: String, body: String): ParsedSms? {
        // Bank SMS come from letter headers like "AX-SBIUPI". Personal numbers are ignored.
        if (sender.none { it.isLetter() }) return null
        val text = body.replace(' ', ' ').trim()
        if (text.isEmpty()) return null
        if (otp.containsMatchIn(text) && !realTxnWord.containsMatchIn(text)) return null
        if (notATxn.containsMatchIn(text)) return null
        if (!txnMarker.containsMatchIn(text)) return null

        val type = detectType(text) ?: return null
        val amount = findAmount(text) ?: return null
        if (amount <= 0L) return null

        val mode = detectMode(text)
        val payee = vpaRegex.find(text)?.groupValues?.get(1)
        val name = findMerchant(text)
        val merchant = name ?: fallbackName(type, mode)
        return ParsedSms(
            amountPaise = amount,
            type = type,
            bank = detectBank(sender, text),
            account = findAccount(text),
            merchant = merchant,
            merchantKey = if (name != null) Categorizer.key(name) else "",
            payee = payee,
            mode = mode,
            ref = findRef(text),
        )
    }

    /** Same SMS body always gives the same key, so re-scanning never adds duplicates. */
    fun dedupeKey(body: String): String {
        val normal = body.trim().replace(Regex("""\s+"""), " ")
        val digest = MessageDigest.getInstance("SHA-256").digest(normal.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(40)
    }

    internal fun detectType(text: String): TxnType? {
        val d = debitWord.find(text)?.range?.first
        val c = creditWord.find(text)?.range?.first
        return when {
            d == null && c == null -> null
            c == null -> TxnType.DEBIT
            d == null -> TxnType.CREDIT
            d < c -> TxnType.DEBIT
            else -> TxnType.CREDIT
        }
    }

    internal fun findAmount(text: String): Long? {
        var bestStart = Int.MAX_VALUE
        var best: Long? = null
        for (pattern in amountPatterns) {
            for (m in pattern.findAll(text)) {
                val group = m.groups[1] ?: continue
                val before = text.substring(maxOf(0, m.range.first - 16), m.range.first)
                if (ignoreAmountAfter.containsMatchIn(before)) continue
                val value = toPaise(group.value) ?: continue
                if (m.range.first < bestStart) {
                    bestStart = m.range.first
                    best = value
                }
            }
        }
        return best
    }

    private fun toPaise(number: String): Long? {
        val bd = number.replace(",", "").trimEnd('.').toBigDecimalOrNull() ?: return null
        if (bd.signum() <= 0 || bd > BigDecimal("100000000")) return null
        return bd.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
    }

    internal fun detectBank(sender: String, text: String): String? {
        val s = sender.uppercase()
        for ((name, codes) in bankCodes) {
            if (codes.any { s.contains(it) }) return name
        }
        val t = text.uppercase()
        for ((name, codes) in bankCodes) {
            if (codes.any { Regex("""\b${Regex.escape(it)}\b""").containsMatchIn(t) }) return name
        }
        return null
    }

    internal fun findAccount(text: String): String? {
        val m = accountRegex.find(text) ?: maskedNumber.find(text) ?: return null
        return m.groupValues[1].takeLast(4)
    }

    internal fun findRef(text: String): String? =
        upiLine.find(text)?.groupValues?.get(1) ?: refRegex.find(text)?.groupValues?.get(1)

    internal fun detectMode(text: String): String = when {
        Regex("""\bUPI\b|\bVPA\b|@[a-z]{2,}""", I).containsMatchIn(text) -> "UPI"
        Regex("""\bATM\b|withdrawn|withdrawal""", I).containsMatchIn(text) -> "ATM"
        Regex("""\bcard\b""", I).containsMatchIn(text) -> "Card"
        Regex("""\bIMPS\b""", I).containsMatchIn(text) -> "IMPS"
        Regex("""\bNEFT\b""", I).containsMatchIn(text) -> "NEFT"
        Regex("""\bRTGS\b""", I).containsMatchIn(text) -> "RTGS"
        else -> "Bank"
    }

    private fun fallbackName(type: TxnType, mode: String): String = when {
        type == TxnType.CREDIT -> "Money received"
        mode == "ATM" -> "ATM withdrawal"
        mode == "UPI" -> "UPI payment"
        mode == "Card" -> "Card payment"
        else -> "Bank payment"
    }

    internal fun findMerchant(text: String): String? {
        // 1. Axis style: "UPI/P2M/633412987650/SWIGGY"
        upiLine.find(text)?.groups?.get(2)?.value?.let { clean(it) }?.let { return it }
        // 2. UPI ID: "to VPA swiggy.stores@axb"
        vpaRegex.find(text)?.groupValues?.get(1)?.let { return nameFromVpa(it) }
        // 3. "trf to SWIGGY", "Transferred to Mr. RAHUL K", "credited to a/c of AIRTEL"
        for (m in leadRegex.findAll(text)) {
            clean(text.substring(m.range.last + 1))?.let { return it }
        }
        // 4. ICICI style: "...; SWIGGY credited."
        iciciRegex.find(text)?.groupValues?.get(1)?.let { clean(it) }?.let { return it }
        // 5. Multi-line card SMS: the line after the date/time line
        dateLine.find(text)?.groupValues?.get(1)?.let { clean(it) }?.let { return it }
        // 6. Generic: "at AMAZON", "to SWIGGY", "from RAHUL K"
        for (m in genericLead.findAll(text)) {
            clean(text.substring(m.range.last + 1))?.let { return it }
        }
        return null
    }

    private fun clean(rawIn: String): String? {
        var raw = rawIn.substringBefore('\n').trim()
        raw = raw.replaceFirst(honorific, "")
        val cut = cutter.find(raw)?.range?.first ?: raw.length
        val s = raw.substring(0, cut).trim().trimEnd('.', '-', ',', ':', '/').trim()
        if (s.length < 2 || s.length > 40) return null
        if (!s.first().isLetter()) return null
        if (badStart.containsMatchIn(s)) return null
        if (badWord.containsMatchIn(s)) return null
        if (s.count { it.isDigit() } > 4) return null
        return prettify(s)
    }

    internal fun nameFromVpa(vpa: String): String {
        val handle = vpa.substringBefore('@')
        if (handle.count { it.isDigit() } >= 6) return vpa
        val words = handle.replace(Regex("""[._-]+"""), " ").replace(Regex("""\d+$"""), "").trim()
        if (words.length < 2) return vpa
        return words.split(" ").filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }
    }

    /** "SWIGGY" -> "Swiggy", "RAHUL K" -> "Rahul K". Mixed-case names are kept as they are. */
    private fun prettify(s: String): String {
        val single = s.replace(Regex("""\s+"""), " ")
        if (single.any { it.isLowerCase() }) return single
        return single.split(" ").joinToString(" ") { w ->
            if (w.length <= 3) w else w.lowercase().replaceFirstChar { it.uppercase() }
        }
    }
}
