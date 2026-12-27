package com.andrerinas.openheadunit.decoder.audio

import kotlin.math.abs
import kotlin.math.exp

/**
 * Look-ahead peak limiter for 16-bit PCM, used when the Android Auto volume goes above 100 %.
 *
 * The old way was a sample-by-sample soft knee: fine at 200 %, but at 300 % almost the whole song
 * sits in the knee and the constant reshaping is heard as a faint white noise even with the car
 * turned down (B10, 20/12). This one never reshapes the wave: it looks [LOOKAHEAD_MS] ahead, lowers
 * the gain smoothly just before a peak would pass [CEILING] and brings it back over [RELEASE_MS].
 * The music is delayed by those few milliseconds, which nobody hears.
 *
 * One instance per track (it keeps state); interleaved little-endian, 1 or 2 channels.
 */
class PeakLimiter(sampleRate: Int, private val channels: Int) {

    private val look = (sampleRate * LOOKAHEAD_MS / 1000).coerceAtLeast(1)
    private val attack = 1.0 - exp(-7.0 / look)
    private val release = 1.0 - exp(-1.0 / (sampleRate * RELEASE_MS / 1000.0))

    // Delay line of samples (already multiplied by the gain) and of each frame's needed gain.
    private val delay = Array(channels) { DoubleArray(look) }
    private val need = DoubleArray(look) { 1.0 }
    private var pos = 0
    private var gain = 1.0

    // Running minimum of [need] over the look-ahead window (monotonic deque of positions).
    private val dq = IntArray(look)
    private var dqHead = 0
    private var dqSize = 0
    private var frameNo = 0L
    private val dqFrame = LongArray(look)

    /** Multiplies by [volume] and limits, in place. */
    fun process(buf: ByteArray, offset: Int, length: Int, volume: Double) {
        val frameBytes = 2 * channels
        val frames = length / frameBytes
        val x = DoubleArray(channels)
        var p = offset
        for (f in 0 until frames) {
            for (c in 0 until channels) {
                val i = p + c * 2
                x[c] = ((buf[i + 1].toInt() shl 8) or (buf[i].toInt() and 0xFF)) * volume
            }
            frame(x)
            for (c in 0 until channels) {
                val y = x[c].toInt().coerceIn(-32768, 32767)
                val i = p + c * 2
                buf[i] = (y and 0xFF).toByte()
                buf[i + 1] = (y shr 8).toByte()
            }
            p += frameBytes
        }
    }

    /**
     * One frame in (any level, already at the wanted volume), the frame from [LOOKAHEAD_MS] ago out,
     * limited, in the same array.
     */
    fun frame(x: DoubleArray) {
        var peak = 0.0
        for (c in 0 until channels) {
            val v = x[c]
            peak = maxOf(peak, abs(v))
            val out = delay[c][pos]
            delay[c][pos] = v
            x[c] = out * gain
        }
        val needed = if (peak > CEILING) CEILING / peak else 1.0
        need[pos] = needed
        pushMin(needed)
        val target = windowMin()
        gain += (target - gain) * (if (target < gain) attack else release)
        pos = (pos + 1) % look
        frameNo++
    }

    private fun pushMin(v: Double) {
        // Drop larger values from the back, then expired ones from the front.
        while (dqSize > 0) {
            val back = (dqHead + dqSize - 1) % look
            if (need[dq[back]] >= v && dqFrame[back] != frameNo) dqSize-- else break
        }
        val slot = (dqHead + dqSize) % look
        dq[slot] = pos
        dqFrame[slot] = frameNo
        dqSize++
        while (dqSize > 0 && frameNo - dqFrame[dqHead] >= look) {
            dqHead = (dqHead + 1) % look
            dqSize--
        }
    }

    private fun windowMin(): Double = if (dqSize == 0) 1.0 else need[dq[dqHead]]

    companion object {
        const val LOOKAHEAD_MS = 2
        const val RELEASE_MS = 80
        /** About −0.5 dBFS. */
        const val CEILING = 30900.0
    }
}
