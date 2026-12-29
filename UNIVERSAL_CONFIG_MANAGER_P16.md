# Universal Configuration Manager — P16

## Canonical JSON contract

P16 uses the exact versioned schema parsed by `UniversalConfigurationImporter`:

```json
{
  "schema": "novia-home-universal",
  "version": 1,
  "exportedAt": 1798590000000,
  "brokers": [
    {
      "key": "broker_1",
      "name": "Home MQTT",
      "host": "broker.example.net",
      "port": 8883,
      "username": "device-user",
      "clientId": "novia-home",
      "tls": true
    }
  ],
  "devices": [
    {
      "key": "device_12",
      "brokerKey": "broker_1",
      "deviceId": "esp-kitchen-01",
      "name": "Kitchen Controller",
      "location": "Kitchen",
      "relayCount": 2,
      "components": [
        {
          "key": "temperature",
          "type": "TEMPERATURE",
          "name": "Temperature",
          "unit": "°C",
          "writable": false,
          "enabled": true,
          "minValue": null,
          "maxValue": null,
          "channelIndex": null,
          "sortOrder": 0,
          "config": {
            "capabilities": ["monitor"],
            "mqtt": {
              "subscribeTopic": "kitchen/temperature/state",
              "valuePath": "value"
            }
          }
        }
      ]
    }
  ]
}
```

The snippet is illustrative. Actual export values are read from the selected broker's records.

## Security and scope

- Broker password and encrypted password fields are never exported.
- Component config is recursively scrubbed of `password`, `passwordEncrypted`, `secret`, `token`, `accessToken`, and `apiKey` keys.
- Telemetry and event history are excluded.
- Export is limited to one broker and its owned devices/components.
- Import rejects credential fields and validates schema version and broker endpoint conflicts.
- Broker credentials must be configured manually after import.

## UI operations

- Import uses Android's document picker and then the existing P15 validation/preview/explicit-apply flow.
- Export uses Android's create-document picker and writes the generated JSON to the chosen location.
- Manual JSON paste remains available in the import dialog.
