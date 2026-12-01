package com.paisatrack.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paisatrack.data.accountKey
import com.paisatrack.util.Dates

val SMS_PERMISSIONS = arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)

@Composable
fun OnboardingFlow(vm: AppViewModel) {
    val state by vm.importState.collectAsStateWithLifecycle()
    val s = state
    if (s == null) WelcomeScreen(vm) else ImportScreen(vm, s)
}

/** Mockup screen 1. */
@Composable
fun WelcomeScreen(vm: AppViewModel) {
    val context = LocalContext.current
    var denied by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result[Manifest.permission.READ_SMS] == true) vm.startImport() else denied = true
    }
    val cs = MaterialTheme.colorScheme

    Scaffold { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Spacer(Modifier.height(24.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(76.dp).clip(RoundedCornerShape(24.dp)).background(cs.primary),
                    contentAlignment = Alignment.Center,
                ) { Text("₹", color = cs.onPrimary, fontSize = 36.sp, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(14.dp))
                Text("PaisaTrack", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                SmallText("Track every rupee. Automatically.")
            }
            PCard {
                FeatureRow("📩", "Reads your bank SMS. No typing needed")
                FeatureRow("📅", "Old SMS sorted month by month")
                FeatureRow("🔒", "Data never leaves your phone. No internet, no login")
            }
            if (denied) {
                Text(
                    "SMS permission was not given. You can still add cash expenses, or allow it later in Settings.",
                    color = LocalExtra.current.warn,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
                        PackageManager.PERMISSION_GRANTED
                    if (granted) vm.startImport() else launcher.launch(SMS_PERMISSIONS)
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Allow SMS access", fontWeight = FontWeight.SemiBold) }
            OutlinedButton(
                onClick = { vm.chooseManual() },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text("I'll add expenses manually") }
        }
    }
}

@Composable
private fun FeatureRow(icon: String, text: String) {
    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) { Text(icon, fontSize = 16.sp) }
        Spacer(Modifier.width(12.dp))
        Text(text)
    }
}

/** Mockup screen 2: first-time import of old SMS. */
@Composable
fun ImportScreen(vm: AppViewModel, state: ImportState) {
    val txns by vm.allTxns.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val fraction = if (state.total > 0) state.checked.toFloat() / state.total else 0f
    val months = txns.map { Dates.monthKey(it.timestamp) }.distinct().sorted()
    val accounts = txns.groupBy { it.accountKey() }.map { it.key to it.value.size }.sortedByDescending { it.second }

    Scaffold { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            Text(
                if (state.done) "All done!" else "Reading your SMS…",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            SmallText("This happens only once.")
            Box(Modifier.size(170.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 14.dp.toPx()
                    val d = size.minDimension - stroke
                    val tl = Offset(stroke / 2f, stroke / 2f)
                    drawArc(cs.surfaceVariant, 0f, 360f, false, tl, Size(d, d), style = Stroke(stroke))
                    drawArc(
                        cs.primary, -90f, 360f * (if (state.done) 1f else fraction), false, tl, Size(d, d),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${((if (state.done) 1f else fraction) * 100).toInt()}%",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    SmallText("${state.checked} / ${state.total} SMS")
                }
            }
            PCard {
                InfoRow("Payments found", state.found.toString())
                if (months.isNotEmpty()) {
                    InfoRow(
                        "Months covered",
                        if (months.size == 1) Dates.shortMonthLabel(months.first())
                        else "${Dates.shortMonthLabel(months.first())} – ${Dates.shortMonthLabel(months.last())}",
                    )
                }
            }
            if (accounts.isNotEmpty()) {
                PCard {
                    SectionLabel("Banks detected", Modifier.padding(bottom = 4.dp))
                    accounts.take(8).forEach { (name, count) -> InfoRow("🏦 $name", "✓ $count") }
                }
            }
            if (state.done && state.found == 0) {
                Text(
                    "No bank payment SMS were found. You can still add cash expenses with the + button.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { vm.finishSetup() },
                enabled = state.done,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text(if (state.done) "See my spending" else "Please wait…", fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
    }
}
