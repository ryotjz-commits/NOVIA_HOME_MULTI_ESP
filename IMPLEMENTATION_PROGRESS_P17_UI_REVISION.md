# NOVIA HOME — P17 UI Revision

## Scope
This is a focused UI refinement on top of the supplied P17 source. It does not advance the P18 configuration engine work.

## Changes
1. Removed the standalone `Tambah Perangkat ESP` item from the navigation drawer. Existing device management code and data models are retained; only this redundant top-level entry point is removed.
2. Added a shared `PanelTypeIcon` mapping for all 15 dynamic MQTT panel types:
   - BUTTON → touch action
   - SWITCH → toggle
   - SLIDER → tune/adjust
   - TEXT_INPUT / TEXT_OUTPUT → text icons
   - NODE_STATUS → Wi-Fi status
   - COMBO_BOX / RADIO_BUTTONS → selection icons
   - LED_INDICATOR → light
   - MULTI_STATE_INDICATOR → carousel/state icon
   - PROGRESS / GAUGE → progress and speedometer
   - COLOR_PICKER → palette
   - DATETIME_PICKER → event/calendar
   - LINE_GRAPH → chart
3. Displayed the mapped icon in the panel-type dropdown, selected-type button, saved panel list, and MQTT runtime panel cards.

## Compatibility and safety
- No database schema changes.
- No MQTT topic, payload, broker, or runtime behavior changes.
- Existing panel records remain compatible because icons are derived from `panelType` and are not persisted.
- Existing device editor implementation remains in source; only the drawer shortcut is removed.

## Verification
- Source-level checks confirm the old drawer label/action is absent.
- All 15 panel type identifiers have explicit icon mappings.
- ZIP integrity checked with `unzip -t`.
- Android Gradle build/emulator verification was not performed in this environment.
