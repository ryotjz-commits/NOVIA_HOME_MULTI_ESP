# NOVIA HOME — Implementation Progress P5

## Fokus
Application-level MQTT acknowledgement dan lifecycle runtime.

## Perubahan

### 1. Acknowledgement perangkat
- `UniversalMqttRuntime` menyediakan `publishAwaitingAck(...)`.
- Perintah mendaftarkan `commandId` sebelum publish untuk menghindari race saat balasan cepat.
- Runtime subscribe sementara ke `ackTopic` bila topic belum termasuk subscription panel.
- Balasan dicocokkan berdasarkan account, topic, dan salah satu dari `ackExpected` (payload persis) atau JSON `commandId`.
- Timeout dapat dikonfigurasi 500–120000 ms; default dispatcher 8000 ms.
- State acknowledgement tersedia melalui `acknowledgements` StateFlow: `WAITING_ACK`, `ACKNOWLEDGED`, `TIMEOUT`, atau `FAILED`.
- MQTT delivery completion tidak disamakan dengan acknowledgement eksekusi perangkat.

### 2. Kontrak binding command
Tambahan field opsional pada setiap item `commands` di `configJson`:

```json
{
  "componentKey": "lamp",
  "publishTopic": "home/lamp/set",
  "payloadTemplate": "{\"commandId\":\"{{commandId}}\",\"value\":{{valueJson}}}",
  "ackTopic": "home/lamp/ack",
  "ackTimeoutMs": 8000,
  "qos": 1,
  "retained": false
}
```

Perangkat perlu mengembalikan `commandId` yang sama pada payload JSON acknowledgement, misalnya `{"commandId":"...","status":"ok"}`. Alternatif sederhana adalah mengatur `ackExpected` untuk mencocokkan payload balasan secara persis. Jika `ackTopic` tidak diisi, perilaku tetap publish-only seperti sebelumnya.

### 3. Lifecycle runtime
- Runtime memiliki `close()` idempotent untuk menutup client MQTT, menyelesaikan pending acknowledgement dengan kegagalan, dan membatalkan scope internal.
- `MainActivity` memasang `DisposableEffect` agar runtime ditutup saat pemilik komposisi dilepas.
- Runtime tetap diingat pada tingkat `NoviaApp`, bukan dibuat ulang oleh setiap panel/dashboard.

## Batasan dan verifikasi
- Pemeriksaan struktur dan perubahan sumber dilakukan.
- Build Android penuh, unit test, dan uji broker/perangkat nyata belum dijalankan karena Gradle wrapper/Gradle dan Android SDK tidak tersedia pada lingkungan pengerjaan.
- Acknowledgement adalah kontrak aplikasi di atas MQTT. QoS PUBACK/PUBCOMP hanya mengonfirmasi penerimaan protokol MQTT, bukan keberhasilan aksi perangkat.
- Jika `ackTopic` tidak dikonfigurasi, tidak ada jaminan perangkat sudah mengeksekusi perintah.
