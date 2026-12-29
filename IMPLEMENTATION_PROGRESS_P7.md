# NOVIA HOME — P7 Implementation Progress

## Objective
Implement the next approved architecture step: broker-account ownership for devices and a broker-scoped workspace. HOME remains the broker account center; selecting an account opens its workspace rather than opening the legacy MQTT runtime dialog directly.

## Implemented

### 1. Additive Room schema migration 6 -> 7
- Added nullable `EspDeviceEntity.brokerAccountId`.
- Added an index on `esp_devices.brokerAccountId`.
- Added `MIGRATION_6_7`; existing devices remain valid and are deliberately left unassigned (`NULL`).
- Bumped Room database version from 6 to 7.
- Registered the migration without destructive fallback.

### 2. Broker ownership DAO operations
- Observe devices owned by one broker account.
- Observe legacy/unassigned devices.
- Assign an unassigned device to a broker.
- Clear ownership when a broker account is deleted, preserving the device record rather than deleting user data.

### 3. Broker Workspace UI
- Added `BrokerWorkspaceDialog`.
- Displays devices owned by the selected account.
- Displays unassigned legacy devices and provides an explicit attach action.
- Device selection opens its existing component view.
- MQTT connection/topic configuration remains available as a secondary action from within the workspace.

### 4. HOME routing
- Selecting a broker card now opens the broker workspace.
- It no longer opens the MQTT runtime dialog immediately.
- Deleting a broker disconnects/removes its runtime and detaches devices safely before deleting the account.

## Data model principle
`brokerAccountId` is nullable to preserve old local/legacy devices and to avoid guessing which broker owns them. Users explicitly attach those devices to a broker. Device components and telemetry remain associated through `deviceDbId`, so their ownership follows the device.

## Remaining work
- New device creation/editor should allow choosing a broker account directly; currently new and legacy devices can remain unassigned until attached from the workspace.
- The broker workspace currently uses a dialog rather than a full navigation destination.
- Component lists in the workspace can be expanded with per-device component counts and capability summaries.
- Dashboard/topic bindings should be migrated to first-class device/topic-binding entities in a later schema step; current dashboard panel configuration remains compatible.
- Full MQTT runtime lifecycle, schedule/timer execution engines, and full import/export remain separate milestones.

## Validation
- Reviewed entity/DAO references and Room migration registration statically.
- Verified migration is additive and does not drop or rewrite existing device/component/telemetry data.
- ZIP archive integrity checked after packaging.
- Android Gradle build and instrumentation/device tests were not run because no Gradle executable or Gradle wrapper is present in this environment. No APK build success is claimed.
