package com.headqlink.link;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import com.andrerinas.openheadunit.R;

/**
 * «Imagen 2K» (experimental, apagada de serie). El C10 pide 1920x882 y lo estira a su pantalla de 2560 de ancho: por eso
 * se ve algo blando. Con esto se le manda el vídeo a 2560x1176 y Android Auto dibuja a 1440p. El coche ya acepta un vídeo
 * de otro tamaño que su pantalla (el de 720p lo estira él); uno mayor no se había probado nunca.
 *
 * Por eso va a prueba, como al cambiar la resolución de un monitor: la primera vez la pantalla del coche pregunta «¿Se ve
 * bien?». Si nadie dice que sí en CONFIRM_MS (o en GIVE_UP_MS desde que arrancó el vídeo, si ni siquiera llegó la
 * imagen), se apaga sola y vuelve la de siempre. Si la sesión se corta sin confirmar, a la segunda también.
 *
 * Solo en Auto extendido (la pregunta va en nuestro panel) y en pantallas de 1920 (C10, B10…): la del T03 es de 1024 y no
 * da más. Con calor manda la protección térmica: baja a 720p como siempre.
 */
final class TwoK {
    static final String K_STATE = "dosk";
    static final String K_TRIES = "dosk_intentos";
    static final int OFF = 0;
    /** Encendida, sin que nadie haya dicho aún que se ve bien. */
    static final int TRIAL = 1;
    static final int CONFIRMED = 2;

    static final int WIDTH = 2560;
    /** El coche tiene que declarar al menos esto: por debajo no hay pantalla que lo aproveche. */
    static final int MIN_CAR_W = 1900;
    static final int MAX_TRIES = 2;
    static final long CONFIRM_MS = 25_000;
    static final long GIVE_UP_MS = 75_000;
    /** 1,78 veces más puntos, pero la imagen es la misma: con 1,5 veces más datos basta. Con topes por cable y Wi-Fi. */
    private static final float BITRATE = 1.5f;
    static final int CABLE_MAX_BPS = 16_000_000;
    static final int WIFI_MAX_BPS = 8_000_000;
    /** QP mínimo: el fotograma completo tiene que caber en 480 KB (el coche se cuelga con más de 512). */
    static final int QP_MIN = 27;

    private static Runnable giveUp;

    private TwoK() {
    }

    /** Al usarlo, no al cargar la clase: lo puro también se prueba sin Android. */
    private static final class Main {
        static final Handler H = new Handler(Looper.getMainLooper());
    }

    /** Puro: ¿el vídeo de este ancho es 2K? */
    static boolean is(int videoW) {
        return videoW > 1920;
    }

    /** Puro: el tamaño del vídeo; el mismo que entra si no toca 2K. */
    static int[] size(boolean on, boolean hd720, int carW, int carH, int[] dims) {
        if (!on || hd720 || carW < MIN_CAR_W || carW >= WIDTH || carH <= 0) return dims;
        int h = Math.round((float) WIDTH * carH / carW / 2) * 2;
        return h > 1440 ? dims : new int[]{WIDTH, h};
    }

    /** Puro: el bitrate en 2K (con el de la pantalla normal de entrada). */
    static int bitrate(int bps, int carFps) {
        int max = VideoProfile.byWifi(carFps) ? WIFI_MAX_BPS : CABLE_MAX_BPS;
        return Math.max(bps, Math.min(max, Math.round(bps * BITRATE)));
    }

    /** Puro: ¿encendida de verdad? Sin confirmar, solo MAX_TRIES vídeos. */
    static boolean on(int state, int tries) {
        return state == CONFIRMED || (state == TRIAL && tries < MAX_TRIES);
    }

    /** Lo que marca el interruptor. */
    static boolean enabled(Config cfg) {
        return on(cfg.getInt(K_STATE), cfg.getInt(K_TRIES));
    }

    /** Encendida y con un modo en el que se puede (Auto extendido). */
    static boolean active(Config cfg) {
        return Config.MODE_AA_EXT.equals(cfg.mode()) && enabled(cfg);
    }

    /** ¿El móvil codifica y decodifica 1440p a 30 por hardware? */
    static boolean supported() {
        return VideoProfile.hwSupports(true, WIDTH, 1440, 30) && VideoProfile.hwSupports(false, WIDTH, 1440, 30);
    }

    /** Por qué no se puede encender (texto para el usuario), o null: el móvil no da, o el perfil elegido va a 720p. */
    static String whyNot(Config cfg) {
        String id = cfg.videoProfileChoice();
        if (VideoProfile.of(id).hd720) return Str.get(R.string.hql_twok_profile);
        if (supported()) return null;
        L.w("imagen 2K: este móvil no codifica o no decodifica 1440p a 30 por hardware");
        return Str.get(R.string.hql_twok_unsupported);
    }

    /** El interruptor de los ajustes; se aplica al reconectar. */
    static void set(Config cfg, boolean on) {
        cfg.putInt(K_STATE, on ? TRIAL : OFF);
        cfg.putInt(K_TRIES, 0);
        // «Coche» puede ir a 720p por los viajes anteriores: con 2K elegido a mano se empieza arriba (y el calor la baja).
        if (on) ThermalResolution.startHigh();
        L.i("imagen 2K: " + (on ? "encendida, por confirmar en el coche" : "apagada"));
    }

    /** Arranca un vídeo 2K (AaPassthroughSource.start): si nadie lo ha confirmado, cuenta el intento y pone el plazo. */
    static synchronized void onStart(Context c, int videoW, int videoH) {
        Config cfg = new Config(c);
        if (!is(videoW) || cfg.getInt(K_STATE) != TRIAL) return;
        int n = cfg.getInt(K_TRIES) + 1;
        cfg.putInt(K_TRIES, n);
        L.i("imagen 2K: " + videoW + "x" + videoH + " a prueba (" + n + " de " + MAX_TRIES + "); sin confirmar en "
                + GIVE_UP_MS / 1000 + " s vuelve la normal");
        Context app = c.getApplicationContext();
        if (giveUp != null) Main.H.removeCallbacks(giveUp);
        giveUp = () -> revert(app, "nadie la ha confirmado");
        Main.H.postDelayed(giveUp, GIVE_UP_MS);
    }

    /** ¿Hay que preguntar en el coche? */
    static boolean asking(Context c, int videoW) {
        return is(videoW) && new Config(c).getInt(K_STATE) == TRIAL;
    }

    /** «Sí, se ve bien» en la pantalla del coche. */
    static synchronized void confirm(Context c) {
        if (giveUp != null) Main.H.removeCallbacks(giveUp);
        giveUp = null;
        new Config(c).putInt(K_STATE, CONFIRMED);
        L.i("imagen 2K: confirmada en el coche");
    }

    /** Vuelve la imagen normal y se reconecta. Solo si seguía a prueba (o falla el codificador). */
    static synchronized void revert(Context c, String why) {
        if (giveUp != null) Main.H.removeCallbacks(giveUp);
        giveUp = null;
        Config cfg = new Config(c);
        if (cfg.getInt(K_STATE) != TRIAL) return;
        off(cfg, why);
        CarUi.videoInfoText(Str.get(R.string.hql_twok_back));
        if (DemoMode.active() || !LinkState.running) return;
        try {
            c.startForegroundService(LinkService.fromApp(new Intent(c, LinkService.class)
                    .setAction(LinkService.ACTION_APPLY).putExtra(LinkService.EXTRA_AA_RENEGOTIATE, true)));
        } catch (RuntimeException e) {
            L.w("imagen 2K: no se pudo reconectar: " + e.getMessage() + " (la normal vuelve en la próxima sesión)");
        }
    }

    /** Se apaga sin reconectar (quien llama ya rehace el vídeo). */
    static void off(Config cfg, String why) {
        cfg.putInt(K_STATE, OFF);
        cfg.putInt(K_TRIES, 0);
        L.w("imagen 2K: fuera (" + why + "); vuelve la normal");
    }
}
