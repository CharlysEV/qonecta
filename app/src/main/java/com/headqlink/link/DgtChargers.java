package com.headqlink.link;

import android.content.Context;
import android.telephony.TelephonyManager;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Puntos de recarga de España según la DGT (Punto de Acceso Nacional, nap.dgt.es: los datos que los operadores mandan
 * por ley al Ministerio para la Transición Ecológica; DATEX II v3, licencia CC BY 4.0): todos con su potencia por
 * conector y casi todos con su voltaje, lo que OpenStreetMap casi nunca tiene (en la zona de Madrid, potencia en el 12 % y
 * voltaje en el 1 %). Se descarga comprimido (~3 MB; ~80 MB de XML) como mucho una vez cada MAX_AGE_MS y se guarda en el
 * móvil en forma compacta (~1,5 MB). Fuera de España, o sin ellos, los cargadores siguen saliendo de OpenStreetMap.
 */
final class DgtChargers {
    static final String URL_XML = "https://infocar.dgt.es/datex2/v3/miterd/EnergyInfrastructureTablePublication/electrolineras.xml";
    static final long MAX_AGE_MS = 7L * 86_400_000L;
    private static final String FILE = "dgt-chargers.tsv";
    /** España (península, Baleares, Canarias, Ceuta y Melilla), por lo ancho. */
    static final double LAT_MIN = 27.5;
    static final double LAT_MAX = 44.0;
    static final double LON_MIN = -18.3;
    static final double LON_MAX = 4.5;

    /** Un punto de recarga (un sitio, con todos sus conectores resumidos). */
    static final class Site {
        String id = "";
        double lat;
        double lon;
        String name = "";
        String operator = "";
        /** Municipio («Municipio: Getafe» de su dirección): para el nombre cuando el suyo es un código. */
        String town = "";
        /** Potencia máxima en continua y en alterna (kW) y voltaje máximo en continua (V); 0 si no hay o no se sabe. */
        double dcKw;
        double acKw;
        double dcVolts;
        /** Enchufes: ChargerFilter.SOCKET_DC | SOCKET_AC. */
        int sockets;
        boolean ccs;
        boolean chademo;
        boolean type2;
        /** Puntos de recarga (conectores que cargan a la vez). */
        int points;
        /** De qué registro oficial viene: «dgt» (España), «de» (Alemania, BnetzaChargers) o «ch» (Suiza, SwissChargers). */
        String src = "dgt";
        /** Horario (ChargerFilter.HOURS_*): lo dice el registro alemán; en los demás no se lee. */
        int hours;
        /** Suiza: los puntos (EvseID) del sitio, para su estado en directo; null en los demás. */
        String[] evses;

        /** Como cargador de la ruta (sin el km). */
        RoutePlanner.Charger toCharger() {
            RoutePlanner.Charger c = new RoutePlanner.Charger();
            c.id = id == null || id.isEmpty() ? "" : src + ":" + id;
            c.lat = lat;
            c.lon = lon;
            // La red, por el operador oficial (el nombre engaña: hay «superchargers» que no son de Tesla).
            c.network = ChargerFilter.classify("", "", operator, "");
            c.name = displayName(name, operator, c.network, town);
            boolean dc = (sockets & ChargerFilter.SOCKET_DC) != 0;
            c.acOnly = !dc;
            c.maxKw = dc ? dcKw : acKw;
            c.hours = hours;
            c.kwSource = c.maxKw > 0 ? ChargerFilter.KW_TAGGED : ChargerFilter.KW_UNKNOWN;
            // Sin voltaje declarado, el típico de su red (los Supercharger, 500 V).
            c.maxVolts = !dc ? 0 : dcVolts > 0 ? dcVolts : ChargerFilter.typicalVolts(c.network, c.name, ChargerFilter.SOCKET_DC);
            StringBuilder d = new StringBuilder();
            if (ccs) d.append("CCS");
            if (chademo) d.append(d.length() > 0 ? " · " : "").append("CHAdeMO");
            if (type2) d.append(d.length() > 0 ? " · " : "").append(Str.get(com.andrerinas.openheadunit.R.string.hql_type2));
            if (points > 1) d.append(d.length() > 0 ? " · " : "").append(Str.get(com.andrerinas.openheadunit.R.string.hql_charger_points, points));
            if (!operator.isEmpty() && !operator.equalsIgnoreCase(c.name)) d.append(d.length() > 0 ? " · " : "").append(operator);
            c.detail = d.toString();
            c.source = RoutePlanner.Charger.SOURCE_DGT;
            return c;
        }
    }

    private static List<Site> sites;
    private static long loadedAtMs;
    /** Índice por cuadrículas de ChargerCache. */
    private static Map<String, List<Site>> grid;
    private static volatile boolean downloading;
    private static boolean triedLoad;
    /** Sube cada vez que cambian los puntos (para rehacer la lista de cargadores de la ruta). */
    static volatile int version;

    private DgtChargers() {
    }

    /** Puro: ¿está (lat, lon) dentro de España (Península, Baleares, Canarias, Ceuta o Melilla), excluyendo Portugal, Francia y Marruecos? */
    static boolean inSpain(double lat, double lon) {
        if (Double.isNaN(lat) || Double.isNaN(lon)) return false;
        // Islas Canarias
        if (lat >= 27.55 && lat <= 29.50 && lon >= -18.25 && lon <= -13.30) return true;
        // Ceuta
        if (lat >= 35.85 && lat <= 35.93 && lon >= -5.38 && lon <= -5.27) return true;
        // Melilla
        if (lat >= 35.25 && lat <= 35.33 && lon >= -3.00 && lon <= -2.90) return true;
        // Islas Baleares
        if (lat >= 38.60 && lat <= 40.15 && lon >= 1.15 && lon <= 4.40) return true;
        // Península (descarta Marruecos, Golfo de Vizcaya y todo lo que queda fuera del recuadro ibérico)
        if (lat < 36.00 || lat > 43.85 || lon < -9.35 || lon > 3.35) return false;
        // Pirineos / frontera norte con Francia (aprox. Irún [-1.78, 43.40] → Portbou [3.17, 42.45])
        if (lon > -1.78 && lat > 43.40 - (lon + 1.78) * 0.19) return false;
        // Galicia (norte de Portugal)
        if (lat >= 41.82) return true;
        // Frontera oeste peninsular excluyendo Portugal (Miranda do Douro → Ayamonte)
        if (lat >= 41.55) return lon >= -6.65;
        if (lat >= 41.20) return lon >= -6.55;
        if (lat >= 39.70) return lon >= -6.88;
        if (lat >= 38.00) return lon >= -7.15;
        return lon >= -7.42;
    }

    /** ¿Pasa la ruta cerca o por dentro de España? Entonces merecen la pena los datos de la DGT. */
    static boolean nearSpain(double[] lat, double[] lon) {
        if (lat == null || lon == null) return false;
        int n = Math.min(lat.length, lon.length);
        for (int i = 0; i < n; i++) {
            if (inSpain(lat[i], lon[i])) return true;
        }
        return false;
    }

    /** ¿Está el usuario o dispositivo ubicado en España? (GPS / última posición conocida, o país de red/SIM/idioma si no hay ubicación). */
    static boolean isSpainUser(Context ctx) {
        if (ctx != null) {
            double[] here = RoutePlanner.lastKnown(ctx);
            if (here != null && !Double.isNaN(here[0]) && !Double.isNaN(here[1])) {
                return inSpain(here[0], here[1]);
            }
            try {
                TelephonyManager tm = (TelephonyManager) ctx.getSystemService(Context.TELEPHONY_SERVICE);
                if (tm != null) {
                    String net = tm.getNetworkCountryIso();
                    if (net != null && !net.trim().isEmpty()) return "es".equalsIgnoreCase(net.trim());
                    String sim = tm.getSimCountryIso();
                    if (sim != null && !sim.trim().isEmpty()) return "es".equalsIgnoreCase(sim.trim());
                }
            } catch (SecurityException ignored) {
            }
        }
        return "es".equalsIgnoreCase(Locale.getDefault().getCountry());
    }

    /** Los puntos guardados (cargándolos del móvil la primera vez); null si no hay. */
    static synchronized List<Site> sites(Context ctx) {
        if (sites != null || triedLoad) return sites;
        triedLoad = true;
        File f = new File(ctx.getFilesDir(), FILE);
        if (!f.exists()) return null;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String head = r.readLine();
            long at = head == null ? 0 : Long.parseLong(head.trim());
            List<Site> out = new ArrayList<>();
            String line;
            boolean oldFormat = false;
            while ((line = r.readLine()) != null) {
                Site s = fromLine(line);
                if (s != null) out.add(s);
                if (out.size() == 1 && line.split("\t", -1).length < 12) oldFormat = true;
            }
            // Guardados sin el municipio (versiones de antes): valen mientras, pero se vuelven a descargar ya.
            setSites(out, oldFormat ? 0 : at);
            L.i("cargadores DGT: " + out.size() + " puntos del móvil (de hace " + (System.currentTimeMillis() - at) / 86_400_000L + " días)");
            return sites;
        } catch (IOException | RuntimeException e) {
            L.w("cargadores DGT: no se pudieron leer los guardados (" + e.getClass().getSimpleName() + ")");
            return null;
        }
    }

    /** Tras un fallo, no se vuelve a intentar hasta pasado esto. */
    static final long RETRY_MS = 30L * 60_000L;
    private static volatile long lastTryMs;

    /** ¿Hay que descargarlos (no hay, o tienen más de MAX_AGE_MS; y no falló hace poco)? */
    static boolean stale(Context ctx) {
        List<Site> s = sites(ctx);
        long now = System.currentTimeMillis();
        if (lastTryMs > 0 && now - lastTryMs < RETRY_MS) return false;
        synchronized (DgtChargers.class) {
            return s == null || now - loadedAtMs > MAX_AGE_MS;
        }
    }

    /** Si no hay puntos o son viejos, los descarga en otro hilo (al terminar sube version). */
    static void refreshIfStale(Context ctx) {
        if (downloading || !stale(ctx)) return;
        Context app = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
        Thread t = new Thread(() -> refresh(app), "hql-dgt");
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    /** Descarga, lee y guarda (llamar fuera del hilo principal). true si quedaron al día. */
    static boolean refresh(Context ctx) {
        synchronized (DgtChargers.class) {
            if (downloading) return false;
            downloading = true;
        }
        long t0 = System.currentTimeMillis();
        try {
            HttpURLConnection con = (HttpURLConnection) new URL(URL_XML).openConnection();
            con.setConnectTimeout(15_000);
            con.setReadTimeout(90_000);
            con.setRequestProperty("User-Agent", Http.USER_AGENT);
            int code = con.getResponseCode();
            if (code != 200) throw new IOException("HTTP " + code);
            List<Site> out;
            try (InputStream in = con.getInputStream()) {
                out = parse(in);
            }
            if (out.size() < 1000) throw new IOException("solo " + out.size() + " puntos");
            long now = System.currentTimeMillis();
            lastTryMs = 0;
            save(ctx, out, now);
            synchronized (DgtChargers.class) {
                setSites(out, now);
            }
            L.i(String.format(Locale.US, "cargadores DGT: %d puntos al día en %.1f s", out.size(), (now - t0) / 1000.0));
            return true;
        } catch (Exception e) {
            L.w("cargadores DGT: no se pudieron descargar (" + Http.safeError(e) + ")");
            lastTryMs = System.currentTimeMillis();
            return false;
        } finally {
            downloading = false;
        }
    }

    private static void setSites(List<Site> out, long at) {
        sites = out;
        loadedAtMs = at;
        Map<String, List<Site>> g = new HashMap<>();
        for (Site s : out) {
            String k = ChargerCache.tileOf(s.lat, s.lon);
            List<Site> l = g.get(k);
            if (l == null) g.put(k, l = new ArrayList<>());
            l.add(s);
        }
        grid = g;
        version++;
    }

    /**
     * Los puntos de una cuadrícula (ChargerCache.tileOf), o null si la DGT no tiene ninguno en ella: fuera de España (o
     * en una cuadrícula española sin cargadores), donde siguen valiendo los de OpenStreetMap.
     */
    static synchronized List<Site> inTile(String tile) {
        return grid == null ? null : grid.get(tile);
    }

    /** Para las pruebas: unos puntos como si fueran los descargados. */
    static synchronized void setForTest(List<Site> out) {
        triedLoad = true;
        setSites(out, System.currentTimeMillis());
    }

    // ------------------------------------------------------------------ DATEX II (sin red: se prueba en el PC)

    /**
     * Lee la publicación de la DGT: por cada energyInfrastructureSite, su nombre, coordenadas, operador y, de sus
     * conectores, la potencia (W) y el voltaje en continua (mode4DC) y en alterna, y los tipos de enchufe.
     */
    static List<Site> parse(InputStream in) throws Exception {
        XmlPullParser xp = XmlPullParserFactory.newInstance().newPullParser();
        xp.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
        xp.setInput(in, "UTF-8");
        List<Site> out = new ArrayList<>();
        Site cur = null;
        // Contexto: dentro del nombre del sitio (no del de un punto), del operador, de un conector.
        int depth = 0;
        int siteDepth = -1;
        int siteNameDepth = -1;
        int operatorDepth = -1;
        boolean inPoint = false;
        boolean inConnector = false;
        String connType = "";
        String connMode = "";
        double connW = 0;
        double connV = 0;
        String text = null;
        for (int ev = xp.getEventType(); ev != XmlPullParser.END_DOCUMENT; ev = xp.next()) {
            if (ev == XmlPullParser.START_TAG) {
                depth++;
                String n = xp.getName();
                text = null;
                if (n.endsWith("energyInfrastructureSite")) {
                    cur = new Site();
                    String id = xp.getAttributeValue(null, "id");
                    cur.id = id == null ? "" : id;
                    siteDepth = depth;
                } else if (cur != null) {
                    if (n.endsWith(":name") && depth == siteDepth + 1) siteNameDepth = depth;
                    else if (n.endsWith(":operator")) operatorDepth = depth;
                    else if (n.endsWith("refillPoint")) {
                        inPoint = true;
                        cur.points++;
                    } else if (n.endsWith(":connector") && inPoint) {
                        inConnector = true;
                        connType = "";
                        connMode = "";
                        connW = 0;
                        connV = 0;
                    }
                }
            } else if (ev == XmlPullParser.TEXT) {
                text = xp.getText();
            } else if (ev == XmlPullParser.END_TAG) {
                String n = xp.getName();
                String t = text == null ? "" : text.trim();
                if (cur != null) {
                    if (n.endsWith(":value") && siteNameDepth > 0 && cur.name.isEmpty()) cur.name = t;
                    else if (n.endsWith(":value") && operatorDepth > 0 && cur.operator.isEmpty()) cur.operator = t;
                    else if (n.endsWith(":value") && t.startsWith(TOWN) && cur.town.isEmpty()) cur.town = t.substring(TOWN.length()).trim();
                    else if (n.endsWith(":latitude")) cur.lat = num(t);
                    else if (n.endsWith(":longitude")) cur.lon = num(t);
                    else if (inConnector && n.endsWith(":connectorType")) connType = t;
                    else if (inConnector && n.endsWith(":chargingMode")) connMode = t;
                    else if (inConnector && n.endsWith(":maxPowerAtSocket")) connW = num(t);
                    else if (inConnector && n.endsWith(":voltage")) connV = num(t);
                    if (depth == siteNameDepth && n.endsWith(":name")) siteNameDepth = -1;
                    if (depth == operatorDepth && n.endsWith(":operator")) operatorDepth = -1;
                    if (inConnector && n.endsWith(":connector")) {
                        inConnector = false;
                        boolean dc = connMode.toUpperCase(Locale.ROOT).contains("DC") || connType.toLowerCase(Locale.ROOT).contains("combo")
                                || connType.toLowerCase(Locale.ROOT).contains("chademo");
                        double kw = connW / 1000.0;
                        if (kw > 2000) kw = 0; // datos imposibles
                        if (dc) {
                            cur.sockets |= ChargerFilter.SOCKET_DC;
                            cur.dcKw = Math.max(cur.dcKw, kw);
                            if (connV > 0 && connV <= 1500) cur.dcVolts = Math.max(cur.dcVolts, connV);
                        } else {
                            cur.sockets |= ChargerFilter.SOCKET_AC;
                            cur.acKw = Math.max(cur.acKw, kw);
                        }
                        String ty = connType.toLowerCase(Locale.ROOT);
                        if (ty.contains("combo")) cur.ccs = true;
                        else if (ty.contains("chademo")) cur.chademo = true;
                        else if (ty.contains("t2") || ty.contains("type2")) cur.type2 = true;
                    }
                    if (n.endsWith("refillPoint")) inPoint = false;
                    if (depth == siteDepth && n.endsWith("energyInfrastructureSite")) {
                        if (!Double.isNaN(cur.lat) && !Double.isNaN(cur.lon) && (cur.lat != 0 || cur.lon != 0)) out.add(cur);
                        cur = null;
                        siteDepth = -1;
                    }
                }
                text = null;
                depth--;
            }
        }
        return out;
    }

    private static double num(String s) {
        try {
            return Double.parseDouble(s.replace(',', '.'));
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    // ------------------------------------------------------------------ guardado compacto (una línea por punto)

    /** Lo que antecede al municipio en las líneas de la dirección de cada punto. */
    static final String TOWN = "Municipio: ";

    static String toLine(Site s) {
        return String.format(Locale.US, "%s\t%.6f\t%.6f\t%s\t%s\t%.1f\t%.1f\t%.0f\t%d\t%d\t%d\t%s", clean(s.id), s.lat, s.lon, clean(s.name),
                clean(s.operator), s.dcKw, s.acKw, s.dcVolts, s.sockets, (s.ccs ? 1 : 0) | (s.chademo ? 2 : 0) | (s.type2 ? 4 : 0) | s.hours << 3, s.points,
                clean(s.town));
    }

    static Site fromLine(String line) {
        String[] p = line.split("\t", -1);
        if (p.length < 11) return null;
        try {
            Site s = new Site();
            s.id = p[0];
            s.lat = Double.parseDouble(p[1]);
            s.lon = Double.parseDouble(p[2]);
            s.name = p[3];
            s.operator = p[4];
            s.dcKw = Double.parseDouble(p[5]);
            s.acKw = Double.parseDouble(p[6]);
            s.dcVolts = Double.parseDouble(p[7]);
            s.sockets = Integer.parseInt(p[8]);
            int k = Integer.parseInt(p[9]);
            s.ccs = (k & 1) != 0;
            s.chademo = (k & 2) != 0;
            s.type2 = (k & 4) != 0;
            // En el mismo número, para que las líneas guardadas antes se sigan leyendo (horario: sin saber).
            s.hours = (k >> 3) & 3;
            s.points = Integer.parseInt(p[10]);
            if (p.length > 11) s.town = p[11];
            return s;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim();
    }

    /**
     * Puro: ¿el nombre es un código y no un nombre? Media publicación trae códigos («GU-Guadalajara-008»,
     * «22XP22T3KKJAK00963», «ES*IBD*E5860»: una sola palabra con cifras) y los de Tesla, «Getafe, Spain».
     */
    static boolean codeName(String name) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) return true;
        if (n.endsWith(", Spain") || n.endsWith(", España")) return true;
        return n.indexOf(' ') < 0 && n.matches(".*\\d.*");
    }

    /**
     * Puro: el nombre que se enseña. Con un código por nombre (codeName), la marca y el municipio («Tesla · Getafe»,
     * «Iberdrola · Guadalajara»): la red conocida o, si no, el operador sin la forma jurídica. Un nombre de verdad
     * («IONITY Saelices», «Zunder Lleida») se queda.
     */
    static String displayName(String name, String operator, String network, String town) {
        String n = name == null ? "" : name.trim();
        if (!codeName(n)) return n;
        String brand = network != null && !network.equals(ChargerFilter.OTHER) ? ChargerFilter.label(network) : shortOperator(operator);
        String t = townName(town);
        if (t.isEmpty() && n.endsWith(", Spain")) t = n.substring(0, n.length() - 7).trim();
        if (t.isEmpty() && n.endsWith(", España")) t = n.substring(0, n.length() - 8).trim();
        if (!brand.isEmpty() && !t.isEmpty()) return brand + " · " + t;
        if (!t.isEmpty()) return t;
        if (!brand.isEmpty()) return brand;
        return n;
    }

    private static final java.util.Set<String> LOWER_WORDS = new java.util.HashSet<>(java.util.Arrays.asList(
            "de", "del", "la", "las", "los", "el", "y", "e", "i", "d", "en", "por"));

    /**
     * Puro: un nombre de OpenStreetMap con el país pegado, como los de Tesla («Madrid, Spain - Plaza de los Mostenses»):
     * sin el país y con la marca delante si no la lleva («Tesla · Madrid - Plaza de los Mostenses»). Los demás, igual.
     */
    static String withoutCountry(String name, String network) {
        String n = name == null ? "" : name.trim();
        String cut = n.replaceAll(",\\s*(Spain|España)\\b", "").trim();
        if (cut.equals(n) || cut.isEmpty()) return n;
        String brand = network != null && !network.equals(ChargerFilter.OTHER) ? ChargerFilter.label(network) : "";
        return brand.isEmpty() || cut.toLowerCase(Locale.ROOT).contains(brand.toLowerCase(Locale.ROOT)) ? cut : brand + " · " + cut;
    }

    /** Puro: el municipio como se dice, con el artículo delante («Ejido, El» → «El Ejido», «Hospitalet de Llobregat, L'» → «L'Hospitalet de Llobregat»). */
    static String townName(String town) {
        String t = town == null ? "" : town.trim();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(.+), (El|La|Los|Las|Les|Els|Es|Sa|O|A|Os|As|L'|L’|S')$").matcher(t);
        if (!m.matches()) return t;
        String art = m.group(2);
        return art.endsWith("'") || art.endsWith("’") ? art + m.group(1) : art + " " + m.group(1);
    }

    /** Puro: el operador para enseñar: sin la forma jurídica («, S.L.», « S.A.U.»…) y, si viene todo en mayúsculas, como nombre. */
    static String shortOperator(String operator) {
        String o = operator == null ? "" : operator.trim();
        // Tras la coma, la forma jurídica o algo más («…, S.L.», «…, SOCIEDAD LIMITADA»).
        if (o.indexOf(',') > 2) o = o.substring(0, o.indexOf(',')).trim();
        o = o.replaceAll("(?i)[,.]?\\s+(s\\.?\\s?l\\.?\\s?u?\\.?|s\\.?\\s?a\\.?\\s?u?\\.?|s\\.?\\s?coop\\.?.*|sociedad .*)$", "").trim();
        // Las alemanas (registro de la Bundesnetzagentur): «GmbH», «AG und Co.KG», «GmbH & Co. KG», «SE», «mbH»…
        o = o.replaceAll("(?i)\\s+(gmbh\\b.*|ag\\b.*|se|kg|mbh|e\\.\\s?v\\.)$", "").trim();
        if (o.length() > 2 && o.equals(o.toUpperCase(Locale.ROOT)) && o.matches(".*[A-ZÁÉÍÓÚÑ].*")) {
            StringBuilder b = new StringBuilder();
            for (String w : o.toLowerCase(Locale.ROOT).split(" ")) {
                if (w.isEmpty()) continue;
                if (b.length() > 0) b.append(' ');
                b.append(b.length() > 0 && LOWER_WORDS.contains(w) ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1));
            }
            o = b.toString();
        }
        return o.length() > 28 ? o.substring(0, 28).trim() + "…" : o;
    }

    private static void save(Context ctx, List<Site> out, long at) throws IOException {
        File f = new File(ctx.getFilesDir(), FILE);
        File tmp = new File(ctx.getFilesDir(), FILE + ".tmp");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8)) {
            w.write(Long.toString(at));
            w.write('\n');
            for (Site s : out) {
                w.write(toLine(s));
                w.write('\n');
            }
        }
        if (!tmp.renameTo(f)) throw new IOException("no se pudo guardar");
    }
}
