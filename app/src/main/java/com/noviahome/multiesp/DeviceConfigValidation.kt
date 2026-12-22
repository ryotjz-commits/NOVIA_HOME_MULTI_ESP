package com.noviahome.multiesp

/** Shared validation for relay-to-Blynk datastream mappings. */
object DeviceConfigValidation {
    private val virtualPinPattern = Regex("(?i)^v(\\d+)$")

    /** Validates relay pins without assuming every multi-ESP device uses N2's automation map. */
    fun relayPinError(rawPins: String, relayCount: Int): String? {
        if (relayCount !in 1..32) return "Jumlah relay harus 1–32."
        val pins = rawPins.split(',').map(String::trim)
        if (pins.size != relayCount || pins.any(String::isBlank)) {
            return "Jumlah Virtual Pin harus tepat $relayCount, satu pin untuk setiap relay."
        }

        val numbers = pins.map { pin ->
            relayPinNumber(pin)
                ?: return "Format Virtual Pin tidak valid. Gunakan V0,V1,V2 dan seterusnya."
        }
        if (numbers.toSet().size != numbers.size) {
            return "Virtual Pin tidak boleh duplikat. Setiap relay harus memakai pin berbeda."
        }
        return null
    }

    fun relayPinNumber(pin: String): Int? =
        virtualPinPattern.matchEntire(pin.trim())?.groupValues?.getOrNull(1)?.toIntOrNull()

    fun isValidRelayPin(pin: String): Boolean = relayPinNumber(pin) != null

    /** N2 timer/schedule occupies V4..V23; disable automation if a relay uses any of them. */
    fun hasN2AutomationPinConflict(rawPins: String, relayCount: Int): Boolean =
        rawPins.split(',').take(relayCount.coerceAtLeast(0)).any { pin ->
            relayPinNumber(pin)?.let { it in 4..23 } == true
        }
}
