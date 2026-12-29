# NOVIA HOME — P8 Implementation Progress

## Focus
Broker-scoped Device & Component Workspace: the broker workspace now reads its component inventory from the shared Component Registry, scoped through device ownership.

## Changes
- Added `DeviceComponentDao.observeForBroker(accountId)` using an INNER JOIN from `device_components` to `esp_devices` and filtering by `brokerAccountId`.
- Added `countEnabledForBroker(accountId)` and repository wrappers.
- MainActivity observes the selected broker's component stream and passes it into BrokerWorkspaceDialog.
- BrokerWorkspaceDialog now shows active component totals, capability counts (control/monitor/schedule/timer/energy), and active component count per device.
- Existing device-level component editor and capability views remain based on the same registry.
- No database columns or tables were added; this is a query/UI-only change and does not require a Room schema migration.

## Important scope notes
- Broker workspace remains implemented as a dialog at this stage; converting it into a full navigation destination is still pending.
- Schedule and timer are still component definitions/views; execution engines and restart-safe scheduling are not claimed complete.
- Device ownership is represented by nullable `brokerAccountId`; legacy/unassigned devices remain unassigned until explicitly linked.

## Validation
- Source-level inspection and patch consistency checks performed.
- ZIP integrity checked with `unzip -t`.
- Android Gradle build and runtime tests were not run because Gradle/Android SDK are unavailable in this environment.
