package com.paisatrack.sms

object Categories {
    const val FOOD = "Food"
    const val GROCERIES = "Groceries"
    const val SHOPPING = "Shopping"
    const val BILLS = "Bills"
    const val TRAVEL = "Travel"
    const val FUEL = "Fuel"
    const val HEALTH = "Health"
    const val ENTERTAINMENT = "Entertainment"
    const val EDUCATION = "Education"
    const val RENT = "Rent"
    const val CASH = "Cash"
    const val TRANSFER = "Transfer"
    const val OTHER = "Other"
    const val INCOME = "Income"
    const val SALARY = "Salary"
    const val REFUND = "Refund"

    val forSpending = listOf(
        FOOD, GROCERIES, SHOPPING, BILLS, TRAVEL, FUEL, HEALTH,
        ENTERTAINMENT, EDUCATION, RENT, CASH, TRANSFER, OTHER,
    )
    val forIncome = listOf(INCOME, SALARY, REFUND, TRANSFER, OTHER)

    fun emoji(category: String): String = when (category) {
        FOOD -> "🍔"
        GROCERIES -> "🛒"
        SHOPPING -> "🛍️"
        BILLS -> "💡"
        TRAVEL -> "🚕"
        FUEL -> "⛽"
        HEALTH -> "💊"
        ENTERTAINMENT -> "🎬"
        EDUCATION -> "📚"
        RENT -> "🏠"
        CASH -> "💵"
        TRANSFER -> "⇄"
        INCOME -> "💰"
        SALARY -> "🏢"
        REFUND -> "↩️"
        "Bank" -> "🏦"
        else -> "📦"
    }
}

/** Picks a category from the merchant name. Pure Kotlin so it can be unit-tested. */
object Categorizer {

    private val keywords: List<Pair<String, Regex>> = listOf(
        Categories.FOOD to listOf(
            "swiggy", "zomato", "domino", "pizza", "mcdonald", "kfc", "burger", "cafe", "coffee", "starbucks",
            "restaurant", "bakery", "biryani", "eatclub", "box8", "faasos", "chai", "dhaba", "haldiram", "licious",
            "food", "sweets", "tiffin", "canteen",
        ),
        Categories.GROCERIES to listOf(
            "dmart", "d mart", "avenue supermarts", "bigbasket", "blinkit", "zepto", "instamart", "jiomart",
            "more retail", "reliance fresh", "reliance smart", "ratnadeep", "spencer", "grocery", "kirana",
            "supermarket", "vegetable", "fruits", "milk", "dairy", "star bazaar", "nature basket",
        ),
        // Before Shopping and Bills so "JioCinema" is not read as "Jio" (Bills).
        Categories.ENTERTAINMENT to listOf(
            "netflix", "spotify", "hotstar", "prime video", "youtube", "bookmyshow", "pvr", "inox", "cinema",
            "zee5", "sonyliv", "jiocinema", "gaana", "steam", "playstation",
        ),
        Categories.SHOPPING to listOf(
            "amazon", "flipkart", "myntra", "ajio", "meesho", "nykaa", "tata cliq", "croma", "reliance digital",
            "decathlon", "lifestyle", "westside", "pantaloons", "trends", "ikea", "snapdeal", "lenskart",
            "firstcry", "shop", "mall", "store",
        ),
        Categories.BILLS to listOf(
            "airtel", "jio", "vodafone", "bsnl", "recharge", "electricity", "bescom", "tsspdcl", "apspdcl",
            "tneb", "msedcl", "water", "broadband", "act fibernet", "hathway", "tata play", "dth", "bill",
            "insurance", "lic", "emi", "loan",
        ),
        Categories.TRAVEL to listOf(
            "uber", "ola", "rapido", "irctc", "redbus", "makemytrip", "goibibo", "yatra", "cleartrip", "indigo",
            "air india", "spicejet", "akasa", "metro", "fastag", "toll", "parking", "namma yatri", "abhibus",
            "railway", "tsrtc", "apsrtc", "ksrtc",
        ),
        Categories.FUEL to listOf(
            "petrol", "fuel", "indian oil", "iocl", "hpcl", "bpcl", "bharat petroleum", "hindustan petroleum",
            "shell", "nayara", "filling station", "service station",
        ),
        Categories.HEALTH to listOf(
            "pharmacy", "medical", "medplus", "apollo", "1mg", "netmeds", "pharmeasy", "hospital", "clinic",
            "diagnostic", "doctor", "health",
        ),
        Categories.EDUCATION to listOf(
            "school", "college", "university", "course", "udemy", "coursera", "byju", "unacademy", "tuition",
            "exam", "fees",
        ),
        Categories.RENT to listOf("rent", "nobroker", "hostel", "maintenance"),
    ).map { (cat, words) -> cat to Regex("""\b(?:""" + words.joinToString("|") { Regex.escape(it) } + ")") }

    private val cardBill = Regex(
        """credit card (?:bill|payment)|card bill|cc bill|payment received.{0,40}card|received towards.{0,30}card|\bcred\b""",
    )
    private val salary = Regex("""\bsal(?:ary)?\b""")
    private val refund = Regex("""refund|reversal|reversed|cashback""")

    /** "Swiggy Stores" -> "swiggystores". Used to remember the user's category choice. */
    fun key(merchant: String): String = merchant.lowercase().replace(Regex("""[^a-z0-9]"""), "")

    fun ruleKey(type: String, merchantKey: String): String = "$type:$merchantKey"

    private fun normalize(s: String): String = s.lowercase().replace(Regex("""[^a-z0-9]+"""), " ").trim()

    fun categorize(
        type: TxnType,
        merchant: String,
        merchantKey: String,
        payee: String?,
        mode: String,
        body: String,
        rules: Map<String, String>,
    ): String {
        if (merchantKey.isNotEmpty()) {
            rules[ruleKey(type.name, merchantKey)]?.let { return it }
        }
        val lower = body.lowercase()
        // Paying a credit card bill moves money between your own accounts; the card spends are already counted.
        if (cardBill.containsMatchIn(lower)) return Categories.TRANSFER
        if (type == TxnType.CREDIT) {
            return when {
                salary.containsMatchIn(lower) -> Categories.SALARY
                refund.containsMatchIn(lower) -> Categories.REFUND
                else -> Categories.INCOME
            }
        }
        if (mode == "ATM") return Categories.CASH
        val text = normalize("$merchant ${payee ?: ""}")
        for ((category, regex) in keywords) {
            if (regex.containsMatchIn(text)) return category
        }
        return Categories.OTHER
    }
}
