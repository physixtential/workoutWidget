package com.workouttracker.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** The phone's own colours from Android 12 on, the same ones the widget uses. Before that, a green set. */
@Composable
fun WorkoutTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme(
            primary = Color(0xFF8BD8A9), onPrimary = Color(0xFF00391F), primaryContainer = Color(0xFF00522F), onPrimaryContainer = Color(0xFFA6F5C4),
            tertiaryContainer = Color(0xFF653E00), onTertiaryContainer = Color(0xFFFFDDB6)
        )
        else -> lightColorScheme(
            primary = Color(0xFF1C6B43), onPrimary = Color.White, primaryContainer = Color(0xFFA6F5C4), onPrimaryContainer = Color(0xFF002110),
            tertiaryContainer = Color(0xFFFFDDB6), onTertiaryContainer = Color(0xFF2A1800)
        )
    }
    MaterialTheme(colorScheme = colors, content = content)
}
