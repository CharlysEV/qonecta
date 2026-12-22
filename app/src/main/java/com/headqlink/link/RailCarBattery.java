package com.headqlink.link;

/**
 * La batería del coche en la barra de iconos junto a Android Auto (#208). Pura (sin vistas): se prueba en el PC.
 */
final class RailCarBattery {
    private RailCarBattery() {}

    /** % del coche: el dato de la nube o de Mate de hasta 6 h (SOC_MAX_AGE_MS), redondeado; -1 si no hay. */
    static int percent(CarCloud.Snapshot s, long nowMs) {
        if (s == null) return -1;
        double soc = s.soc(nowMs, CarCloud.SOC_MAX_AGE_MS);
        if (Double.isNaN(soc) || soc < 0 || soc > 100) return -1;
        return (int) Math.round(soc);
    }

    /** «78 %», o «≈78 %» si el dato tiene más de 30 min (puede no ser el de ahora: garaje sin cobertura). */
    static String text(int pct, CarCloud.Snapshot s, long nowMs) {
        boolean old = s != null && s.ageMs(nowMs) > CarCloud.SOC_STALE_MS;
        return (old ? "\u2248" : "") + pct + " %";
    }

    /** La línea del panel desplegado (#220): «Coche 78 %», o «Coche ≈78 %» con el dato de hace más de 30 min. */
    static String line(String label, int pct, CarCloud.Snapshot s, long nowMs) {
        boolean old = s != null && s.ageMs(nowMs) > CarCloud.SOC_STALE_MS;
        return old ? label.replace(String.valueOf(pct), "\u2248" + pct) : label;
    }
}
