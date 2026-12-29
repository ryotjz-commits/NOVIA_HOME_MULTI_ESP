# NOVIA HOME Universal Configuration — Schema v1

P15 adds a preview-first JSON import flow. The importer creates new broker accounts, devices, and components. It does not overwrite or merge existing records. If a broker endpoint already exists, preview/apply rejects the import so the user can resolve the conflict explicitly.

## Root format

```json
{
  "schema": "novia-home-universal",
  "version": 1,
  "brokers": [
    {
      "key": "home",
      "name": "Home Broker",
      "host": "mqtt.example.net",
      "port": 8883,
      "username": "novia",
      "clientId": "novia-home-01",
      "tls": true
    }
  ],
  "devices": [
    {
      "key": "esp-living-room",
      "brokerKey": "home",
      "deviceId": "esp32-living-room",
      "name": "Living Room",
      "location": "Living Room",
      "relayCount": 2,
      "components": [
        {
          "key": "temperature",
          "type": "TEMPERATURE",
          "name": "Temperature",
          "unit": "°C",
          "enabled": true,
          "writable": false,
          "capabilities": ["monitor"],
          "config": {
            "mqtt": {
              "subscribeTopic": "home/living/temperature/state",
              "valuePath": "value",
              "subscribeQos": 1
            }
          }
        },
        {
          "key": "light",
          "type": "SWITCH",
          "name": "Main Light",
          "enabled": true,
          "writable": true,
          "capabilities": ["control", "schedule", "timer"],
          "config": {
            "mqtt": {
              "publishTopic": "home/living/light/set",
              "payloadFormat": "JSON",
              "payloadTemplate": "{\"state\":\"{{value}}\",\"commandId\":\"{{commandId}}\"}",
              "qos": 1,
              "retained": false,
              "ackTopic": "home/living/light/ack",
              "ackTimeoutMs": 8000
            }
          }
        }
      ]
    }
  ]
}
```

## Rules

- `schema` must equal `novia-home-universal`; `version` must equal `1`.
- `brokers` and `devices` are arrays. Every device references a broker by `brokerKey`.
- Broker keys, device keys, and component keys must be unique in their respective scope.
- MQTT broker endpoint duplicates in the file or an already configured endpoint are rejected.
- A device's `deviceId` must be unique within its broker.
- Component type must match a known `ComponentType`; capability names must be one of `control`, `monitor`, `schedule`, `timer`, or `energy`.
- Component `config` must be a JSON object. MQTT topics and QoS are checked using the component binding validator.
- `password` and `passwordEncrypted` are prohibited anywhere in the document. Imported broker accounts have an empty credential field and require the user to configure credentials separately.
- Import is additive only. Existing records are never silently overwritten. Room transaction rollback prevents partial application if any database constraint fails.
- Unknown optional fields are ignored for forward-compatible parsing, but unsupported schema versions are rejected.
