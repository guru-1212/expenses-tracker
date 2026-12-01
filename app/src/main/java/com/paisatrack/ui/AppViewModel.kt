package com.paisatrack.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.paisatrack.PaisaApp
import com.paisatrack.data.Txn
import com.paisatrack.data.accountKey
import com.paisatrack.sms.SmsImporter
import com.paisatrack.util.Csv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ImportState(val checked: Int, val total: Int, val found: Int, val done: Boolean)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val paisa = application as PaisaApp
    private val prefs = paisa.prefs
    val repo = paisa.repository

    val theme = MutableStateFlow(prefs.theme)
    val budgetRupees = MutableStateFlow(prefs.monthlyBudgetRupees)
    val lockEnabled = MutableStateFlow(prefs.lockEnabled)
    val hiddenAccounts = MutableStateFlow(prefs.hiddenAccounts)
    val setupDone = MutableStateFlow(prefs.importDone || prefs.manualOnly)
    val importState = MutableStateFlow<ImportState?>(null)

    /** Every saved payment, including turned-off accounts (for Settings). */
    val allTxns: StateFlow<List<Txn>> = repo.all.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Payments from accounts that are turned on. Used by all the money screens. */
    val txns: StateFlow<List<Txn>> = combine(allTxns, hiddenAccounts) { list, hidden ->
        if (hidden.isEmpty()) list else list.filter { it.accountKey() !in hidden }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun startImport() {
        val current = importState.value
        if (current != null && !current.done) return
        importState.value = ImportState(0, 0, 0, false)
        viewModelScope.launch {
            val result = SmsImporter(getApplication<Application>(), repo).importAll { p ->
                importState.value = ImportState(p.checked, p.total, p.found, false)
            }
            prefs.importDone = true
            importState.value = ImportState(result.checked, result.total, result.found, true)
        }
    }

    fun finishSetup() {
        setupDone.value = true
    }

    fun chooseManual() {
        prefs.manualOnly = true
        setupDone.value = true
    }

    fun setCategory(t: Txn, category: String, always: Boolean) {
        viewModelScope.launch { repo.setCategory(t, category, always) }
    }

    fun delete(t: Txn) {
        viewModelScope.launch { repo.delete(t) }
    }

    fun addManual(amountPaise: Long, isSpend: Boolean, note: String, category: String, timestamp: Long) {
        viewModelScope.launch { repo.addManual(amountPaise, isSpend, note, category, timestamp) }
    }

    fun setTheme(value: String) {
        prefs.theme = value
        theme.value = value
    }

    fun setBudget(rupees: Long) {
        prefs.monthlyBudgetRupees = rupees
        budgetRupees.value = rupees
    }

    fun setLock(enabled: Boolean) {
        prefs.lockEnabled = enabled
        lockEnabled.value = enabled
    }

    fun setAccountVisible(key: String, visible: Boolean) {
        val set = hiddenAccounts.value.toMutableSet()
        if (visible) set.remove(key) else set.add(key)
        prefs.hiddenAccounts = set
        hiddenAccounts.value = set.toSet()
    }

    fun exportCsv(uri: Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val out = getApplication<Application>().contentResolver.openOutputStream(uri)
                        ?: return@runCatching false
                    out.bufferedWriter().use { it.write(Csv.build(txns.value)) }
                    true
                }.getOrDefault(false)
            }
            onDone(ok)
        }
    }
}
