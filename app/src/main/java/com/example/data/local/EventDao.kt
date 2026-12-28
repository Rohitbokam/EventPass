package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.EventEntity
import com.example.data.model.EventWithGuests
import com.example.data.model.GuestTicketEntity
import com.example.data.model.GuestWithEvent
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    @Transaction
    @Query("SELECT * FROM events ORDER BY createdAt DESC")
    fun getAllEventsWithGuests(): Flow<List<EventWithGuests>>

    @Query("SELECT * FROM events")
    suspend fun getAllEventsList(): List<EventEntity>

    @Transaction
    @Query("SELECT * FROM events WHERE id = :eventId LIMIT 1")
    fun getEventWithGuestsById(eventId: Long): Flow<EventWithGuests?>

    @Query("SELECT * FROM events WHERE id = :eventId LIMIT 1")
    suspend fun getEventById(eventId: Long): EventEntity?

    @Transaction
    @Query("SELECT * FROM guest_tickets WHERE UPPER(TRIM(qrToken)) = UPPER(TRIM(:qrToken)) LIMIT 1")
    suspend fun getGuestWithEventByQrToken(qrToken: String): GuestWithEvent?

    @Query("SELECT * FROM guest_tickets WHERE UPPER(TRIM(qrToken)) = UPPER(TRIM(:qrToken)) LIMIT 1")
    suspend fun getGuestByQrToken(qrToken: String): GuestTicketEntity?

    @Query("SELECT * FROM guest_tickets WHERE id = :guestId LIMIT 1")
    suspend fun getGuestById(guestId: Long): GuestTicketEntity?

    @Query("SELECT * FROM guest_tickets WHERE eventId = :eventId ORDER BY id ASC")
    fun getGuestsForEvent(eventId: Long): Flow<List<GuestTicketEntity>>

    @Query("SELECT * FROM guest_tickets WHERE eventId = :eventId ORDER BY id ASC")
    suspend fun getGuestsListForEvent(eventId: Long): List<GuestTicketEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEvent(event: EventEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGuests(guests: List<GuestTicketEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGuest(guest: GuestTicketEntity): Long

    @Transaction
    suspend fun insertEventWithGuests(event: EventEntity, guests: List<GuestTicketEntity>): Long {
        val id = insertEvent(event)
        if (guests.isNotEmpty()) insertGuests(guests.map { it.copy(eventId = id) })
        return id
    }

    // Atomic claim: only one callback can admit an unused ticket, and only while live.
    @Query("""
        UPDATE guest_tickets SET isVerified = 1, verifiedAt = :timestamp
        WHERE id = :guestId AND isVerified = 0
          AND EXISTS (
              SELECT 1 FROM events
              WHERE events.id = guest_tickets.eventId AND isLive = 1 AND isDraft = 0
          )
    """)
    suspend fun claimVerification(guestId: Long, timestamp: Long): Int

    @Update
    suspend fun updateGuest(guest: GuestTicketEntity)

    @Update
    suspend fun updateEvent(event: EventEntity)

    @Query("UPDATE events SET isLive = :isLive WHERE id = :eventId")
    suspend fun updateEventLiveStatus(eventId: Long, isLive: Boolean)

    @Query("UPDATE guest_tickets SET isVerified = :isVerified, verifiedAt = :timestamp WHERE qrToken = :qrToken")
    suspend fun updateVerification(qrToken: String, isVerified: Boolean, timestamp: Long?): Int

    @Query("UPDATE guest_tickets SET smsSent = :smsSent, smsSentAt = :timestamp WHERE id = :guestId")
    suspend fun updateSmsSentStatus(guestId: Long, smsSent: Boolean, timestamp: Long)

    @Query("UPDATE guest_tickets SET emailSent = :emailSent, emailSentAt = :timestamp WHERE id = :guestId")
    suspend fun updateEmailSentStatus(guestId: Long, emailSent: Boolean, timestamp: Long)

    @Delete
    suspend fun deleteEvent(event: EventEntity)

    @Delete
    suspend fun deleteGuest(guest: GuestTicketEntity)
}
