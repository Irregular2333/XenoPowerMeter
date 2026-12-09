package com.irregular.xenopowermeter.data.usb

import com.irregular.xenopowermeter.data.converter.DataConverter
import com.irregular.xenopowermeter.data.model.Calibration
import com.irregular.xenopowermeter.data.model.CmdResponse
import com.irregular.xenopowermeter.data.model.CmdType
import com.irregular.xenopowermeter.data.model.UsbAdcPacket
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import java.util.concurrent.atomic.AtomicLong

/**
 * The USB stream pipeline's byte-level stage: the demuxer splitting the CDC
 * stream, its CRC16 checksum and the sample parser that converts packets to
 * physical values. One file because they form the single read-path chain.
 */

/**
 * CRC16-CCITT-FALSE (poly 0x1021, init 0xFFFF, MSB first).
 * Must stay identical to CmdStrategy_Crc16 in User/user_CmdStrategy.c, where
 * the covered range is offset 2, length 6 + payloadLen (header minus magic,
 * plus payload, excluding the CRC field itself).
 */
object Crc16 {

    fun ccittFalse(data: ByteArray, offset: Int, length: Int): Int {
        var crc = 0xFFFF
        for (i in offset until offset + length) {
            crc = crc xor ((data[i].toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if (crc and 0x8000 != 0) (crc shl 1) xor 0x1021 else crc shl 1
                crc = crc and 0xFFFF
            }
        }
        return crc
    }
}

/**
 * Splits the single CDC byte stream into ADC data packets (0xAA 0x55) and
 * command response frames (0xA5 0x5A). The firmware interleaves both on one
 * endpoint and never pauses the sample stream, so every byte must pass
 * through here exactly once — reading the port from two places at once
 * tears frames apart.
 *
 * ADC packets carry no CRC; auto-ranging can shorten a chunk, so the length
 * is taken from dataCount (11 + 7*dataCount) instead of assumed constant.
 * Response frames are CRC16 protected; a failed CRC only advances one byte
 * so the scanner resynchronizes on the next frame boundary.
 *
 * Not thread-safe: feed() must be called from a single thread (the USB read
 * loop).
 */
class FrameDemuxer(
    private val onAdcPacket: (UsbAdcPacket) -> Unit,
    private val onResponse: (requestType: CmdType, sequence: Int, response: CmdResponse) -> Unit
) {

    private var buffer = ByteArray(1024)
    private var length = 0

    fun feed(data: ByteArray) {
        ensureCapacity(length + data.size)
        System.arraycopy(data, 0, buffer, length, data.size)
        length += data.size

        var pos = 0
        scan@ while (length - pos >= 2) {
            when {
                buffer[pos] == CMD_HEADER_0 && buffer[pos + 1] == CMD_HEADER_1 -> {
                    if (length - pos < CMD_HEADER_SIZE) break@scan

                    val version = buffer[pos + 2].toInt() and 0xFF
                    val typeCode = buffer[pos + 3].toInt() and 0xFF
                    val payloadLen = readU16(pos + 6)
                    val type = CmdType.fromCode(typeCode and 0x7F)

                    if (version != PROTOCOL_VERSION || (typeCode and 0x80) == 0 ||
                        type == null || payloadLen !in 1..MAX_RESPONSE_PAYLOAD
                    ) {
                        pos++
                        continue@scan
                    }

                    val frameLen = CMD_HEADER_SIZE + payloadLen + CMD_CRC_SIZE
                    if (length - pos < frameLen) break@scan

                    val expectedCrc = readU16(pos + frameLen - CMD_CRC_SIZE)
                    val actualCrc = Crc16.ccittFalse(buffer, pos + 2, CMD_HEADER_SIZE - 2 + payloadLen)
                    if (expectedCrc != actualCrc) {
                        pos++
                        continue@scan
                    }

                    val payloadStart = pos + CMD_HEADER_SIZE
                    val status = buffer[payloadStart].toInt() and 0xFF
                    val payload = if (payloadLen > 1) {
                        buffer.copyOfRange(payloadStart + 1, payloadStart + payloadLen)
                    } else {
                        ByteArray(0)
                    }
                    onResponse(type, readU16(pos + 4), CmdResponse(status, payload))
                    pos += frameLen
                }

                buffer[pos] == UsbAdcPacket.HEADER_0 && buffer[pos + 1] == UsbAdcPacket.HEADER_1 -> {
                    if (length - pos < ADC_HEADER_SIZE) break@scan

                    val dataCount = buffer[pos + 10].toInt() and 0xFF
                    if (dataCount > UsbAdcPacket.SAMPLES_PER_PACKET) {
                        pos++
                        continue@scan
                    }

                    val packetLen = ADC_HEADER_SIZE + dataCount * UsbAdcPacket.BYTES_PER_SAMPLE
                    if (length - pos < packetLen) break@scan

                    UsbAdcPacket.parse(buffer, pos)?.let(onAdcPacket)
                    pos += packetLen
                }

                else -> pos++
            }
        }

        if (pos > 0) {
            System.arraycopy(buffer, pos, buffer, 0, length - pos)
            length -= pos
        }
    }

    private fun readU16(offset: Int): Int =
        (buffer[offset].toInt() and 0xFF) or ((buffer[offset + 1].toInt() and 0xFF) shl 8)

    private fun ensureCapacity(required: Int) {
        if (buffer.size >= required) return
        var size = buffer.size
        while (size < required) size *= 2
        buffer = buffer.copyOf(size)
    }

    companion object {
        private const val CMD_HEADER_0: Byte = 0xA5.toByte()
        private const val CMD_HEADER_1: Byte = 0x5A.toByte()
        // 2 magic + 1 version + 1 type + 2 sequence + 2 payloadLen.
        // Responses share the request header; status is the first payload byte.
        private const val CMD_HEADER_SIZE = 8
        private const val CMD_CRC_SIZE = 2
        // Includes status, matching CMD_PROTOCOL_MAX_PAYLOAD in user_CmdStrategy.c.
        private const val MAX_RESPONSE_PAYLOAD = 48
        // 2 header + 8 timestamp + 1 dataCount
        private const val ADC_HEADER_SIZE = 11
        private const val PROTOCOL_VERSION = 1
    }
}

class ProtocolParser {

    // Written from the calibration-loading coroutine, read from the USB read
    // thread — volatile so a freshly loaded calibration is always visible.
    @Volatile
    private var _calibration = Calibration.DEFAULT

    data class ParsedSample(
        val voltage: Float,
        val current: Float,
        val range: Int,
        val timestamp: Long,
        val connectionId: Long = 0L,
        val receivedAtUs: Long = 0L
    )

    // Keep the USB reader non-blocking while bounding backlog to roughly a
    // quarter second at the device's normal packet cadence. Overflow is a
    // recording-integrity failure, not a silent drop; the owner disconnects
    // and closes any active recording with an explicit error.
    private val _sampleChannel = Channel<List<ParsedSample>>(SAMPLE_QUEUE_CAPACITY)
    // Id of the connection that saw a queue overflow, or -1 while flowing.
    // Recording WHICH connection overflowed (instead of a bare flag) keeps a
    // late packet from a torn-down reader from recording an overflow — and
    // firing the handler — against the fresh connection installed after it.
    private val overflowedConnectionId = AtomicLong(-1L)
    // The connection id the queue currently belongs to (set by
    // resetConnectionQueue). Overflow recording only counts packets from this
    // connection; anything else belongs to a torn-down reader.
    @Volatile
    private var currentConnectionId: Long = 0L
    val sampleFlow: Flow<List<ParsedSample>> = _sampleChannel.receiveAsFlow()

    @Volatile
    var onSampleQueueOverflow: ((Long) -> Unit)? = null

    fun feedPacket(
        packet: UsbAdcPacket,
        connectionId: Long = 0L,
        receivedAtUs: Long = System.nanoTime() / 1000L
    ) {
        // This connection already overflowed: keep dropping until the owner
        // resets the queue for a fresh connection.
        if (overflowedConnectionId.get() == connectionId) return
        val parsed = packet.samples.map { sample ->
            val rawVoltage = DataConverter.convertVoltage(sample.volAdc)
            val rawCurrent = DataConverter.convertCurrent(
                sample.curAdc, sample.refAdc, sample.range, _calibration
            )
            val voltageMv = rawVoltage * 1000f
            val correctedCurrent = DataConverter.correctCurrent(rawCurrent, voltageMv)

            ParsedSample(
                voltage = rawVoltage,
                current = correctedCurrent,
                range = sample.range,
                timestamp = packet.timestamp,
                connectionId = connectionId,
                receivedAtUs = receivedAtUs
            )
        }
        if (parsed.isEmpty()) return
        if (_sampleChannel.trySend(parsed).isFailure && connectionId == currentConnectionId) {
            val previous = overflowedConnectionId.getAndSet(connectionId)
            if (previous != connectionId) {
                onSampleQueueOverflow?.invoke(connectionId)
            }
        }
    }

    /**
     * Starts a fresh stream after the previous reader has been stopped. The
     * new connection's id tags the queue: from here on, only packets with
     * this id can record an overflow, so a stale packet arriving after the
     * reset can never fire the handler against (and tear down) the fresh
     * connection.
     */
    fun resetConnectionQueue(connectionId: Long) {
        currentConnectionId = connectionId
        while (_sampleChannel.tryReceive().isSuccess) { }
        overflowedConnectionId.set(-1L)
    }

    fun updateCalibration(cal: Calibration) {
        _calibration = cal
    }

    private companion object {
        const val SAMPLE_QUEUE_CAPACITY = 256
    }
}
