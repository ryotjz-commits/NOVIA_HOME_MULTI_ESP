# NOVIA HOME UI – Blynk-inspired pass

This pass refreshes the home dashboard presentation while retaining NOVIA HOME branding and existing device-control behavior.

## Visual direction
- Widget-oriented dashboard inspired by the clarity and compactness of Blynk dashboards (not a direct copy).
- Compact dashboard summary with device/relay status chips.
- More consistent rounded device and relay cards, tighter spacing, and clearer active-state emphasis.
- Existing light/dark theme colors remain the source of truth.

## Behavior preserved
- Relay state and toggle callbacks are unchanged.
- Device edit/delete callbacks are unchanged.
- Existing Blynk/MQTT protocol, polling, and navigation destinations are unchanged.

## Verification
- Source-level review only in this environment; Android Gradle compilation and on-device layout testing remain required.
