package com.paisatrack

import com.paisatrack.sms.Categories
import com.paisatrack.sms.Categorizer
import com.paisatrack.sms.TxnType
import com.paisatrack.util.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategorizerAndMoneyTest {

    private fun cat(merchant: String, type: TxnType = TxnType.DEBIT, mode: String = "UPI", body: String = "") =
        Categorizer.categorize(type, merchant, Categorizer.key(merchant), null, mode, body, emptyMap())

    @Test
    fun keywordCategories() {
        assertEquals(Categories.FOOD, cat("Swiggy"))
        assertEquals(Categories.SHOPPING, cat("Amazon"))
        assertEquals(Categories.FUEL, cat("Indian Oil"))
        assertEquals(Categories.BILLS, cat("Airtel"))
        assertEquals(Categories.GROCERIES, cat("DMart"))
        assertEquals(Categories.ENTERTAINMENT, cat("JioCinema"))
        assertEquals(Categories.OTHER, cat("Rahul K"))
    }

    @Test
    fun specialCases() {
        assertEquals(Categories.CASH, cat("ATM withdrawal", mode = "ATM"))
        assertEquals(Categories.SALARY, cat("Acme", TxnType.CREDIT, body = "Salary credited to your a/c"))
        assertEquals(Categories.INCOME, cat("Rahul K", TxnType.CREDIT))
        assertEquals(
            Categories.TRANSFER,
            cat("Card", TxnType.CREDIT, body = "Payment of Rs 5000 received towards your credit card XX12"),
        )
    }

    @Test
    fun userRuleWins() {
        val rules = mapOf(Categorizer.ruleKey("DEBIT", "swiggy") to Categories.OTHER)
        assertEquals(
            Categories.OTHER,
            Categorizer.categorize(TxnType.DEBIT, "Swiggy", "swiggy", null, "UPI", "", rules),
        )
    }

    @Test
    fun indianMoneyFormat() {
        assertEquals("₹38,420", Money.format(3842000))
        assertEquals("₹1,23,45,678", Money.format(12345678 * 100L))
        assertEquals("−₹386", Money.format(-38600))
        assertEquals("+₹1,200", Money.format(120000, sign = true))
        assertEquals("₹386.50", Money.format(38650, showPaise = true))
        assertEquals("₹999", Money.format(99900))
    }

    @Test
    fun parseAmounts() {
        assertEquals(120050L, Money.parseToPaise("1,200.50"))
        assertEquals(500L, Money.parseToPaise("5"))
        assertNull(Money.parseToPaise(""))
        assertNull(Money.parseToPaise("0"))
        assertNull(Money.parseToPaise("abc"))
    }
}
