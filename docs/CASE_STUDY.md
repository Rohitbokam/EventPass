# EventPass: keeping event check-in reliable

## Problem and real usage
EventPass was created for a college festival where organizers needed to issue individual admission passes and check in guests quickly. The project owner reports that the festival had approximately 560 student attendees. QR/barcode recognition did not always work in the event setting; the Morse-code alternative gave staff another way to identify a pass. No original attendee names, invitations or check-in logs are published, and no independent throughput measurement is claimed.

## Architecture and decisions
- Kotlin and Jetpack Compose implement organizer flows, including event setup, roster management, pass generation and check-in.
- Room persists event and guest ticket records on the device; a unique token index prevents two tickets sharing an exact code.
- CameraX, ZXing and ML Kit offer optical paths. A typed code or complete Morse representation uses the same verification repository.
- Firebase authentication is available in the configured organizer app. The public offline demo needs no real account and has a separate Android package and app-private storage.

```mermaid
flowchart LR
  A[Organizer creates event] --> B[Room events and unique guest tickets]
  C[QR / OCR / Morse / manual input] --> D[Strict pass parser]
  D --> E[Exact token lookup]
  E --> F[Atomic live + unused check]
  F --> B
  F --> G[Admitted / repeat / paused / invalid]
```

## Maintenance improvement — 28 December 2026
The old check-in path read a ticket's unused status before issuing an unconditional update. Two scanner callbacks could both see an unused record, then both report admission. The new conditional SQL update verifies that the ticket remains unused and the event remains live at the instant of the write. Exactly one successful claim is required before showing admission.

The old parser also accepted numeric database IDs, guessed fuzzy OCR substitutions, and selected a token from ambiguous documents. The new code accepts one exact pass or valid Morse/known ticket URL; an uncertain code requires manual confirmation rather than guessing. Event and roster insertion now uses a Room transaction and an abort-on-conflict policy; a collision cannot silently replace another guest.

## Verification
The regression suite exercises the real repository against in-memory Room, including concurrent verification, a 560-entry **synthetic** roster, malformed/ambiguous inputs, pause state, duplicate token collision rollback and timestamp preservation. See the CI link in the README for observed results; a test file alone is not evidence a test ran. No production data was modified.

## Scope and limits
Single-device duplicate protection is not distributed synchronization. The sample build deliberately provides only the local event/pass flow, not the full organizer authentication, message dispatch, camera or cloud integrations. The organizer app requires its separate Firebase configuration. Email share invokes an external app and does not establish message delivery; local backup is not confirmed Google Drive upload. Additional work is needed for account-scoped storage and non-destructive database migrations before making broad production-readiness claims.

## What I can explain in an interview
Show the real code, database schema and conditional update; draw the path from barcode/Morse input to a verification result. Demonstrate a first check-in, a blocked repeat and a paused event. Explain why a fuzzy match is risky and how the earlier race was fixed. Describe AI assistance accurately and be ready to reproduce the workflow and explain decisions without the assistant.
