# NOVIA HOME — Implementation Progress P12

## Focus
Universal MQTT Runtime Integration & Lifecycle: make component-owned MQTT bindings participate in live subscription reconciliation, broker lifecycle cleanup, and reconnect recovery.

## Implemented

1. **Live Component Registry observation**
   - Added `DeviceComponentDao.observeAll()` as a Room `Flow`.
   - `MainActivity` now collects the full component registry and includes it in the MQTT lifecycle effect dependencies.
   - Adding, editing, disabling, deleting, or changing the MQTT config of a component now causes the broker's desired subscriptions to be recalculated without requiring a dashboard edit.

2. **Strict broker ownership when building bindings**
   - The lifecycle coordinator first resolves device IDs owned by each broker account.
   - Only enabled components on those devices are converted into inbound MQTT bindings.
   - Existing repository-level ownership validation remains the final persistence guard.

3. **Subscription QoS**
   - Component inbound bindings read `subscribeQos` (falling back to `qos`, then 0).
   - Values are validated to 0–2.
   - Synthetic component panels carry `subscribeQos` in their decoder config.
   - Runtime deduplicates topic subscriptions and selects the highest configured QoS among bindings sharing a topic.

4. **Per-broker subscription reconciliation serialization**
   - Added per-account synchronization locks.
   - Desired topic changes and reconnect subscription restoration use the same account lock.
   - Broker sessions remain isolated; a slow or failed broker operation does not use a global subscription lock.
   - Unsubscribe and subscribe failures are reflected in that broker's connection status.

5. **Deleted broker account cleanup**
   - Added `removeAccountsExcept()`.
   - The lifecycle coordinator removes sessions and in-memory bindings for broker accounts no longer present in the account registry.
   - Cleanup clears stale messages, decoded values, pending acknowledgements, desired subscriptions, and active subscription state through `removeAccount()`.

6. **Connect path consistency**
   - Initial `connect(account, panels)` now initializes subscription QoS metadata as well as desired topics and panel bindings.
   - Automatic reconnect continues to restore the latest desired topic set.

## Compatibility

- No Room schema change; only a DAO read query was added.
- Existing legacy dashboard panels continue to use the same MQTT runtime and decoder.
- Component subscriptions and dashboard subscriptions share the broker's topic set; duplicate topic subscriptions are deduplicated.
- No broker account is automatically connected merely because it exists. Existing explicit connection workflow remains in control.

## Verification

- Source-level checks performed on the changed Kotlin files.
- Confirmed old subscription reconciliation function references were replaced by the per-account locked implementation.
- ZIP integrity checked with `unzip -t`.
- Android Gradle build and live broker integration tests were not run in this environment; no Gradle wrapper or Android SDK is available here.

## Remaining work

- Add automated tests using a fake MQTT transport for subscribe/unsubscribe/reconnect and multi-broker isolation.
- Consider per-topic inbound decoder optimization for overlapping wildcard filters.
- Add runtime diagnostics UI for subscription state and rejected telemetry.
- Verify behavior against real MQTT brokers and Android lifecycle/background restrictions.
