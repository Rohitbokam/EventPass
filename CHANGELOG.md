# Change log

## 2026-12-28 — isolated evaluation build and admission reliability
- Isolate a fictional, offline demo under a different application ID. It creates local sample events, generates guest codes and shows admission, duplicate and paused states.
- Use a single strict parser for barcode, OCR, typed code and Morse input; refuse malformed, unrelated or ambiguous codes.
- Claim tickets using a conditional Room update. Prevent simultaneous callbacks from both reporting admission.
- Save new event + roster together in a database transaction and abort on duplicate token conflicts.
- Add targeted parser/Room regression tests and a GitHub Actions APK/test-evidence workflow.
- Document the reported college-festival use, limitations and reproducible walkthrough.

These changes are AI-assisted maintenance work. The date reflects this update, not an invented historical development timeline. See actual CI records for verified build/test status.
