package com.example.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.EventEntity
import com.example.data.model.GuestTicketEntity
import com.example.data.repository.EventRepository
import com.example.data.repository.VerificationResult
import com.example.util.MorseCodeHelper
import kotlinx.coroutines.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EventRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: EventRepository

    @Before fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repo = EventRepository(db.eventDao())
    }

    @After fun close() { db.close() }

    private fun event(live: Boolean = true, draft: Boolean = false) =
        EventEntity(title = "Synthetic event", date = "Demo day", time = "10:00", venue = "Test venue", isLive = live, isDraft = draft)

    private suspend fun guest(live: Boolean = true, draft: Boolean = false): GuestTicketEntity {
        val id = repo.createEventWithGuests(event(live, draft), listOf("Synthetic guest" to ("" to "")))
        return repo.getGuestsListForEvent(id).single()
    }

    @Test fun firstEntryAndRepeatPreserveTime() = runBlocking {
        val pass = guest()
        val first = repo.verifyTicket(pass.qrToken) as VerificationResult.Success
        val repeated = repo.verifyTicket(pass.qrToken) as VerificationResult.AlreadyVerified
        assertEquals(first.verifiedTime, repeated.originalVerifiedTime)
        assertTrue(db.eventDao().getGuestById(pass.id)!!.isVerified)
    }

    @Test fun morseFallbackAdmitsSamePass() = runBlocking {
        val pass = guest()
        assertTrue(repo.verifyTicket(MorseCodeHelper.textToMorseRaw(pass.qrToken)) is VerificationResult.Success)
        assertTrue(repo.verifyTicket(pass.qrToken) is VerificationResult.AlreadyVerified)
    }

    @Test fun pausedOrDraftEventNeverAdmits() = runBlocking {
        for (p in listOf(guest(live = false), guest(draft = true))) {
            assertTrue(repo.verifyTicket(p.qrToken) is VerificationResult.EventNotLive)
            assertFalse(db.eventDao().getGuestById(p.id)!!.isVerified)
        }
    }

    @Test fun invalidInputDoesNotAdmitAnyGuest() = runBlocking {
        val pass = guest()
        assertTrue(repo.verifyTicket(pass.id.toString()) is VerificationResult.InvalidTicket)
        assertTrue(repo.verifyTicket("ZZZZ9999") is VerificationResult.InvalidTicket)
        assertFalse(db.eventDao().getGuestById(pass.id)!!.isVerified)
    }

    @Test fun concurrentScansAdmitOnlyOnce() = runBlocking {
        val pass = guest()
        val outcomes = coroutineScope {
            (1..20).map { async(Dispatchers.Default) { repo.verifyTicket(pass.qrToken) } }.awaitAll()
        }
        assertEquals(1, outcomes.count { it is VerificationResult.Success })
        assertEquals(19, outcomes.count { it is VerificationResult.AlreadyVerified })
        val first = outcomes.filterIsInstance<VerificationResult.Success>().single()
        assertTrue(outcomes.filterIsInstance<VerificationResult.AlreadyVerified>().all { it.originalVerifiedTime == first.verifiedTime })
    }

    @Test fun syntheticRoster560GetsUniquePasses() = runBlocking {
        val id = repo.createEventWithGuests(event(), (1..560).map { "Demo guest $it" to ("" to "") })
        val passes = repo.getGuestsListForEvent(id)
        assertEquals(560, passes.size)
        assertEquals(560, passes.map { it.qrToken }.toSet().size)
        assertTrue(passes.none { it.isVerified })
    }

    @Test fun duplicateTokenAbortsEventAndDoesNotReplaceExistingPass() = runBlocking {
        val existing = guest()
        val dao = db.eventDao()
        val before = dao.getAllEventsList().size
        val result = runCatching {
            dao.insertEventWithGuests(event(), listOf(GuestTicketEntity(eventId = 0,
                guestName = "Duplicate", qrToken = existing.qrToken)))
        }
        assertTrue(result.isFailure)
        assertEquals(before, dao.getAllEventsList().size)
        assertEquals(existing.id, dao.getGuestByQrToken(existing.qrToken)!!.id)
    }

    @Test fun atomicClaimRejectsEventPausedAfterLookup() = runBlocking {
        val pass = guest()
        repo.toggleEventLiveStatus(pass.eventId, false)
        assertEquals(0, db.eventDao().claimVerification(pass.id, 99))
        assertFalse(db.eventDao().getGuestById(pass.id)!!.isVerified)
    }
}
