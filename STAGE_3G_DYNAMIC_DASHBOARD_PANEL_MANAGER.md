# Stage 3G — Dynamic Dashboard & Panel Manager

## Implemented
- Added a Dynamic Dashboard & Panels entry in the navigation drawer.
- Lists dashboards grouped with their owning broker account.
- Allows selecting a dashboard and viewing only panels belonging to that dashboard.
- Adds, edits, and deletes panel definitions.
- Supports the initial panel catalog: Button, Switch, Slider, Text Input, Text Output, Node Status, Combo Box, Radio Buttons, LED Indicator, Multi-State Indicator, Progress, Gauge, Color Picker, Date & Time Picker, and Line Graph.
- Each panel stores independent Publish Topic, Subscribe Topic, ON/value payload, OFF payload, payload format, and JSON parser/display configuration.
- Added an all-panels DAO Flow; no Room schema change was needed (database remains version 6).
- Existing broker account, dashboard, relay, MQTT legacy, timer, schedule, and AP fallback code paths were not intentionally changed.

## Scope / not yet implemented
- This stage manages panel configuration only. It does not yet establish runtime MQTT connections for each broker account, subscribe/publish panel messages, parse incoming payloads, or render live panel widgets on a dashboard screen.
- Those are subsequent stages: Universal MQTT Runtime, Payload/State Parser, and Dynamic Panel Renderer.
- Build was not run in this environment because Gradle is unavailable. Validate with the project's GitHub Actions workflow.

## Suggested tests
1. Open Dynamic Dashboard & Panels.
2. Select Dashboard Utama under broker A; add a Switch with publish and subscribe topics.
3. Add a Gauge panel with a different subscribe topic.
4. Create/select a dashboard under broker B and confirm broker A's panels do not appear there.
5. Edit a panel, save, close/reopen the manager, and confirm values persist.
6. Delete a panel and confirm only the selected panel is removed.
