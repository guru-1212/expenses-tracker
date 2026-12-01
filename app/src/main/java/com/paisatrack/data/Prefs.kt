package com.paisatrack.data

import android.content.Context

/** Small app settings stored on the phone. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("paisatrack", Context.MODE_PRIVATE)

    var importDone: Boolean
        get() = sp.getBoolean("importDone", false)
        set(v) = sp.edit().putBoolean("importDone", v).apply()

    var manualOnly: Boolean
        get() = sp.getBoolean("manualOnly", false)
        set(v) = sp.edit().putBoolean("manualOnly", v).apply()

    /** "system", "light" or "dark" */
    var theme: String
        get() = sp.getString("theme", "system") ?: "system"
        set(v) = sp.edit().putString("theme", v).apply()

    var monthlyBudgetRupees: Long
        get() = sp.getLong("budget", 0L)
        set(v) = sp.edit().putLong("budget", v).apply()

    var lockEnabled: Boolean
        get() = sp.getBoolean("lock", false)
        set(v) = sp.edit().putBoolean("lock", v).apply()

    /** Account keys ("SBI ••1234") the user turned off. */
    var hiddenAccounts: Set<String>
        get() = sp.getStringSet("hiddenAccounts", emptySet())?.toSet() ?: emptySet()
        set(v) = sp.edit().putStringSet("hiddenAccounts", v.toSet()).apply()
}
