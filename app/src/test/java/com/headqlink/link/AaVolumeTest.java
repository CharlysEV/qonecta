package com.headqlink.link;

import static org.junit.Assert.assertEquals;

import com.andrerinas.openheadunit.aap.AaVolumeGain;

import org.junit.Test;

public class AaVolumeTest {
    @Test
    public void clampsToTheAllowedRange() {
        assertEquals(100, AaVolume.clamp(20));
        assertEquals(180, AaVolume.clamp(180));
        assertEquals(300, AaVolume.clamp(900));
    }

    @Test
    public void offsetBecomesGainUpToThreeTimes() {
        assertEquals(1f, AaVolumeGain.gain(0), 0f);
        assertEquals(3f, AaVolumeGain.gain(200), 0f);
        assertEquals(3f, AaVolumeGain.gain(400), 0f);
        assertEquals(0.5f, AaVolumeGain.gain(-50), 0f);
    }
}
