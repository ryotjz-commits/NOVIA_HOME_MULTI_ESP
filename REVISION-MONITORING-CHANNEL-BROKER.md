# N2 IOT UI Revision — Channel & Monitoring

## Changes
- Dashboard component cards show CH1–CH4 when the component's configured payload JSON contains a valid `channel` value (1..4).
- Monitoring tab now includes broker account name, host/port, username, client ID, TLS/WebSocket settings and connection status.
- Monitoring component cards show channel, publish/subscribe topics, MQTT data status and type-specific relay/timer/schedule details.
- GPIO is intentionally not displayed in this revision.
- No Room entity/schema migration was introduced.

## Notes
- Channel metadata is derived from the component's existing JSON payload configuration; components without a `channel` field do not display a channel label.
- Broker password is intentionally never displayed.
- Build was not run in this environment because Gradle and Android SDK are unavailable. Source archive integrity and targeted source edits were checked.
