# NOVIA HOME v2.2.9 — Dynamic Theme Studio

Based on the user-tested v2.2.7 UI baseline. This update is limited to appearance and settings UI.

## Included
- Five built-in color presets: Lime, Cyan, Pink, Orange, and Ungu.
- Custom HEX colors for accent, app background, cards/panels, primary text, secondary text, and secondary accent.
- Light / Dark / System appearance mode retained.
- Global typography scale and optional bold text.
- Adjustable card corner radius and page spacing.
- Theme settings persist in the existing `novia_appearance` SharedPreferences namespace.
- Theme preview updates while editing.

## Compatibility boundaries
- Room database schema is unchanged.
- Blynk HTTPS communication and device protocol code are unchanged.
- Relay, timer, schedule, monitoring, and energy business logic are unchanged.
- Existing `theme_mode` preference is retained.

## Build status
Source-level checks only. Gradle build has not been run in this environment. Compile and regression-test on Android Studio before replacing the installed APK.
