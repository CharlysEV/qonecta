package com.headqlink.link;

import static org.junit.Assert.assertEquals;

import com.andrerinas.openheadunit.aap.AaVolumeGain;

import org.junit.Test;

public class AaVolumeTest {
    @Test
    public void clampsToTheAllowedRange() {
        assertEquals(0, AaVolume.clamp(-20));
        assertEquals(180, AaVolume.clamp(180));
        assertEquals(300, AaVolume.clamp(900));
    }

    @Test
    public void theDialTurnsWithTheFingerAndStopsAtTheEnds() {
        assertEquals(20f, SoundDial.turned(-170f, -150f), 0.01f);
        assertEquals(20f, SoundDial.turned(170f, -170f), 0.01f);
        assertEquals(200f, SoundDial.turn(100f, 90f), 0.01f);
        assertEquals(300f, SoundDial.turn(290f, 90f), 0.01f);
        assertEquals(0f, SoundDial.turn(10f, -90f), 0.01f);
    }

    @Test
    public void offsetBecomesGainUpToThreeTimes() {
        assertEquals(1f, AaVolumeGain.gain(0), 0f);
        assertEquals(3f, AaVolumeGain.gain(200), 0f);
        assertEquals(3f, AaVolumeGain.gain(400), 0f);
        assertEquals(0.5f, AaVolumeGain.gain(-50), 0f);
    }
}
