# NOVIA HOME v2.2.11-rc3 — Adaptive Theme Studio

## Changes
- HEX color fields now show a live color swatch beside the editable HEX value.
- Theme color scheme derives readable Light/Dark neutral colors from the configured palette using luminance thresholds.
- Accent colors remain consistent between modes; text/background/surface neutrals are adapted when their source color belongs to the opposite luminance family.
- Secondary button foreground is selected for contrast.
- Existing theme preference keys, saved theme JSON fields, preset identifiers, typography, radius, spacing, and My Theme storage remain unchanged.
- Version: versionCode 27, versionName 2.2.11-rc3.

## Compatibility and validation
- No database schema or firmware changes.
- Existing saved themes remain readable because no persisted theme fields were removed or renamed.
- Source ZIP integrity checked after packaging.
- Full Android Gradle build and device testing have not been performed in this environment.
