package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.graphics.Color

private val BentoDarkColorScheme = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    background = Color(0xFF0F1113),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF1C1E21),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF2C2E31),
    onSurfaceVariant = Color(0xFFC4C6C9),
    outline = Color(0x1AFFFFFF)
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force bento slate dark mode for maximum aesthetic alignment
  dynamicColor: Boolean = false, // Use our handcrafted dark scheme
  content: @Composable () -> Unit,
) {
  val colorScheme = BentoDarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
