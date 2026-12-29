# P11 — Universal Component MQTT Binding

## Tujuan
P11 menambahkan kontrak MQTT yang dimiliki langsung oleh setiap `DeviceComponentEntity`. Dashboard/panel MQTT lama tetap didukung sebagai jalur kompatibilitas; bukan lagi satu-satunya tempat mendefinisikan topic.

## Kontrak konfigurasi
Letakkan objek `mqtt` di dalam `DeviceComponentEntity.configJson`:

```json
{
  "capabilities": ["control", "monitor"],
  "mqtt": {
    "subscribeTopic": "site/room1/temperature/state",
    "publishTopic": "site/room1/temperature/set",
    "valuePath": "value",
    "unit": "°C",
    "payloadFormat": "JSON",
    "payloadTemplate": "{\"value\":{{value}},\"commandId\":\"{{commandId}}\"}",
    "qos": 1,
    "retained": false,
    "ackTopic": "site/room1/temperature/ack",
    "ackExpected": "",
    "ackTimeoutMs": 8000
  }
}
```

Fields:
- `subscribeTopic`: MQTT topic filter untuk telemetry/state. Wildcard `+` dan `#` mengikuti aturan MQTT.
- `publishTopic`: topic perintah; wildcard dilarang.
- `valuePath`: jalur properti bertitik untuk payload JSON, misalnya `data.temperature`.
- `unit`: unit fallback bila payload tidak menyertakan unit.
- `payloadFormat`: `JSON`, `NUMBER`, `NUMERIC`, `BOOLEAN`, `TEXT`, atau `RAW`.
- `payloadTemplate`: opsional; token `{{value}}`, `{{valueJson}}`, `{{componentKey}}`, `{{timestamp}}`, `{{commandId}}`.
- `payloadOn` / `payloadOff`: payload literal opsional untuk kontrol biner.
- `qos`, `retained`, `ackTopic`, `ackExpected`, `ackTimeoutMs`: pengaturan publish/ack.

## Implementasi
1. `ComponentMqttBinding` membaca dan memvalidasi kontrak binding komponen.
2. `MainActivity` menggabungkan panel lama dan subscription komponen milik broker yang sama ketika menyinkronkan subscription runtime.
3. Subscription komponen dikonversi menjadi envelope decoder internal; tidak dibuat row panel permanen di database.
4. `UniversalMqttTopicBindingResolver` mengunci target component key untuk subscription komponen.
5. `ComponentRepository.recordMqttValue(accountId, deviceDbId, ...)` memverifikasi kepemilikan perangkat sebelum telemetry disimpan.
6. `UniversalMqttCommandDispatcher.dispatchComponentBinding` mengirim perintah memakai konfigurasi komponen, termasuk QoS/retained dan optional acknowledgement.
7. Jalur panel/dashboard lama masih tersedia sebagai fallback.

## Isolasi dan keamanan data
- Component subscriptions dibuat hanya dari perangkat dengan `brokerAccountId` yang sama dengan account session.
- Pipeline memeriksa ulang kepemilikan perangkat sebelum menyimpan telemetry.
- Publish dilakukan melalui runtime session berdasarkan account ID pemilik perangkat.
- Binding komponen tidak mengubah konfigurasi atau data komponen milik broker lain.

## Batasan P11
- Editor JSON P10 tetap menjadi UI untuk mengisi objek `mqtt`; P11 belum menyediakan form visual khusus untuk semua field binding.
- Subscription QoS default tetap dikelola runtime existing; field QoS P11 berlaku pada publish command. QoS subscribe per komponen belum diatur secara individual.
- Decoder mendukung JSON object/array dan scalar sesuai decoder existing; belum ada plugin codec eksternal atau schema registry.
- Binding `ackExpected` saat ini dicocokkan dengan payload acknowledgement sesuai mekanisme runtime existing.
- Tidak ada migrasi Room karena binding disimpan dalam `configJson` yang sudah ada.
- Build Android/instrumentation test belum dapat dijalankan di lingkungan ini karena Gradle wrapper/Gradle dan Android SDK tidak tersedia. Pemeriksaan yang dilakukan: inspeksi source, pemeriksaan perubahan statis, dan integritas ZIP.
