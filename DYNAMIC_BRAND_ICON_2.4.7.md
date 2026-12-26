# N2 HOME — Dynamic Brand Icon 2.4.7

- Adds four built-in icon presets: Home, Hub, Energi, and Shield.
- The selected icon is shared by the dashboard header, navigation drawer, and Android launcher icon.
- The selected icon is stored in `SharedPreferences` (`novia_brand/brand_icon`).
- Android launcher icon switching uses manifest `activity-alias` components; the selected alias is restored at app startup.
- No firmware, MQTT topic, relay, timer, schedule, Room database, or widget communication changes are included.

Note: Some Android launchers cache app icons. After changing the icon, it may take a short time for the home-screen icon to refresh.
