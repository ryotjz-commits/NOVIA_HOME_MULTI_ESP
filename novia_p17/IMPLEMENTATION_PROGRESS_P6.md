# NOVIA HOME — P6 Implementation Progress

## Objective
Align the application with the approved component-centric Universal MQTT architecture:
- HOME is a broker-account center (option A), not a permanent device dashboard.
- MONITOR, JADWAL, TIMER, and ENERGI are dynamic views over one shared component registry.
- A component can appear in multiple views through capabilities.

## Implemented in P6

### 1. HOME: Broker Account Center
- Replaced the HOME content area with a list of configured MQTT broker accounts.
- Each account card displays host/port, TLS mode, connection state, workspace/dashboard count, and panel/binding count.
- Added a direct account action that opens the MQTT workspace/runtime dialog preselected to that account.
- Added an account-management entry point from HOME.
- Hid the legacy per-device tab row while HOME is selected.

### 2. Component capability model
- Added `ComponentCapability`: `control`, `monitor`, `schedule`, `timer`, `energy`.
- Added `ComponentCapabilityResolver` to resolve explicit capabilities from component `configJson`, with type-based defaults as fallback.
- Explicit capability arrays override inferred defaults.
- Added `SCHEDULE` and `TIMER` component types.
- No Room schema migration was required: capability metadata is persisted inside the existing `configJson` field.

### 3. Component Registry editor
- Added capability checkboxes to the manual component editor.
- Changing component type selects sensible default capabilities; users can then customize them.
- Registry list now shows the views/capabilities assigned to each component.
- Saving an explicit capability selection merges it into existing component JSON configuration without discarding other config keys.

### 4. Dynamic feature views
- Added `ComponentCapabilityPanel`.
- MONITOR filters components with `monitor` capability.
- JADWAL filters components with `schedule` capability.
- TIMER filters components with `timer` capability.
- ENERGI filters components with `energy` capability.
- Numeric/telemetry views reuse the universal component renderer and shared telemetry repository.
- Schedule and timer views render component-backed configuration metadata instead of the old hardcoded automation panel.

## Important architecture notes / remaining work

- P6 is a foundation and UI routing migration, not the completion of schedule/timer execution engines.
- Schedule and timer cards currently display configuration metadata. A durable scheduler/worker, timezone and recurrence model, reboot recovery, command execution, and execution history still need to be implemented.
- The current database still has `EspDeviceEntity` without a `brokerAccountId` foreign key. A proper broker-to-device ownership model and migration are required before every device can be browsed in its broker workspace without relying on legacy device selection.
- The selected broker opens the existing MQTT runtime/workspace dialog. A full broker-scoped device/component workspace is the next integration step.
- Legacy local ESP support remains in the codebase; the new views use the component registry where data is configured. More migration is needed before all old feature paths can be retired.

## Validation
- Source structure and ZIP archive integrity are checked.
- Full Android Gradle build and device/broker integration tests were not run because Gradle/Android SDK are unavailable in this environment.
- No APK build success is claimed.
