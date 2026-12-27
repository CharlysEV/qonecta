package com.andrerinas.openheadunit.aap

/** Android Auto volume: stored offset (percent - 100) to the multiplier applied to the samples. */
object AaVolumeGain {
    const val MAX_PCT = 300

    @JvmStatic
    fun gain(offset: Int): Float = (1.0f + offset / 100.0f).coerceIn(0.0f, MAX_PCT / 100.0f)
}
