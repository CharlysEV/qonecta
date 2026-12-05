package com.headqlink.link;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

/**
 * Desfase del reloj del coche (#49). Un T03 manda la hora del dato justo una hora por detrás (UTC frente a la hora de
 * España en invierno): el dato recién leído salía «de hace 60 min» y el cierre al alejarse no cerraba.
 *
 * Solo se aprende con pruebas: entre dos lecturas seguidas (≤ 20 min) el coche ha cambiado de km o de batería, así que
 * el dato es nuevo, y aun así su hora va un número exacto de horas por detrás. Hacen falta tres lecturas así seguidas
 * con el mismo desfase. Se olvida en cuanto el coche manda una hora que ya no cuadra (reloj arreglado o cambio de
 * horario), y entonces se vuelve a aprender si hace falta.
 */
final class CarClock {

    private static final String PREFS = "car_clock";
    private static final String KEY = "skew_ms";
    static final long HOUR = 3_600_000L;
    static final long TOLERANCE_MS = 4 * 60_000L;
    static final long MAX_GAP_MS = 20 * 60_000L;
    static final int CONFIRMATIONS = 3;

    private static SharedPreferences prefs;
    private static volatile long skew;
    private static long prevRaw;
    private static long prevAt;
    private static double prevOdo = Double.NaN;
    private static double prevSoc = Double.NaN;
    private static long candidate;
    private static int seen;

    private CarClock() {}

    private static synchronized void load(Context ctx) {
        if (prefs != null) return;
        prefs = ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        skew = prefs.getLong(KEY, 0L);
    }

    /** Lo que hay que sumar a la hora que manda la nube (0 si el reloj del coche va bien). */
    static long skewMs(Context ctx) {
        load(ctx);
        return skew;
    }

    /** Mira una lectura (con su hora sin corregir); devuelve true si el desfase ha cambiado. */
    static synchronized boolean observe(Context ctx, LeapStatus s, long now) {
        load(ctx);
        long next = next(skew, s.carTimeRawMs, s.odometerKm, s.socBest(), now);
        boolean changed = next != skew;
        if (changed) {
            if (next == 0) {
                L.i("nube Leapmotor: la hora del coche ya cuadra; dejo de corregirla");
            } else {
                L.i(String.format(Locale.US, "nube Leapmotor: el coche manda la hora del dato %+d h desfasada (el dato es "
                        + "nuevo: cambian km o batería); la corrijo", next / HOUR));
            }
            skew = next;
            prefs.edit().putLong(KEY, next).apply();
        }
        return changed;
    }

    /** La regla, sin Android (para las pruebas). */
    static long next(long current, long raw, double odo, double soc, long now) {
        long result = current;
        if (raw > 0) {
            long lag = now - raw;
            if (current != 0 && (raw + current > now + TOLERANCE_MS || lag < HOUR - TOLERANCE_MS)) {
                result = 0; // ya no cuadra: el reloj se arregló o cambió el horario
                seen = 0;
            } else if (prevRaw > 0 && now - prevAt <= MAX_GAP_MS && raw > prevRaw
                    && (differs(odo, prevOdo) || differs(soc, prevSoc))) {
                long h = Math.round((double) lag / HOUR);
                long fixed = raw + h * HOUR;
                boolean fits = h >= 1 && h <= 13 && fixed <= now + TOLERANCE_MS && fixed >= prevAt - TOLERANCE_MS;
                if (fits) {
                    seen = h * HOUR == candidate ? seen + 1 : 1;
                    candidate = h * HOUR;
                    if (seen >= CONFIRMATIONS) {
                        result = candidate;
                        seen = 0;
                    }
                } else {
                    seen = 0;
                }
            }
        }
        prevRaw = raw;
        prevAt = now;
        prevOdo = odo;
        prevSoc = soc;
        return result;
    }

    private static boolean differs(double a, double b) {
        return !Double.isNaN(a) && !Double.isNaN(b) && Math.abs(a - b) >= 0.1;
    }

    /** Solo pruebas. */
    static synchronized void resetForTest() {
        prevRaw = 0;
        prevAt = 0;
        prevOdo = Double.NaN;
        prevSoc = Double.NaN;
        candidate = 0;
        seen = 0;
    }
}
