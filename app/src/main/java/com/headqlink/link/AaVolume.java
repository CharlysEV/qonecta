package com.headqlink.link;

import android.content.Context;

import com.andrerinas.openheadunit.App;
import com.andrerinas.openheadunit.aap.AaVolumeGain;
import com.andrerinas.openheadunit.utils.Settings;

/**
 * Volumen de Android Auto por canal, en %: 100 es el sonido normal y llega a 300. Lo cambia el motor sobre el propio
 * sonido, con un limitador; la radio y los vídeos de la app van por otro camino y no cambian.
 */
enum AaVolume {
    MUSIC, GUIDANCE, SYSTEM;

    static final int MIN = 0;
    static final int MAX = AaVolumeGain.MAX_PCT;
    static final int DEFAULT = 100;
    static final int STEP = 5;
    /** Por encima, el dial se pone ámbar: las partes fuertes se comprimen y puede perder calidad. */
    static final int WARN = 200;

    static int clamp(int pct) {
        return Math.max(MIN, Math.min(MAX, pct));
    }

    int get(Context ctx) {
        Settings s = new Settings(ctx.getApplicationContext());
        int offset = this == MUSIC ? s.getMediaVolumeOffset() : this == GUIDANCE ? s.getGuidanceVolumeOffset() : s.getSystemVolumeOffset();
        return clamp(100 + offset);
    }

    /** Se guarda y se oye al momento si Android Auto está en marcha. */
    void set(Context ctx, int pct) {
        int offset = clamp(pct) - 100;
        Settings s = App.Companion.provide(ctx).getSettings();
        if (this == MUSIC) s.setMediaVolumeOffset(offset);
        else if (this == GUIDANCE) s.setGuidanceVolumeOffset(offset);
        else s.setSystemVolumeOffset(offset);
        App.Companion.provide(ctx).getCommManager().updateAudioGains();
    }
}
