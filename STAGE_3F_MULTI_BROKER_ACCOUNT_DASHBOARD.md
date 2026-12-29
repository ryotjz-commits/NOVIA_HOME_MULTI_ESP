# Stage 3F — Multi-Broker Account & Dashboard Foundation

## Implemented
- Added Room v5→v6 migration without modifying or deleting existing device, relay, component, telemetry, timer, schedule, or MQTT data.
- Added `mqtt_broker_accounts` with broker name, host, port, username, encrypted password, client ID, TLS flag, and creation time.
- Added `mqtt_dashboards`, linked to one broker account.
- Added `mqtt_dashboard_panels`, linked to one dashboard. Each panel has its own type, name, publish topic, subscribe topic, ON/OFF payload, payload format, JSON config, and order.
- Added MQTT Broker & Dashboard manager in the navigation drawer.
- Adding a broker creates its own `Dashboard Utama` automatically.
- Users can create additional dashboards for each broker.
- Broker passwords are encrypted with the existing Android Keystore AES-GCM `SecureStorage` before Room persistence.
- Deleting a broker removes its dashboard and panel records first.

## Important scope boundary
This stage establishes isolated account/dashboard/panel storage and the account manager UI. It does **not** yet connect these new broker-account records to the existing MQTT runtime, and it does not yet render or edit panel widgets. Those are Stage 3G/3H work. Existing ESP device MQTT connection and legacy N2 IOT controls remain on their existing code path.

## Migration
Database version: 5 → 6. Migration creates only the three new tables and their indexes. Existing tables and rows are untouched.

## Verification
Archive integrity and source-level consistency checks are performed before delivery. Run GitHub Actions `gradle assembleDebug` to validate Kotlin/Room compilation on the project's configured Android toolchain.
