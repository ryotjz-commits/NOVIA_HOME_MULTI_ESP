# Audit and correction — Topic Group save flow

## Why the earlier correction was insufficient
The previous implementation performed validation and insert, but the save contract returned `Unit` and did not verify that the inserted row could be read back. Database constraint failures could also surface without a domain-specific message. The UI therefore did not have a strong confirmation boundary between "write requested" and "row persisted".

## Changes in this revision
- `AppDao.saveTopic` now returns the inserted row ID.
- Added `topicById` lookup for persistence verification.
- Repository validates account existence by loading the actual account row, validates all fields, checks duplicate IDs/names, inserts, and reads the row back before reporting success.
- SQLite constraint failures are converted to a clear user-facing error.
- ViewModel rethrows coroutine cancellation and reports ordinary failures through `Result`.
- UI closes the editor only after repository read-back confirms the saved row; otherwise it keeps the dialog open and displays the failure.

## Important diagnostic note
The source ZIP does not include the user's runtime database or Logcat output. Therefore this patch strengthens and instruments the save path but cannot prove the user's specific runtime failure is resolved without an APK build and a test on the same device/database. If it still fails, the dialog should now display the actual failure message; capture that message or Logcat around `SQLiteConstraintException`, `SQLiteException`, and `Room` to identify the remaining root cause.

## Verification
- ZIP archive integrity checked after packaging.
- Static source references checked.
- Full Gradle/Android build not run: Gradle and Android SDK are not available in this environment.
