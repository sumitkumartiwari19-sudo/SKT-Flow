package com.example.ui.theme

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

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = DeepSpaceDark,
    secondary = SoftCoolGrey,
    tertiary = BrightMagenta,
    background = DeepSpaceDark,
    surface = SlateSurface,
    onBackground = SolidWhite,
    onSurface = SolidWhite,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = SoftCoolGrey
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    onPrimary = SolidWhite,
    secondary = SoftCoolGrey,
    tertiary = Pink40,
    background = Color(0xFFF4F6F9),
    surface = SolidWhite,
    onBackground = Color(0xFF090C11),
    onSurface = Color(0xFF090C11),
    surfaceVariant = Color(0xFFE4E8EF),
    onSurfaceVariant = SoftCoolGrey
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    pureBlack: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        if (pureBlack) {
            DarkColorScheme.copy(
                background = Color.Black,
                surface = Color(0xFF0C0E14),
                surfaceVariant = Color(0xFF121620)
            )
        } else {
            DarkColorScheme
        }
    } else {
        LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
