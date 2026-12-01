package com.paisatrack.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paisatrack.data.SOURCE_MANUAL
import com.paisatrack.data.TYPE_CREDIT
import com.paisatrack.data.TYPE_DEBIT
import com.paisatrack.sms.Categories
import com.paisatrack.util.Dates
import com.paisatrack.util.Money
import com.paisatrack.util.Stats

/** Mockup screen 3. */
@Composable
fun HomeScreen(
    vm: AppViewModel,
    month: String,
    onMonth: (String) -> Unit,
    openMonth: (String) -> Unit,
    openTxn: (Long) -> Unit,
    openSettings: () -> Unit,
) {
    val txns by vm.txns.collectAsStateWithLifecycle()
    val budgetRupees by vm.budgetRupees.collectAsStateWithLifecycle()
    val extra = LocalExtra.current
    val cs = MaterialTheme.colorScheme

    val keys = remember(txns) {
        (txns.map { Dates.monthKey(it.timestamp) } + Dates.monthKey(System.currentTimeMillis())).distinct().sorted()
    }
    val idx = keys.indexOf(month).let { if (it < 0) keys.lastIndex else it }
    val monthTxns = remember(txns, month) { Stats.inMonth(txns, month) }
    val spent = Stats.spent(monthTxns)
    val received = Stats.received(monthTxns)
    val cats = remember(monthTxns) {
        val all = Stats.byCategory(monthTxns)
        if (all.size > 6) all.take(5) + (Categories.OTHER to all.drop(5).sumOf { it.second }) else all
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader("Overview") }
        item {
            MonthSwitcher(
                label = Dates.monthLabel(month),
                canPrev = idx > 0,
                canNext = idx < keys.lastIndex,
                onPrev = { if (idx > 0) onMonth(keys[idx - 1]) },
                onNext = { if (idx < keys.lastIndex) onMonth(keys[idx + 1]) },
            )
        }
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(cs.primary).padding(16.dp),
            ) {
                Text("Spent this month", color = cs.onPrimary.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                Text(Money.format(spent), color = cs.onPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HeroBox("Received", Money.format(received), Modifier.weight(1f))
                    val saved = received - spent
                    HeroBox(if (saved >= 0) "Saved" else "Overspent", Money.format(kotlin.math.abs(saved)), Modifier.weight(1f))
                }
            }
        }
        item {
            if (budgetRupees > 0) {
                val budget = budgetRupees * 100
                val fraction = spent.toFloat() / budget
                val color = when {
                    fraction > 1f -> extra.debit
                    fraction > 0.85f -> extra.warn
                    else -> cs.primary
                }
                PCard(onClick = openSettings) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Monthly budget", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text("${(fraction * 100).toInt()}% used", color = color, fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(8.dp))
                    Bar(fraction, color)
                    Spacer(Modifier.height(6.dp))
                    SmallText(
                        if (spent <= budget) "${Money.format(budget - spent)} left of ${Money.format(budget)}"
                        else "Over by ${Money.format(spent - budget)}",
                    )
                }
            } else {
                PCard(onClick = openSettings) {
                    Text("Set a monthly budget →", color = cs.primary, fontWeight = FontWeight.SemiBold)
                    SmallText("Get a warning before you overspend.")
                }
            }
        }
        item {
            PCard {
                if (cats.isEmpty()) {
                    SmallText("No spending in this month yet.")
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Donut(cats)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            cats.forEach { (cat, amount) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(
                                        Modifier.width(9.dp).height(9.dp).clip(RoundedCornerShape(3.dp))
                                            .background(catColor(cat)),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(cat, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                    Text(Money.format(amount), style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Recent", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                if (monthTxns.isNotEmpty()) {
                    Text(
                        "See all",
                        color = cs.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            .clickable { openMonth(month) }
                            .padding(4.dp),
                    )
                }
            }
        }
        item {
            PCard(padding = 12.dp) {
                if (monthTxns.isEmpty()) {
                    SmallText("No payments in this month.")
                } else {
                    monthTxns.take(5).forEach { t -> TxnRow(t, onClick = { openTxn(t.id) }) }
                }
            }
        }
    }
}

@Composable
private fun HeroBox(label: String, value: String, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.14f)).padding(10.dp),
    ) {
        Text(label, color = cs.onPrimary.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
        Text(value, color = cs.onPrimary, fontWeight = FontWeight.Bold)
    }
}

/** Mockup screen 4: every month found in SMS. */
@Composable
fun HistoryScreen(vm: AppViewModel, openMonth: (String) -> Unit) {
    val txns by vm.txns.collectAsStateWithLifecycle()
    val extra = LocalExtra.current
    val months = remember(txns) { Stats.months(txns) }
    val max = months.maxOfOrNull { it.spent } ?: 0L

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column {
                ScreenHeader("History")
                SmallText("Every month found in your SMS. Tap a month to open it.")
            }
        }
        if (months.isEmpty()) {
            item { PCard { SmallText("Nothing yet. Payments will appear here month by month.") } }
        }
        items(months, key = { it.key }) { m ->
            PCard(onClick = { openMonth(m.key) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Dates.monthLabel(m.key), Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Text(Money.format(m.spent), color = extra.debit, fontWeight = FontWeight.SemiBold)
                }
                Row(Modifier.padding(top = 2.dp, bottom = 6.dp)) {
                    SmallText("${m.count} payments", Modifier.weight(1f))
                    SmallText("+${Money.format(m.received)} in", color = extra.credit)
                }
                Bar(if (max > 0) m.spent.toFloat() / max else 0f, extra.debit, height = 6.dp)
            }
        }
    }
}

/** Mockup screen 5: one month's payments, grouped by day. */
@Composable
fun MonthScreen(vm: AppViewModel, monthKey: String, onBack: () -> Unit, openTxn: (Long) -> Unit) {
    val txns by vm.txns.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    val extra = LocalExtra.current

    val monthTxns = remember(txns, monthKey) { Stats.inMonth(txns, monthKey) }
    val filters = remember(monthTxns) {
        val banks = monthTxns.mapNotNull { it.bank }.distinct().sorted()
        val hasCash = monthTxns.any { it.source == SOURCE_MANUAL }
        listOf("All", "Spent", "Received") + banks + (if (hasCash) listOf("Cash") else emptyList())
    }
    val filtered = remember(monthTxns, query, filter) {
        val q = query.trim()
        val qDigits = q.replace(",", "").removePrefix("₹")
        monthTxns.filter { t ->
            val okFilter = when (filter) {
                "All" -> true
                "Spent" -> t.type == TYPE_DEBIT
                "Received" -> t.type == TYPE_CREDIT
                "Cash" -> t.source == SOURCE_MANUAL
                else -> t.bank == filter
            }
            val okQuery = q.isEmpty() ||
                t.merchant.contains(q, ignoreCase = true) ||
                t.category.contains(q, ignoreCase = true) ||
                (t.note?.contains(q, ignoreCase = true) == true) ||
                (qDigits.isNotEmpty() && Money.plain(t.amountPaise).startsWith(qDigits))
            okFilter && okQuery
        }
    }
    val byDay = remember(filtered) { filtered.groupBy { Dates.localDate(it.timestamp) } }

    Scaffold { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { ScreenHeader(Dates.monthLabel(monthKey), onBack = onBack) }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search merchant or amount") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
            }
            item {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    filters.forEach { f -> Pill(f, filter == f) { filter = f } }
                }
            }
            if (filtered.isEmpty()) {
                item { PCard { SmallText("No payments found.") } }
            }
            byDay.forEach { (day, list) ->
                item(key = "h$day") {
                    val daySpent = Stats.spent(list)
                    val dayIn = Stats.received(list)
                    val parts = listOfNotNull(
                        Dates.dayHeader(day),
                        if (daySpent > 0) Money.format(-daySpent) else null,
                        if (dayIn > 0) Money.format(dayIn, sign = true) else null,
                    )
                    SectionLabel(parts.joinToString(" · "), Modifier.padding(start = 4.dp, top = 4.dp))
                }
                item(key = "d$day") {
                    PCard(padding = 12.dp) {
                        list.forEach { t -> TxnRow(t, onClick = { openTxn(t.id) }, showDate = false) }
                    }
                }
            }
            item {
                val total = Stats.spent(filtered)
                if (filtered.isNotEmpty()) {
                    SmallText("Total spent shown: ${Money.format(total)}", color = extra.debit)
                }
            }
        }
    }
}
