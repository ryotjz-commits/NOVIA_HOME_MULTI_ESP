# NOVIA HOME 2.4.8 — Custom Brand & App Shortcut Icons

- Separates the Brand image from the Android home-screen shortcut image.
- Brand image can be selected from the system document picker and is shown in the dashboard header and navigation drawer.
- Brand name and built-in icon presets remain available. Selecting “Gunakan ikon bawaan” restores the selected preset.
- App image has its own picker and preference key; it is used to request a pinned Android shortcut with a custom bitmap.
- Selected document URI permissions are persisted where supported; image decoding is downsampled to limit memory use.
- Android launcher policy applies: custom image creates a pinned shortcut, it does not replace the app's primary launcher entry on every launcher.
- MQTT, ESP32 firmware, relay logic, timer, schedule, Room database, and widget communication are not intentionally changed.

Build validation: source and ZIP integrity checked in this environment; a Gradle Android build was not available here. Run `gradle assembleDebug` in the project's build environment before installing.
