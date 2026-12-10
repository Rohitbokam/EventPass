package com.example.util

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

data class EventThemePreset(
    val id: String,
    val name: String,
    val category: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val gradient: Brush
)

object EventPresets {
    val presets = listOf(
        EventThemePreset(
            id = "tech_summit",
            name = "Tech Summit",
            category = "Conference",
            primaryColor = Color(0xFF0F172A),
            secondaryColor = Color(0xFF3B82F6),
            gradient = Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF2563EB)))
        ),
        EventThemePreset(
            id = "gala_night",
            name = "VIP Gala",
            category = "Formal",
            primaryColor = Color(0xFF18181B),
            secondaryColor = Color(0xFFE11D48),
            gradient = Brush.linearGradient(listOf(Color(0xFF18181B), Color(0xFF27272A), Color(0xFFBE123C)))
        ),
        EventThemePreset(
            id = "music_festival",
            name = "Concert / Music",
            category = "Entertainment",
            primaryColor = Color(0xFF312E81),
            secondaryColor = Color(0xFF8B5CF6),
            gradient = Brush.linearGradient(listOf(Color(0xFF312E81), Color(0xFF6D28D9), Color(0xFF4C1D95)))
        ),
        EventThemePreset(
            id = "product_launch",
            name = "Product Launch",
            category = "Corporate",
            primaryColor = Color(0xFF064E3B),
            secondaryColor = Color(0xFF10B981),
            gradient = Brush.linearGradient(listOf(Color(0xFF064E3B), Color(0xFF047857), Color(0xFF059669)))
        ),
        EventThemePreset(
            id = "wedding_celebration",
            name = "Celebration / Party",
            category = "Social",
            primaryColor = Color(0xFF78350F),
            secondaryColor = Color(0xFFD97706),
            gradient = Brush.linearGradient(listOf(Color(0xFF78350F), Color(0xFFB45309), Color(0xFFF59E0B)))
        )
    )

    fun getPresetById(id: String?): EventThemePreset {
        return presets.firstOrNull { it.id == id } ?: presets.first()
    }
}
