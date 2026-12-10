package com.example.util

import com.example.data.model.EventEntity
import com.example.data.repository.EventRepository

object SampleDataGenerator {

    suspend fun populateDemoDataIfEmpty(repository: EventRepository) {
        val existing = repository.getAllEventsList()
        if (existing.isNotEmpty()) return

        // Create Demo Event 1
        val event1 = EventEntity(
            title = "NextGen AI & Cloud Summit 2026",
            date = "Oct 24, 2026",
            time = "09:00 AM - 05:30 PM",
            venue = "Grand Expo Center, Hall A, San Francisco",
            description = "Annual flagship gathering for technology leaders, AI researchers, and developers.",
            themePresetId = "tech_summit",
            isLive = true,
            isDraft = false
        )
        val guests1 = listOf(
            "Sophia Rodriguez" to ("sophia.rodriguez@example.com" to "+1 (555) 234-5678"),
            "David Chen" to ("david.chen@example.com" to "+1 (555) 345-6789"),
            "Emma Watson" to ("emma.watson@example.com" to "+1 (555) 456-7890"),
            "Michael Johnson" to ("michael.j@example.com" to "+1 (555) 567-8901"),
            "Elena Rostova" to ("elena.r@example.com" to "+1 (555) 678-9012")
        )
        repository.createEventWithGuests(event1, guests1)
    }
}
