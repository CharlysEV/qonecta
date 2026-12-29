package com.headqlink.link;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.andrerinas.openheadunit.R;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Apartado «Viajes» de la app del móvil (pestaña junto a «Conexión»): lo útil para el día a día, fuera del coche.
 * - Tu coche ahora: batería, autonomía, cuentakilómetros y si carga (nube de Leapmotor, leída mientras se mira).
 * - Últimos 30 días: km, viajes, kWh, consumo medio y coste; km de cada día con la línea de consumo.
 * - Cómo gastas: consumo de los últimos viajes frente a la media, según lo largo del viaje y el mejor viaje.
 * - Cargas: cada carga guardada (ChargeLog) con su curva de potencia frente al %.
 * - Recorridos: los viajes hechos con HeadQLink con la silueta del trazado; al tocar, su mapa (TripMapActivity); al
 *   mantener pulsado, «Borrar» (TripLog.delete).
 * Los datos se leen en otro hilo al entrar y cada minuto mientras se ve.
 */
final class PhoneInsights {
    private static final String CLOUD_OWNER = "phone-trips";
    private final Activity act;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ScrollView root;
    private final LinearLayout col;
    private boolean visible;
    private final Runnable refresher = new Runnable() {
        @Override
        public void run() {
            if (!visible) return;
            refresh();
            main.postDelayed(this, 60_000);
        }
    };

    PhoneInsights(Activity act) {
        this.act = act;
        root = new ScrollView(act);
        root.setFillViewport(true);
        root.setBackgroundColor(0x00000000);
        col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        PhoneUi.pad(col);
        col.addView(PhoneUi.title(act, Str.get(R.string.hql_tab_trips), 12));
        root.addView(col);
    }

    View view() {
        return root;
    }

    /** La pestaña se ve: se piden los datos del coche y se pinta. */
    void show() {
        visible = true;
        if (hasAccount(act)) CarCloud.acquire(act, CLOUD_OWNER);
        else MateFeed.acquire(act, CLOUD_OWNER, false); // sin cuenta pero con Leapmotor Mate en Home Assistant
        main.removeCallbacks(refresher);
        main.post(refresher);
        // A los pocos segundos ya suele haber dato nuevo de la nube.
        main.postDelayed(() -> {
            if (visible) refresh();
        }, 4000);
    }

    /** ¿Hay cuenta de Leapmotor configurada y activa? */
    static boolean hasAccount(android.content.Context c) {
        if (!CarCloudStore.supported()) return false;
        CarCloudStore st = new CarCloudStore(c);
        return st.hasIdentity() && st.hasSession() && st.enabled();
    }

    void hide() {
        visible = false;
        main.removeCallbacks(refresher);
        CarCloud.release(CLOUD_OWNER);
    }

    private void refresh() {
        new Thread(() -> {
            Data d = Data.load(act);
            main.post(() -> {
                if (!act.isFinishing()) build(d);
            });
        }, "hql-insights").start();
    }

    // ------------------------------------------------------------------ datos

    /** Todo lo que se pinta, leído de una vez fuera del hilo principal. */
    static final class Data {
        CarCloud.Snapshot cloud;
        boolean account;
        /** La sesión guardada pide volver a entrar (CarCloudStore.reloginReason). */
        boolean relogin;
        List<CloudHistory.Trip> history = new ArrayList<>();
        List<TripLog.Trip> trips = new ArrayList<>();
        List<ChargeSession> charges = new ArrayList<>();
        /** Lo aprendido de las cargas rápidas del coche (curva, 400–500 V, los de 150 kW o más). */
        ChargeCurveModel.Summary curve;
        double price;
        /** La carga en directo de ahora, o null. */
        ChargeSession live;

        static Data load(Activity a) {
            Data d = new Data();
            d.cloud = CarCloud.car();
            d.account = hasAccount(a);
            d.relogin = d.account && new CarCloudStore(a).reloginReason() != null;
            d.history = new ArrayList<>(CarCloud.history());
            d.trips = TripLog.recent(a, 120);
            try {
                d.charges = ChargeLog.load(a);
            } catch (RuntimeException e) {
                d.charges = new ArrayList<>();
            }
            // El coche, por el pico con el que se guardó la última carga rápida (o el del perfil si aún no hay).
            try {
                d.curve = ChargeCurveModel.analyze(d.charges, ChargeCurveModel.latestPeak(d.charges, CarSpec.current().peakDcKw));
            } catch (RuntimeException e) {
                d.curve = null;
            }
            d.price = new Config(a).electricityPrice();
            // La carga en curso; si la nube la ve y aún no se seguía (la comprobación de fondo va cada 15 min), empieza.
            if (d.account) ChargeWatch.background(a, d.cloud);
            d.live = ChargeWatch.session();
            return d;
        }
    }

    // ------------------------------------------------------------------ pantalla

    private void build(Data d) {
        col.removeAllViews();
        col.addView(PhoneUi.title(act, Str.get(R.string.hql_tab_trips), 12));
        liveCard(d);
        carCard(d);
        reportCard();
        monthCard(d);
        parkedCard(d);
        howCard(d);
        chargesCard(d);
        curveCard(d);
        drivesCard(d);
        energyCard(d);
    }

    /**
     * Lo que gasta Qonecta+ de la batería del móvil (AppEnergy): hoy en reposo, por hora de viaje (últimos 7 días) y lo
     * que bajó el móvil en el último viaje (TripLog). En % si se sabe la capacidad de la batería; si no, en mAh.
     */
    private void energyCard(Data d) {
        LinearLayout c = card(Str.get(R.string.hql_energy_title));
        double[] today = AppEnergy.lastDays(act, 1);
        double[] week = AppEnergy.lastDays(act, 7);
        long[] b = PhoneBattery.read(act);
        double cap = b == null ? 0 : PhoneBattery.capacityMah(b[PhoneBattery.PCT], b[PhoneBattery.UAH]);
        TripLog.Trip last = null;
        for (TripLog.Trip t : d.trips) {
            if (t.phoneUsedPct() >= 0) {
                last = t;
                break;
            }
        }
        if (AppEnergy.daysMeasured(act) == 0 && last == null) {
            c.addView(PhoneUi.empty(act, R.drawable.hql_ln_phone, Str.get(R.string.hql_energy_none)));
            addCard(c);
            return;
        }
        double perHour = week[2] >= 5 ? week[1] / (week[2] / 60.0) : Double.NaN;
        LinearLayout big = new LinearLayout(act);
        big.addView(stat(energyText(today[0], cap), Str.get(R.string.hql_energy_idle_today)), weight());
        big.addView(stat(Double.isNaN(perHour) ? "—" : energyText(perHour, cap), Str.get(R.string.hql_energy_per_hour)), weight());
        big.addView(stat(last == null ? "—" : "−" + last.phoneUsedPct() + " %", Str.get(R.string.hql_energy_last_trip)), weight());
        c.addView(big);
        TextView w = small(Str.get(R.string.hql_energy_week, energyText(week[0], cap), energyText(week[1], cap),
                duration(Math.round(week[2]))));
        w.setPadding(0, dp(8), 0, dp(4));
        c.addView(w);
        c.addView(note(Str.get(R.string.hql_energy_note)));
        addCard(c);
    }

    /** «0,02 %» (con la capacidad de la batería) o «≈ 3 mAh» (sin ella). */
    static String energyText(double mah, double capMah) {
        if (capMah > 0) {
            double pct = mah / capMah * 100;
            return String.format(Locale.getDefault(), pct < 1 ? "%.2f %%" : "%.1f %%", pct);
        }
        return String.format(Locale.getDefault(), "≈ %.0f mAh", mah);
    }

    /** El informe del mes (MonthlyReportActivity): tu mes en cifras, para ver y compartir. */
    private void reportCard() {
        LinearLayout c = card(Str.get(R.string.hql_report_title));
        c.addView(note(Str.get(R.string.hql_report_card_text)));
        com.google.android.material.button.MaterialButton b = new com.google.android.material.button.MaterialButton(act);
        b.setText(Str.get(R.string.hql_report_open));
        b.setOnClickListener(v -> act.startActivity(MonthlyReportActivity.intent(act, null)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        c.addView(b, lp);
        addCard(c);
    }

    private void carCard(Data d) {
        LinearLayout c = card(Str.get(R.string.hql_ins_car));
        CarCloud.Snapshot s = d.cloud;
        // Sin cuenta, con la sesión cerrada («Volver a entrar») o esperando el primer dato: se dice cuál, con su botón.
        PhoneUi.Cloud gap = PhoneUi.cloud(d.account, s, d.relogin);
        if (gap != PhoneUi.Cloud.DATA) {
            c.addView(PhoneUi.cloudEmpty(act, gap, Str.get(R.string.hql_ins_no_cloud)));
            addCard(c);
            return;
        }
        LeapStatus st = s.status;
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        PhoneCharts.Ring ring = new PhoneCharts.Ring(act);
        String state = st.charging() ? Str.get(R.string.hql_ins_charging, fmt0(Math.abs(st.powerKw())))
                : st.pluggedIn() ? Str.get(R.string.hql_ins_plugged) : Str.get(R.string.hql_ins_parked);
        ring.set(st.socBest(), state);
        row.addView(ring, new LinearLayout.LayoutParams(dp(150), dp(150)));
        LinearLayout facts = new LinearLayout(act);
        facts.setOrientation(LinearLayout.VERTICAL);
        facts.setPadding(dp(18), 0, 0, 0);
        // Como el anillo de Coche › Estado: en un REEV, la autonomía eléctrica (LeapStatus.evRangeKm), no el 0 que manda.
        double range = st.evRangeKm();
        facts.addView(fact(Str.get(R.string.hql_ins_range), Double.isNaN(range) ? "—" : fmt0(range), "km"));
        facts.addView(fact(Str.get(R.string.hql_ins_odo), Double.isNaN(st.odometerKm) ? "—" : fmtThousands(st.odometerKm), "km"));
        if (st.charging() && !Double.isNaN(st.chargeRemainMin) && st.chargeRemainMin > 0) {
            facts.addView(fact(Str.get(R.string.hql_ins_full_in), duration((long) st.chargeRemainMin), ""));
        }
        TextView ago = small(Str.get(R.string.hql_ins_ago, ago(s.ageMs(System.currentTimeMillis()))));
        ago.setPadding(0, dp(6), 0, 0);
        facts.addView(ago);
        row.addView(facts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        c.addView(row);
        addCard(c);
    }

    /**
     * «Cargando ahora», mientras el coche carga: el % y los kW, a qué hora llega al objetivo (el del plan de ruta; si no,
     * el 80 % en la rápida y el 100 % en la lenta) y al 100 %, lo cargado y lo que cuesta, y la curva de esta carga.
     */
    private void liveCard(Data d) {
        ChargeSession s = d.live;
        if (s == null) return;
        String head = Str.get(R.string.hql_live_now_title);
        if (s.charger != null) head += " · " + RoutePlanner.chargerName(s.charger);
        LinearLayout c = card(head);
        ChargeSession.Sample l = s.last();
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        PhoneCharts.Ring ring = new PhoneCharts.Ring(act);
        ring.set(s.soc(), l == null || Double.isNaN(l.kw) ? Str.get(s.dc ? R.string.hql_ins_dc : R.string.hql_ins_ac)
                : fmt0(Math.abs(l.kw)) + " kW");
        row.addView(ring, new LinearLayout.LayoutParams(dp(150), dp(150)));
        LinearLayout facts = new LinearLayout(act);
        facts.setOrientation(LinearLayout.VERTICAL);
        facts.setPadding(dp(18), 0, 0, 0);
        double target = ChargeWatch.barTarget(s);
        facts.addView(eta(s, target));
        if (target < 99.5) facts.addView(eta(s, 100));
        double kwh = s.kwhAdded();
        Config cfg = new Config(act);
        double price = s.dc ? cfg.fastChargePrice() : cfg.electricityPrice();
        facts.addView(fact(Str.get(R.string.hql_live_now_added), "+" + fmt1(kwh), "kWh"));
        if (price > 0 && kwh >= 0.1) {
            facts.addView(fact(Str.get(R.string.hql_live_now_cost, Money.per(price, "kWh")), "≈ " + Money.format(kwh * price), ""));
        }
        row.addView(facts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        c.addView(row);
        double[] soc;
        double[] kw;
        synchronized (s) {
            soc = new double[s.samples.size()];
            kw = new double[s.samples.size()];
            for (int i = 0; i < soc.length; i++) {
                soc[i] = s.samples.get(i).soc;
                kw[i] = s.samples.get(i).kw;
            }
        }
        if (soc.length >= 2) {
            PhoneCharts.Curve curve = new PhoneCharts.Curve(act, false);
            curve.set(soc, kw);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(150));
            lp.topMargin = dp(12);
            c.addView(curve, lp);
        }
        TextView n = small(Str.get(R.string.hql_live_now_note));
        n.setPadding(0, dp(10), 0, 0);
        c.addView(n);
        addCard(c);
    }

    /** «Al 80 % · 25 min» con la hora («14:32»), «Ya puedes seguir» si ya llegó, o «—». */
    private View eta(ChargeSession s, double pct) {
        String label = Str.get(R.string.hql_live_now_at, pct);
        double m = s.minutesUntil(pct);
        if (m == 0) return fact(label, Str.get(R.string.hql_live_ready_title), "");
        double at = s.atMs(pct);
        if (Double.isNaN(at)) return fact(label, "—", "");
        long left = Math.max(0, Math.round((at - DemoMode.wallClockMs()) / 60_000));
        return fact(label + " · " + duration(left), ChargeWatch.time((long) at), "");
    }

    private void monthCard(Data d) {
        LinearLayout c = card(Str.get(R.string.hql_ins_30d));
        long now = System.currentTimeMillis();
        long from = now - 30L * 86_400_000L;
        TimeZone tz = TimeZone.getDefault();
        double km = 0, kwh = 0;
        int n = 0;
        double[] dayKm = new double[30];
        double[] dayKwh = new double[30];
        long today = TripStats.startOfDay(now, tz);
        // Los del coche hasta su último viaje conocido y, si su historial se ha parado, los de Qonecta+ después.
        boolean anyCar = false;
        boolean anyApp = false;
        for (CarUsage.Row t : CarUsage.rows(from, now + 1, d.history, d.trips)) {
            n++;
            km += t.km;
            if (!Double.isNaN(t.kwh)) kwh += t.kwh;
            if (t.fromCar) anyCar = true;
            else anyApp = true;
            int idx = 29 - (int) ((today - TripStats.startOfDay(t.startMs, tz)) / 86_400_000L);
            if (idx >= 0 && idx < 30) {
                dayKm[idx] += t.km;
                if (!Double.isNaN(t.kwh)) dayKwh[idx] += t.kwh;
            }
        }
        if (n == 0) {
            c.addView(PhoneUi.empty(act, R.drawable.hql_ic_efficiency, Str.get(R.string.hql_ins_no_drives)));
            addCard(c);
            return;
        }
        double per100 = km >= 1 ? kwh / km * 100 : Double.NaN;
        LinearLayout big = new LinearLayout(act);
        big.addView(stat(fmt0(km), "km"), weight());
        big.addView(stat(String.valueOf(n), Str.plural(R.plurals.hql_ins_trips, n)), weight());
        big.addView(stat(Double.isNaN(per100) ? "—" : fmt1(per100), "kWh/100"), weight());
        big.addView(stat(kwh > 0 ? Money.format(kwh * d.price, 0) : "—", fmt0(kwh) + " kWh"), weight());
        c.addView(big);
        PhoneCharts.DailyBars bars = new PhoneCharts.DailyBars(act);
        double[] line = new double[30];
        String[] labels = new String[30];
        Calendar cal = Calendar.getInstance(tz);
        for (int i = 0; i < 30; i++) {
            line[i] = dayKm[i] >= 5 && dayKwh[i] > 0 ? dayKwh[i] / dayKm[i] * 100 : Double.NaN;
            if ((29 - i) % 7 == 0) {
                cal.setTimeInMillis(today - (29 - i) * 86_400_000L);
                labels[i] = String.valueOf(cal.get(Calendar.DAY_OF_MONTH));
            }
        }
        bars.set(dayKm, line, labels);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(140));
        blp.topMargin = dp(14);
        c.addView(bars, blp);
        String source = anyCar && anyApp
                ? Str.get(R.string.hql_ins_from_mixed, new SimpleDateFormat("d MMM", Locale.getDefault())
                .format(new Date(CarUsage.carUntilMs(d.history))))
                : Str.get(anyCar ? R.string.hql_ins_from_car : R.string.hql_ins_from_app);
        TextView legend = small(Str.get(R.string.hql_ins_daily_legend) + " · " + source);
        legend.setPadding(0, dp(6), 0, 0);
        c.addView(legend);
        addCard(c);
    }

    /** Con el coche parado (ParkedDrain): media de 30 días, lo normal en este coche y los últimos aparcamientos. */
    private void parkedCard(Data d) {
        LinearLayout c = card(Str.get(R.string.hql_parked_title));
        double cap = d.cloud != null && d.cloud.capacityKwh > 0 ? d.cloud.capacityKwh : CarSpec.current().usableKwh;
        List<ParkedDrain.Park> parks = ParkedDrain.parks(d.trips, cap);
        if (parks.isEmpty()) {
            c.addView(PhoneUi.empty(act, R.drawable.hql_ln_parked, Str.get(R.string.hql_parked_none)));
            addCard(c);
            return;
        }
        double typical = ParkedDrain.typicalPerDay(parks);
        ParkedDrain.Summary s = ParkedDrain.summary(parks, System.currentTimeMillis() - 30L * 86_400_000L);
        if (s.count == 0) s = ParkedDrain.summary(parks, 0);
        double perDay = s.perDayPct();
        double month = s.kwhPerMonth();
        LinearLayout big = new LinearLayout(act);
        big.addView(stat(Double.isNaN(perDay) ? "—" : fmt1(perDay), Str.get(R.string.hql_parked_per_day)), weight());
        big.addView(stat(Double.isNaN(month) ? "—" : fmt1(month), Str.get(R.string.hql_parked_kwh_month)), weight());
        big.addView(stat(Double.isNaN(month) ? "—" : Money.format(month * d.price), Str.get(R.string.hql_parked_cost_month)), weight());
        c.addView(big);
        TextView t = small(Str.get(R.string.hql_parked_typical, fmt1(typical)));
        t.setPadding(0, dp(8), 0, dp(4));
        c.addView(t);
        int shown = 0;
        for (ParkedDrain.Park p : parks) {
            if (shown++ >= 5) break;
            c.addView(divider());
            boolean odd = ParkedDrain.unusual(p, typical);
            String line = Str.get(R.string.hql_parked_row, day(p.fromMs) + " " + time(p.fromMs), duration(Math.round(p.hours() * 60)),
                    fmt1(p.dropPct()), ParkedNotice.num(p.kwh(), 2));
            TextView row = small(odd ? line + " · " + Str.get(R.string.hql_parked_unusual) : line);
            if (odd) row.setTextColor(act.getColor(R.color.hql_warn));
            row.setPadding(0, dp(8), 0, dp(8));
            c.addView(row);
        }
        addCard(c);
    }

    private void howCard(Data d) {
        // Viajes con consumo: los del coche (todos, también sin HeadQLink) o, si no hay cuenta, los de la app.
        List<double[]> rows = new ArrayList<>(); // km, kWh/100, inicio
        if (!d.history.isEmpty()) {
            for (CloudHistory.Trip t : d.history) {
                double v = t.km >= 1 && !Double.isNaN(t.kwh) ? t.kwh / t.km * 100 : Double.NaN;
                if (CloudHistory.plausible(v)) rows.add(new double[]{t.km, v, t.startMs});
            }
        } else {
            for (TripLog.Trip t : d.trips) {
                double v = TripStats.bestKwhPer100(t);
                if (t.km >= 1 && !Double.isNaN(v)) rows.add(new double[]{t.km, v, t.startMs});
            }
        }
        if (rows.size() < 3) return;
        rows.sort((a, b) -> Double.compare(b[2], a[2]));
        LinearLayout c = card(Str.get(R.string.hql_ins_how));
        double km = 0, kwh = 0;
        for (double[] r : rows) {
            km += r[0];
            kwh += r[0] * r[1] / 100;
        }
        double avg = kwh / km * 100;
        int nBars = Math.min(24, rows.size());
        double[] v = new double[nBars];
        for (int i = 0; i < nBars; i++) v[i] = rows.get(nBars - 1 - i)[1];
        c.addView(small(Str.get(R.string.hql_ins_per_trip)));
        PhoneCharts.TripBars tb = new PhoneCharts.TripBars(act);
        tb.set(v, avg);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(110));
        tlp.topMargin = dp(8);
        c.addView(tb, tlp);

        // Según lo largo del viaje: en los cortos pesa más calentar la batería y el habitáculo.
        double[][] edges = {{0, 5}, {5, 20}, {20, 50}, {50, 1e9}};
        String[] labels = {"< 5 km", "5–20 km", "20–50 km", "> 50 km"};
        double[] per = new double[4];
        String[] notes = new String[4];
        for (int b = 0; b < 4; b++) {
            double bk = 0, be = 0;
            int bn = 0;
            for (double[] r : rows) {
                if (r[0] < edges[b][0] || r[0] >= edges[b][1]) continue;
                bk += r[0];
                be += r[0] * r[1] / 100;
                bn++;
            }
            per[b] = bk >= 1 ? be / bk * 100 : Double.NaN;
            notes[b] = bn > 0 ? Str.plural(R.plurals.hql_ins_n_trips, bn) : "";
        }
        TextView sub = small(Str.get(R.string.hql_ins_by_length));
        sub.setPadding(0, dp(16), 0, dp(6));
        c.addView(sub);
        PhoneCharts.HBars hb = new PhoneCharts.HBars(act);
        hb.set(labels, per, notes, avg);
        c.addView(hb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        double shortV = per[0];
        double longV = !Double.isNaN(per[2]) ? per[2] : per[3];
        if (!Double.isNaN(shortV) && !Double.isNaN(longV) && shortV > longV * 1.1) {
            TextView tip = note(Str.get(R.string.hql_ins_cold_tip, fmt0((shortV / longV - 1) * 100)));
            tip.setPadding(0, dp(8), 0, 0);
            c.addView(tip);
        }
        // El mejor viaje (de 10 km o más).
        double[] best = null;
        for (double[] r : rows) if (r[0] >= 10 && (best == null || r[1] < best[1])) best = r;
        if (best != null) {
            TextView b = note(Str.get(R.string.hql_ins_best, fmt1(best[1]), fmt0(best[0]), day((long) best[2])));
            b.setTextColor(PhoneCharts.OK);
            b.setPadding(0, dp(10), 0, 0);
            c.addView(b);
        }
        addCard(c);
    }

    /** Las cargas de verdad, de la más reciente a la más antigua: sin las de un momento (menos de 0,5 kWh). */
    static List<ChargeSession> realCharges(List<ChargeSession> all) {
        List<ChargeSession> list = new ArrayList<>();
        if (all == null) return list;
        for (ChargeSession s : all) {
            ChargeSession.Sample l = s.last();
            double e = l == null ? 0 : (l.soc - s.startSoc) * s.capacityKwh / 100;
            if (e >= 0.5) list.add(s);
        }
        list.sort((a, b) -> Long.compare(b.startMs, a.startMs));
        return list;
    }

    private void chargesCard(Data d) {
        LinearLayout c = card(Str.get(R.string.hql_ins_charges));
        List<ChargeSession> list = realCharges(d.charges);
        if (list.isEmpty()) {
            c.addView(PhoneUi.empty(act, R.drawable.hql_ic_cw_cable, Str.get(R.string.hql_ins_no_charges)));
            addCard(c);
            return;
        }
        int shown = 0;
        for (ChargeSession s : list) {
            if (shown++ >= 8) break;
            if (shown > 1) c.addView(divider());
            ChargeSession.Sample last = s.last();
            double endSoc = last != null ? last.soc : s.startSoc;
            double kwh = Math.max(0, endSoc - s.startSoc) * s.capacityKwh / 100;
            long min = Math.max(0, ((s.endMs > 0 ? s.endMs : (last != null ? last.atMs : s.startMs)) - s.startMs) / 60_000);
            double peak = 0;
            double[] soc = new double[s.samples.size()];
            double[] kw = new double[s.samples.size()];
            for (int i = 0; i < s.samples.size(); i++) {
                ChargeSession.Sample sm = s.samples.get(i);
                soc[i] = sm.soc;
                kw[i] = sm.kw;
                if (!Double.isNaN(sm.kw)) peak = Math.max(peak, sm.kw);
            }
            LinearLayout row = new LinearLayout(act);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(8), 0, dp(8));
            LinearLayout txt = new LinearLayout(act);
            txt.setOrientation(LinearLayout.VERTICAL);
            String where = s.charger != null ? RoutePlanner.chargerName(s.charger) : Str.get(s.dc ? R.string.hql_ins_dc : R.string.hql_ins_ac);
            txt.addView(title(day(s.startMs) + " · " + where));
            txt.addView(small(Str.get(R.string.hql_ins_charge_line, fmt0(s.startSoc), fmt0(endSoc), fmt1(kwh), duration(min),
                    peak > 0 ? fmt0(peak) : "—")));
            row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            PhoneCharts.Curve curve = new PhoneCharts.Curve(act, true);
            curve.set(soc, kw);
            row.addView(curve, new LinearLayout.LayoutParams(dp(96), dp(44)));
            row.setOnClickListener(v -> openCurve(day(s.startMs) + " · " + where, soc, kw));
            c.addView(row);
        }
        addCard(c);
    }

    /**
     * «Tu curva de carga»: la aprendida de las cargas rápidas frente a la de fábrica, cuánto se carga de verdad en los de
     * 400–500 V y en los de 150 kW o más, y el interruptor para que el plan de ruta la use (o vuelva a la de fábrica).
     */
    private void curveCard(Data d) {
        ChargeCurveModel.Summary m = d.curve;
        if (m == null) return;
        LinearLayout c = card(Str.get(R.string.hql_curva_title));
        ChargeCurveModel.Curve cu = m.curve;
        boolean learned = cu.learned();
        double[] factory = new double[101];
        double[] mixed = learned ? new double[101] : null;
        for (int i = 0; i <= 100; i++) {
            factory[i] = ChargePlanner.carPowerKw(i, cu.peakKw);
            if (mixed != null) mixed[i] = cu.powerKw(i, 1);
        }
        double[] binPct = new double[ChargeCurveModel.BINS];
        double[] binKw = new double[ChargeCurveModel.BINS];
        for (int b = 0; b < ChargeCurveModel.BINS; b++) {
            binPct[b] = ChargeCurveModel.center(b);
            binKw[b] = cu.learnedKw(b);
        }
        PhoneCharts.CurveCompare chart = new PhoneCharts.CurveCompare(act);
        chart.set(factory, mixed, binPct, binKw);
        c.addView(chart, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(170)));
        TextView how = small(learned ? Str.get(R.string.hql_curva_from, cu.totalSessions)
                : Str.get(R.string.hql_curva_waiting, m.dcSessions));
        how.setPadding(0, dp(8), 0, 0);
        c.addView(how);
        ChargeCurveModel.LowVolts lv = m.lowVolts;
        if (lv.enough()) {
            String t = Str.get(R.string.hql_curva_low_volts, fmt0(lv.factor * 100), lv.sessions);
            if (lv.planFactor() != ChargePlanner.LOW_VOLTS_FACTOR) t += " " + Str.get(R.string.hql_curva_low_volts_used);
            TextView v = note(t);
            v.setPadding(0, dp(10), 0, 0);
            c.addView(v);
        }
        ChargeCurveModel.Fast fast = m.fastTotal();
        if (fast != null) {
            TextView v = note(Str.get(R.string.hql_curva_fast, fmt0(fast.peakKw), fmt0(fast.ratio * 100), fast.sessions));
            v.setPadding(0, dp(10), 0, 0);
            c.addView(v);
            for (int i = 1; i < m.fast.size(); i++) {
                ChargeCurveModel.Fast f = m.fast.get(i);
                TextView n = small(Str.get(R.string.hql_curva_net, ChargerFilter.label(f.network), fmt0(f.peakKw), fmt0(f.ratio * 100),
                        f.sessions));
                n.setTextColor(f.ratio < 0.8 ? PhoneCharts.WARN : PhoneCharts.DIM);
                n.setPadding(dp(8), dp(4), 0, 0);
                c.addView(n);
            }
        }
        if (fast == null) {
            TextView v = small(Str.get(R.string.hql_curva_rules_wait));
            v.setPadding(0, dp(10), 0, 0);
            c.addView(v);
        }
        com.google.android.material.materialswitch.MaterialSwitch use = new com.google.android.material.materialswitch.MaterialSwitch(act);
        use.setText(Str.get(R.string.hql_curva_use));
        use.setTextColor(PhoneCharts.TEXT);
        Config cfg = new Config(act);
        use.setChecked(cfg.learnedChargeCurve());
        use.setOnCheckedChangeListener((v, on) -> cfg.setLearnedChargeCurve(on));
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.topMargin = dp(10);
        c.addView(use, ulp);
        addCard(c);
    }

    /** La curva de una carga en grande. */
    private void openCurve(String head, double[] soc, double[] kw) {
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), 0);
        box.addView(small(Str.get(R.string.hql_ins_curve_help)));
        PhoneCharts.Curve cv = new PhoneCharts.Curve(act, false);
        cv.set(soc, kw);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220));
        lp.topMargin = dp(10);
        box.addView(cv, lp);
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(act)
                .setTitle(head)
                .setView(box)
                .setPositiveButton(Str.get(R.string.hql_close), null)
                .show();
    }

    private void drivesCard(Data d) {
        LinearLayout c = card(Str.get(R.string.hql_ins_drives));
        List<TripLog.Trip> list = new ArrayList<>();
        for (TripLog.Trip t : d.trips) if (t.track != null && t.track.length >= 2 && t.km >= 1) list.add(t);
        if (list.isEmpty()) {
            c.addView(PhoneUi.empty(act, R.drawable.hql_ic_route, Str.get(R.string.hql_ins_no_drives)));
            if (!d.trips.isEmpty()) exportButton(c, d);
            addCard(c);
            return;
        }
        int shown = 0;
        for (TripLog.Trip t : list) {
            if (shown++ >= 15) break;
            if (shown > 1) c.addView(divider());
            LinearLayout row = new LinearLayout(act);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(8), 0, dp(8));
            PhoneCharts.TrackThumb thumb = new PhoneCharts.TrackThumb(act);
            thumb.set(t.track);
            row.addView(thumb, new LinearLayout.LayoutParams(dp(84), dp(64)));
            LinearLayout txt = new LinearLayout(act);
            txt.setOrientation(LinearLayout.VERTICAL);
            txt.setPadding(dp(14), 0, 0, 0);
            txt.addView(title(day(t.startMs) + " · " + time(t.startMs)));
            double per100 = TripStats.bestKwhPer100(t, d.history);
            double cost = TripStats.cost(t, d.history, d.price, new Config(act).fuelPrice());
            // REEV en modo combustible: los litros, no los 0,1 kWh/100 km de la batería.
            TripStats.Energy en = TripStats.energy(t, d.history);
            String use = en != null && en.drive() == TripStats.Drive.FUEL ? fmt1(en.litersPer100()) + " L/100"
                    : Double.isNaN(per100) ? "—" : fmt1(per100) + " kWh/100";
            String line = Str.get(R.string.hql_ins_drive_line, fmt1(t.km), duration(t.minutes), use);
            if (!Double.isNaN(cost) && cost > 0) line += " · " + Money.format(cost);
            // Lo que bajó la batería del coche en el viaje.
            int used = TripStats.batteryUsedPct(t);
            if (used > 0) line += " · " + Str.get(R.string.hql_trip_car_short, used);
            // Lo que bajó la batería del móvil en el viaje (sin enchufar).
            if (t.phoneUsedPct() >= 0) line += " · " + Str.get(R.string.hql_trip_phone_short, t.phoneUsedPct());
            txt.addView(small(line));
            String what = day(t.startMs) + " · " + time(t.startMs) + "\n" + line;
            row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            android.widget.ImageView go = new android.widget.ImageView(act);
            go.setImageResource(R.drawable.ic_chevron_right);
            go.setImageTintList(android.content.res.ColorStateList.valueOf(act.getColor(R.color.hql_text_dim)));
            go.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            int gs = Math.round(24 * act.getResources().getDisplayMetrics().density);
            row.addView(go, new LinearLayout.LayoutParams(gs, gs));
            row.setBackgroundResource(selectable());
            row.setOnClickListener(v -> act.startActivity(new Intent(act, TripMapActivity.class)
                    .putExtra(TripMapActivity.EXTRA_START, t.startMs)));
            // Mantener pulsado: «Borrar» (en la demostración, nada: sus viajes no son ficheros).
            row.setOnLongClickListener(v -> {
                if (DemoMode.active()) return false;
                askDelete(v, t, d, what);
                return true;
            });
            c.addView(row);
        }
        exportButton(c, d);
        addCard(c);
    }

    /**
     * Mantener pulsado un recorrido (LPMFF #341): un menú con «Borrar» y, tras confirmarlo con su fecha y sus cifras, se
     * borra (TripLog.delete) y la pestaña se rehace sin él. El viaje en curso no: se dice por qué.
     */
    private void askDelete(View anchor, TripLog.Trip t, Data d, String what) {
        if (!TripLog.deletable(t.startMs)) {
            android.widget.Toast.makeText(act, Str.get(R.string.hql_trip_delete_live), android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        android.widget.PopupMenu menu = new android.widget.PopupMenu(act, anchor, Gravity.END);
        menu.getMenu().add(Str.get(R.string.hql_trip_delete));
        menu.setOnMenuItemClickListener(item -> {
            confirmDelete(t, d, what);
            return true;
        });
        menu.show();
    }

    private void confirmDelete(TripLog.Trip t, Data d, String what) {
        String text = Str.get(R.string.hql_trip_delete_text, what);
        // Con la cuenta de Leapmotor, el coche tiene el viaje en su historial: lo que sale de él no cambia.
        if (CloudHistory.match(d.history, t.startMs, t.endMs()) != null) text += "\n\n" + Str.get(R.string.hql_trip_delete_car);
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(act)
                .setTitle(Str.get(R.string.hql_trip_delete_title))
                .setMessage(text)
                .setPositiveButton(Str.get(R.string.hql_trip_delete), (x, w) -> runDelete(t.startMs))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void runDelete(long startMs) {
        new Thread(() -> {
            boolean ok = TripLog.delete(act, startMs);
            main.post(() -> {
                if (act.isFinishing()) return;
                android.widget.Toast.makeText(act, Str.get(ok ? R.string.hql_trip_deleted : R.string.hql_trip_delete_failed),
                        android.widget.Toast.LENGTH_SHORT).show();
                if (visible) refresh();
            });
        }, "hql-trip-delete").start();
    }

    /** «Exportar viajes»: CSV con todos los viajes guardados y, si se quiere, sus recorridos en GPX (TripExport). */
    private void exportButton(LinearLayout c, Data d) {
        com.google.android.material.button.MaterialButton b = new com.google.android.material.button.MaterialButton(act, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setText(Str.get(R.string.hql_trips_export));
        b.setOnClickListener(v -> askExport(d));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        c.addView(b, lp);
    }

    private void askExport(Data d) {
        String[] names = new java.io.File(act.getExternalFilesDir(null), "trips").list((dir, n) -> n.endsWith(".json"));
        int n = DemoMode.active() ? d.trips.size() : names == null ? 0 : names.length;
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(act)
                .setTitle(Str.get(R.string.hql_trips_export))
                .setMessage(Str.get(R.string.hql_trips_export_text, n))
                .setPositiveButton(Str.get(R.string.hql_trips_export_csv), (x, w) -> runExport(d, false))
                .setNeutralButton(Str.get(R.string.hql_trips_export_gpx), (x, w) -> runExport(d, true))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void runExport(Data d, boolean tracks) {
        new Thread(() -> {
            try {
                Intent share = TripExport.export(act, TripLog.recent(act, Integer.MAX_VALUE), d.history, tracks);
                main.post(() -> {
                    if (!act.isFinishing()) act.startActivity(share);
                });
            } catch (Exception e) {
                L.w("viajes: no se pudo exportar: " + e.getClass().getSimpleName());
                main.post(() -> android.widget.Toast.makeText(act, Str.get(R.string.hql_trips_export_failed),
                        android.widget.Toast.LENGTH_LONG).show());
            }
        }, "hql-trips-export").start();
    }

    // ------------------------------------------------------------------ piezas

    /**
     * Tarjeta de Material 3 (con contorno, en el color de superficie de la app) con su título; se devuelve el contenido
     * y addCard la pone en la columna.
     */
    private LinearLayout card(String title) {
        com.google.android.material.card.MaterialCardView mc = new com.google.android.material.card.MaterialCardView(act, null,
                com.google.android.material.R.attr.materialCardViewOutlinedStyle);
        mc.setCardBackgroundColor(0xFF111821);
        mc.setStrokeColor(0xFF243140);
        mc.setRadius(dp(22));
        LinearLayout c = new LinearLayout(act);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(16), dp(18), dp(16));
        mc.addView(c);
        c.setTag(mc);
        TextView t = new TextView(act);
        t.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium);
        t.setText(title);
        t.setTextColor(PhoneCharts.ACCENT);
        t.setPadding(0, 0, 0, dp(12));
        c.addView(t);
        return c;
    }

    private void addCard(LinearLayout content) {
        col.addView((View) content.getTag(), cardLp());
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(14);
        return lp;
    }

    private static LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private View fact(String label, String value, String unit) {
        LinearLayout l = new LinearLayout(act);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(0, 0, 0, dp(8));
        l.addView(small(label));
        TextView v = new TextView(act);
        v.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge);
        v.setText(unit.isEmpty() ? value : value + " " + unit);
        v.setTextColor(PhoneCharts.TEXT);
        l.addView(v);
        return l;
    }

    private View stat(String value, String unit) {
        LinearLayout l = new LinearLayout(act);
        l.setOrientation(LinearLayout.VERTICAL);
        TextView v = new TextView(act);
        v.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge);
        v.setText(value);
        v.setTextColor(PhoneCharts.TEXT);
        v.setSingleLine(true);
        l.addView(v);
        TextView u = small(unit);
        u.setSingleLine(true);
        l.addView(u);
        return l;
    }

    private TextView title(String s) {
        TextView t = new TextView(act);
        t.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleSmall);
        t.setText(s);
        t.setTextColor(PhoneCharts.TEXT);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return t;
    }

    private TextView small(String s) {
        TextView t = new TextView(act);
        t.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodySmall);
        t.setText(s);
        t.setTextColor(PhoneCharts.DIM);
        return t;
    }

    private TextView note(String s) {
        TextView t = small(s);
        t.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
        t.setTextColor(PhoneCharts.DIM);
        return t;
    }

    private View divider() {
        com.google.android.material.divider.MaterialDivider v = new com.google.android.material.divider.MaterialDivider(act);
        v.setDividerColor(0xFF1E2935);
        return v;
    }

    private int selectable() {
        TypedValue tv = new TypedValue();
        act.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
        return tv.resourceId;
    }

    private int dp(float d) {
        return Math.round(d * act.getResources().getDisplayMetrics().density);
    }

    private static String fmt0(double v) {
        return String.format(Locale.getDefault(), "%.0f", v);
    }

    private static String fmt1(double v) {
        return String.format(Locale.getDefault(), "%.1f", v);
    }

    private static String fmtThousands(double v) {
        return String.format(Locale.getDefault(), "%,.0f", v);
    }

    private static String day(long ms) {
        return new SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(new Date(ms));
    }

    private static String time(long ms) {
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(ms));
    }

    static String duration(long minutes) {
        if (minutes < 60) return minutes + " min";
        return String.format(Locale.getDefault(), "%d h %02d min", minutes / 60, minutes % 60);
    }

    private static String ago(long ms) {
        long s = Math.max(0, ms / 1000);
        if (s < 90) return s + " s";
        long m = s / 60;
        if (m < 90) return m + " min";
        return String.format(Locale.getDefault(), "%.1f h", m / 60.0);
    }
}
