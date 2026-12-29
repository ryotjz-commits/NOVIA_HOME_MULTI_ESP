# P17 Fix 2 — HOME header width

## Temuan
`BrokerAccountCenterPanel` is the active HOME broker-center composable, invoked from `MainActivity` when `selectedSection == 0`.

The heading and explanatory text were placed in a weighted `Column` on the same horizontal row as two intrinsic-width action buttons. On narrow screens, the buttons consumed most of the available width and the weighted text column collapsed, causing the heading and description to wrap one or two characters at a time.

## Perbaikan
- Moved the heading and description into a full-width vertical section.
- Moved Import JSON and Tambah into a separate full-width action row.
- Gave both buttons equal weighted width and kept their labels on one line.
- Preserved the existing callbacks and broker/account behavior.

## Verification
- ZIP archive integrity checked successfully with `unzip -t`.
- Android/Gradle build was not run: this source archive does not include a Gradle wrapper or root Gradle build files.
