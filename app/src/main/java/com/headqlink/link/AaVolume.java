package com.headqlink.link;

import android.content.Context;

import com.andrerinas.openheadunit.App;
import com.andrerinas.openheadunit.aap.AaVolumeGain;
import com.andrerinas.openheadunit.utils.Settings;

/**
 * Volumen de Android Auto (música, asistente e indicaciones), en %: de 100 (de serie) a 300. Lo sube el motor sobre el
 * propio sonido, con un limitador; la radio y los vídeos de la app van por otro camino y no cambian.
 */
final class AaVolume {
    static final int MIN = 100;
    static final int MAX = AaVolumeGain.MAX_PCT;
    static final int STEP = 10;

    private AaVolume() {
    }

    static int clamp(int pct) {
        return Math.max(MIN, Math.min(MAX, pct));
    }

    static int get(Context ctx) {
        return clamp(100 + App.Companion.provide(ctx).getSettings().getMediaVolumeOffset());
    }

    /** Se guarda y se oye al momento si Android Auto está en marcha. */
    static void set(Context ctx, int pct) {
        int offset = clamp(pct) - 100;
        Settings s = App.Companion.provide(ctx).getSettings();
        s.setMediaVolumeOffset(offset);
        s.setGuidanceVolumeOffset(offset);
        s.setSystemVolumeOffset(offset);
        App.Companion.provide(ctx).getCommManager().updateAudioGains();
        L.i("volumen de Android Auto: " + (offset + 100) + " %");
    }
}
