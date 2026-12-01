package com.paisatrack.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paisatrack.data.SOURCE_MANUAL
import com.paisatrack.data.SOURCE_SMS
import com.paisatrack.data.isDebit
import com.paisatrack.sms.Categories
import com.paisatrack.util.Dates
import com.paisatrack.util.Money

/** Mockup screen 6: payment detail and change category. */
@Composable
fun DetailScreen(vm: AppViewModel, id: Long, onBack: () -> Unit) {
    val flow = remember(id) { vm.repo.observe(id) }
    val txn by flow.collectAsStateWithLifecycle(initialValue = null)
    var always by rememberSaveable { mutableStateOf(true) }
    var confirmDelete by remember { mutableStateOf(false) }
    val extra = LocalExtra.current
    val t = txn

    Scaffold { inner ->
        if (t == null) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) { SmallText("Loading…") }
            return@Scaffold
        }
        val transfer = t.category == Categories.TRANSFER
        Column(
            Modifier.fillMaxSize().padding(inner).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScreenHeader("Payment", onBack = onBack) {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete payment")
                }
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                CategoryIcon(t.category, size = 52.dp)
                Spacer(Modifier.height(6.dp))
                Text(t.merchant, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Text(
                    when {
                        transfer -> Money.format(t.amountPaise, showPaise = true)
                        t.isDebit() -> Money.format(-t.amountPaise, showPaise = true)
                        else -> Money.format(t.amountPaise, showPaise = true, sign = true)
                    },
                    color = when {
                        transfer -> MaterialTheme.colorScheme.onSurfaceVariant
                        t.isDebit() -> extra.debit
                        else -> extra.credit
                    },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                )
                SmallText("${Dates.full(t.timestamp)} · ${t.mode}")
                if (transfer) SmallText("Self transfer: not counted as spending or income")
            }
            PCard {
                InfoRow(
                    "Bank",
                    when {
                        t.source == SOURCE_MANUAL -> "Cash"
                        t.bank != null && t.account != null -> "${t.bank} ••${t.account}"
                        else -> t.bank ?: t.account?.let { "A/c ••$it" } ?: "Unknown"
                    },
                )
                t.payee?.let { InfoRow(if (t.isDebit()) "Paid to" else "From", it) }
                t.ref?.let { InfoRow("Reference", it) }
                t.note?.let { InfoRow("Note", it) }
            }
            SectionLabel("Category")
            CategoryGrid(
                categories = if (t.isDebit()) Categories.forSpending else Categories.forIncome,
                selected = t.category,
                onSelect = { vm.setCategory(t, it, always) },
            )
            if (t.source == SOURCE_SMS && t.merchantKey.isNotEmpty()) {
                PCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Always use this category for ${t.merchant}",
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Switch(checked = always, onCheckedChange = { always = it })
                    }
                }
            }
            t.rawSms?.let { sms ->
                SectionLabel("Original SMS")
                Text(
                    sms,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(24.dp))
        }

        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete this payment?") },
                text = {
                    Text(
                        if (t.source == SOURCE_MANUAL) "This cannot be undone."
                        else "It will be hidden and not counted. Re-scanning SMS will not bring it back.",
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        vm.delete(t)
                        onBack()
                    }) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
            )
        }
    }
}

/** Mockup screen 8: add a cash expense (or cash received). */
@Composable
fun AddCashScreen(vm: AppViewModel, onDone: () -> Unit) {
    var isSpend by rememberSaveable { mutableStateOf(true) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(Categories.FOOD) }
    var yesterday by rememberSaveable { mutableStateOf(false) }
    val paise = Money.parseToPaise(amountText)

    Scaffold { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ScreenHeader(if (isSpend) "Add cash expense" else "Add cash received") {
                IconButton(onClick = onDone) { Icon(Icons.Filled.Close, contentDescription = "Close") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                Pill("Spent", isSpend) {
                    isSpend = true
                    category = Categories.FOOD
                }
                Pill("Received", !isSpend) {
                    isSpend = false
                    category = Categories.INCOME
                }
            }
            Text(
                "₹" + amountText.ifEmpty { "0" },
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { v -> if (v.length <= 10 && v.all { it.isDigit() || it == '.' }) amountText = v },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Amount") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
            )
            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 60) note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Note (e.g. Tea & snacks)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Today", !yesterday) { yesterday = false }
                Pill("Yesterday", yesterday) { yesterday = true }
            }
            SectionLabel("Category")
            CategoryGrid(
                categories = if (isSpend) Categories.forSpending.filter { it != Categories.TRANSFER } else Categories.forIncome,
                selected = category,
                onSelect = { category = it },
            )
            Button(
                onClick = {
                    if (paise != null) {
                        val day = 24L * 60 * 60 * 1000
                        val time = System.currentTimeMillis() - (if (yesterday) day else 0L)
                        vm.addManual(paise, isSpend, note, category, time)
                        onDone()
                    }
                },
                enabled = paise != null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Save", fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.height(24.dp))
        }
    }
}
