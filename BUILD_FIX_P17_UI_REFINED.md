# Build Fix — P17 UI Refined

## Root cause
GitHub Actions failed during `:app:compileDebugKotlin` because the Kotlin extension `Modifier.size(...)` was used in two UI source files without importing `androidx.compose.foundation.layout.size`.

## Fix
Added the missing import to:
- `app/src/main/java/com/noviahome/multiesp/ui/broker/BrokerAccountCenterPanel.kt`
- `app/src/main/java/com/noviahome/multiesp/ui/component/UniversalComponentRenderer.kt`

No UI behavior or MQTT logic was changed. This directly addresses the three `Unresolved reference 'size'` compiler errors reported in the supplied CI log.

## Validation
- Confirmed both source files contain the required `androidx.compose.foundation.layout.size` import.
- Confirmed the reported `Modifier.size(...)` call sites remain unchanged.
- ZIP integrity checked with `unzip -t`.
- Android Gradle build was not run in this environment because neither Gradle nor Android SDK is installed. Re-run `gradle assembleDebug` in CI to verify the full build.
