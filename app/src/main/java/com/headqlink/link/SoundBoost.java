package com.headqlink.link;

import android.content.Context;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.audiofx.LoudnessEnhancer;
import android.os.Handler;
import android.os.Looper;

import com.andrerinas.openheadunit.App;
import com.andrerinas.openheadunit.utils.Settings;

/**
 * «Volumen extra»: sube todo lo que suena en el móvil mientras está conectado al coche, en %: 100 es el sonido normal y
 * llega a 300 (+9,5 dB). Con el refuerzo de Android sobre la mezcla de salida (sesión 0), que ya limita los picos.
 *
 * Tiene que ser así: en Qonecta+ Android Auto se proyecta al propio móvil y no entrega ni la música ni las indicaciones
 * (AudioSinkAnnouncementPolicy), que salen directas al Bluetooth del coche. La ganancia por canal del motor (0.3.43) solo
 * tocaba los avisos del sistema.
 *
 * Solo con el coche conectado (o en el Coche virtual, para probarlo): al desconectar se quita, para no dejar unos auriculares al 300 %.
 */
final class SoundBoost {
    static final String K_PCT = "sound_boost";
    static final int MIN = 100;
    static final int MAX = 300;
    static final int DEFAULT = 100;
    static final int STEP = 5;
    /** Por encima, el dial se pone ámbar: las partes fuertes se comprimen y puede perder calidad. */
    static final int WARN = 200;
    /** El Bluetooth del coche llega un poco después que la sesión: el refuerzo se vuelve a poner en la salida nueva. */
    private static final long REAPPLY_MS = 1_500;

    /** El refuerzo puesto: el de Android o el de las pruebas. */
    interface Fx {
        void gain(int millibels);

        void release();
    }

    interface Factory {
        Fx create() throws RuntimeException;
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    static Factory factory = SoundBoost::android;
    private static Fx fx;
    private static int appliedMb;
    private static boolean unsupported;
    private static boolean virtualCar;
    private static AudioDeviceCallback devices;

    private SoundBoost() {
    }

    static int clamp(int pct) {
        return Math.max(MIN, Math.min(MAX, pct));
    }

    /** Puro: % a milibelios (100 → 0, 200 → 602, 300 → 954). */
    static int millibels(int pct) {
        return (int) Math.round(2000 * Math.log10(clamp(pct) / 100.0));
    }

    /** Puro: lo que toca con ese ajuste y el coche conectado (o el virtual abierto) o no. */
    static int wanted(int pct, LinkState.Car car, boolean virtualCar) {
        return car == LinkState.Car.CONNECTED || virtualCar ? millibels(pct) : 0;
    }

    /** El Coche virtual se abre o se cierra (CarSimActivity). */
    static void virtualCar(Context c, boolean open) {
        synchronized (SoundBoost.class) {
            virtualCar = open;
        }
        refresh(c);
    }

    /** Sin guardar nada es 0: el normal. */
    static int get(Context c) {
        return clamp(new Config(c).getInt(K_PCT));
    }

    /** Se guarda y, con el coche conectado, se oye al momento. */
    static void set(Context c, int pct) {
        new Config(c).putInt(K_PCT, clamp(pct));
        refresh(c);
    }

    /** Este móvil no ha dejado poner el refuerzo. */
    static synchronized boolean unsupported() {
        return unsupported;
    }

    /** Lo que toque ahora: al cambiar el dial y cada vez que cambia el estado del enlace (LinkService). */
    static synchronized void refresh(Context c) {
        int want = wanted(get(c), LinkState.car, virtualCar);
        if (want == appliedMb) return;
        if (want == 0) {
            drop(c);
            L.i("sonido: volumen extra quitado");
            return;
        }
        apply(c, want);
    }

    /** Se acabó el enlace (LinkService.onDestroy). */
    static synchronized void stop(Context c) {
        if (appliedMb != 0) L.i("sonido: volumen extra quitado");
        drop(c);
    }

    private static void apply(Context c, int want) {
        try {
            if (fx == null) {
                clearOldGains(c);
                fx = factory.create();
                watchDevices(c);
            }
            fx.gain(want);
            // Sin log en cada paso del dial: solo al ponerlo.
            if (appliedMb == 0) L.i("sonido: volumen extra puesto (+" + want + " mB)");
            appliedMb = want;
            unsupported = false;
        } catch (RuntimeException e) {
            L.w("sonido: este móvil no deja poner el volumen extra (" + e.getClass().getSimpleName() + ")");
            drop(c);
            unsupported = true;
        }
    }

    private static void drop(Context c) {
        if (fx != null) {
            try {
                fx.release();
            } catch (RuntimeException e) {
                L.w("sonido: el volumen extra no se ha soltado bien (" + e.getClass().getSimpleName() + ")");
            }
        }
        fx = null;
        appliedMb = 0;
        AudioManager am = c.getSystemService(AudioManager.class);
        if (devices != null && am != null) am.unregisterAudioDeviceCallback(devices);
        devices = null;
    }

    /** Al cambiar la salida (entra el Bluetooth del coche), Android puede dejar el refuerzo en la vieja: se pone otra vez. */
    private static void watchDevices(Context c) {
        AudioManager am = c.getSystemService(AudioManager.class);
        if (am == null) return;
        Context app = c.getApplicationContext();
        devices = new AudioDeviceCallback() {
            /** Android avisa una vez al registrarse, con todo lo que ya hay. */
            private boolean first = true;
            private final Runnable again = () -> reapply(app);

            @Override
            public void onAudioDevicesAdded(AudioDeviceInfo[] added) {
                if (first) first = false;
                else later();
            }

            @Override
            public void onAudioDevicesRemoved(AudioDeviceInfo[] removed) {
                later();
            }

            private void later() {
                MAIN.removeCallbacks(again);
                MAIN.postDelayed(again, REAPPLY_MS);
            }
        };
        am.registerAudioDeviceCallback(devices, MAIN);
    }

    private static synchronized void reapply(Context c) {
        if (fx == null) return;
        drop(c);
        L.i("sonido: ha cambiado la salida de audio; vuelvo a poner el volumen extra");
        refresh(c);
    }

    /** Los diales por canal de la 0.3.43 solo cambiaban los avisos del sistema: a su sitio, que ya no hay dónde verlos. */
    private static void clearOldGains(Context c) {
        try {
            Settings s = new Settings(c.getApplicationContext());
            if (s.getMediaVolumeOffset() == 0 && s.getGuidanceVolumeOffset() == 0 && s.getSystemVolumeOffset() == 0) return;
            s.setMediaVolumeOffset(0);
            s.setGuidanceVolumeOffset(0);
            s.setSystemVolumeOffset(0);
            App.Companion.provide(c).getCommManager().updateAudioGains();
        } catch (RuntimeException e) {
            L.w("sonido: ajustes viejos sin limpiar (" + e.getClass().getSimpleName() + ")");
        }
    }

    private static Fx android() {
        // La sesión 0 es la mezcla de salida: lo que suena de cualquier app, también Spotify o Maps.
        LoudnessEnhancer e = new LoudnessEnhancer(0);
        return new Fx() {
            @Override
            public void gain(int millibels) {
                e.setTargetGain(millibels);
                if (!e.getEnabled()) e.setEnabled(true);
                if (!e.getEnabled()) throw new IllegalStateException("no se activa");
            }

            @Override
            public void release() {
                e.release();
            }
        };
    }

    /** Solo pruebas. */
    static synchronized void resetForTest(Context c, Factory f) {
        drop(c);
        unsupported = false;
        virtualCar = false;
        factory = f;
    }
}
