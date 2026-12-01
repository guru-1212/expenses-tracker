package com.paisatrack.util

import java.math.RoundingMode
import kotlin.math.abs

object Money {
    /**
     * Indian format. 3842000 paise -> "₹38,420", 12345678900 -> "₹12,34,56,789".
     * Negative numbers get a minus sign; [sign] adds "+" to positive numbers.
     */
    fun format(paise: Long, showPaise: Boolean = false, sign: Boolean = false): String {
        val negative = paise < 0
        val a = abs(paise)
        val body = if (showPaise) {
            groupIndian(a / 100) + "." + (a % 100).toString().padStart(2, '0')
        } else {
            groupIndian((a + 50) / 100)
        }
        val prefix = when {
            negative -> "−"
            sign -> "+"
            else -> ""
        }
        return "$prefix₹$body"
    }

    fun groupIndian(n: Long): String {
        val s = n.toString()
        if (s.length <= 3) return s
        val last3 = s.takeLast(3)
        var rest = s.dropLast(3)
        val parts = ArrayList<String>()
        while (rest.length > 2) {
            parts.add(0, rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) parts.add(0, rest)
        return parts.joinToString(",") + "," + last3
    }

    /** "1,200.50" -> 120050. Returns null for empty, zero or invalid input. */
    fun parseToPaise(text: String): Long? {
        val clean = text.replace(",", "").trim()
        if (clean.isEmpty()) return null
        val bd = clean.toBigDecimalOrNull() ?: return null
        if (bd.signum() <= 0) return null
        return bd.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
    }

    /** 38600 -> "386.00" (for CSV). */
    fun plain(paise: Long): String = "${paise / 100}.${(abs(paise) % 100).toString().padStart(2, '0')}"
}
