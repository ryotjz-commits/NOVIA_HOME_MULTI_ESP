# N2 IOT – Settings maintenance revision (Phase 1)

Based on the tested Channel/Broker Monitoring source ZIP.

## Implemented
- Topic Group management section in Settings.
- Delete Topic Group confirmation dialog.
- Safe delete guard: a Topic Group still referenced by components cannot be deleted; the UI reports the number/need to move or delete components first. This prevents Room foreign-key cascade from silently removing components and panels.
- Theme mode choices: System, Light, Dark.
- Accent color choices: Cyan, Lime, Magenta, Orange, Purple, Blue, Red; accent is now applied to Material 3 color scheme.
- Maintenance actions: clear MQTT logs, reset dashboard panel layout (components remain), reset all local app data with confirmation.
- Existing JSON backup/restore retained.

## Not yet implemented in this phase
- TIMER editor simplification with per-component channel and duration picker at runtime.
- Clone Panel action.
- Reworking panel edit dialog.
These require a separate focused UI patch and regression testing; they are not claimed as completed here.

## Safety notes
- Reset all local data affects only the Android app database; it does not send delete commands to EMQX or ESP32.
- Export a backup before reset/restore operations.
- No database schema migration was introduced.
