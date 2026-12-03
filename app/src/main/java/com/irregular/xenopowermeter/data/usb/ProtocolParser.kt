package com.irregular.xenopowermeter.data.usb

import com.irregular.xenopowermeter.data.converter.DataConverter
import com.irregular.xenopowermeter.data.model.Calibration
import com.irregular.xenopowermeter.data.model.UsbAdcPacket
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import java.util.concurrent.atomic.AtomicLong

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
