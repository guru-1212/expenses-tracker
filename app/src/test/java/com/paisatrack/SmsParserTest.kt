package com.paisatrack

import com.paisatrack.sms.ParsedSms
import com.paisatrack.sms.SmsParser
import com.paisatrack.sms.TxnType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Sample SMS below are made up (fake numbers) but follow the usual bank formats.
 * When a real SMS is read wrongly, add a masked copy here as a new test, then fix the parser.
 */
class SmsParserTest {

    private fun parse(sender: String, body: String): ParsedSms {
        val p = SmsParser.parse(sender, body)
        assertNotNull("SMS was not read: $body", p)
        return p!!
    }

    @Test
    fun sbiUpiDebit() {
        val p = parse(
            "AD-SBIUPI-S",
            "Dear UPI user A/C X1234 debited by 250.0 on date 30Nov26 trf to SWIGGY Refno 633412987650. " +
                "If not u? call 1800111109. -SBI",
        )
        assertEquals(25000L, p.amountPaise)
        assertEquals(TxnType.DEBIT, p.type)
        assertEquals("SBI", p.bank)
        assertEquals("1234", p.account)
        assertEquals("Swiggy", p.merchant)
        assertEquals("633412987650", p.ref)
        assertEquals("UPI", p.mode)
    }

    @Test
    fun sbiUpiCredit() {
        val p = parse(
            "JD-SBIUPI-S",
            "Dear SBI UPI User, ur A/cX1234 credited by Rs1200 on 30Nov26 by (Ref no 633412987651)",
        )
        assertEquals(120000L, p.amountPaise)
        assertEquals(TxnType.CREDIT, p.type)
        assertEquals("1234", p.account)
        assertEquals("633412987651", p.ref)
        assertEquals("Money received", p.merchant)
        assertEquals("", p.merchantKey)
    }

    @Test
    fun sbiTransferIgnoresBalance() {
        val p = parse(
            "VM-SBIINB",
            "Your A/C XXXXX1234 Debited INR 1,000.00 on 30/11/26 -Transferred to Mr. RAHUL K. " +
                "Avl Balance INR 12,345.67-SBI",
        )
        assertEquals(100000L, p.amountPaise)
        assertEquals(TxnType.DEBIT, p.type)
        assertEquals("Rahul K", p.merchant)
    }

    @Test
    fun axisUpiMultiLine() {
        val p = parse(
            "AX-AXISBK-S",
            "INR 386.00 debited\nA/c no. XX4521\n30-11-26, 20:42:11\nUPI/P2M/633412987650/SWIGGY\n" +
                "Not you? SMS BLOCKUPI Cust ID to 919951860002\nAxis Bank",
        )
        assertEquals(38600L, p.amountPaise)
        assertEquals("Axis", p.bank)
        assertEquals("4521", p.account)
        assertEquals("Swiggy", p.merchant)
        assertEquals("633412987650", p.ref)
        assertEquals("UPI", p.mode)
    }

    @Test
    fun axisCardSpend() {
        val p = parse(
            "AX-AXISBK-S",
            "Spent INR 2,499.00\nAxis Bank Card no. XX4521\n29-11-26 13:10:02 IST\nAMAZON\n" +
                "Avl Limit: INR 47,501.00\nNot you? SMS BLOCK 4521 to 919951860002",
        )
        assertEquals(249900L, p.amountPaise)
        assertEquals("Amazon", p.merchant)
        assertEquals("Card", p.mode)
        assertEquals("4521", p.account)
    }

    @Test
    fun axisVpaDebit() {
        val p = parse(
            "VM-AXISBK",
            "Rs.386.00 debited from A/c XX4521 on 30-11-26 to VPA swiggy.stores@axb. UPI Ref 633412987650. " +
                "If not you, report to your bank. - Axis Bank",
        )
        assertEquals("Swiggy Stores", p.merchant)
        assertEquals("swiggy.stores@axb", p.payee)
        assertEquals("633412987650", p.ref)
    }

    @Test
    fun ippbCredit() {
        val p = parse(
            "JK-IPBMSG",
            "You have received a payment of Rs. 500.00 in a/c X7788 on 28/11/2026 15:20 from RAHUL K thru IPPB. " +
                "Info: UPI/CREDIT/633412987652. Avl bal Rs 1,234.00 -IPPB",
        )
        assertEquals(50000L, p.amountPaise)
        assertEquals(TxnType.CREDIT, p.type)
        assertEquals("IPPB", p.bank)
        assertEquals("7788", p.account)
        assertEquals("Rahul K", p.merchant)
        assertEquals("633412987652", p.ref)
    }

    @Test
    fun ippbDebit() {
        val p = parse(
            "JK-IPBMSG",
            "A/c X7788 Debited for Rs.349.00 on 28-11-2026 10:11:12 and credited to a/c of AIRTEL thru UPI. " +
                "Ref: 633412987653. Avl bal Rs 900.00 -IPPB",
        )
        assertEquals(34900L, p.amountPaise)
        assertEquals(TxnType.DEBIT, p.type)
        assertEquals("Airtel", p.merchant)
        assertEquals("633412987653", p.ref)
    }

    @Test
    fun hdfcSent() {
        val p = parse(
            "VM-HDFCBK",
            "Sent Rs.386.00\nFrom HDFC Bank A/C *4521\nTo SWIGGY\nOn 30/11/26\nRef 633412987650\n" +
                "Not You?\nCall 18002586161/SMS BLOCK UPI to 7308080808",
        )
        assertEquals(38600L, p.amountPaise)
        assertEquals("HDFC", p.bank)
        assertEquals("4521", p.account)
        assertEquals("Swiggy", p.merchant)
    }

    @Test
    fun iciciDebit() {
        val p = parse(
            "AX-ICICIB",
            "ICICI Bank Acct XX123 debited for Rs 386.00 on 30-Nov-26; SWIGGY credited. UPI:633412987650. " +
                "Call 18002662 for dispute. SMS BLOCK 123 to 9215676766.",
        )
        assertEquals(TxnType.DEBIT, p.type)
        assertEquals(38600L, p.amountPaise)
        assertEquals("Swiggy", p.merchant)
        assertEquals("633412987650", p.ref)
    }

    @Test
    fun skipsOtp() {
        assertNull(SmsParser.parse("AX-AMAZON", "123456 is your OTP for txn of Rs 500.00 at AMAZON. Do not share."))
    }

    @Test
    fun skipsPromo() {
        assertNull(SmsParser.parse("VM-HDFCBK", "Get pre-approved loan of Rs 5,00,000 credited instantly. Apply now"))
    }

    @Test
    fun skipsBalanceOnly() {
        assertNull(SmsParser.parse("VM-SBIINB", "Avl Bal in A/c XX1234 is Rs 5,000.00 as on 30-11-26"))
    }

    @Test
    fun skipsPersonalNumber() {
        assertNull(SmsParser.parse("+919876543210", "Rs 500 debited from A/c XX1234"))
    }

    @Test
    fun skipsCollectRequest() {
        assertNull(SmsParser.parse("VM-SBIUPI", "RAHUL has requested money of Rs 500 from your A/C X1234 via UPI"))
    }

    @Test
    fun sameBodySameKey() {
        assertEquals(SmsParser.dedupeKey("Rs 5 debited  A/c X1"), SmsParser.dedupeKey(" Rs 5 debited A/c X1 "))
    }
}
