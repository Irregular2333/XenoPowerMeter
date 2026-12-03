package com.irregular.xenopowermeter.data.model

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
