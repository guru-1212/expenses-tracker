package com.paisatrack.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.paisatrack.sms.Categories

/** Colours from the approved mockup (docs/ui-mockup.html), "money green". */
private val LightColors = lightColorScheme(
    primary = Color(0xFF1F7A5C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDFF1E9),
    onPrimaryContainer = Color(0xFF0B3B2B),
    secondaryContainer = Color(0xFFDFF1E9),
    onSecondaryContainer = Color(0xFF0B3B2B),
    background = Color(0xFFF6F8F7),
    onBackground = Color(0xFF14201B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14201B),
    surfaceVariant = Color(0xFFEEF3F1),
    onSurfaceVariant = Color(0xFF5F6E68),
    surfaceContainer = Color(0xFFFFFFFF),
    outline = Color(0xFFC9D2CE),
    outlineVariant = Color(0xFFE1E7E4),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF3DBB8C),
    onPrimary = Color(0xFF06231A),
    primaryContainer = Color(0xFF173A2E),
    onPrimaryContainer = Color(0xFFCDEFE1),
    secondaryContainer = Color(0xFF173A2E),
    onSecondaryContainer = Color(0xFFCDEFE1),
    background = Color(0xFF0F1513),
    onBackground = Color(0xFFE7EFEB),
    surface = Color(0xFF18211D),
    onSurface = Color(0xFFE7EFEB),
    surfaceVariant = Color(0xFF1F2A26),
    onSurfaceVariant = Color(0xFF9AAAA3),
    surfaceContainer = Color(0xFF18211D),
    outline = Color(0xFF3A4842),
    outlineVariant = Color(0xFF2A3631),
)

data class ExtraColors(val debit: Color, val credit: Color, val warn: Color, val warnBg: Color)

private val LightExtra = ExtraColors(Color(0xFFC2413A), Color(0xFF1E8A4C), Color(0xFFB26B00), Color(0xFFFFF1D6))
private val DarkExtra = ExtraColors(Color(0xFFF0766E), Color(0xFF52C784), Color(0xFFF2B84B), Color(0xFF3A2C10))

val LocalExtra = staticCompositionLocalOf { LightExtra }

@Composable
fun PaisaTheme(theme: String, content: @Composable () -> Unit) {
    val dark = when (theme) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors) {
        CompositionLocalProvider(LocalExtra provides if (dark) DarkExtra else LightExtra, content = content)
    }
}

fun catColor(category: String): Color = when (category) {
    Categories.FOOD -> Color(0xFFE8772E)
    Categories.SHOPPING -> Color(0xFF8B5CF6)
    Categories.BILLS -> Color(0xFF0EA5E9)
    Categories.TRAVEL -> Color(0xFF14B8A6)
    Categories.GROCERIES -> Color(0xFF22A35A)
    Categories.FUEL -> Color(0xFFD4A106)
    Categories.HEALTH -> Color(0xFFE0457B)
    Categories.ENTERTAINMENT -> Color(0xFF6366F1)
    Categories.EDUCATION -> Color(0xFF0891B2)
    Categories.RENT -> Color(0xFFA16207)
    Categories.CASH -> Color(0xFF65A30D)
    Categories.INCOME, Categories.SALARY, Categories.REFUND -> Color(0xFF1E8A4C)
    else -> Color(0xFF94A3B8)
}
