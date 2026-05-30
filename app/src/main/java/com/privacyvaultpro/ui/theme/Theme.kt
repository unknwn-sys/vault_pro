package com.privacyvaultpro.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.privacyvaultpro.domain.ThemeMode

private val Light = lightColorScheme(
    primary = Color(0xFF006D77),
    secondary = Color(0xFF8A5A44),
    tertiary = Color(0xFF5A7D3A),
    background = Color(0xFFF8FAFA),
    surface = Color(0xFFFFFFFF),
    error = Color(0xFFBA1A1A)
)

private val Dark = darkColorScheme(
    primary = Color(0xFF83C5BE),
    secondary = Color(0xFFE6B8A2),
    tertiary = Color(0xFFB8D989),
    background = Color(0xFF101414),
    surface = Color(0xFF181D1D),
    error = Color(0xFFFFB4AB)
)

private val Amoled = darkColorScheme(
    primary = Color(0xFF7BDFF2),
    secondary = Color(0xFFFFC8A2),
    tertiary = Color(0xFFB5E48C),
    background = Color.Black,
    surface = Color(0xFF050505),
    error = Color(0xFFFFB4AB)
)

@Composable
fun PrivacyVaultTheme(themeMode: ThemeMode, content: @Composable () -> Unit) {
    val scheme: ColorScheme = when (themeMode) {
        ThemeMode.LIGHT -> Light
        ThemeMode.DARK -> Dark
        ThemeMode.AMOLED -> Amoled
    }
    MaterialTheme(colorScheme = scheme, typography = androidx.compose.material3.Typography(), content = content)
}
