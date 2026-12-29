# NOVIA HOME — Independent Component Workspace UI/UX

## Scope
This UI/UX refinement continues from P17 UI REFINED FIX1. P18 configuration migration/merge work remains deferred.

## Implemented
- Component cards are now entry points to a focused component control page.
- The focused page separates daily interaction from Component Registry configuration.
- The focused page displays component identity, type/key, writable state, channel mapping, latest telemetry value and update time.
- SWITCH components use a larger dedicated switch control and show ON/OFF from the latest telemetry value.
- Component capability views offer Grid and List presentation when switch components are present.
- Existing MQTT write callback is reused; no second MQTT command path or component data store was introduced.

## Architecture
Broker Workspace → Device → shared Component Registry → Component Card → Component Control Workspace → existing onWrite callback → existing MQTT/communication dispatcher.

## Important behavior and limitations
- The switch display reflects reported telemetry; it does not optimistically claim that a command succeeded.
- The current callback signature returns Unit, so this UI layer cannot show authoritative per-command success/failure or a pending state. Existing MainActivity dispatch continues to surface failures through its existing toast path.
- Channel mapping is displayed as metadata; actual hardware routing remains governed by the existing component/MQTT binding implementation.
- Grid/List is a presentation choice over the same component collection, not a separate registry.
- No Room schema, broker isolation, MQTT topic, payload, or command-dispatch behavior was changed.

## Validation
Static source checks and ZIP integrity checks were performed. Android Gradle compilation and device interaction tests must still be run in the user's CI/Android build environment.
