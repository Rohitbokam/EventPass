package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "guest_tickets",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["eventId"]),
        Index(value = ["qrToken"], unique = true)
    ]
)
data class GuestTicketEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val eventId: Long,
    val guestName: String,
    val email: String = "",
    val phone: String = "",
    val qrToken: String,
    val isVerified: Boolean = false,
    val verifiedAt: Long? = null,
    val smsSent: Boolean = false,
    val smsSentAt: Long? = null,
    val emailSent: Boolean = false,
    val emailSentAt: Long? = null,
    val passUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
