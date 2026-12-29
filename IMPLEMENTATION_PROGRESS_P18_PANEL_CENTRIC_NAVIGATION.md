# P18 — Panel-Centric Navigation

## Implemented in this source revision
- Replaced bottom navigation destinations HOME / MONITOR / JADWAL / TIMER / ENERGI with HOME / MONITOR / PANEL / PENGATURAN.
- HOME continues to use the Broker Account Center.
- MONITOR now renders the shared component registry through the MONITOR capability view.
- PANEL now hosts the component manager and universal component renderer in one workspace.
- Added Card / List presentation selection for the PANEL and persisted that preference in `novia_panel_ui` SharedPreferences.
- PANEL component writes continue through the existing MQTT command dispatcher and local communication fallback; no second MQTT runtime was introduced.
- PENGATURAN now exposes working entry points for theme, brand identity, broker accounts, MQTT runtime, and activity history.
- Removed the old schedule, timer, and energy bottom-navigation destinations. Their component capabilities and data models are not deleted.

## Scope / limitations
- The PANEL currently operates on the selected device, consistent with the existing device-scoped component registry. Multi-device aggregation is not added in this revision.
- Icon assignment is still the existing component-type icon mapping. Per-component custom icon editing is not yet added; the existing registry editor remains the place for component metadata.
- Build was not run in this environment because neither a Gradle executable nor a Gradle wrapper is present in the supplied project. Source/archive integrity is checked separately; this is not a build-success claim.
