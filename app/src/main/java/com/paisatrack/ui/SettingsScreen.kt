package com.paisatrack.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paisatrack.data.SOURCE_SMS
import com.paisatrack.data.accountKey
import java.time.LocalDate

/** Mockup screen 9. */
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val all by vm.allTxns.collectAsStateWithLifecycle()
    val hidden by vm.hiddenAccounts.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val lock by vm.lockEnabled.collectAsStateWithLifecycle()
    val budget by vm.budgetRupees.collectAsStateWithLifecycle()
    val importState by vm.importState.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme

    val accounts = remember(all) {
        all.filter { it.source == SOURCE_SMS }.groupBy { it.accountKey() }
            .map { it.key to it.value.size }.sortedByDescending { it.second }
    }
    var budgetText by rememberSaveable(budget) { mutableStateOf(if (budget > 0) budget.toString() else "") }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            vm.exportCsv(uri) { ok ->
                Toast.makeText(context, if (ok) "Exported" else "Export failed", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result[Manifest.permission.READ_SMS] == true) {
            vm.startImport()
        } else {
            Toast.makeText(context, "SMS permission is needed to scan", Toast.LENGTH_SHORT).show()
        }
    }

    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader("Settings") }
        item {
            PCard(color = cs.primaryContainer) {
                Text("🔒 Private by design", fontWeight = FontWeight.SemiBold, color = cs.onPrimaryContainer)
                SmallText("This app has no internet permission. Your data stays on this phone.")
            }
        }
        item {
            PCard {
                SectionLabel("Bank accounts", Modifier.padding(bottom = 4.dp))
                if (accounts.isEmpty()) SmallText("No bank SMS found yet.")
                accounts.forEach { (key, count) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CategoryIcon("Bank")
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(key, fontWeight = FontWeight.SemiBold)
                            SmallText("$count payments")
                        }
                        Switch(checked = key !in hidden, onCheckedChange = { vm.setAccountVisible(key, it) })
                    }
                }
                if (accounts.isNotEmpty()) SmallText("Turn an account off to leave it out of all totals.")
            }
        }
        item {
            PCard {
                SectionLabel("Monthly budget", Modifier.padding(bottom = 6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { v -> if (v.length <= 9 && v.all { it.isDigit() }) budgetText = v },
                        modifier = Modifier.weight(1f),
                        prefix = { Text("₹") },
                        placeholder = { Text("e.g. 40000") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        vm.setBudget(budgetText.toLongOrNull() ?: 0L)
                        Toast.makeText(context, "Budget saved", Toast.LENGTH_SHORT).show()
                    }) { Text("Save") }
                }
            }
        }
        item {
            PCard {
                val scanText = when {
                    importState == null -> "Find payments in all SMS again"
                    importState?.done == true -> "Done: ${importState?.found ?: 0} new payments found"
                    else -> "Scanning… ${importState?.checked ?: 0} / ${importState?.total ?: 0}"
                }
                SettingRow("↻", "Re-scan all SMS", scanText) {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
                        PackageManager.PERMISSION_GRANTED
                    if (granted) vm.startImport() else permissionLauncher.launch(SMS_PERMISSIONS)
                }
                HorizontalDivider(color = cs.outlineVariant)
                SettingRow("⇩", "Export to CSV (Excel)", "Save all payments as a file") {
                    exportLauncher.launch("paisatrack-${LocalDate.now()}.csv")
                }
                HorizontalDivider(color = cs.outlineVariant)
                Column(Modifier.padding(vertical = 10.dp)) {
                    Text("Theme", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill("Follow phone", theme == "system") { vm.setTheme("system") }
                        Pill("Light", theme == "light") { vm.setTheme("light") }
                        Pill("Dark", theme == "dark") { vm.setTheme("dark") }
                    }
                }
                HorizontalDivider(color = cs.outlineVariant)
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Fingerprint / screen lock", fontWeight = FontWeight.SemiBold)
                        SmallText("Ask to unlock when the app opens")
                    }
                    Switch(checked = lock, onCheckedChange = { on ->
                        if (!on) {
                            vm.setLock(false)
                        } else {
                            val activity = context as? FragmentActivity
                            if (activity == null) {
                                Toast.makeText(context, "Lock not available", Toast.LENGTH_SHORT).show()
                            } else {
                                authenticate(
                                    activity,
                                    title = "Turn on app lock",
                                    onSuccess = { vm.setLock(true) },
                                    onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
                                )
                            }
                        }
                    })
                }
            }
        }
        item {
            SmallText("PaisaTrack $version", Modifier.fillMaxWidth().padding(top = 4.dp))
        }
    }
}

@Composable
private fun SettingRow(icon: String, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(icon, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            SmallText(subtitle)
        }
        Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
