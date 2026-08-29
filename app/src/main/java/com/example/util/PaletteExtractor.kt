package com.example.util

import androidx.compose.ui.graphics.Color
import kotlin.math.abs

object PaletteExtractor {
    fun getColorsForStyle(style: String, key: String? = null): Triple<Color, Color, Color> {
        val hash = key?.hashCode() ?: 0
        val shift = abs(hash % 30)

        return when (style.lowercase().trim()) {
            "vibrant" -> Triple(
                Color(0xFF00E5FF),
                Color(0xFFFF007F),
                Color(0xFF7000FF)
            )
            "muted" -> Triple(
                Color(0xFF455A64),
                Color(0xFF90A4AE),
                Color(0xFF37474F)
            )
            "dominant" -> Triple(
                Color(0xFF03A9F4),
                Color(0xFF0288D1),
                Color(0xFF01579B)
            )
            "pastel accent" -> Triple(
                Color(0xFFFFB74D),
                Color(0xFF81C784),
                Color(0xFF4FC3F7)
            )
            "monochrome" -> Triple(
                Color(0xFFE0E0E0),
                Color(0xFF9E9E9E),
                Color(0xFF424242)
            )
            else -> Triple(
                Color(0xFF6366F1),
                Color(0xFF8B5CF6),
                Color(0xFFEC4899)
            )
        }
    }
}
