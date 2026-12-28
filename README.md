# EventPass

An Android event management, digital pass dispatching, and rapid optical ticket verification application built with **Kotlin**, **Jetpack Compose**, and **Material Design 3**.

EventPass enables organizers to create events, import attendee rosters from spreadsheets or Google Forms, create single-use Morse-code & token admission passes with SMS dispatch and email-share intents, and verify entry at the door using a camera-based barcode/OCR scanner, Morse fallback and manual code entry.

## Product evidence and testable demo

EventPass was used at a college festival attended by **560 students** (organizer-reported usage; the original attendee roster and independent check-in counts are not published). When barcode scanning was unreliable, a Morse-code fallback kept the entry workflow usable. The case study distinguishes those reported facts from synthetic reproducible tests.

- [Engineering case study](docs/CASE_STUDY.md)
- [Run the isolated offline demo and verification checklist](docs/DEMO.md)
- [Maintenance and release notes](CHANGELOG.md)
- [Automated verification runs](https://github.com/Rohitbokam/EventPass/actions/workflows/android-build.yml)

The portfolio demo is a separate Android application ID, `com.eventpass.app.demo`, with a local database and fictional sample guests. It uses the same Room repository and pass verification logic as the organizer app; no Firebase account, real attendee data, SMS, network or camera access is required. It is a **debug-signed demonstration build**, not a Play Store release, and does not replace the separately configured production app.

---

## Key Features

### 1. Event Creation & Guest Roster Management
- **3-Step Creation Wizard**: Guided flow for Event Info (title, date, time, venue, notes, banner photo, and theme presets), Guest List import, and Automated Dispatch.
- **Drafts & Live Toggles**: Save incomplete events as drafts and toggle published events live/offline at any time from Event Details.
- **Smart Spreadsheet & Form Import** (`SpreadsheetParser`):
  - Supports `.xlsx`, `.csv`, and `.tsv` file uploads as well as Google Forms / Google Sheets CSV sync (`GoogleFormHelper`).
  - Automatically detects header columns, parses Excel numeric/scientific-notation phone exports (`9.87E+09`, `.0` suffixes), and handles partial contact records (phone-only, email-only, or both).
- **Theme Presets** (`EventPresets`): Five built-in visual themes (*Tech Summit*, *VIP Gala*, *Concert / Music*, *Product Launch*, and *Celebration / Party*).

### 2. Multi-Channel Pass Generation & Dispatch
- **Single-Use Admission Tokens**: Generates unique, collision-checked alphanumeric tokens paired with visual Morse code patterns (`MorseCodeHelper`) and QR codes (`QrCodeGenerator`).
- **Automated Batch SMS Dispatch** (`DispatchHelper` & `EventViewModel`):
  - Requests runtime `SEND_SMS` permission and normalizes international/spreadsheet-formatted phone numbers.
  - Formats messages strictly in 7-bit GSM ASCII (`formatSmsInvitationMessage`) so each pass fits cleanly without UCS-2 fragmentation.
  - Uses inter-message pacing (400ms delay) and `SmsManager` multi-part/subscription fallback to prevent carrier buffer drops across large guest lists.
- **Email & PDF Ticket Sharing** (`TicketPdfGenerator`):
  - Generates editorial-style printable PDF passes with embedded Morse bar bitmaps and ticket metadata, shareable via `FileProvider` or email intents.
  - Includes audio Morse code playback (`playMorseAudio`) on pass cards and verification results.

### 3. Triple-Engine Optical Verification Scanner
Built on **CameraX (`1280×720` HD)** with tap-to-focus metering, torch toggle, `1.0× / 2.0×` quick zoom, and continuous scan mode (`VerifyScannerScreen` & `MorseCodeAnalyzer`):
1. **Google ML Kit Barcode Scanning**: Deep neural barcode recognition for QR codes, DataMatrix, Aztec, PDF417, Code 128, and Code 39 under glare, motion blur, or steep angles.
2. **ZXing Multi-Orientation Fallback**: Direct YUV planar buffer decoding with Hybrid, Global Histogram, Inverted, and 90°/180°/270° rotation passes.
3. **Google ML Kit Text Recognition (OCR) + Morse Decoder**: Extracts tokens directly from SMS/email text passes, URLs (`eventpass.app/ticket/...`), labeled headers (`Pass Code:`, `Admission Token:`), and dot-dash Morse strings.
- **Exact Code Validation & Single-Device Duplicate Protection**: ambiguous or malformed codes are rejected rather than guessing. An atomic conditional Room update admits an unused ticket at most once while the event is live. An organizer can deliberately reset a check-in.

### 4. Authentication & Google Drive Backup
- **Firebase Authentication** (`GoogleAuthManager`): Supports Email/Password sign-up with email verification, password reset, and passwordless email-link sign-in via deep links (`eventpass://` and `https://eventpass.app/finishSignUp`).
- **Local Backup Export** (`GoogleDriveManager`): Generates structured JSON backups (`events_backup.json`, `guests_passes_backup.json`) and a human-readable roster summary (`eventpass_summary.txt`) stored in the app’s local files area. Remote Google Drive upload and account-scoped database isolation are not implemented.

---

## Tech Stack & Architecture

The project follows an **MVVM** architecture with reactive `StateFlow` state management and offline-first **Room** persistence.

| Layer | Technologies |
| :--- | :--- |
| **Language** | Kotlin (`2.2.10`), Coroutines & Flow |
| **UI** | Jetpack Compose (BOM `2024.09.00`), Material 3, Custom Motion & Typewriter components |
| **Local Database** | Room (`2.7.0`) with KSP (`AppDatabase`, `EventDao`, `EventEntity`, `GuestTicketEntity`) |
| **Camera & Scanning** | CameraX (`1.5.0`), ML Kit Barcode Scanning (`17.3.0`), ML Kit Text Recognition (`16.0.1`), ZXing Core (`3.5.3`) |
| **Auth & Cloud** | Firebase BOM (`34.17.0` — Auth, AI, App Check), Jetpack Credential Manager (`1.5.0`), Google Identity (`googleid`) |
| **Networking & Parsing** | Retrofit (`2.12.0`), OkHttp (`4.10.0`), Moshi (`1.15.2`), Android `PdfDocument` & `XmlPullParser` |
| **Testing** | JUnit 4, Robolectric (`4.16.1`), Roborazzi (`1.59.0`), Kotlinx Coroutines Test |

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # App entry point, auth crossfade, deep link & BackHandler routing
├── data/
│   ├── local/
│   │   ├── AppDatabase.kt           # Room database configuration (v3)
│   │   └── EventDao.kt              # Queries for events, guest passes, and verification updates
│   ├── model/
│   │   ├── EventEntity.kt           # Event table entity
│   │   ├── GuestTicketEntity.kt     # Attendee pass entity (unique qrToken index)
│   │   └── EventWithGuests.kt       # Relational POJOs
│   └── repository/
│       └── EventRepository.kt       # Token generation, fuzzy OCR matching, single-use check-in logic
├── ui/
│   ├── components/                  # Top bar, bottom navigation, spring/bounce modifiers, typewriter text
│   ├── screens/
│   │   ├── GoogleSignInScreen.kt    # Sign in, sign up, email verification & password reset flows
│   │   ├── EventsListScreen.kt      # Active, Past, and Drafts dashboard + sample data loader
│   │   ├── CreateEventScreen.kt     # 3-step event wizard, spreadsheet/form import & batch dispatch
│   │   ├── EventDetailsScreen.kt    # Roster management, search/filters, single guest add & resend
│   │   ├── AttendeePassScreen.kt    # Digital pass card, Morse graphic, audio playback, PDF/SMS/Email share
│   │   ├── VerifyScannerScreen.kt   # HD CameraX viewfinder, zoom, tap-to-focus, manual lookup & log
│   │   └── SettingsScreen.kt        # Account info, Google Drive backup sync, permissions & dispatch toggles
│   ├── theme/                       # Editorial Material 3 colors, typography, and theme setup
│   └── viewmodel/
│       └── EventViewModel.kt        # Central state holder, navigation state, and batch dispatch coroutines
└── util/
    ├── DispatchHelper.kt            # Phone sanitization, GSM-7 SMS formatting, SmsManager & Email intents
    ├── GoogleAuthManager.kt         # Firebase Auth & session management
    ├── GoogleDriveManager.kt        # JSON/text roster backup generation
    ├── GoogleFormHelper.kt          # Google Forms link & CSV response integration
    ├── MorseCodeAnalyzer.kt         # Triple-engine CameraX analyzer (ZXing + ML Kit Barcode + ML Kit OCR)
    ├── MorseCodeHelper.kt           # Token generator, Morse encoder/decoder, bitmap & audio tone generator
    ├── QrCodeGenerator.kt           # ZXing QR bitmap generator
    ├── SpreadsheetParser.kt         # .xlsx / .csv / .tsv parser with intelligent column mapping
    ├── TicketPdfGenerator.kt        # Editorial PDF ticket renderer & FileProvider sharing
    └── SampleDataGenerator.kt       # Demo event & guest generator
```

---

## Setup & Configuration

### Prerequisites
- **Android Studio** (Meerkat / Narwhal or newer with AGP `9.1.1` support)
- **JDK 17 or newer** to run Gradle (the app targets Java 11 bytecode)
- **Android SDK Platform 36.1** (`minSdk 24`, `targetSdk 36`, `compileSdk` 36 with minor API level 1)

### 1. Clone the Repository
```bash
git clone https://github.com/Rohitbokam/EventPass.git
cd EventPass
```

### 2. Firebase & Google Cloud Setup
1. Ensure your Android application ID is registered in your Firebase / Google Cloud project:
   - **Package Name:** `com.eventpass.app`
2. Place your `google-services.json` inside `app/` (`app/google-services.json`).
3. In the Google Cloud Console / Firebase Console:
   - Enable **Firebase Authentication** (Email/Password and Email Link if used).
   - Configure your **OAuth 2.0 Client ID** and **OAuth Consent Screen** (with Drive API scopes if extending remote Drive API uploads).

#### Firebase applet (web) API key

The `apiKey` field in [`firebase-applet-config.json`](firebase-applet-config.json) contains a placeholder. If you run the Firebase applet, open your Firebase project settings, select the web app registered for that project, and copy its SDK configuration. Replace `YOUR_FIREBASE_WEB_API_KEY` only in your local copy of `firebase-applet-config.json`, or supply the config through your deployment environment. Keep the placeholder in Git. Use a replacement key if the previous one was exposed.

For the native Android app, use your Firebase Android app’s `google-services.json` at `app/google-services.json` as described above. The applet config does not replace that file.

### 3. Environment Secrets (`.env`)
This project uses the **Secrets Gradle Plugin** configured to read from `.env` (with `.env.example` as defaults).
If you add API keys accessed via `BuildConfig`:
```bash
cp .env.example .env
# Edit .env and add any required keys without committing .env to Git
```

### 4. Build & Run
The included wrapper uses Gradle 9.3.1. On Windows PowerShell, run `.\gradlew.bat assembleDebug`.

Build the debug APK from the command line or Android Studio (Firebase configuration is necessary for organizer sign-in):
```bash
./gradlew assembleDebug
```

---

## Permissions

Declared in `app/src/main/AndroidManifest.xml`:
- `CAMERA` — Live optical QR, barcode, OCR, and Morse pass scanning.
- `SEND_SMS` — Direct automated SMS pass dispatching to guests.
- `INTERNET` — Firebase Authentication and Google Forms CSV fetching.
- `VIBRATE` — Haptic feedback upon ticket verification.
- `READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE` (max SDK 32) — Selecting event cover banners.

---

## Running Tests

The check-in regression suite uses JUnit 4 and Robolectric with an in-memory Room database. It covers parse formats, malformed and ambiguous inputs, inactive events, repeat entry, concurrent callbacks, a 560-record synthetic roster, token collisions and atomic admission. Emulator and physical camera verification are separate checks.

```bash
./gradlew :app:testDebugUnitTest --tests 'com.example.util.PassCodeParserTest' --tests 'com.example.data.EventRepositoryTest'
```

---

## License

This project is available for personal and educational use. Add your preferred license (e.g., MIT or Apache 2.0) in a `LICENSE` file before distributing.
