# WebView Gesture Fix 2.4.2

- Disabled `ModalNavigationDrawer` swipe gestures only while the local ESP32 WebView is active.
- The drawer remains available through the explicit top-bar menu button.
- This prevents vertical/horizontal WebView scrolling and edge gestures from unintentionally opening the APK sidebar.
- No WebView dashboard, MQTT/TLS, Blynk, relay, timer, schedule, or device data logic was changed.
- Build must still be verified through the project's Gradle/GitHub Actions environment.
