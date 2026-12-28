package com.example.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.AppDatabase
import com.example.data.model.EventEntity
import com.example.data.repository.EventRepository
import com.example.data.repository.VerificationResult
import com.example.ui.theme.MyApplicationTheme
import com.example.util.MorseCodeHelper
import kotlinx.coroutines.launch

class DemoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = EventRepository(AppDatabase.getInstance(this).eventDao())
        setContent { MyApplicationTheme { DemoScreen(repository) } }
    }
}

/** A separate app ID and database; no account, network, camera, or SMS access. */
@Composable
private fun DemoScreen(repository: EventRepository) {
    val events by repository.allEventsWithGuests.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var selectedEventId by remember { mutableStateOf<Long?>(null) }
    var title by remember { mutableStateOf("Sample campus event") }
    var guests by remember { mutableStateOf("Demo Attendee 1\nDemo Attendee 2\nDemo Attendee 3") }
    var input by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Create a sample event to begin.") }
    var busy by remember { mutableStateOf(false) }
    val selected = events.firstOrNull { it.event.id == selectedEventId } ?: events.firstOrNull()

    fun work(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try { action() }
            catch (e: Exception) { message = "Operation failed. Please try again." }
            finally { busy = false }
        }
    }

    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 20.dp)
        ) {
            item {
                Text("EventPass", style = MaterialTheme.typography.headlineLarge)
                Text("Offline product demo", color = MaterialTheme.colorScheme.tertiary)
                Text("Isolated demo • fictional guests only • no account or messages required.",
                    style = MaterialTheme.typography.bodySmall)
            }
            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("1. Create an event", style = MaterialTheme.typography.titleLarge)
                        OutlinedTextField(title, { title = it }, label = { Text("Event title") },
                            modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(guests, { guests = it }, label = { Text("Demo guest names (one per line)") },
                            modifier = Modifier.fillMaxWidth(), minLines = 2)
                        Button(
                            onClick = {
                                val names = guests.lines().map(String::trim).filter(String::isNotEmpty)
                                work {
                                    val id = repository.createEventWithGuests(
                                        EventEntity(title = title.trim(), date = "Demo day", time = "10:00",
                                            venue = "Sample venue", isLive = true),
                                        names.map { it to ("" to "") }
                                    )
                                    selectedEventId = id
                                    message = "Event created with ${names.size} individual passes."
                                }
                            },
                            enabled = !busy && title.isNotBlank() && guests.lines().any { it.isNotBlank() }
                                && guests.lines().size <= 100,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Generate demo passes") }
                    }
                }
            }
            if (events.isNotEmpty()) {
                item {
                    Text("2. Choose an event", style = MaterialTheme.typography.titleLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        events.forEach { row ->
                            OutlinedButton(onClick = { selectedEventId = row.event.id },
                                modifier = Modifier.fillMaxWidth()) {
                                Text("${row.event.title} · ${row.verifiedCount}/${row.totalGuests} checked in")
                            }
                        }
                    }
                }
            }
            selected?.let { row ->
                item {
                    Card {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(row.event.title, style = MaterialTheme.typography.titleLarge)
                            Text("Checked in: ${row.verifiedCount} / ${row.totalGuests}")
                            LinearProgressIndicator(progress = { row.checkedInPercentage }, modifier = Modifier.fillMaxWidth())
                            OutlinedButton(enabled = !busy, onClick = {
                                work {
                                    repository.toggleEventLiveStatus(row.event.id, !row.event.isLive)
                                    message = if (row.event.isLive) "Event paused." else "Event live."
                                }
                            }) { Text(if (row.event.isLive) "Pause event" else "Resume event") }
                        }
                    }
                    Text("3. Verify a pass", style = MaterialTheme.typography.titleLarge)
                    Text("Enter a token or its full Morse pattern. Keep the same code and try twice.")
                    OutlinedTextField(input, { input = it }, label = { Text("Admission code or Morse") },
                        modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        work {
                            message = when (val result = repository.verifyTicket(input)) {
                                is VerificationResult.Success -> "ADMITTED: ${result.guest.guestName}"
                                is VerificationResult.AlreadyVerified -> "ALREADY CHECKED IN: ${result.guest.guestName}"
                                is VerificationResult.EventNotLive -> "EVENT PAUSED: no admission"
                                is VerificationResult.InvalidTicket -> "INVALID PASS: ${result.message}"
                            }
                        }
                    }, enabled = !busy && input.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Verify") }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Text(message, Modifier.padding(16.dp))
                    }
                    Text("4. Demo guest codes", style = MaterialTheme.typography.titleLarge)
                    Text("Tap Token or Morse to insert a guest's code. Reopen the app to see saved check-in status.")
                }
                items(row.guests.sortedBy { it.id }, key = { it.id }) { guest ->
                    Card {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(guest.guestName, style = MaterialTheme.typography.titleMedium)
                            Text(if (guest.isVerified) "Checked in" else "Waiting for entry")
                            SelectionContainer {
                                Column {
                                    Text(guest.qrToken)
                                    Text(MorseCodeHelper.textToMorseRaw(guest.qrToken),
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { input = guest.qrToken }) { Text("Token") }
                                OutlinedButton(onClick = { input = MorseCodeHelper.textToMorseRaw(guest.qrToken) }) { Text("Morse") }
                            }
                        }
                    }
                }
            }
        }
    }
}
