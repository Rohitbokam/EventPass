package com.example.data.model

import androidx.room.Embedded
import androidx.room.Relation

data class EventWithGuests(
    @Embedded
    val event: EventEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "eventId"
    )
    val guests: List<GuestTicketEntity>
) {
    val totalGuests: Int get() = guests.size
    val verifiedCount: Int get() = guests.count { it.isVerified }
    val pendingCount: Int get() = totalGuests - verifiedCount
    val checkedInPercentage: Float
        get() = if (totalGuests == 0) 0f else (verifiedCount.toFloat() / totalGuests)
}

data class GuestWithEvent(
    @Embedded
    val guest: GuestTicketEntity,
    @Relation(
        parentColumn = "eventId",
        entityColumn = "id"
    )
    val event: EventEntity?
)
