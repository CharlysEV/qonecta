package com.headqlink.link;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * La batería del coche en el widget (#214): el % de la nube, como en la barra junto a Android Auto (RailCarBattery).
 * Se guarda el último, porque el widget se repinta aunque Android haya cerrado la app y la nube aún no haya contestado;
 * vale hasta 6 h (CarCloud.SOC_MAX_AGE_MS) y con más de 30 min sale «≈78 %».
 */
final class WidgetCarBattery {
    private static final String PREFS = "hql_widget_car_soc";

    private WidgetCarBattery() {}

    /** «78 %», «≈78 %» o "" si no hay dato reciente. */
    static String text(Context c, long nowMs) {
        CarCloud.Snapshot s = CarCloud.car();
        int pct = RailCarBattery.percent(s, nowMs);
        if (pct >= 0) {
            if (!s.demo) remember(c, pct, s.dataTimeMs());
            return RailCarBattery.text(pct, s, nowMs);
        }
        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return saved(sp.getInt("pct", -1), sp.getLong("at", 0), nowMs);
    }

    /** Lo guardado, como texto (puro: se prueba en el PC). */
    static String saved(int pct, long atMs, long nowMs) {
        if (pct < 0 || pct > 100 || atMs <= 0 || nowMs - atMs > CarCloud.SOC_MAX_AGE_MS) return "";
        return (nowMs - atMs > CarCloud.SOC_STALE_MS ? "\u2248" : "") + pct + " %";
    }

    private static void remember(Context c, int pct, long atMs) {
        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (sp.getInt("pct", -1) == pct && sp.getLong("at", 0) == atMs) return;
        sp.edit().putInt("pct", pct).putLong("at", atMs).apply();
    }
}
