package com.irregular.xenopowermeter.data.model

/**
 * Communication protocol definitions shared with the MCU firmware: the ADC
 * packet layout, the command/response set (calibration & range) and the
 * calibration payload model.
 */

data class UsbAdcPacket(
    val timestamp: Long,
    val samples: List<Sample>
) {
    data class Sample(
        val range: Int,
        val volAdc: Int,
        val curAdc: Int,
        val refAdc: Int
    )

    companion object {
        const val HEADER_0: Byte = 0xAA.toByte()
        const val HEADER_1: Byte = 0x55
        const val SAMPLES_PER_PACKET = 10
        const val BYTES_PER_SAMPLE = 7

        /**
         * Parses one packet starting at [offset]. Auto-ranging shortens chunks
         * on the firmware side, so the actual packet length is 11 + 7*dataCount,
         * not a fixed 81 bytes.
         */
        fun parse(data: ByteArray, offset: Int = 0): UsbAdcPacket? {
            if (data.size - offset < 11) return null
            if (data[offset] != HEADER_0 || data[offset + 1] != HEADER_1) return null

            val timestamp = java.nio.ByteBuffer.wrap(data, offset + 2, 8)
                .order(java.nio.ByteOrder.LITTLE_ENDIAN).long

            val dataCount = data[offset + 10].toInt() and 0xFF
            val samples = ArrayList<Sample>(dataCount)

            for (i in 0 until dataCount) {
                val off = offset + 11 + i * BYTES_PER_SAMPLE
                if (off + BYTES_PER_SAMPLE > data.size) break

                val range = data[off].toInt() and 0xFF
                val volAdc = readU16(data, off + 1)
                val curAdc = readU16(data, off + 3)
                val refAdc = readU16(data, off + 5)

                samples.add(Sample(range, volAdc, curAdc, refAdc))
            }

            return UsbAdcPacket(timestamp, samples)
        }

        private fun readU16(data: ByteArray, off: Int): Int =
            (data[off].toInt() and 0xFF) or ((data[off + 1].toInt() and 0xFF) shl 8)
    }
}

enum class RangeMode(val code: Int, val displayName: String) {
    AUTO(0, "Auto"),
    LOW(1, "Low (50\u03A9)"),
    MID(2, "Mid (0.5\u03A9)"),
    HIGH(3, "High (5m\u03A9)");

    companion object {
        fun fromCode(code: Int): RangeMode =
            entries.firstOrNull { it.code == code } ?: AUTO
    }
}

data class RangeStatus(
    val mode: RangeMode,
    val hardwareRange: RangeMode
)

enum class CmdType(val code: Int) {
    CAL_GET(0x10),
    RANGE_GET(0x11),
    RANGE_SET(0x12),
    CAL_SET(0x13),
    CAL_RESET(0x14),
    FW_UPDATE(0x15);

    companion object {
        fun fromCode(code: Int): CmdType? =
            entries.firstOrNull { it.code == code }
    }
}

data class CmdResponse(
    val status: Int,
    val payload: ByteArray
) {
    companion object {
        const val STATUS_OK = 0
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CmdResponse) return false
        return status == other.status && payload.contentEquals(other.payload)
    }

    override fun hashCode(): Int {
        return 31 * status + payload.contentHashCode()
    }
}

data class Calibration(
    val lowScaleMultiplier: Float = 1.0f,
    val lowOffsetUa: Float = 0.0f,
    val midScaleMultiplier: Float = 1.0f,
    val midOffsetUa: Float = 0.0f,
    val highScaleMultiplier: Float = 1.0f,
    val highOffsetUa: Float = 0.0f
) {
    companion object {
        // Sane-device bounds, not firmware-mirroring ones: the firmware
        // enforces its own tighter limits on CAL_SET, so anything outside
        // these wide bands means the payload is corrupt. A rejected payload
        // yields null and the caller keeps its previous calibration — the
        // alternative, applying NaN or an absurd multiplier, poisons every
        // current reading downstream.
        private const val SCALE_MIN = 0.1f
        private const val SCALE_MAX = 10f
        // ±100 mA — far above any legitimate offset (the firmware's own
        // ±32-code limit stays below 100 mA even on the high range).
        private const val OFFSET_LIMIT_UA = 100_000f

        fun fromByteArray(data: ByteArray): Calibration? {
            if (data.size < 24) return null
            val buf = java.nio.ByteBuffer.wrap(data)
                .order(java.nio.ByteOrder.LITTLE_ENDIAN)
            val lowScale = buf.float
            val lowOffset = buf.float
            val midScale = buf.float
            val midOffset = buf.float
            val highScale = buf.float
            val highOffset = buf.float
            val scalesValid = listOf(lowScale, midScale, highScale)
                .all { it.isFinite() && it in SCALE_MIN..SCALE_MAX }
            val offsetsValid = listOf(lowOffset, midOffset, highOffset)
                .all { it.isFinite() && kotlin.math.abs(it) <= OFFSET_LIMIT_UA }
            if (!scalesValid || !offsetsValid) return null
            return Calibration(
                lowScaleMultiplier = lowScale,
                lowOffsetUa = lowOffset,
                midScaleMultiplier = midScale,
                midOffsetUa = midOffset,
                highScaleMultiplier = highScale,
                highOffsetUa = highOffset
            )
        }

        val DEFAULT = Calibration()
    }
}
