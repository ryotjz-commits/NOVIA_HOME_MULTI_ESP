# Audit: Topic Group and Dashboard disappear after MQTT connect

## Root cause confirmed in source
`MqttManager` previously changed account status by calling `dao.saveAccount(account.copy(status = ...))`. The DAO implemented `saveAccount` with `@Insert(onConflict = REPLACE)`.

SQLite `REPLACE` is not an in-place update: it deletes the conflicting account row and inserts a new one. The `topic_groups.accountId -> accounts.id` foreign key uses `ON DELETE CASCADE`; deleting the account cascades to topic groups, then components, then panels. This exactly explains why data was present offline and disappeared immediately when connecting (CONNECTING status write).

## Fix applied
- Added `updateAccountStatus(accountId, status)` DAO query that updates only the status column.
- Replaced every MQTT lifecycle status write (CONNECTING, CONNECTED, ERROR, SUBSCRIBE_ERROR, DISCONNECTED) with the status-only UPDATE.
- Changed account save from `@Insert(REPLACE)` to Room `@Upsert`, preventing delete-and-reinsert behavior when an existing account is edited/saved.
- Kept foreign-key cascade behavior for intentional account deletion; this patch does not remove or weaken relational constraints.

## Expected result
Connecting/reconnecting/disconnecting a broker changes only `accounts.status`. Topic groups, components, and dashboard panels remain intact.

## Validation limits
ZIP integrity and source-level call-site checks were performed. A full Android/Gradle build and runtime test against the broker were not available in this environment; verify by installing the resulting APK and connecting once, then confirm groups and panels remain visible.
