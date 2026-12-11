package com.headqlink.link;

/**
 * Cuándo un rechazo de la nube al renovar el token cierra de verdad la sesión («vuelve a entrar»).
 *
 * <p>El código 17 («Token generation error») no siempre quiere decir sesión muerta: LMB10 (txurtxil, GPL-3.0; v213 y
 * beta.40 «fix deslogueo Z212») vio al servidor devolverlo ~7 h seguidas con sesiones que seguían valiendo. Allí solo
 * se cuenta al abrir la app (5 fallos seguidos en ventanas de 60 min); aquí se lee la nube en segundo plano cada pocos
 * minutos, así que contar rechazos no basta: hace falta que sigan durante al menos {@link #MIN_SPAN_MS}. Un rechazo
 * suelto se queda en error pasajero y se reintenta; si los rechazos paran más de {@link #GAP_RESET_MS}, la racha empieza
 * de cero. Una renovación o un inicio de sesión con éxito la borran (CarCloudStore.saveSession).
 */
final class SessionRejectPolicy {
    static final int MIN_REJECTS = 3;
    static final long MIN_SPAN_MS = 60 * 60_000L;
    static final long GAP_RESET_MS = 6 * 60 * 60_000L;

    private SessionRejectPolicy() {}

    /** Racha de rechazos: cuántos, el primero y el último (ms de pared). */
    static final class Run {
        final int count;
        final long firstMs;
        final long lastMs;

        Run(int count, long firstMs, long lastMs) {
            this.count = count;
            this.firstMs = firstMs;
            this.lastMs = lastMs;
        }

        long spanMs() {
            return lastMs - firstMs;
        }
    }

    /** La racha tras un rechazo nuevo a la hora now (prev null si no había). Un reloj que va hacia atrás empieza otra. */
    static Run next(Run prev, long now) {
        if (prev == null || prev.count <= 0 || now < prev.lastMs || now - prev.lastMs > GAP_RESET_MS) {
            return new Run(1, now, now);
        }
        return new Run(prev.count + 1, prev.firstMs, now);
    }

    /** true si con esta racha hay que pedir volver a entrar. */
    static boolean closes(Run r) {
        return r != null && r.count >= MIN_REJECTS && r.spanMs() >= MIN_SPAN_MS;
    }
}
