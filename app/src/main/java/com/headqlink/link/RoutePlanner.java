package com.headqlink.link;

import com.andrerinas.openheadunit.R;

import android.content.Context;
import android.net.Uri;
import android.os.SystemClock;

import com.andrerinas.openheadunit.aap.NavTap;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Plan de la ruta que navega Android Auto, para la pestaña "Ruta" de la sección Coche.
 *
 * AA solo da el destino (texto), la distancia y el tiempo restantes; el trazado se reconstruye con
 * servicios abiertos: Nominatim (destino → coordenadas), OSRM (ruta), Open-Meteo (elevación y
 * tiempo previsto en cada tramo a la hora de paso) y Overpass/OSM (cargadores junto a la ruta).
 * Con EnergyModel se estima la energía de cada tramo y el % de batería al llegar. La ruta de OSRM
 * puede no coincidir exactamente con la de Google Maps: es una aproximación y así se indica.
 *
 * La energía de cada tramo tiene dos partes: la de las cuestas (física: subir cuesta, bajar recupera) y la de la
 * conducción (aire, rodadura, arrancar y frenar en ciudad, climatización). La segunda se ajusta con lo que gastó el
 * coche de verdad en las últimas rutas (RouteCalibration): al llegar, se compara lo previsto con la bajada real del %
 * de la nube de Leapmotor.
 */
final class RoutePlanner {
    static final class Charger {
        /** Id estable de su fuente («dgt:…», «osm:node…»), o "" si no tiene (ChargerMarks.key usa entonces la posición). */
        String id = "";
        String name;
        String detail;
        double lat;
        double lon;
        double kmAlong;
        /** Potencia para el plan y la pantalla: la de OpenStreetMap o, si falta, la estimada (kwSource). 0: desconocida. */
        double maxKw;
        /** De dónde sale maxKw: ChargerFilter.KW_TAGGED, KW_NETWORK, KW_SOCKETS o KW_UNKNOWN. */
        int kwSource = ChargerFilter.KW_TAGGED;
        /** Solo enchufes de alterna (Tipo 2, Schuko…): lento seguro. */
        boolean acOnly;
        /** Red (ChargerFilter: «tesla», «zunder»… u OTHER). */
        String network = ChargerFilter.OTHER;
        /** Voltaje máximo en continua (V): 920, 1000 en los de alto voltaje; 400–500 en los de antes. 0: no se sabe. */
        double maxVolts;
        /** De dónde sale: OpenStreetMap o el registro oficial de la DGT (SOURCE_*). */
        int source = SOURCE_OSM;
        static final int SOURCE_OSM = 0;
        static final int SOURCE_DGT = 1;
        /** Alemania (AdHocPrices): está donde hay precios ad hoc, y el de ahora (€/kWh con IVA; NaN si no se sabe). */
        boolean adHocArea;
        double adHocKwh = Double.NaN;
        /** …y lo que se cobra aparte: €/min desde el minuto adHocMinFrom y lo fijo por carga (NaN: nada). */
        double adHocMin = Double.NaN;
        int adHocMinFrom;
        double adHocSession = Double.NaN;
        /** Horario (ChargerFilter.HOURS_*): del registro oficial alemán o de OpenStreetMap. */
        int hours = ChargerFilter.HOURS_UNKNOWN;
    }

    static final class Plan {
        String destination;
        double destLat;
        double destLon;
        int n;
        double[] lat;
        double[] lon;
        double[] km;
        double[] elev;
        double[] headwind;
        double[] temp;
        /** Segundos de cada tramo (el i va del punto i-1 al i), con los que se calculó su velocidad y su gasto. */
        double[] segS;
        double[] kwhCum;
        /** La parte de kwhCum que se debe a las cuestas (kWh acumulados; negativa si se recupera bajando). */
        double[] gravCum;
        /** Factor de ajuste a la conducción real con el que se calculó (RouteCalibration). */
        double factor = 1.0;
        /** Gasto extra del coche que lleva la previsión: kW por hora y kWh fijos al salir. */
        double overheadKw;
        double overheadTripKwh;
        double totalKm;
        long totalSeconds;
        /** Los tiempos son los de Google (con tráfico), repartidos por tramos. */
        boolean googleTime;
        /** Al hacerlo, ninguna ruta se parecía a la de Google (va a otro sitio): no se rehace por diferir de ella. */
        boolean googleMismatch;
        /**
         * Es la ruta que guía Google Maps (se comparó con la suya y encaja). Si no (Maps no guiaba, o un viaje con paradas),
         * es una ruta propia: puede ir por otra carretera que la que se acabe haciendo, y la pestaña Ruta lo dice.
         */
        boolean googleMatched;
        /**
         * Al hacerla, los km de este plan por cada km de Google Maps hasta su final (NaN sin Google). La ruta propia puede
         * salir más larga que la de Google y no encontrar otra mejor (20-10: 82 km frente a 72,6): el vigilante de «Google
         * ha cambiado de ruta» compara con esta proporción, no con que coincidan (si no, recalculaba cada 35 s y el
         * avance se quedaba en el km 0).
         */
        double googleRatio0 = Double.NaN;
        /**
         * El plan no cuadra con Google Maps y recalcular no lo arregla (20-10: recalculaba cada 30 s, el avance se quedaba
         * en el km 0 y avisó de un radar de una vía paralela): ya no se rehace por salirse del trazado, «Faltan» son los km
         * de Google y los radares se buscan por la carretera por la que se va.
         */
        volatile boolean doubt;
        /**
         * Km del viaje ya hechos antes de este plan (recálculos y reconexiones de la misma ruta): la gráfica sigue desde el
         * principio del viaje (20-10: cada recálculo la volvía a poner en el km 0).
         */
        double kmBase;
        /** El relieve de lo ya recorrido en el viaje (km del viaje y altitud), o null. */
        double[] histKm;
        double[] histElev;
        /** Km del viaje donde se recalculó o se volvió a planificar (líneas en la gráfica). */
        double[] marks = new double[0];
        /**
         * Km que cuenta Google Maps por cada km de este plan en lo que falta (mapsRatio): Maps puede ir por otra carretera
         * y, con las paradas añadidas, entra y sale de cada cargador. Multiplica el gasto de lo que falta y las distancias
         * que se enseñan. 1 mientras Maps no guíe esta ruta.
         */
        volatile double mapsRatio = 1;
        /** Sin alturas (los servicios no respondían): la ruta es llana, sin cuestas (RoutePlanner.elevations). */
        boolean flatElevation;
        /**
         * El trazado con detalle (un punto cada TRACE_STEP_M como poco; lat, lon y km), para lo que necesita la forma de la
         * carretera: los radares de la ruta (RoadInfo). lat/lon de arriba van cada 200 m o más y en las curvas se salen.
         */
        double[] traceLat = new double[0];
        double[] traceLon = new double[0];
        double[] traceKm = new double[0];
        double destTemp = Double.NaN;
        double destWind = Double.NaN;
        double destRain = Double.NaN;
        int destCode = -1;
        /** Cargadores junto a la ruta, por km. Se sustituye entera cuando llegan más (chargerVersion sube). */
        volatile List<Charger> chargers = new ArrayList<>();
        /** Tramos [km desde, km hasta] sin datos de cargadores (OpenStreetMap no respondió): se reintentan. */
        volatile List<double[]> chargerGaps = new ArrayList<>();
        /** Cuadrículas de la caché de cargadores que cubren la ruta, y las que aún faltan. */
        List<String> routeTiles = new ArrayList<>();
        volatile List<String> missingTiles = new ArrayList<>();
        volatile int chargerVersion;
        /** Versión de los puntos oficiales (DGT, Bundesnetzagentur y Suiza) con la que se hizo la lista (OfficialChargers.version). */
        int dgtVersion = -1;
        /** La ruta pasa por Suiza: mientras dure, se pide el estado en directo de sus cargadores (SwissChargers). */
        volatile boolean swiss;
        /** La ruta pasa por Alemania: las cuadrículas de precios ad hoc (AdHocPrices) que toca; null si no. */
        volatile List<String> adHocTiles;
        /** Cuántos cargadores de la lista salen de la DGT. */
        volatile int dgtCount;
        /** Cuadrículas con datos de la DGT a las que aún les faltan los de OpenStreetMap (se piden en segundo plano). */
        volatile List<String> osmPending = new ArrayList<>();
        /** Índice del punto de la ruta más cercano a la posición actual. */
        volatile int progress;
        /** Hora (de pared) a la que se calculó. */
        long builtAtMs;
        /** Hora (de pared) de salida con la que se calculó el tiempo de cada tramo (borrador del móvil); 0: al calcularla. */
        long departAtMs;
        // Para comparar al llegar: la primera lectura de la nube tras calcularla (NaN: aún no) y el punto de la ruta.
        double startSoc = Double.NaN;
        double startOdo = Double.NaN;
        double startCap = Double.NaN;
        double startFuel = Double.NaN;
        int startProgress;
        /** Hora (de pared) de la llegada (o de «Terminar ruta»), o 0. */
        long arrivedAtMs;
        /** Punto de la ruta hasta el que se hizo (al llegar, el final; al terminarla antes, donde se estaba); -1 sin llegar. */
        int endProgress = -1;
        /** Lo previsto y lo real al llegar (kWh); NaN hasta saberlo. */
        volatile double arrivalPredictedKwh = Double.NaN;
        volatile double arrivalRealKwh = Double.NaN;
        /** Al llegar: % previsto y real de batería, km hechos y lo que bajó la batería (puntos); NaN hasta saberlo. */
        volatile double arrivalPredictedPct = Double.NaN;
        volatile double arrivalRealPct = Double.NaN;
        volatile double arrivalKm = Double.NaN;
        volatile double arrivalDropPct = Double.NaN;
        boolean arrivalDone;
        // Viaje con paradas intermedias o de ida y vuelta: los puntos tras la salida, en orden (las paradas, el destino y,
        // de ida y vuelta, la vuelta a la salida), el km de la ruta en el que está cada uno y cuál es el destino (-1 si ya
        // se ha pasado). Con un solo destino, vacío.
        List<Place> waypoints = new ArrayList<>();
        double[] waypointKm = new double[0];
        int destIndex = -1;
        boolean roundTrip;

        /** Es un viaje de varios tramos (paradas o ida y vuelta). */
        boolean multi() {
            return waypoints.size() > 1;
        }
    }

    private static RoutePlanner instance;

    // Modo prueba (coche virtual, sin coche): rutas reales desde el GPS o desde la salida elegida, con un % de prueba
    // que se cambia a mano, sin guardar nada del viaje ni ajustar la previsión.
    private static volatile boolean testMode;
    /** Salida elegida en el modo prueba, o null: el GPS. */
    private static volatile Place testOrigin;
    private static volatile double testSoc = Double.NaN;

    static boolean testMode() {
        return testMode;
    }

    static Place testOrigin() {
        return testMode ? testOrigin : null;
    }

    /** Entra o sale del modo prueba (al salir se olvidan la salida, el % y el destino elegidos). */
    static void setTestMode(boolean on) {
        testMode = on;
        testOrigin = null;
        testSoc = Double.NaN;
        if (!on) setManualDestination(null);
        L.i("ruta: modo prueba " + (on ? "activado (coche virtual)" : "desactivado"));
    }

    /** Modo prueba: la salida (null: el GPS); la ruta se rehace enseguida desde ahí. */
    static void setTestOrigin(Place pl) {
        if (!testMode) return;
        testOrigin = pl;
        L.i("ruta: salida de prueba " + (pl == null ? "el GPS" : "elegida a mano"));
        RoutePlanner r = instance;
        if (r == null || r.demo) return;
        r.plan = null;
        r.lastAttemptMs = 0;
        r.failedDestination = null;
        new Thread(() -> {
            try {
                r.step();
            } catch (Exception e) {
                L.w("ruta: " + Http.safeError(e));
            }
        }, "route-now").start();
    }

    private final Context ctx;
    private final CarSensors sensors;
    private volatile boolean running;
    private volatile Plan plan;
    private volatile String status = noRoute();
    private static String noRoute() {
        return Str.get(R.string.hql_route_none);
    }

    /**
     * Google Maps navega, aquí no hay destino y su tarjeta se leerá en cuanto se vea Android Auto (había una pantalla
     * nuestra delante): sus km, para que la pestaña Ruta lo diga en vez de «¿A dónde vamos?» a secas (18-10). NaN si no.
     */
    static double mapsWaitingKm() {
        if (readWantedMs == 0 || manual != null) return Double.NaN;
        MapsNavListener.Info mi = MapsNavListener.ongoing();
        return MapsNavListener.routing(mi) ? mi.remainingM / 1000.0 : Double.NaN;
    }
    /**
     * Destino elegido en la pestaña Ruta. Hace falta porque Android Auto solo nos manda la próxima
     * maniobra: con el cuadro de instrumentos que anuncia Open Headunit (ImageCodesOnly) no llegan
     * ni el destino ni la distancia total.
     */
    private static volatile Place manual;
    /** Paradas intermedias del viaje elegido aquí (como mucho SavedPlaces.MAX_VIA) y si vuelve a la salida. */
    private static volatile List<Place> vias = new ArrayList<>();

    /** Lo recorrido del viaje en curso, para el plan siguiente de la misma ruta (recálculo o reconexión). */
    static final class RouteCarry {
        String dest;
        double kmBase;
        double[] histKm = new double[0];
        double[] histElev = new double[0];
        double[] marks = new double[0];
        long atMs;
    }

    /** Como mucho, tantos puntos del relieve de lo recorrido. */
    static final int MAX_HIST = 400;
    private static volatile RouteCarry carry;
    /** Para guardar el viaje en curso (TripMemory): el contexto de la app y lo último guardado de Maps. */
    private static volatile Context memCtx;
    private static volatile int rememberedTotalM = -1;
    private static volatile boolean rememberedGuessed;
    private static volatile boolean roundTrip;
    /**
     * El destino lo ha deducido la app de la navegación de Google Maps (DestGuess), no lo ha elegido nadie: se quita si
     * Maps deja de navegar y se comprueba con los km de Maps en cuanto hay plan.
     */
    private static volatile boolean guessed;
    private static volatile boolean guessChecked;
    /**
     * «Añadir a Maps» (reloj de arranque; 0: nada pendiente): cuando Maps empiece la navegación nueva, con las paradas, la
     * ruta vuelve a ir unida a Maps (guessed): si el conductor la quita allí, se quita aquí (16-10).
     */
    private static volatile long relinkAfterMs;
    /** A menos de esto de una parada de carga del plan, que Maps deje de navegar no quita la ruta (llegada a la parada). */
    static final double STOP_KEEP_KM = 1.0;
    private boolean keptAtStopLogged;
    /** Para el próximo setTrip: es la suposición (y si ya está comprobada). */
    private static volatile boolean nextGuess;
    private static volatile boolean nextGuessChecked;
    /** Ya se ha deducido o preguntado en esta navegación de Maps (no se vuelve a preguntar hasta que acabe). */
    private static volatile boolean guessAsked;
    /** True si guessAsked se disparó mediante NavTap (sin notificación de Google Maps). */
    private static volatile boolean askedFromNavTap;
    static final long NAV_TAP_FALLBACK_WAIT_MS = 4_000L;
    /**
     * La navegación de Maps de la que es guessAsked (su inicio, MapsNavListener.Info.startedMs): con otra, se vuelve a
     * preguntar aunque esta no se viera terminar (empezó con un destino aquí, que luego se quitó).
     */
    private static volatile long askedNavMs;
    /**
     * El destino leído de Maps ya está puesto y falta su tarjeta «Ruta a…»: sale con el primer plan de carga (con sus
     * paradas, si hacen falta) o, si el plan tarda, pasado ROUTE_CARD_WAIT_MS sin ellas (DestGuessListener.onMapsRoute).
     */
    private static volatile RouteOffer routeOffer;
    static final long ROUTE_CARD_WAIT_MS = 30_000;

    private static final class RouteOffer {
        final String name;
        final double km;
        final long atMs = SystemClock.elapsedRealtime();

        RouteOffer(String name, double km) {
            this.name = name;
            this.km = km;
        }
    }

    /** Sin tocar la pantalla del coche durante esto antes de leer Maps (para no tocarlo mientras lo usa el conductor). */
    static final long IDLE_BEFORE_READ_MS = 4000;
    /**
     * Al entrar se esperan EXISTING_WAIT_MS (que Android Auto enseñe Maps) y se mira si Maps ya navegaba (una ruta de
     * antes), para el log. existingDecided: ya se ha mirado.
     */
    static final long EXISTING_WAIT_MS = 10_000;
    private volatile boolean existingDecided;
    private final long startedMs = SystemClock.elapsedRealtime();
    /**
     * Hay que leer la tarjeta de Maps (reloj de arranque; 0: no): se lee en cuanto se vea AA (vale READ_WANT_MS). Para
     * cuando Maps empieza a navegar con una pantalla nuestra delante.
     */
    private static volatile long readWantedMs;
    static final long READ_WANT_MS = 10 * 60_000L;
    /** Lo que se descartó en esta navegación (el plan no cuadró, o «No es»): no se vuelve a proponer. */
    private static final java.util.Set<String> guessRejected = java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    static List<Place> vias() {
        return DemoMode.active() ? new ArrayList<>() : new ArrayList<>(vias);
    }

    static boolean roundTrip() {
        return !DemoMode.active() && roundTrip;
    }

    /** Un lugar buscado (Nominatim). */
    static final class Place {
        String name;
        String detail;
        double lat;
        double lon;
    }

    /** Navegación proyectada en marcha, sea por notificación de Google Maps o por el canal AAP NavTap. */
    static boolean mapsOrNavRouting() {
        if (MapsNavListener.routing()) return true;
        NavTap.Info ni = NavTap.getInfo();
        return ni != null && ni.active;
    }

    /** El destino salió de la navegación que ya lleva Google Maps (y AA/Maps sigue navegando): ya va hacia allí. */
    static boolean followingMaps() {
        return guessed && mapsOrNavRouting();
    }

    static Place manualDestination() {
        if (DemoMode.active()) return DemoMode.place();
        return manual;
    }

    /** Fija (o quita, con null) el destino elegido en el coche, sin paradas; la ruta se calcula enseguida. */
    static void setManualDestination(Place pl) {
        setTrip(pl, null, false);
    }

    /**
     * Fija el viaje elegido en el coche: el destino (null: ninguno), las paradas intermedias por el camino (como mucho
     * SavedPlaces.MAX_VIA) y si vuelve a la salida. La ruta se calcula enseguida.
     */
    static void setTrip(Place pl, List<Place> via, boolean round) {
        // Otro viaje: sin el límite de velocidad del anterior.
        speedCapKmh = 0;
        if (DemoMode.active()) {
            DemoMode.setPlace(pl);
            return;
        }
        List<Place> v = new ArrayList<>();
        if (pl != null && via != null) for (Place x : via) if (x != null && v.size() < SavedPlaces.MAX_VIA) v.add(x);
        vias = v;
        roundTrip = pl != null && round;
        // Antes de calcular (el cálculo va en otro hilo): si es el destino deducido de Maps o uno elegido a mano.
        guessed = pl != null && nextGuess;
        guessChecked = nextGuessChecked;
        relinkAfterMs = 0;
        nextGuess = false;
        nextGuessChecked = false;
        if (pl != null && (!v.isEmpty() || round)) L.i("ruta: viaje con " + v.size() + " paradas" + (round ? ", ida y vuelta" : ""));
        manual = pl;
        RouteCarry tc = carry;
        if (pl == null || tc == null || !pl.name.equals(tc.dest)) carry = null;
        rememberTrip(pl, v, roundTrip);
        RoutePlanner r = instance;
        if (r != null) {
            // Una ruta ya terminada (llegada o «Terminar ruta») sigue esperando el dato del coche para cerrar sus cuentas.
            Plan old = r.plan;
            if (old != null && old.arrivedAtMs != 0 && !old.arrivalDone) r.finishing = old;
            r.plan = null;
            r.lastAttemptMs = 0;
            r.failedDestination = null;
            r.status = pl != null ? Str.get(R.string.hql_route_calculating, pl.name) : noRoute();
            new Thread(() -> {
                try {
                    r.step();
                } catch (Exception e) {
                    L.w("ruta: " + Http.safeError(e));
                }
            }, "route-now").start();
        }
    }

    /** Guarda el viaje en curso (o lo borra, sin destino) para retomarlo si la app se reinicia a mitad (TripMemory). */
    private static void rememberTrip(Place pl, List<Place> v, boolean round) {
        Context c = memCtx;
        if (c == null || DemoMode.active()) return;
        if (pl == null) {
            if (rememberedTotalM != -2) TripMemory.clear(c);
            rememberedTotalM = -2;
            return;
        }
        TripMemory.Saved t = new TripMemory.Saved();
        t.dest = pl;
        t.vias.addAll(v);
        t.round = round;
        t.guessed = guessed;
        t.guessChecked = guessChecked;
        MapsNavListener.Info mi = MapsNavListener.ongoing();
        t.mapsTotalM = MapsNavListener.routing(mi) ? mi.totalM : -1;
        t.atMs = System.currentTimeMillis();
        RouteCarry tc = carry;
        if (tc != null && pl.name.equals(tc.dest)) {
            t.kmBase = tc.kmBase;
            t.marks = tc.marks;
            t.histKm = tc.histKm;
            t.histElev = tc.histElev;
        }
        rememberedTotalM = t.mapsTotalM;
        rememberedGuessed = t.guessed;
        TripMemory.save(c, t);
    }

    /**
     * Tras un reinicio de la app con Google Maps aún navegando: si es la ruta del viaje guardado (la misma longitud,
     * guardado hace menos de 12 h), se retoma tal cual (destino, paradas, ida y vuelta) sin leer Maps ni preguntar. Si
     * Maps lleva otra ruta, ese viaje ya no vale y se borra.
     */
    private boolean retakeTrip(MapsNavListener.Info mi) {
        TripMemory.Saved t = TripMemory.load(ctx);
        if (t == null) return false;
        if (!TripMemory.matches(t, System.currentTimeMillis(), mi.totalM)) {
            TripMemory.clear(ctx);
            rememberedTotalM = -2;
            L.i("ruta: el viaje guardado no es el de Google Maps (otra ruta o de hace mucho): lo olvido");
            return false;
        }
        guessAsked = true;
        askedNavMs = mi.startedMs;
        askedTotalM = mi.totalM;
        nextGuess = t.guessed;
        nextGuessChecked = t.guessChecked;
        L.i("ruta: retomo el viaje de antes del reinicio (" + t.vias.size() + " paradas" + (t.round ? ", ida y vuelta" : "")
                + "): Google Maps sigue con la misma ruta");
        retaken = true;
        if (t.kmBase > 0) {
            RouteCarry tc = new RouteCarry();
            tc.dest = t.dest.name;
            tc.kmBase = t.kmBase;
            tc.marks = t.marks;
            tc.histKm = t.histKm;
            tc.histElev = t.histElev;
            tc.atMs = System.currentTimeMillis();
            carry = tc;
        }
        setTrip(t.dest, t.vias, t.round);
        return true;
    }

    /** El plan que viene es el del viaje retomado: si no cuadra con Google, se olvida (checkRetaken). */
    private volatile boolean retaken;

    /**
     * El primer plan del viaje retomado: si no cuadra con Google (más de 2 km y del 25 %), ese viaje no era este (o su
     * destino quedó mal situado): se olvida y se vuelve a leer la tarjeta de Maps.
     */
    private void checkRetaken(Plan np, String dest) {
        retaken = false;
        Google gl = google(dest);
        if (np.multi() || gl == null || gl.remainingM <= 0 || !farFromGoogle(np.totalKm, gl.remainingM / 1000.0)) return;
        L.i(String.format(Locale.US, "ruta: el viaje retomado no cuadra con Google Maps (plan %.1f km, Google %.1f): lo olvido y leo su "
                + "tarjeta", np.totalKm, gl.remainingM / 1000.0));
        TripMemory.clear(ctx);
        rememberedTotalM = -2;
        manual = null;
        plan = null;
        status = noRoute();
        guessAsked = false;
    }

    /** Busca lugares por texto, primero cerca de lat/lon (llamar fuera del hilo principal). */
    static java.util.List<Place> search(String q, double lat, double lon) throws Exception {
        String url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=6&q=" + Uri.encode(q);
        if (!Double.isNaN(lat)) {
            url += String.format(Locale.US, "&viewbox=%.3f,%.3f,%.3f,%.3f", lon - 2, lat + 2, lon + 2, lat - 2);
        }
        JSONArray a = new JSONArray(Http.get(url));
        java.util.List<Place> out = new java.util.ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            Place p = new Place();
            String full = o.optString("display_name");
            String n = o.optString("name");
            p.name = n.isEmpty() ? full.split(",")[0] : n;
            p.detail = full;
            p.lat = o.getDouble("lat");
            p.lon = o.getDouble("lon");
            out.add(p);
        }
        return out;
    }

    /** Los sensores que mueven la ruta (para saber si el GPS está al día). */
    CarSensors.Snapshot sensorSnapshot() {
        return sensors == null ? new CarSensors.Snapshot() : sensors.snapshot();
    }

    /** Última posición conocida del móvil (NaN si no hay). */
    double[] position() {
        Place o = testOrigin();
        if (o != null) return new double[]{o.lat, o.lon};
        CarSensors.Snapshot s = sensorSnapshot();
        return new double[]{s.lat, s.lon};
    }
    private long lastAttemptMs;
    private String failedDestination;
    // Batería: % fijado por el usuario menos la energía estimada desde entonces.
    private double lastKwhTotal;
    /** Modo demostración: la ruta y la batería son las de DemoMode (sin red y sin tocar los ajustes). */
    private final boolean demo;

    private RoutePlanner(Context ctx) {
        this(ctx, false);
    }

    private RoutePlanner(Context ctx, boolean draft) {
        this.ctx = ctx.getApplicationContext();
        this.draft = draft;
        // El borrador del móvil no mira el GPS ni los sensores del viaje: calcula desde la salida que se le dé.
        this.sensors = draft ? null : CarSensors.start(ctx);
        demo = !draft && DemoMode.active();
    }

    static synchronized RoutePlanner start(Context ctx) {
        if (instance == null) {
            memCtx = ctx.getApplicationContext();
            instance = new RoutePlanner(ctx);
            instance.running = true;
            if (!instance.demo) new Thread(instance::loop, "route-planner").start();
            if (!instance.demo) {
                // «Ruta en Qonecta+»: el sitio compartido desde el móvil, unos segundos después (Android Auto ya en marcha).
                Context app = ctx.getApplicationContext();
                new Thread(() -> {
                    SystemClock.sleep(SHARED_AFTER_MS);
                    if (instance == null) return;
                    Place shared = SharedDest.take(app);
                    if (shared != null) useShared(app, shared);
                }, "shared-dest-start").start();
            }
            // Demostración en vivo: el plan de carga también se vigila con la pestaña Ruta cerrada (avisos sobre AA).
            else if (DemoMode.live()) new Thread(instance::demoLoop, "route-planner-demo").start();
        }
        return instance;
    }

    static synchronized void stop() {
        if (instance == null) return;
        Plan last = instance.plan;
        if (last != null && !instance.demo && !testMode && last.arrivedAtMs == 0 && last.n >= 2) {
            carry = carryFrom(last, last.destination);
            Place m = manual;
            if (m != null && m.name.equals(last.destination)) rememberTrip(m, vias, roundTrip);
        }
        instance.finishOnStop();
        // Con la batería calentándose para una parada que no se va a hacer, se apaga (junto a ella, no).
        if (!instance.demo && !testMode) BatteryHeat.onRouteStopped(instance.ctx);
        instance.running = false;
        CarSensors.stop();
        VoiceAlert.shutdown();
        instance = null;
    }

    static RoutePlanner get() {
        return instance;
    }

    // ------------------------------------------------------------------ borrador del móvil

    /**
     * Borrador de la pestaña «Ruta» de la app del móvil (PhoneRoute; pedido en el foro LPMFF, #339): un planificador aparte
     * del viaje en curso. No se apunta en instance, no tiene bucle, ni GPS ni sensores, no avisa (ni tarjeta ni voz) y no
     * toca nada estático del viaje: destino, paradas, ida y vuelta, velocidad elegida, tarjetas ni modo prueba. Calcula al
     * pedirlo (planDraft), desde la salida y a la hora que se le den; mientras se ve la pestaña, draftTick hace el repaso
     * pequeño de step (cargadores que falten, registros oficiales recién llegados).
     */
    static RoutePlanner draft(Context ctx) {
        return new RoutePlanner(ctx, true);
    }

    /** Es el borrador del móvil (draft), no el del viaje en curso. */
    private final boolean draft;
    /** Velocidad máxima elegida en el borrador (km/h; 0: ninguna). La del viaje en curso es speedCapKmh. */
    private volatile int draftCap;

    boolean isDraft() {
        return draft;
    }

    /**
     * Borrador: la ruta de origin a dest (paradas intermedias via, como mucho SavedPlaces.MAX_VIA, y si vuelve a la
     * salida), con el tiempo previsto a la hora de salida departAtMs (0: ya). Pide los servicios abiertos: fuera del hilo
     * principal y solo al pulsar «Calcular» (sus normas de uso). Lanza si no sale.
     */
    synchronized Plan planDraft(Place origin, Place dest, List<Place> via, boolean round, long departAtMs) throws Exception {
        if (!draft) throw new IllegalStateException("solo en el borrador");
        List<Place> v = new ArrayList<>();
        if (via != null) for (Place x : via) if (x != null && v.size() < SavedPlaces.MAX_VIA) v.add(x);
        Plan np;
        if (!v.isEmpty() || round) {
            Place o = new Place();
            o.name = Str.get(R.string.hql_pl_back);
            o.detail = "";
            o.lat = origin.lat;
            o.lon = origin.lon;
            np = build(dest.name, origin.lat, origin.lon, Double.NaN, Double.NaN, tripPoints(o, v, dest, round), dest, departAtMs);
            np.roundTrip = round;
        } else {
            np = build(dest.name, origin.lat, origin.lon, dest.lat, dest.lon, null, null, departAtMs);
        }
        np.builtAtMs = System.currentTimeMillis();
        plan = np;
        // Sin lugares (el log se exporta).
        L.i(String.format(Locale.US, "ruta del móvil: %.1f km · %.1f kWh estimados · %d cargadores%s%s", np.totalKm, np.kwhCum[np.n - 1],
                np.chargers.size(), np.multi() ? " · " + np.waypoints.size() + " tramos" + (round ? ", ida y vuelta" : "") : "",
                departAtMs > System.currentTimeMillis() + 60_000
                        ? String.format(Locale.US, " · salida dentro de %.1f h", (departAtMs - System.currentTimeMillis()) / 3_600_000.0) : ""));
        return np;
    }

    /** Borrador: pone este plan (planDraft, y las pruebas). */
    synchronized void adopt(Plan p) {
        if (!draft) throw new IllegalStateException("solo en el borrador");
        plan = p;
    }

    /** Borrador: lo que hace step con una ruta ya calculada (cargadores que falten, registros oficiales nuevos). */
    synchronized void draftTick() {
        Plan p = plan;
        if (draft && p != null) refreshRouteData(p);
    }

    /** Borrador: la velocidad máxima con la que hacer su plan de carga (0: quitarla). No toca la del viaje en curso. */
    void setDraftSpeedCap(int kmh) {
        if (!draft) return;
        draftCap = Math.max(0, kmh);
        synchronized (chargeLock) {
            chargeKey = "";
        }
    }

    /** La velocidad máxima para el plan de carga de p: la del borrador o la elegida en el coche (speedCap). */
    private int capFor(Plan p) {
        return draft ? (p == null ? 0 : draftCap) : speedCap(p);
    }

    /** Las paradas elegidas a mano ahora («Cambiar»), una copia: el móvil las guarda con la ruta (PlannedTrip). */
    List<ChargerMarks.Mark> pinsNow() {
        synchronized (chargeLock) {
            return new ArrayList<>(pins);
        }
    }

    /**
     * Las paradas elegidas a mano en el móvil, para el viaje a dest: valen para el plan de ese destino en cuanto esté
     * (como si se hubieran elegido aquí). Con null o vacía, ninguna.
     */
    void restorePins(List<ChargerMarks.Mark> marks, Place dest) {
        synchronized (chargeLock) {
            pins.clear();
            if (marks != null) pins.addAll(marks);
            pinsDest = destKey(dest.lat, dest.lon);
            pinsVersion++;
            chargeKey = "";
        }
        if (marks != null && !marks.isEmpty()) L.i("ruta: " + marks.size() + " paradas elegidas a mano en el móvil, para este viaje");
    }

    Plan plan() {
        return demo ? DemoMode.plan() : plan;
    }

    String status() {
        if (demo) return DemoMode.waitingGps ? Str.get(R.string.hql_waiting_gps) : DemoMode.plan() == null ? noRoute() : "";
        return status;
    }

    /** % de batería estimado ahora, o NaN si el usuario no lo ha indicado. */
    double socNow() {
        if (demo) return DemoMode.soc(sensors.snapshot().kwhTotal);
        if (testMode) {
            // Empieza con el % real del coche (si hay cuenta) o un 80 %; luego, el que se elija con ±5.
            if (Double.isNaN(testSoc)) {
                CarCloud.Snapshot cs = CarCloud.car();
                double real = cs == null ? Double.NaN : cs.soc(System.currentTimeMillis(), CarCloud.SOC_MAX_AGE_MS);
                testSoc = Double.isNaN(real) ? 80 : Math.round(real);
            }
            return testSoc;
        }
        Config c = new Config(ctx);
        double set = c.socPct();
        if (Double.isNaN(set)) return Double.NaN;
        return Math.max(0, set - c.socUsedKwh() / EnergyModel.usableKwh() * 100);
    }

    /** El usuario indica el % de batería actual. */
    void setSoc(double pct) {
        if (testMode) {
            testSoc = Math.max(0, Math.min(100, pct));
            return;
        }
        if (demo) {
            DemoMode.setSoc(pct, sensors.snapshot().kwhTotal);
            return;
        }
        Config c = new Config(ctx);
        c.setSoc(Math.max(0, Math.min(100, pct)));
    }

    /** kWh estimados desde la posición actual hasta el destino. */
    static double remainingKwh(Plan p) {
        if (p == null || p.n == 0) return Double.NaN;
        int i = Math.min(p.progress, p.n - 1);
        return p.kwhCum[p.n - 1] - p.kwhCum[i];
    }

    // ------------------------------------------------------------------ bucle

    private void loop() {
        while (running) {
            try {
                step();
            } catch (Exception e) {
                L.w("ruta: " + Http.safeError(e));
            }
            SystemClock.sleep(5000);
        }
    }

    private void demoLoop() {
        while (running) {
            try {
                Plan p = plan();
                followChargeSession(p);
                if (p != null) followCharge(p);
            } catch (RuntimeException e) {
                L.w("ruta: " + e.getClass().getSimpleName());
            }
            SystemClock.sleep(2000);
        }
    }

    private synchronized void step() {
        CarSensors.Snapshot s = sensors.snapshot();
        if (!testMode) trackEnergy(s);
        Place origin = testOrigin();
        HomeReach.notePosition(s.lat, s.lon);
        NavTap.Info nav = NavTap.getInfo();
        Plan p = plan;
        if (p != null && origin == null && !Double.isNaN(s.lat)) p.progress = nearest(p, s.lat, s.lon, p.progress);
        if (p != null) compareOnArrival(p, s);
        Plan f = finishing;
        if (f != null && f != p) finishPending(f);
        // Tráfico de la DGT sobre la ruta (obras, accidentes, retenciones, vehículos detenidos…).
        DgtTraffic.update(ctx, p, p == null ? 0 : p.km[Math.min(p.progress, p.n - 1)], this::trafficAlert);
        if (p != null) refreshRouteData(p);
        followChargeSession(p);
        if (p != null) followCharge(p);
        // «Batería caliente para el cargador»: solo en un viaje de verdad (ni demostración ni coche virtual).
        if (!demo && !testMode) BatteryHeat.onRoute(ctx, p, p == null ? null : lastChargePlan());
        // Destino: el de AA si lo manda; si no, el elegido aquí.
        Place m = manual;
        String dest = nav.active && nav.destination != null ? nav.destination : m != null ? m.name : null;
        boolean useManual = dest != null && m != null && dest.equals(m.name);
        if (dest == null) {
            if (p == null) status = noRoute();
            if (!demo && origin == null) guessFromMaps(s);
            return;
        }
        // Tras «Añadir a Maps»: con la navegación nueva de Maps (la de las paradas), la ruta vuelve a ir unida a Maps.
        long relink = relinkAfterMs;
        if (relink != 0 && m != null && !demo) {
            MapsNavListener.Info mi = MapsNavListener.ongoing();
            if (MapsNavListener.routing(mi) && mi.startedMs > relink) {
                relinkAfterMs = 0;
                guessed = true;
                guessChecked = true;
                L.i("ruta: Google Maps ya guía con las paradas: la ruta vuelve a ir unida a Maps (si se quita allí, se quita aquí)");
            }
        }
        // El viaje guardado, al día con la ruta de Maps (empezó a navegar después, o la cambió al añadir las paradas).
        if (m != null && !demo) {
            MapsNavListener.Info mi = MapsNavListener.ongoing();
            int total = MapsNavListener.routing(mi) ? mi.totalM : -1;
            if (total > 0 && (rememberedTotalM <= 0 || !MapsNavListener.sameRoute(rememberedTotalM, total) || rememberedGuessed != guessed)) {
                rememberTrip(m, vias, roundTrip);
            }
        }
        // Destino deducido y Maps/AA ya no navega (llegada, o la ruta cancelada): fuera, sin preguntar nada. Junto a una parada
        // de carga del plan no: al llegar a ella Maps puede dar el tramo por acabado, y la carga y el resto siguen.
        if (guessed && !demo && !mapsOrNavRouting()) {
            double[] here = Double.isNaN(s.lat) ? lastKnown(ctx) : new double[]{s.lat, s.lon, 0};
            ChargePlanner.Result cp = lastChargePlan();
            if (here != null && cp != null && nearAnyStop(here[0], here[1], cp.stops, STOP_KEEP_KM)) {
                if (!keptAtStopLogged) L.i("ruta: Google Maps ha dejado de navegar junto a una parada de carga del plan: sigo con la ruta");
                keptAtStopLogged = true;
            } else {
                // Junto al destino es la llegada (aparcado algo antes): las cuentas del viaje se cierran igual.
                Plan cur = plan;
                boolean arrivedNow = false;
                if (cur != null && here != null && cur.arrivedAtMs == 0 && !Double.isNaN(cur.startSoc)) {
                    double toGo = cur.totalKm - cur.km[Math.min(cur.progress, cur.n - 1)];
                    if (arrived(toGo, straightToEndKm(cur, here[0], here[1]), false, true)) {
                        markArrived(cur, toGo, "Google Maps terminó la navegación junto al destino");
                        arrivedNow = true;
                    }
                }
                // 20-10: al desconectar y volver, Android Auto arranca de cero y Maps deja de navegar un momento; el
                // destino se quitaba y el viaje empezaba otra vez en el km 0. Al conectar, se espera a que Maps vuelva
                // (MAPS_BACK_WAIT_MS: una parada corta); conectado de antes, MAPS_GONE_CONFIRM_MS.
                long now = SystemClock.elapsedRealtime();
                if (mapsGoneSinceMs == 0) {
                    mapsGoneSinceMs = now;
                    mapsGoneAtStart = now - startedMs < SESSION_START_GRACE_MS;
                }
                long wait = mapsGoneAtStart ? MAPS_BACK_WAIT_MS : MAPS_GONE_CONFIRM_MS;
                boolean done = arrivedNow || (cur != null && cur.arrivedAtMs != 0);
                if (!done && now - mapsGoneSinceMs < wait) {
                    if (!mapsGoneLogged) {
                        mapsGoneLogged = true;
                        L.i(mapsGoneAtStart ? "ruta: Google Maps aún no navega tras conectar: sigo con el viaje hasta "
                                + MAPS_BACK_WAIT_MS / 60_000 + " min por si vuelve con la ruta"
                                : "ruta: Google Maps ha dejado de navegar: espero " + MAPS_GONE_CONFIRM_MS / 1000 + " s antes de quitar el destino");
                    }
                } else {
                    L.i("ruta: Google Maps ha dejado de navegar: quito el destino que había deducido");
                    mapsGoneSinceMs = 0;
                    mapsGoneLogged = false;
                    keptAtStopLogged = false;
                    guessAsked = false;
                    guessRejected.clear();
                    setManualDestination(null);
                    return;
                }
            }
        } else {
            keptAtStopLogged = false;
            if (mapsGoneSinceMs != 0 && guessed && !demo) {
                // Maps vuelve a navegar: ¿la misma ruta (cuadra con lo que falta en el plan) o otra?
                mapsGoneSinceMs = 0;
                mapsGoneLogged = false;
                Plan cur = plan;
                Google gl = google(dest);
                if (cur != null && gl != null && gl.remainingM > 0 && !cur.multi()
                        && farFromGoogle(cur.totalKm - cur.km[Math.min(cur.progress, cur.n - 1)], gl.remainingM / 1000.0)) {
                    L.i("ruta: Google Maps vuelve con otra ruta: quito el destino de antes y leo su tarjeta");
                    guessAsked = false;
                    guessRejected.clear();
                    setManualDestination(null);
                    return;
                }
                L.i("ruta: Google Maps vuelve a navegar con la misma ruta: sigo con el viaje");
            }
        }
        boolean replan = false;
        if (p != null && dest.equals(p.destination)) {
            // La misma ruta: se rehace solo si nos hemos salido del trazado o Google ha cambiado la suya (un desvío, un atasco).
            if (origin == null) {
                updateMapsRatio(p, dest);
                maybeReadMapsBox(p);
            }
            String why = shouldReplan(origin != null, p.doubt, p.arrivedAtMs) ? replanReason(p, s, nav, dest) : null;
            long t = SystemClock.elapsedRealtime();
            if (why == null || t - lastReplanMs < REPLAN_GAP_MS) return;
            lastReplanMs = t;
            L.i("ruta: " + why + "; recalculo desde aquí" + replanContext(p, s, dest));
            replan = true;
        }
        double oLat = origin != null ? origin.lat : s.lat;
        double oLon = origin != null ? origin.lon : s.lon;
        if (Double.isNaN(oLat) && origin == null && !replan) {
            // Sin GPS (en un garaje no llega): se sale de la última posición que conoce el móvil, que es donde está el coche.
            double[] last = lastKnown(ctx);
            if (last != null) {
                oLat = last[0];
                oLon = last[1];
                if (!dest.equals(lastKnownFor)) {
                    lastKnownFor = dest;
                    L.i(String.format(Locale.US, "ruta: sin posición GPS; salgo de la última conocida del móvil (de hace %.0f min)", last[2]));
                }
            }
        }
        if (Double.isNaN(oLat)) {
            if (!dest.equals(waitingGpsFor)) {
                waitingGpsFor = dest;
                L.i("ruta: espero a la posición GPS para calcular (el móvil no sabe dónde está)");
            }
            status = waitingGpsText(ctx);
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (dest.equals(failedDestination) && now - lastAttemptMs < failRetryMs) return;
        if (!replan && lastAttemptMs > 0 && now - lastAttemptMs < 20_000) return;
        lastAttemptMs = now;
        if (!replan) status = Str.get(R.string.hql_route_calculating, dest);
        try {
            // Viaje con paradas o de ida y vuelta: los puntos que quedan (al recalcular, los que no se han pasado).
            List<Place> wps = null;
            Place destPlace = null;
            if (replan && !p.waypoints.isEmpty()) {
                wps = remaining(p.waypoints, p.waypointKm, p.km[Math.min(p.progress, p.n - 1)]);
                destPlace = p.destIndex >= 0 ? p.waypoints.get(p.destIndex) : null;
            } else if (!replan && useManual && (!vias.isEmpty() || roundTrip)) {
                Place o = new Place();
                o.name = Str.get(R.string.hql_pl_back);
                o.detail = "";
                o.lat = oLat;
                o.lon = oLon;
                wps = tripPoints(o, vias, m, roundTrip);
                destPlace = m;
            }
            // Al recalcular, el destino ya está situado: no se vuelve a buscar.
            Plan np = wps != null && !wps.isEmpty() ? build(dest, oLat, oLon, Double.NaN, Double.NaN, wps, destPlace, 0)
                    : replan ? build(dest, oLat, oLon, p.destLat, p.destLon, null, null, 0)
                    : useManual ? build(dest, oLat, oLon, m.lat, m.lon, null, null, 0)
                    : build(dest, oLat, oLon, Double.NaN, Double.NaN, null, null, 0);
            np.builtAtMs = System.currentTimeMillis();
            if (np.multi() || wps != null) np.roundTrip = replan ? p.roundTrip : roundTrip;
            if (guessed && !guessChecked && !replan) {
                guessChecked = true;
                MapsNavListener.Info mi = MapsNavListener.current();
                if (mi != null && mi.remainingM > 0 && !DestGuess.planMatches(np.totalKm, mi.remainingM / 1000.0)) {
                    L.i(String.format(Locale.US, "ruta: el destino deducido no cuadra con Google Maps (%.1f km frente a %.1f): pregunto",
                            np.totalKm, mi.remainingM / 1000.0));
                    if (m != null) guessRejected.add(guessKey(m));
                    manual = null;
                    guessed = false;
                    plan = null;
                    status = noRoute();
                    routeOffer = null;
                    DestGuessListener gl = destGuesses;
                    if (gl != null) gl.onDestAsk(new ArrayList<>(), mi.remainingM / 1000.0);
                    return;
                }
            }
            // El viaje sigue: lo recorrido con el plan de antes (recálculo, o volver a planificar la misma ruta) o en la sesión
            // anterior (reconexión) pasa al nuevo, con una línea donde empieza.
            if (p != null && dest.equals(p.destination) && p.arrivedAtMs == 0 && p.n >= 2) carry = carryFrom(p, dest);
            RouteCarry tc = carry;
            if (tc != null && dest.equals(tc.dest) && System.currentTimeMillis() - tc.atMs < TripMemory.MAX_AGE_MS) attach(np, tc);
            else carry = null;
            plan = np;
            failedDestination = null;
            status = "";
            if (replan) afterReplan(np, dest, s);
            else if (retaken) checkRetaken(np, dest);
            // Sin el nombre del destino: el log se exporta y no lleva ubicaciones (qdauto §7.5).
            L.i(String.format(Locale.US, "ruta: %.1f km · %.1f kWh estimados (%.1f por las cuestas; extra del coche %.1f kW y %.1f kWh al salir; "
                    + "corrección ×%.2f) · %d cargadores%s", np.totalKm, np.kwhCum[np.n - 1], np.gravCum[np.n - 1], np.overheadKw,
                    np.overheadTripKwh, np.factor, np.chargers.size(), np.multi() || np.roundTrip
                            ? String.format(Locale.US, " · %d tramos%s", np.waypoints.size(), np.roundTrip ? ", ida y vuelta" : "") : ""));
            // Para el widget («¿llego a Casa?»): la distancia por carretera si la ruta va a Casa desde donde está el móvil.
            if (origin == null && !np.multi()) HomeReach.rememberRoute(ctx, oLat, oLon, np.destLat, np.destLon, np.totalKm, np.kwhCum[np.n - 1]);
            // Destino leído de Maps: su plan de carga ya, para la tarjeta «Ruta a…» (si no, a la vuelta siguiente, 5 s).
            if (routeOffer != null) followCharge(np);
        } catch (Exception e) {
            failedDestination = dest;
            // Sin red (sin cobertura un momento) se reintenta a los 30 s; si el servicio falla, a los 2 min.
            failRetryMs = noNetwork(e) ? 30_000 : 120_000;
            if (!replan) status = Str.get(R.string.hql_route_failed, e.getMessage());
            L.w("ruta: " + Http.safeError(e));
        }
    }

    /**
     * Lo que se pone al día de una ruta ya calculada en cada vuelta (step) y en el repaso del borrador (draftTick): el
     * estado de los cargadores suizos, los precios ad hoc, los registros oficiales recién llegados y los cargadores de
     * OpenStreetMap que falten.
     */
    private void refreshRouteData(Plan p) {
        String who = draft ? "ruta del móvil" : "ruta";
        // Ruta por Suiza: el estado de sus cargadores (cada pocos minutos; si un sitio queda fuera de servicio, sube la
        // versión y la lista se rehace sin él).
        if (p.swiss) SwissChargers.statusIfDue(ctx);
        // Ruta por Alemania: los precios ad hoc que falten o hayan caducado (barato si no falta nada).
        if (!demo && p.adHocTiles != null) AdHocPrices.want(ctx, p.adHocTiles);
        if (!demo && !p.routeTiles.isEmpty() && p.dgtVersion != OfficialChargers.version()) {
            // Han llegado (o se han renovado) los puntos de la DGT: la lista de la ruta, con ellos.
            rebuildChargers(p);
            L.i(who + ": cargadores con los registros oficiales y los precios ad hoc al día: " + p.chargers.size() + " junto a la ruta ("
                    + p.dgtCount + " oficiales, " + adHocCount(p.chargers) + " con precio ad hoc)");
        }
        if (!p.osmPending.isEmpty() && SystemClock.elapsedRealtime() - lastOsmExtraMs > OSM_EXTRA_RETRY_MS) {
            fetchOsmInBackground(p);
        }
        if (!p.missingTiles.isEmpty() && SystemClock.elapsedRealtime() - lastChargerRetryMs > CHARGER_RETRY_MS) {
            lastChargerRetryMs = SystemClock.elapsedRealtime();
            L.i(who + ": reintento los cargadores que faltan (" + p.missingTiles.size() + " zonas)");
            chargersInBackground(p, false);
        }
    }

    private long failRetryMs = 120_000;
    /** Para decirlo una vez por destino en el log: salir de la última posición conocida / esperar al GPS. */
    private String lastKnownFor;
    private String waitingGpsFor;
    /** La última posición que vale para salir sin GPS: de las últimas 12 h. */
    static final long LAST_KNOWN_MAX_MS = 12 * 3600_000L;

    /**
     * La última posición conocida del móvil (GPS, red o la fusionada), la más reciente, si es de las últimas 12 h:
     * {lat, lon, minutos}; null si no hay o no hay permiso.
     */
    static double[] lastKnown(Context c) {
        try {
            android.location.LocationManager lm = c.getSystemService(android.location.LocationManager.class);
            if (lm == null) return null;
            android.location.Location best = null;
            for (String prov : new String[]{"fused", android.location.LocationManager.GPS_PROVIDER,
                    android.location.LocationManager.NETWORK_PROVIDER}) {
                android.location.Location l;
                try {
                    l = lm.getLastKnownLocation(prov);
                } catch (IllegalArgumentException | SecurityException e) {
                    continue;
                }
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            }
            if (best == null) return null;
            long age = System.currentTimeMillis() - best.getTime();
            if (age > LAST_KNOWN_MAX_MS || age < -60_000) return null;
            return new double[]{best.getLatitude(), best.getLongitude(), Math.max(0, age) / 60_000.0};
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * «Esperando el GPS del móvil…» con la causa si se conoce (sin permiso de ubicación precisa, ubicación del sistema
     * apagada, móvil bloqueado sin «todo el tiempo»): quien lo lee sabe qué arreglar (foro LPMFF, #384).
     */
    static String waitingGpsText(Context c) {
        boolean locked = false;
        try {
            android.app.KeyguardManager km = c.getSystemService(android.app.KeyguardManager.class);
            locked = km != null && km.isKeyguardLocked();
        } catch (RuntimeException ignored) {
        }
        switch (GpsWatch.waitReason(LocationAccess.fine(c), LocationAccess.systemOn(c), locked, LocationAccess.background(c))) {
            case NO_PERMISSION:
                return Str.get(R.string.hql_waiting_gps_perm);
            case LOCATION_OFF:
                return Str.get(R.string.hql_waiting_gps_off);
            case NEEDS_ALWAYS:
                return Str.get(R.string.hql_waiting_gps_always);
            default:
                return Str.get(R.string.hql_waiting_gps);
        }
    }

    static boolean noNetwork(Throwable e) {
        return e instanceof java.net.UnknownHostException || e instanceof java.net.ConnectException
                || e instanceof java.net.SocketTimeoutException || e instanceof java.net.NoRouteToHostException;
    }

    /**
     * Entre dos recálculos de la misma ruta, como poco (18-10: con 60 s, equivocarse dos veces seguidas tardaba un minuto
     * en recalcularse; OffRouteSimTest).
     */
    static final long REPLAN_GAP_MS = 20_000;
    /** Fuera del trazado: a más de esto del plan… */
    static final double OFF_ROUTE_KM = 0.2;
    /** …durante esto (un GPS que salta o un túnel no cuentan). Con 350 m y 15 s, una salida equivocada se veía a los 46 s. */
    static final long OFF_ROUTE_MS = 6_000;
    /**
     * Alejándose: a más de AWAY_KM y cada lectura más lejos que la anterior (AWAY_GROW_KM en total) durante AWAY_MS: ha
     * cogido otra carretera, se recalcula ya (18-10: a los 12–16 s de una salida equivocada, en vez de 42–46).
     */
    static final double AWAY_KM = 0.12;
    static final double AWAY_GROW_KM = 0.06;
    static final long AWAY_MS = 4_000;
    /**
     * …y con el rumbo del coche (el del GPS, que no tiembla como la posición) separado del de la ruta al menos esto: si el
     * coche sigue la carretera, lo que «se aleja» es el GPS rebotando entre edificios, no el coche.
     */
    static final double AWAY_HEADING_DEG = 15;
    /** Un salto mayor que esto entre dos lecturas (2 s) no es el coche: es el GPS (rebote, túnel). No cuenta como alejarse. */
    static final double JUMP_KM = 0.15;
    /** Google y el plan no coinciden en lo que falta: más de esto (km) y del 12 %… */
    static final double GOOGLE_GAP_KM = 3;
    /** …durante esto. */
    static final long GOOGLE_GAP_MS = 30_000;
    private long lastReplanMs;
    /** Al conectar, Maps puede tardar en volver a navegar: se sigue con el viaje hasta esto. */
    static final long MAPS_BACK_WAIT_MS = 15 * 60_000L;
    /** Conectado de antes, Maps sin navegar esto antes de quitar el destino deducido. */
    static final long MAPS_GONE_CONFIRM_MS = 20_000L;
    /** «Al conectar»: el planificador empezó hace menos de esto. */
    static final long SESSION_START_GRACE_MS = 60_000L;
    /** Desde cuándo Maps no navega con un destino deducido (0: navega), si fue al conectar, y si ya se dijo. */
    private long mapsGoneSinceMs;
    private boolean mapsGoneAtStart;
    private boolean mapsGoneLogged;
    /** Freno: tantos recálculos seguidos que siguen sin cuadrar con Google… */
    static final int FAR_REPLANS = 3;
    /** …en este tiempo, y se prueba el otro sitio del destino o el plan pasa a dudoso. */
    static final long FAR_REPLANS_MS = 4 * 60_000L;
    /** La hora de cada recálculo seguido que no cuadra con Google (de este destino). */
    private final java.util.ArrayDeque<Long> farReplans = new java.util.ArrayDeque<>();
    /** El destino leído de Maps según el otro buscador (o otro resultado), si lo sitúa a más de 1 km del elegido. */
    private volatile Place destAlternative;
    /** De qué destino es destAlternative (su nombre). */
    private volatile String destAlternativeFor;
    private final OffRouteWatch offRoute = new OffRouteWatch();
    private long googleGapSinceMs;

    /**
     * Puro: ¿toca rehacer la ruta por ir fuera de ella? A más de OFF_ROUTE_KM del trazado durante OFF_ROUTE_MS seguidos
     * (un GPS que salta o un túnel no cuentan). El tope entre dos recálculos (REPLAN_GAP_MS) lo pone quien la usa.
     */
    static final class OffRouteWatch {
        private long sinceMs = -1;
        /** Desde cuándo cada lectura va más lejos que la anterior, y lo lejos que iba entonces y en la última. */
        private long awaySinceMs = -1;
        private double awayFromKm;
        private double lastKm = Double.NaN;

        /**
         * Lo lejos que va del trazado ahora (km), lo que se separa su rumbo del de la ruta (grados; NaN si no se sabe:
         * parado o sin rumbo) y la hora (ms): true si hay que recalcular (y vuelve a empezar).
         */
        boolean observe(double offKm, double headingOffDeg, long nowMs) {
            boolean jump = !Double.isNaN(lastKm) && Math.abs(offKm - lastKm) > JUMP_KM;
            boolean turned = !Double.isNaN(headingOffDeg) && Math.abs(headingOffDeg) >= AWAY_HEADING_DEG;
            boolean growing = !Double.isNaN(lastKm) && offKm > lastKm && !jump && turned;
            if (!growing || awaySinceMs < 0) {
                awaySinceMs = growing ? nowMs : -1;
                awayFromKm = Double.isNaN(lastKm) ? offKm : lastKm;
            }
            lastKm = offKm;
            if (!(offKm > AWAY_KM)) {
                sinceMs = -1;
                return false;
            }
            if (awaySinceMs >= 0 && nowMs - awaySinceMs >= AWAY_MS && offKm - awayFromKm >= AWAY_GROW_KM) return fire();
            if (!(offKm > OFF_ROUTE_KM)) {
                sinceMs = -1;
                return false;
            }
            if (sinceMs < 0) sinceMs = nowMs;
            return nowMs - sinceMs >= OFF_ROUTE_MS && fire();
        }

        private boolean fire() {
            sinceMs = -1;
            awaySinceMs = -1;
            lastKm = Double.NaN;
            return true;
        }
    }

    /**
     * Puro: ¿tiene sentido comprobar si hay que recalcular este plan? No con origen fijado a mano, ni en modo duda, ni si
     * la ruta ya se dio por terminada al llegar (arrivedAtMs != 0: evitando recálculos mientras se busca aparcamiento y
     * protegiendo las cuentas pendientes con la lectura final de la nube).
     */
    static boolean shouldReplan(boolean hasOrigin, boolean doubt, long arrivedAtMs) {
        return !hasOrigin && !doubt && arrivedAtMs == 0;
    }

    /**
     * ¿Hay que rehacer el plan de esta ruta? Devuelve el motivo (para el log, sin ubicaciones) o null. Dos casos: el
     * coche va lejos del trazado del plan (Google ha mandado por otro sitio o nos hemos desviado) o Google dice que
     * falta bastante más o menos que el plan (ha cambiado de ruta). Antes el plan se quedaba con la ruta de la salida y
     * su avance se paraba en el punto más cercano: parecía colgado.
     */
    private String replanReason(Plan p, CarSensors.Snapshot s, NavTap.Info nav, String dest) {
        long t = SystemClock.elapsedRealtime();
        if (Double.isNaN(s.lat) || p.n < 2) return null;
        double off = offRouteKm(p, s.lat, s.lon);
        int i = Math.min(Math.max(0, p.progress), p.n - 2);
        double headingOff = s.speedKmh >= 10 && !Double.isNaN(s.headingDeg) ? angleDiff(s.headingDeg, bearing(p, i, i + 1)) : Double.NaN;
        if (offRoute.observe(off, headingOff, t)) return String.format(Locale.US, "fuera del trazado del plan (a %.1f km)", off);
        Google gl = p.googleMismatch ? null : google(dest);
        double end = mapsEndKm(p);
        if (gl != null && !Double.isNaN(end)) {
            double google = gl.remainingM / 1000.0;
            double ours = end - p.km[Math.min(Math.max(0, p.progress), p.n - 1)];
            if (googleChangedRoute(ours, google, p.googleRatio0)) {
                if (googleGapSinceMs == 0) googleGapSinceMs = t;
                if (t - googleGapSinceMs >= GOOGLE_GAP_MS) {
                    googleGapSinceMs = 0;
                    return String.format(Locale.US, "Google ha cambiado de ruta (quedan %.0f km según Google, %.0f según el plan)", google, ours);
                }
            } else {
                googleGapSinceMs = 0;
            }
        }
        return null;
    }

    /**
     * Puro: lo bien que una ruta de OSRM encaja con la de Google (menos es mejor): la diferencia relativa de distancia,
     * con un pequeño premio por cada carretera de las que anuncia Google que también está en la ruta.
     */
    static double matchScore(double routeM, double googleM, int roadHits) {
        return Math.abs(routeM - googleM) / Math.max(1, googleM) - 0.02 * roadHits;
    }

    /** El gasto acumulado de la ruta sin pasar de cap km/h desde fromKm (SpeedAdvice); con cap 0 o sin tiempos, el de la ruta. */
    static double[] capped(Plan p, int cap, double fromKm) {
        if (cap <= 0 || p.segS == null || p.segS.length != p.n || p.elev == null || p.headwind == null || p.temp == null) return p.kwhCum;
        return SpeedAdvice.cappedKwhCum(p, cap, fromKm, null);
    }

    /**
     * Puro: ¿la hora de llegada de Maps es la del destino? No si su navegación lleva paradas (es la de la próxima) ni si
     * saldría una media imposible (más de 140 km/h: la de otra cosa).
     */
    static boolean googleTimeFits(double googleKm, long googleSec, boolean mapsStops) {
        if (mapsStops || googleSec <= 0 || googleKm <= 0) return false;
        return googleKm / (googleSec / 3600.0) <= 140;
    }

    /** Puro: factor para pasar los tiempos de OSRM a los de Google (entre 0,6 y 2,5: lo demás sería un dato raro). */
    static double timeFactor(long googleSec, long osrmSec) {
        if (googleSec <= 0 || osrmSec <= 0) return 1;
        return Math.max(0.6, Math.min(2.5, googleSec / (double) osrmSec));
    }

    /** Nombre de carretera para comparar: minúsculas, sin acentos, guiones ni espacios («A-2» = «a2»). */
    static String norm(String road) {
        String n = java.text.Normalizer.normalize(road.toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD);
        return n.replaceAll("[^a-z0-9]", "");
    }

    /** Cuántas carreteras de las que anuncia Google salen en los pasos de esta ruta de OSRM (nombre o referencia). */
    static int roadHits(JSONObject route, java.util.Set<String> googleRoads) {
        if (googleRoads.isEmpty()) return 0;
        java.util.Set<String> mine = new java.util.HashSet<>();
        JSONArray legs = route.optJSONArray("legs");
        for (int l = 0; legs != null && l < legs.length(); l++) {
            JSONArray steps = legs.optJSONObject(l).optJSONArray("steps");
            for (int i = 0; steps != null && i < steps.length(); i++) {
                JSONObject st = steps.optJSONObject(i);
                String name = st.optString("name");
                String ref = st.optString("ref");
                if (!name.isEmpty()) mine.add(norm(name));
                for (String r : ref.split(";")) if (!r.trim().isEmpty()) mine.add(norm(r));
            }
        }
        int hits = 0;
        for (String g : googleRoads) {
            for (String m : mine) {
                if (!g.isEmpty() && !m.isEmpty() && (m.equals(g) || (g.length() >= 4 && (m.contains(g) || g.contains(m))))) {
                    hits++;
                    break;
                }
            }
        }
        return hits;
    }

    /** Lo que Google Maps dice de la ruta en curso: metros y segundos que faltan y carreteras que anuncia. */
    static final class Google {
        double remainingM = -1;
        long remainingSec = -1;
        java.util.Set<String> roads = new java.util.HashSet<>();
        /** De dónde sale: «Android Auto» o «notificación». */
        String source;
    }

    /**
     * Lo que dice Google de la ruta a dest, o null si no se sabe. Primero Android Auto (si manda ese destino y lo que
     * falta; hoy Google Maps no lo manda); si no, la notificación de navegación de Google Maps en el móvil, que es de la
     * ruta que esté siguiendo: se da por hecho que es a nuestro destino (el que se eligió aquí y se abrió con «Ir»).
     */
    static Google google(String dest) {
        NavTap.Info nav = NavTap.getInfo();
        if (nav.active && dest != null && dest.equals(nav.destination) && nav.remainingMeters > 0) {
            Google g = new Google();
            g.remainingM = nav.remainingMeters;
            g.remainingSec = nav.remainingSeconds;
            for (String rd : new String[]{nav.road, nav.nextRoad, nav.thenRoad}) if (rd != null && rd.trim().length() > 1) g.roads.add(norm(rd));
            g.source = "Android Auto";
            return g;
        }
        MapsNavListener.Info mi = MapsNavListener.current();
        if (mi != null && mi.remainingM > 0) {
            Google g = new Google();
            g.remainingM = mi.remainingM;
            g.remainingSec = mi.etaMs > 0 ? Math.max(0, (mi.etaMs - System.currentTimeMillis()) / 1000) : -1;
            g.source = "notificación";
            return g;
        }
        return null;
    }

    /**
     * El final de la navegación que se le mandó a Google Maps cuando no es el destino del plan ({lat, lon}: Maps admite 3
     * paradas y con más va hasta la cuarta; o «Ir» a un cargador), y cuántas paradas intermedias lleva. Con paradas, la
     * hora de llegada de su notificación es la de la próxima parada (18-10: «Llegada 1:45» con 546 km por delante), no la
     * del destino; sus km sí son los de toda su ruta. Se olvida cuando Maps quita la navegación.
     */
    private static volatile double[] mapsEnd;
    private static volatile int mapsStops;
    /** Cuándo se le mandó (reloj de arranque): Maps tarda unos segundos en poner su notificación nueva. */
    private static volatile long mapsSentAtMs;
    static final long MAPS_SENT_GRACE_MS = 30_000;

    /** NavApps: Google Maps navega a lat, lon con stops paradas intermedias. */
    static void mapsNavigatesTo(double lat, double lon, int stops) {
        mapsNavigatesTo(lat, lon, new ArrayList<>());
        mapsStops = Math.max(0, stops);
    }

    /** NavApps: Google Maps navega a lat, lon pasando por waypoints ({lat, lon, …}, en orden). */
    static void mapsNavigatesTo(double lat, double lon, List<double[]> waypoints) {
        RoutePlanner r = get();
        Plan p = r == null ? null : r.plan();
        boolean dest = p != null && distanceKm(lat, lon, p.destLat, p.destLon) < 0.5;
        mapsEnd = dest ? null : new double[]{lat, lon};
        mapsStops = waypoints.size();
        mapsWaypoints = new ArrayList<>(waypoints);
        boxKm = Double.NaN;
        mapsSentAtMs = SystemClock.elapsedRealtime();
    }

    /** Las paradas que se le mandaron a Maps ({lat, lon, …}), en orden. */
    private static volatile List<double[]> mapsWaypoints = new ArrayList<>();
    /**
     * Lo último que dijo el recuadro de Maps (km hasta su próxima parada), cuándo (reloj de arranque), en qué km de la
     * ruta iba el coche entonces y con qué plan.
     */
    private static volatile double boxKm = Double.NaN;
    private static volatile long boxAtMs;
    private static volatile double boxAtRouteKm;
    private static volatile Plan boxPlan;
    private static volatile long boxAskedMs;
    /** Cada cuánto se lee el recuadro y hasta cuándo vale lo leído. */
    static final long BOX_EVERY_MS = 120_000;
    static final long BOX_FRESH_MS = 6 * 60_000;
    private double boxLoggedRatio = Double.NaN;

    /**
     * Con Maps guiando con las paradas que se le mandaron, lee su recuadro cada BOX_EVERY_MS (sin tocar nada): sus km hasta
     * la próxima parada son los de verdad (18-10: la estimación con la proporción de toda la ruta fallaba hasta 8 km).
     */
    private void maybeReadMapsBox(Plan p) {
        long t = SystemClock.elapsedRealtime();
        if (mapsWaypoints.isEmpty() || t - boxAskedMs < BOX_EVERY_MS || !MapsNavListener.routing()) return;
        AaPassthroughSource src = AaPassthroughSource.current();
        if (src == null || !src.aaOnScreen()) return;
        boxAskedMs = t;
        double atKm = p.km[Math.min(Math.max(0, p.progress), p.n - 1)];
        MapsReader.readBox(ctx, km -> {
            if (Double.isNaN(km)) return;
            boxKm = km;
            boxAtMs = SystemClock.elapsedRealtime();
            boxAtRouteKm = atKm;
            boxPlan = p;
        });
    }

    /**
     * Puro: {hasta qué km de la ruta, km de Maps por km de la ruta} para el tramo hasta la próxima parada de Maps, o null:
     * la primera de waypointKm por delante de fromKm (a más de 300 m), con los km del recuadro menos lo hecho desde que se
     * leyó. Solo si el tramo mide 2 km o más y la proporción es creíble (0,85–1,3).
     */
    static double[] nearSegment(double[] waypointKm, double fromKm, double boxKm, double boxAtRouteKm) {
        if (Double.isNaN(boxKm)) return null;
        double until = Double.NaN;
        for (double k : waypointKm) {
            if (!Double.isNaN(k) && k > fromKm + 0.3) {
                until = k;
                break;
            }
        }
        if (Double.isNaN(until)) return null;
        double ours = until - fromKm;
        double maps = boxKm - Math.max(0, fromKm - boxAtRouteKm);
        if (ours < 2 || maps <= 0) return null;
        double r = maps / ours;
        return r >= 0.85 && r <= 1.3 ? new double[]{until, r} : null;
    }

    /** El tramo hasta la próxima parada de Maps con lo que dijo su recuadro (nearSegment), si es de este plan y reciente. */
    private double[] nearSegment(Plan p, double fromKm) {
        if (boxPlan != p || SystemClock.elapsedRealtime() - boxAtMs > BOX_FRESH_MS) return null;
        List<double[]> wps = mapsWaypoints;
        double[] wk = new double[wps.size()];
        for (int i = 0; i < wk.length; i++) wk[i] = kmNear(p, wps.get(i)[0], wps.get(i)[1], 3.0);
        double[] near = nearSegment(wk, fromKm, boxKm, boxAtRouteKm);
        double r = near == null ? Double.NaN : near[1];
        if (near != null && (Double.isNaN(boxLoggedRatio) || Math.abs(r - boxLoggedRatio) >= 0.02)) {
            boxLoggedRatio = r;
            L.i(String.format(Locale.US, "Maps: su recuadro dice %.1f km a la próxima parada y el plan %.1f: ese tramo, ×%.2f",
                    boxKm - Math.max(0, fromKm - boxAtRouteKm), near[0] - fromKm, r));
        }
        return near;
    }

    /** ¿Lleva paradas la navegación de Maps que se le mandó? (su hora de llegada es la de la próxima). */
    static boolean mapsHasStops() {
        return mapsStops > 0;
    }

    /** El km del plan en el que acaba la navegación de Maps: el destino o, si se le mandó otro final, el punto del plan junto a él (NaN si no pasa cerca). */
    static double mapsEndKm(Plan p) {
        double[] e = mapsEnd;
        if (e == null) return p.totalKm;
        return kmNear(p, e[0], e[1], 3.0);
    }

    /** Puro: el km del plan en el punto más cercano a lat, lon, si está a menos de maxKm; si no, NaN. */
    static double kmNear(Plan p, double lat, double lon, double maxKm) {
        int best = -1;
        double bd = Double.MAX_VALUE;
        for (int i = 0; i < p.n; i++) {
            double d = distanceKm(lat, lon, p.lat[i], p.lon[i]);
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        return best >= 0 && bd <= maxKm ? p.km[best] : Double.NaN;
    }

    /**
     * Los km que faltan según Google Maps si guía esta ruta hasta su destino (para enseñar la misma cifra que Maps); NaN
     * si no (Maps no navega, va a otro sitio o no acaba en el destino).
     */
    static double mapsRemainingKm(Plan p) {
        if (p != null && p.doubt && mapsEnd == null) {
            Google dg = google(p.destination);
            return dg != null && dg.remainingM > 0 ? dg.remainingM / 1000.0 : Double.NaN;
        }
        if (p == null || p.googleMismatch || mapsEnd != null || p.n < 2) return Double.NaN;
        Google gl = google(p.destination);
        if (gl == null || gl.remainingM <= 0) return Double.NaN;
        double ours = p.totalKm - p.km[Math.min(Math.max(0, p.progress), p.n - 1)];
        double g = gl.remainingM / 1000.0;
        if (ours < MAPS_RATIO_MIN_KM) return Double.NaN;
        double r = g / ours;
        return r >= MAPS_RATIO_MIN && r <= MAPS_RATIO_MAX ? g : Double.NaN;
    }

    /** Con menos de esto por delante (km), la proporción con Google Maps ya no se toca (cerca del final baila). */
    static final double MAPS_RATIO_MIN_KM = 10;
    /**
     * Fuera de esto, Maps no va por esta ruta (otro destino, o recalculando): no se usa. 20-10: la ruta propia salió un
     * 13 % más larga que la de Maps (0,88) y se enseñaban 82 km con Maps diciendo 72.
     */
    static final double MAPS_RATIO_MIN = 0.85;
    static final double MAPS_RATIO_MAX = 1.25;
    /** Cambios menores que este no se aplican: el plan de carga no se rehace por décimas. */
    static final double MAPS_RATIO_STEP = 0.015;
    /**
     * Lo que bailan los km entre lecturas (Maps los da a saltos y el avance del plan va por tramos): con poco por delante,
     * el cambio mínimo es mayor. 19-10: con 13-14 km por delante pasaba de ×0,97 a ×0,99 y vuelta cada pocos segundos.
     */
    static final double MAPS_RATIO_NOISE_KM = 0.5;

    /**
     * Puro: km de Google Maps por cada km del plan en lo que falta (oursKm y googleKm), a partir del anterior (prev). 17-10:
     * el plan contaba 771 km y Maps, con las cuatro paradas añadidas, 835 (×1,08); la primera parada salía a 212 km aquí
     * y a 230 en Maps. Sin dato de Maps o cerca del final, el anterior; si no cuadra (Maps va a otro sitio), 1.
     */
    static double mapsRatio(double oursKm, double googleKm, double prev) {
        if (!(googleKm > 0) || !(oursKm >= MAPS_RATIO_MIN_KM)) return prev;
        double r = googleKm / oursKm;
        if (r < MAPS_RATIO_MIN || r > MAPS_RATIO_MAX) return 1;
        r = Math.round(r * 100) / 100.0;
        double step = Math.max(MAPS_RATIO_STEP, MAPS_RATIO_NOISE_KM / oursKm);
        return Math.abs(r - prev) < step ? prev : r;
    }

    /**
     * Pone al día la proporción de km con Google Maps (mapsRatio) si Maps guía esta ruta. Sin Maps se queda la última (en
     * una parada, Maps puede dar el tramo por acabado). Al cambiar, al registro, sin lugares.
     */
    private void updateMapsRatio(Plan p, String dest) {
        if (MapsNavListener.ongoing() == null && SystemClock.elapsedRealtime() - mapsSentAtMs > MAPS_SENT_GRACE_MS) {
            // Maps ya no navega (y no es que aún esté empezando la que se le mandó): lo que se le mandó ya no vale.
            mapsEnd = null;
            mapsStops = 0;
        }
        Google gl = p.googleMismatch ? null : google(dest);
        if (gl == null) return;
        double google = gl.remainingM / 1000.0;
        // Hasta donde acaba la navegación de Maps (el destino, o la cuarta parada si se le mandaron más de 3).
        double end = mapsEndKm(p);
        if (Double.isNaN(end)) return;
        double ours = end - p.km[Math.min(Math.max(0, p.progress), p.n - 1)];
        double r = mapsRatio(ours, google, p.mapsRatio);
        if (r == p.mapsRatio) return;
        p.mapsRatio = r;
        L.i(String.format(Locale.US, "ruta: Google Maps cuenta %.0f km y el plan %.0f: lo que falta, ×%.2f (km y gasto)", google, ours, r));
    }

    /**
     * Puro: ¿ha cambiado Google de ruta? Lo que falta según el plan frente a lo que falta según Google por la proporción
     * que ya había al hacer el plan (planRatio; NaN: que coincidan). Si la ruta propia salió un 13 % más larga, sigue
     * siéndolo mientras Google no cambie de camino.
     */
    static boolean googleChangedRoute(double oursKm, double googleKm, double planRatio) {
        return googleDisagrees(oursKm, Double.isNaN(planRatio) || !(planRatio > 0) ? googleKm : googleKm * planRatio);
    }

    /** Puro: lo recorrido del viaje hasta donde va p (con lo de antes), para el plan siguiente de la misma ruta. */
    static RouteCarry carryFrom(Plan p, String dest) {
        RouteCarry c = new RouteCarry();
        c.dest = dest;
        c.atMs = System.currentTimeMillis();
        int prog = Math.min(Math.max(0, p.progress), p.n - 1);
        c.kmBase = p.kmBase + p.km[prog];
        int old = p.histKm == null ? 0 : p.histKm.length;
        double[] k = new double[old + prog + 1];
        double[] e = new double[old + prog + 1];
        if (old > 0) {
            System.arraycopy(p.histKm, 0, k, 0, old);
            System.arraycopy(p.histElev, 0, e, 0, old);
        }
        for (int i = 0; i <= prog; i++) {
            k[old + i] = p.kmBase + p.km[i];
            e[old + i] = p.elev != null && i < p.elev.length ? p.elev[i] : Double.NaN;
        }
        double[][] t = thin(k, e, MAX_HIST);
        c.histKm = t[0];
        c.histElev = t[1];
        c.marks = p.marks == null ? new double[0] : p.marks.clone();
        return c;
    }

    /** Puro: el plan nuevo de la misma ruta sigue el viaje (desde c.kmBase), con una línea donde empieza. */
    static void attach(Plan np, RouteCarry c) {
        if (c == null || c.kmBase < 0.05) return;
        np.kmBase = c.kmBase;
        np.histKm = c.histKm;
        np.histElev = c.histElev;
        np.marks = java.util.Arrays.copyOf(c.marks, c.marks.length + 1);
        np.marks[c.marks.length] = c.kmBase;
    }

    /** Puro: como mucho max puntos, repartidos (el primero y el último, siempre). */
    static double[][] thin(double[] k, double[] e, int max) {
        if (k.length <= max) return new double[][]{k, e};
        double[] k2 = new double[max];
        double[] e2 = new double[max];
        for (int i = 0; i < max; i++) {
            int j = (int) Math.round(i * (k.length - 1) / (double) (max - 1));
            k2[i] = k[j];
            e2[i] = e[j];
        }
        return new double[][]{k2, e2};
    }

    /** Puro: ¿el plan y Google discrepan de verdad en lo que falta? Más de 2 km y del 25 %. */
    static boolean farFromGoogle(double oursKm, double googleKm) {
        return googleKm > 0 && oursKm > 0 && Math.abs(oursKm - googleKm) > Math.max(2, 0.25 * googleKm);
    }

    /** Puro: con la hora de cada recálculo seguido sin cuadrar, ¿hay FAR_REPLANS en FAR_REPLANS_MS? Quita los viejos. */
    static boolean replanLoop(java.util.Deque<Long> times, long now) {
        while (!times.isEmpty() && now - times.peekFirst() > FAR_REPLANS_MS) times.pollFirst();
        return times.size() >= FAR_REPLANS;
    }

    /** Para el registro, sin lugares: si el GPS va al día, el destino en línea recta y lo que falta según Google. */
    private String replanContext(Plan p, CarSensors.Snapshot s, String dest) {
        Google gl = google(dest);
        double straight = Double.isNaN(s.lat) ? Double.NaN : RoadInfo.dist(s.lat, s.lon, p.destLat, p.destLon) / 1000.0;
        return String.format(Locale.US, " (GPS %s · destino a %.1f km en línea recta%s)", s.gpsLive() ? "al día" : "sin señal", straight,
                gl != null && gl.remainingM > 0 ? String.format(Locale.US, " · Google %.1f km", gl.remainingM / 1000.0) : "");
    }

    /**
     * Tras recalcular: si el plan nuevo sigue sin cuadrar con Google, cuenta. A la FAR_REPLANS en FAR_REPLANS_MS, el destino
     * puede ser otro sitio con la misma dirección: se prueba el del otro buscador; si tampoco cuadra, el plan pasa a dudoso.
     */
    private void afterReplan(Plan np, String dest, CarSensors.Snapshot s) {
        Google gl = google(dest);
        if (np.multi() || gl == null || gl.remainingM <= 0 || !farFromGoogle(np.totalKm, gl.remainingM / 1000.0)) {
            farReplans.clear();
            return;
        }
        double google = gl.remainingM / 1000.0;
        long now = SystemClock.elapsedRealtime();
        farReplans.addLast(now);
        if (!replanLoop(farReplans, now)) return;
        farReplans.clear();
        Place alt = dest.equals(destAlternativeFor) ? destAlternative : null;
        destAlternative = null;
        destAlternativeFor = null;
        if (alt != null && tryAlternative(np, alt, dest, s, google)) return;
        np.doubt = true;
        L.i(String.format(Locale.US, "ruta: %d recálculos seguidos sin cuadrar con Google Maps (plan %.1f km, Google %.1f): dejo de "
                + "recalcular; «Faltan», los km de Google, y los radares, por la carretera por la que se va", FAR_REPLANS, np.totalKm, google));
    }

    /** El destino en el sitio alternativo, si desde aquí cuadra con Google: pasa a ser el del plan. */
    private boolean tryAlternative(Plan np, Place alt, String dest, CarSensors.Snapshot s, double googleKm) {
        try {
            Plan ap = build(dest, s.lat, s.lon, alt.lat, alt.lon, null, null, 0);
            if (farFromGoogle(ap.totalKm, googleKm)) {
                L.i(String.format(Locale.US, "ruta: el otro sitio del destino tampoco cuadra (%.1f km, Google %.1f)", ap.totalKm, googleKm));
                return false;
            }
            double moved = RoadInfo.dist(np.destLat, np.destLon, alt.lat, alt.lon) / 1000.0;
            Place m = manual;
            if (m != null && dest.equals(m.name)) {
                m.lat = alt.lat;
                m.lon = alt.lon;
            }
            ap.builtAtMs = System.currentTimeMillis();
            plan = ap;
            L.i(String.format(Locale.US, "ruta: el destino era otro sitio con la misma dirección: paso al del otro buscador, a %.1f km del de "
                    + "antes (%.1f km, Google %.1f)", moved, ap.totalKm, googleKm));
            return true;
        } catch (Exception e) {
            L.w("ruta: el otro sitio del destino: " + Http.safeError(e));
            return false;
        }
    }

    /** Puro: ¿lo que falta según Google y según el plan es demasiado distinto? */
    static boolean googleDisagrees(double oursKm, double googleKm) {
        return Math.abs(oursKm - googleKm) > Math.max(GOOGLE_GAP_KM, 0.12 * googleKm);
    }

    /** Distancia (km) del punto al trazado del plan, mirando los tramos cerca del avance. */
    static double offRouteKm(Plan p, double lat, double lon) {
        int from = Math.max(0, p.progress - 10);
        int to = Math.min(p.n - 1, Math.max(p.progress, 0) + 40);
        double best = Double.MAX_VALUE;
        for (int i = Math.max(1, from); i <= to; i++) best = Math.min(best, distToRouteKm(p.lat, p.lon, i, lat, lon));
        return best;
    }

    // ------------------------------------------------------------------ destino deducido de Google Maps

    /** El panel del coche se apunta para enseñar el destino deducido o preguntar por él. */
    interface DestGuessListener {
        /** No se sabe a dónde va Maps: «¿A dónde vas?» (options: los que encajan, o ninguno). */
        void onDestAsk(List<DestGuess.Candidate> options, double mapsKm);

        /**
         * El destino leído de Maps ya está planificado: «Ruta a name», con «No es». stops: paradas del plan (con ellas,
         * se ofrece añadirlas a Google Maps; first, la primera); arrivalPct: con cuánto se llega sin parar (NaN si no se
         * sabe: el plan aún no está o no hay cargador al alcance); noCharger: con los filtros no hay cargador al alcance en
         * algún tramo (se avisa).
         */
        default void onMapsRoute(String name, double mapsKm, int stops, String first, double arrivalPct, boolean noCharger) {
        }

        /** No se ha podido quitar la navegación de Maps para mandarle la del plan. */
        default void onDestStopsFailed() {
        }

        /** Google Maps ha dejado de navegar: fuera las tarjetas de esa navegación. */
        default void onMapsGone() {
        }

        /**
         * Hay una ruta planificada en el móvil (PlannedTrip): «¿Usar la ruta que planificaste?», con Sí y No
         * (RoutePlanner.answerPlanned). stops: las paradas de carga que salieron en el móvil.
         */
        default void onPlannedTrip(String name, int stops) {
        }

    }

    static volatile DestGuessListener destGuesses;

    private static String guessKey(Place p) {
        return String.format(Locale.US, "%.4f,%.4f", p.lat, p.lon);
    }

    /**
     * Google Maps navega y aquí no hay destino: se lee el destino de la tarjeta de Maps en Android Auto (MapsReader) y se
     * planifica sin preguntar (una vez por navegación; al acabar Maps, se vuelve a poder). Luego, la tarjeta «Ruta a…»
     * con «No es» (onMapsRoute). Una ruta quitada con «No es» no se vuelve a planificar en ANSWERED_MS.
     */
    private void guessFromMaps(CarSensors.Snapshot s) {
        routeCardIfLate();
        boolean readMaps = new Config(ctx).mapsPlanner();
        MapsNavListener.Info mi = MapsNavListener.ongoing();
        // Tras un reinicio de la app a mitad de viaje: el viaje de antes, si Maps sigue con la misma ruta (también sin
        // «Leer Maps»: solo usa la longitud de la ruta de su notificación).
        if (!readMaps) {
            boolean routing = MapsNavListener.routing(mi);
            if (guessAsked && (!routing || mi.startedMs != askedNavMs)) guessAsked = false;
            if (!guessAsked && routing) retakeTrip(mi);
            return;
        }
        // Sin notificación de Maps: mirar NavTap (Android 17 / AA 18.1 a veces no entrega la notificación al proyectar).
        if (!MapsNavListener.routing(mi)) {
            NavTap.Info ni = NavTap.getInfo();
            if (ni == null || !ni.active) {
                readWantedMs = 0;
                if (guessAsked) {
                    guessAsked = false;
                    askedFromNavTap = false;
                    guessRejected.clear();
                    // Las tarjetas de esa navegación («Ruta a…», «¿A dónde vas?», las paradas) ya no valen.
                    routeOffer = null;
                    DestGuessListener l = destGuesses;
                    if (l != null) l.onMapsGone();
                }
                return;
            }
            if (ni.startedMs > 0 && SystemClock.elapsedRealtime() - ni.startedMs < NAV_TAP_FALLBACK_WAIT_MS) return;
            if (guessAsked && (!askedFromNavTap || ni.startedMs != askedNavMs)) {
                guessAsked = false;
                guessRejected.clear();
            }
            if (SystemClock.elapsedRealtime() - startedMs < EXISTING_WAIT_MS) return;
            double[] here = Double.isNaN(s.lat) ? lastKnown(ctx) : new double[]{s.lat, s.lon, 0};
            if (here == null) return;
            long want = readWantedMs;
            if (want != 0 && SystemClock.elapsedRealtime() - want > READ_WANT_MS) readWantedMs = want = 0;
            if (want == 0 && guessAsked) return;
            if (want == 0 && ni.remainingMeters > 50) {
                Config cfg = new Config(ctx);
                if (answered(cfg, ni.remainingMeters) && rejected(cfg.mapsAnswered())) {
                    L.i("ruta: esta ruta de Google Maps se quitó con «No es»: no la planifico");
                    guessAsked = true;
                    askedFromNavTap = true;
                    askedNavMs = ni.startedMs;
                    return;
                }
            }
            AaPassthroughSource src = AaPassthroughSource.current();
            boolean canRead = src != null && src.aaOnScreen();
            if (canRead && SystemClock.elapsedRealtime() - CarUi.lastTouchMs() < IDLE_BEFORE_READ_MS) return;
            guessAsked = true;
            askedFromNavTap = true;
            askedNavMs = ni.startedMs;
            askedTotalM = ni.remainingMeters > 0 ? ni.remainingMeters : -1;
            existingDecided = true;
            if (!canRead) {
                if (want == 0) {
                    L.i("ruta: Android Auto navega sin notificación de Google Maps (NavTap activo): leo su tarjeta cuando se vea");
                    readWantedMs = SystemClock.elapsedRealtime();
                }
                return;
            }
            readWantedMs = 0;
            L.i("ruta: Android Auto navega sin notificación de Google Maps (NavTap activo): leo su tarjeta y planifico");
            double lat = here[0];
            double lon = here[1];
            double initKm = ni.remainingMeters > 50 ? ni.remainingMeters / 1000.0 : Double.NaN;
            MapsReader.read(ctx, () -> {
                AaPassthroughSource now = AaPassthroughSource.current();
                return mapsOrNavRouting() && manual == null && now != null && now.aaOnScreen();
            }, address -> onMapsAddress(address, lat, lon, initKm));
            return;
        }
        double km = mi.remainingM / 1000.0;
        if (guessAsked && (askedFromNavTap || mi.startedMs != askedNavMs)) {
            guessAsked = false;
            askedFromNavTap = false;
            guessRejected.clear();
        }
        if (!guessAsked && retakeTrip(mi)) return;
        // Tan cerca no hay nada que planificar.
        if (km < DestGuess.MIN_ROAD_KM) return;
        // Al entrar: unos segundos para que Android Auto enseñe Maps.
        if (SystemClock.elapsedRealtime() - startedMs < EXISTING_WAIT_MS) return;
        // Sin GPS (en el garaje): la última posición conocida del móvil, que es donde está el coche.
        double[] here = Double.isNaN(s.lat) ? lastKnown(ctx) : new double[]{s.lat, s.lon, 0};
        if (here == null) return;
        long want = readWantedMs;
        if (want != 0 && SystemClock.elapsedRealtime() - want > READ_WANT_MS) readWantedMs = want = 0;
        if (want == 0 && guessAsked) return;
        if (want == 0) {
            // Quitada con «No es» hace poco (también en otra sesión): esa ruta no se vuelve a planificar.
            Config cfg = new Config(ctx);
            if (answered(cfg, mi.totalM) && rejected(cfg.mapsAnswered())) {
                L.i("ruta: esta ruta de Google Maps se quitó con «No es»: no la planifico");
                guessAsked = true;
                askedNavMs = mi.startedMs;
                return;
            }
        }
        AaPassthroughSource src = AaPassthroughSource.current();
        boolean canRead = src != null && src.aaOnScreen();
        // Antes de tocar Maps para leerlo, unos segundos sin que el conductor toque la pantalla del coche (podría estar
        // usando Maps).
        if (canRead && SystemClock.elapsedRealtime() - CarUi.lastTouchMs() < IDLE_BEFORE_READ_MS) return;
        guessAsked = true;
        askedFromNavTap = false;
        askedNavMs = mi.startedMs;
        askedTotalM = mi.totalM;
        boolean existing = !existingDecided && mi.startedMs <= startedMs + 2000;
        existingDecided = true;
        if (!canRead) {
            // Con una pantalla nuestra delante: se lee en cuanto se vea AA.
            if (want == 0) {
                L.i(String.format(Locale.US, "ruta: Google Maps navega %.1f km sin destino aquí%s: leo su tarjeta cuando se vea", km,
                        existing ? " (ya navegaba al entrar)" : ""));
                readWantedMs = SystemClock.elapsedRealtime();
            }
            return;
        }
        readWantedMs = 0;
        L.i(String.format(Locale.US, "ruta: Google Maps navega %.1f km sin destino aquí%s: leo su tarjeta y planifico", km,
                existing ? " (ya navegaba al entrar)" : ""));
        double lat = here[0];
        double lon = here[1];
        MapsReader.read(ctx, () -> {
            AaPassthroughSource now = AaPassthroughSource.current();
            return mapsOrNavRouting() && manual == null && now != null && now.aaOnScreen();
        }, address -> onMapsAddress(address, lat, lon, km));
    }

    /** Longitud de la ruta de Maps que se leyó (para recordarla si se quita con «No es»). */
    private static volatile int askedTotalM = -1;
    /** Una ruta quitada con «No es» no se vuelve a planificar durante esto (también tras cerrar y abrir el coche). */
    static final long ANSWERED_MS = 12 * 3600_000L;

    /**
     * Puro: ¿la ruta de longitud totalM se apuntó (stored: «total,ms de pared,respuesta») hace menos de ANSWERED_MS?
     */
    static boolean answered(String stored, int totalM, long nowMs) {
        if (stored == null || stored.isEmpty() || totalM <= 0) return false;
        String[] f = stored.split(",");
        if (f.length != 3) return false;
        try {
            return MapsNavListener.sameRoute(Integer.parseInt(f[0]), totalM) && nowMs - Long.parseLong(f[1]) < ANSWERED_MS;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Puro: ¿la ruta apuntada se quitó con «No es»? (las respuestas de la pregunta de antes, «s» o «n», no cuentan:
     * esas rutas se planifican).
     */
    static boolean rejected(String stored) {
        if (stored == null) return false;
        String[] f = stored.split(",");
        return f.length == 3 && "x".equals(f[2]);
    }

    private static boolean answered(Config cfg, int totalM) {
        return answered(cfg.mapsAnswered(), totalM, System.currentTimeMillis());
    }

    /** Apunta que la ruta leída de Maps se quitó con «No es». */
    private static void rememberRejected() {
        RoutePlanner r = instance;
        int t = askedTotalM;
        if (r == null || t <= 0) return;
        new Config(r.ctx).setMapsAnswered(t + "," + System.currentTimeMillis() + ",x");
    }

    /** Si el plan de carga tarda (o falla), la tarjeta «Ruta a…» sale igual, sin las paradas. */
    private void routeCardIfLate() {
        RouteOffer o = routeOffer;
        if (o == null || SystemClock.elapsedRealtime() - o.atMs < ROUTE_CARD_WAIT_MS) return;
        routeOffer = null;
        if (manual == null || !guessed) return;
        L.i("ruta: el plan de carga tarda: enseño la ruta leída de Google Maps sin las paradas");
        DestGuessListener l = destGuesses;
        if (l != null) l.onMapsRoute(o.name, o.km, 0, null, Double.NaN, false);
    }

    /**
     * La dirección leída de la tarjeta de Maps (o null): se busca y, si cuadra con los km de Maps, es el destino. Si no,
     * en el coche se ofrece buscarlo a mano.
     */
    private void onMapsAddress(MapsCard.Read read, double lat, double lon, double km) {
        // Maps dejó de navegar mientras se leía (16-10: el conductor quitó la ruta): nada que preguntar.
        if (!mapsOrNavRouting() || manual != null) {
            L.i("ruta: Google Maps ya no navega (o ya hay destino): no pregunto a dónde vas");
            return;
        }
        double effKm = (!Double.isNaN(km) && km > 0) ? km : (!Double.isNaN(read.km) && read.km > 0 ? read.km : Double.NaN);
        if (!Double.isNaN(effKm)) {
            if (effKm < DestGuess.MIN_ROAD_KM) return;
            if (askedTotalM <= 0) askedTotalM = (int) Math.round(effKm * 1000.0);
            Config cfg = new Config(ctx);
            if (answered(cfg, askedTotalM) && rejected(cfg.mapsAnswered())) {
                L.i("ruta: esta ruta de Google Maps se quitó con «No es»: no la planifico");
                return;
            }
        }
        Place pl = locate(read, lat, lon, effKm);
        if (pl == null) {
            DestGuessListener l = destGuesses;
            if (l != null) l.onDestAsk(new ArrayList<>(), Double.isNaN(effKm) ? 0.0 : effKm);
            return;
        }
        double offerKm = !Double.isNaN(effKm) && effKm > 0 ? effKm : RoadInfo.dist(lat, lon, pl.lat, pl.lon) / 1000.0;
        useMapsPlace(pl, offerKm);
    }

    /**
     * Sitúa lo leído de la tarjeta de Maps: la primera búsqueda que cuadre con los km de Maps (de la más fiable a la
     * menos), con el nombre de la tarjeta (el del buscador puede ser solo el número del portal, «7-9»); null si ninguna.
     */
    private Place locate(MapsCard.Read read, double lat, double lon, double km) {
        List<String> queries = read.queries;
        Place pl = null;
        Place alt = null;
        boolean hasKm = !Double.isNaN(km) && km > 0;
        for (int q = 0; q < queries.size() && pl == null; q++) {
            try {
                // #165: los dos buscadores a la vez y con tope; antes el del móvil sin límite (hasta 55 s).
                PlaceSearch.Both both = PlaceSearch.both(ctx, queries.get(q), lat, lon, PlaceSearch.CARD_TIMEOUT_MS);
                boolean fromPhone = !both.phone.isEmpty();
                List<Place> found = fromPhone ? both.phone : both.photon;
                for (Place f : found) {
                    if (!hasKm || DestGuess.fitsDistance(RoadInfo.dist(lat, lon, f.lat, f.lon) / 1000.0, km)) {
                        pl = f;
                        break;
                    }
                }
                // 20-10: el destino quedó unos 5 km lejos del de Google, a la misma distancia de la salida (17,8 km, cuadraba).
                // Otro sitio para la misma búsqueda (otro resultado u otro buscador), por si luego no cuadra con Google.
                if (pl != null && hasKm) {
                    List<Place> others = new ArrayList<>(found);
                    if (fromPhone) others.addAll(both.photon);
                    alt = alternativeTo(pl, others, lat, lon, km);
                    if (alt != null) {
                        L.i(String.format(Locale.US, "ruta: hay otro sitio para el destino de la tarjeta, a %.1f km del elegido: lo guardo "
                                + "por si luego no cuadra con Google", RoadInfo.dist(pl.lat, pl.lon, alt.lat, alt.lon) / 1000.0));
                    }
                }
                L.i("ruta: búsqueda " + (q + 1) + " de " + queries.size() + " de la tarjeta de Maps: "
                        + (pl != null ? (hasKm ? "cuadra con sus km" : "aceptada sin km") : "no cuadra (" + found.size() + " resultados)"));
            } catch (Exception e) {
                L.w("ruta: búsqueda de la dirección de la tarjeta de Maps: " + Http.safeError(e));
            }
        }
        if (pl != null && read.label != null && !read.label.isEmpty()) {
            if (pl.detail == null || pl.detail.isEmpty()) pl.detail = pl.name;
            pl.name = read.label;
        }
        destAlternative = pl == null ? null : alt;
        destAlternativeFor = pl == null || alt == null ? null : pl.name;
        return pl;
    }

    /** Puro: de others, el primero que cuadra con los km de Maps desde (lat, lon) y está a más de 1 km de chosen; o null. */
    static Place alternativeTo(Place chosen, List<Place> others, double lat, double lon, double km) {
        for (Place o : others) {
            if (o == chosen || RoadInfo.dist(chosen.lat, chosen.lon, o.lat, o.lon) < 1000) continue;
            if (DestGuess.fitsDistance(RoadInfo.dist(lat, lon, o.lat, o.lon) / 1000.0, km)) return o;
        }
        return null;
    }

    /**
     * El destino de Maps, ya situado, pasa a ser el del planificador; su tarjeta «Ruta a…» sale con el plan de carga
     * (routeOffer).
     */
    private void useMapsPlace(Place pl, double km) {
        L.i(String.format(Locale.US, "ruta: destino leído de la tarjeta de Google Maps (%.1f km por carretera): planifico", km));
        Config c = new Config(ctx);
        c.setRecentPlaces(PlaceSearch.remember(c.recentPlaces(), pl));
        nextGuess = true;
        routeOffer = new RouteOffer(pl.name, km);
        setManualDestination(pl);
    }

    /** Puro: ¿está (lat, lon) a menos de km de alguna parada de carga? */
    static boolean nearAnyStop(double lat, double lon, List<ChargePlanner.Stop> stops, double km) {
        if (stops == null || Double.isNaN(lat)) return false;
        for (ChargePlanner.Stop st : stops) {
            if (st.charger != null && RoadInfo.dist(lat, lon, st.charger.lat, st.charger.lon) / 1000.0 <= km) return true;
        }
        return false;
    }

    /** Tras empezar la sesión, cuándo se pone el destino compartido (que Android Auto ya esté). */
    static final long SHARED_AFTER_MS = 8000;
    /** Para abrir la navegación con las paradas, se espera al plan de carga como mucho esto. */
    static final long SHARED_PLAN_WAIT_MS = 30_000;

    /**
     * «Ruta en Qonecta+» (SharedDest): el sitio compartido desde el móvil pasa a ser el destino (como uno elegido en el
     * coche) y se abre la navegación (con las paradas de carga, si el plan las pide). En el coche, la tarjeta verde «Ruta
     * enviada desde el móvil»; para quitarla, «Terminar ruta» o la ✕ de la tarjeta flotante.
     */
    static void useShared(Context ctx, Place pl) {
        L.i("ruta: destino compartido desde el móvil: lo planifico y abro la navegación");
        nextGuess = false;
        nextGuessChecked = false;
        routeOffer = null;
        setManualDestination(pl);
        new Thread(() -> {
            long t0 = SystemClock.elapsedRealtime();
            Plan p = null;
            ChargePlanner.Result cp = null;
            while (SystemClock.elapsedRealtime() - t0 < SHARED_PLAN_WAIT_MS) {
                RoutePlanner r = instance;
                if (r == null || manual != pl) return;
                p = r.plan;
                cp = r.lastChargePlan();
                if (p != null && cp != null) break;
                SystemClock.sleep(1000);
            }
            if (manual != pl) return;
            if (p != null && ((cp != null && cp.next() != null) || p.multi())) NavApps.goWithStops(ctx, p, cp);
            else NavApps.go(ctx, pl.lat, pl.lon);
            ChargeAlertListener l = chargeAlerts;
            if (l != null) {
                l.onChargeAlert(Str.get(R.string.hql_share_applied_title),
                        p != null ? Str.get(R.string.hql_share_applied_text, pl.name, p.totalKm) : pl.name, ALERT_READY);
            }
        }, "shared-dest").start();
    }

    // ------------------------------------------------------------------ ruta planificada en el móvil

    /** Tras empezar la sesión, cuándo se pregunta por la ruta planificada en el móvil (que Android Auto ya esté). */
    static final long PLANNED_AFTER_MS = SHARED_AFTER_MS;

    /**
     * Al empezar la sesión con el coche (CarUi), o al guardarla con la sesión ya en marcha (delayMs 0): si hay una ruta
     * planificada en el móvil (PlannedTrip), la tarjeta «¿Usar la ruta que planificaste?» (DestGuessListener.onPlannedTrip).
     * Con un viaje ya puesto (retomado tras un reinicio, o elegido en el coche) no se pregunta: queda para la próxima.
     */
    static void offerPlanned(Context ctx, long delayMs) {
        Context app = ctx.getApplicationContext();
        new Thread(() -> {
            if (delayMs > 0) SystemClock.sleep(delayMs);
            RoutePlanner r = instance;
            if (r == null || r.demo) return;
            PlannedTrip t = PlannedTrip.peek(app);
            if (t == null) return;
            if (manual != null) {
                L.i("ruta del móvil: ya hay un viaje puesto; la pregunta queda para la próxima sesión");
                return;
            }
            // El panel del coche se apunta al montarse: unos segundos como mucho.
            DestGuessListener gl = destGuesses;
            for (int i = 0; gl == null && i < 10 && instance == r; i++) {
                SystemClock.sleep(1000);
                gl = destGuesses;
            }
            if (gl == null || instance != r) return;
            L.i("ruta del móvil: pregunto si se usa la ruta planificada (" + t.stops.size() + " paradas de carga, "
                    + t.vias.size() + " intermedias)");
            gl.onPlannedTrip(t.dest.name, t.stops.size());
        }, "planned-trip-offer").start();
    }

    /** La respuesta del conductor a la tarjeta: con «Sí», el viaje del móvil (applyPlanned); con «No», se descarta. */
    static void answerPlanned(Context ctx, boolean yes) {
        PlannedTrip t = PlannedTrip.answer(ctx, yes);
        if (t != null) applyPlanned(ctx, t);
    }

    /**
     * El viaje planificado en el móvil pasa a ser el de ahora, como uno elegido en el coche: el destino, las paradas, la
     * ida y vuelta, la velocidad elegida y las paradas de carga fijadas a mano. El plan se rehace con lo real (la batería
     * de ahora, la posición y, con Maps navegando, sus tiempos) y se abre la navegación con las paradas, como useShared;
     * si ya no sale el del móvil («ayer 1 parada, hoy 2»), la tarjeta lo dice.
     */
    static void applyPlanned(Context ctx, PlannedTrip t) {
        Context app = ctx.getApplicationContext();
        L.i("ruta del móvil: la pongo y abro la navegación");
        nextGuess = false;
        nextGuessChecked = false;
        routeOffer = null;
        Place pl = t.dest;
        setTrip(pl, t.vias, t.round);
        // setTrip quita la velocidad del viaje anterior: la elegida en el móvil, para este destino.
        if (t.speedCap > 0 && !DemoMode.active()) {
            speedCapKmh = t.speedCap;
            speedCapFor = pl.name;
        }
        RoutePlanner r0 = instance;
        if (r0 != null) r0.restorePins(t.pins, pl);
        if (r0 == null) return;
        new Thread(() -> {
            long t0 = SystemClock.elapsedRealtime();
            Plan p = null;
            ChargePlanner.Result cp = null;
            while (SystemClock.elapsedRealtime() - t0 < SHARED_PLAN_WAIT_MS) {
                RoutePlanner r = instance;
                if (r == null || manual != pl) return;
                p = r.plan;
                cp = r.lastChargePlan();
                // El plan de carga de este plan (el de antes de setTrip puede seguir guardado un momento).
                if (p != null && cp != null && cp.km == p.km) break;
                cp = null;
                SystemClock.sleep(1000);
            }
            if (manual != pl) return;
            if (p != null && ((cp != null && cp.next() != null) || p.multi())) NavApps.goWithStops(app, p, cp);
            else NavApps.go(app, pl.lat, pl.lon);
            String text = p != null ? Str.get(R.string.hql_planned_applied_text, pl.name, p.totalKm) : pl.name;
            String diff = PlannedTrip.diff(t, cp, System.currentTimeMillis());
            if (diff != null) {
                text += ". " + diff;
                L.i("ruta del móvil: el plan de ahora no es el del móvil (" + t.stops.size() + " → " + cp.stops.size() + " paradas de carga)");
            }
            ChargeAlertListener l = chargeAlerts;
            if (l != null) l.onChargeAlert(Str.get(R.string.hql_planned_applied_title), text, diff == null ? ALERT_READY : ALERT_WARN);
        }, "planned-trip").start();
    }

    /** El panel del coche: el usuario ha elegido uno de la tarjeta (sigue la navegación de Maps). */
    static void chooseGuess(DestGuess.Candidate c) {
        L.i("ruta: destino elegido en la tarjeta de Google Maps (" + c.kind + ")");
        nextGuess = true;
        nextGuessChecked = true;
        setManualDestination(c.place);
    }

    /**
     * El panel del coche: «Añadir a Maps». La navegación de Google Maps se cambia por la del plan, con las paradas de
     * carga; desde aquí el destino es como uno elegido en el coche (no se quita cuando Maps rehace su navegación).
     */
    static void addStopsToMaps(Context ctx) {
        RoutePlanner r = instance;
        Plan p = r == null ? null : r.plan();
        ChargePlanner.Result cp = r == null ? null : r.lastChargePlan();
        if (p == null || cp == null || cp.next() == null) return;
        guessed = false;
        relinkAfterMs = SystemClock.elapsedRealtime();
        L.i("ruta: añado a Google Maps las " + cp.stops.size() + " paradas del plan (lo ha pedido el conductor)");
        // Primero se quita la navegación que tiene Maps (la X de su recuadro) y luego se le manda la del plan.
        MapsReader.cancelNavigation(ctx, (Boolean gone) -> new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
            if (gone) {
                navigateWithStops(ctx, p, cp);
                // Maps enseña la ruta con las paradas y espera a «Iniciar»: lo pulsa la app (el conductor ya pidió
                // «Añadir a Maps»; sin pulsarlo, Maps no guía).
                MapsReader.pressStart(ctx);
            } else {
                // No se ha podido quitar: no se manda otra encima (Maps preguntaría o mezclaría las dos).
                L.w("ruta: Maps sigue con su navegación: no le mando la del plan");
                DestGuessListener gl = destGuesses;
                if (gl != null) gl.onDestStopsFailed();
            }
        }));
    }

    /**
     * El panel del coche: «No es» sobre la ruta leída de Maps. Se quita del planificador y no se vuelve a planificar en
     * esta navegación ni, esa misma ruta, en ANSWERED_MS.
     */
    static void rejectGuess() {
        Place m = manual;
        if (m != null) guessRejected.add(guessKey(m));
        L.i("ruta: la ruta leída de Google Maps no era: la quito del planificador");
        routeOffer = null;
        rememberRejected();
        setManualDestination(null);
        guessAsked = true;
    }

    // ------------------------------------------------------------------ plan de carga vivo

    /** Avisos del plan de carga: el panel del coche se apunta mientras está en pantalla. */
    /** Tipos de aviso: el plan ha cambiado o la carga es lenta (ámbar); ya puedes seguir (verde). */
    static final int ALERT_WARN = 0;
    static final int ALERT_READY = 1;
    /** Viaje terminado (con sus cuentas): tarjeta flotante encima de AA hasta que se toque (en el panel se perdía, 17-10). */
    static final int ALERT_ENDED = 2;
    /** «Batería caliente para el cargador» (BatteryHeat): calentando, con «Cancelar» (verde). */
    static final int ALERT_HEAT = 3;
    /** …y lo que cuenta después (apagado por retraso, no se pudo…): ámbar, sin botones del plan. */
    static final int ALERT_HEAT_NOTE = 4;

    interface ChargeAlertListener {
        void onChargeAlert(String title, String text, int kind);
    }

    static volatile ChargeAlertListener chargeAlerts;

    /** Lo importante del tráfico de la DGT a poca distancia: la tarjeta de aviso y, con la voz del plan, dicho. */
    private void trafficAlert(String title, String text, String voice) {
        ChargeAlertListener l = chargeAlerts;
        if (l != null) l.onChargeAlert(title, text, ALERT_WARN);
        if (!demo && new Config(ctx).planVoice()) VoiceAlert.say(ctx, voice);
    }
    /** Entre dos avisos por voz (los cambios seguidos solo actualizan el aviso escrito), salvo si ya no se llega. */
    static final long VOICE_GAP_MS = 90_000;

    private final Object chargeLock = new Object();
    private final ChargePlanner.Trend trend = new ChargePlanner.Trend();
    private ChargePlanner.Result charge;
    private String chargeKey = "";
    /** El % con el que se hizo el plan de ahora (con chargeLock); NaN sin plan. */
    private double chargeSoc = Double.NaN;
    /** Cuánto tiene que moverse el % para rehacer el plan por él. */
    static final double SOC_STEP = 1;
    private String chargeSettings = "";
    private Plan chargeFor;
    private int chargeLogged = -1;
    private long lastVoiceMs = Long.MIN_VALUE / 2;
    /** El último aviso del plan de esta ruta (la pestaña Ruta lo enseña) y su hora (de pared); null si ninguno. */
    volatile String lastAlert;
    volatile long lastAlertAtMs;

    /**
     * En el bucle (aunque no se vea la pestaña Ruta): cada lectura nueva de la nube alimenta la tendencia del viaje y el
     * plan se rehace con el % de ahora; si cambia, avisa.
     */
    private void followCharge(Plan p) {
        CarCloud.Snapshot cs = CarCloud.car();
        boolean data = cs != null && cs.hasData();
        boolean charging = data && (cs.status.charging() || cs.status.pluggedIn());
        if (data && !cs.demo && !testMode) {
            synchronized (chargeLock) {
                trend.observe(p, p.km, p.kwhCum, p.km[Math.min(p.progress, p.n - 1)], cs.status.socBest(), cs.status.odometerKm,
                        cs.capacityKwh, charging, cs.dataTimeMs());
            }
        }
        double[] b = battery(cs);
        // REEV: lo dice la nube (depósito) o el coche elegido, aunque no haya cuenta.
        chargePlan(b[0], b[1], b[2] > 0, (data && cs.status.reev()) || CarSpec.current().reev, charging);
    }

    /**
     * % de batería y capacidad (kWh) para la ruta, 1 si son los reales del coche (nube, al día) o 0 si es el % indicado,
     * y 1 si el de la nube es viejo (CarCloud.socStale: se usa el indicado, partiendo de ese %). La única fuente del %:
     * el bucle y la pestaña Ruta (lo que se ve) piden este, para que el plan no se rehaga (ni avise) saltando entre dos %.
     */
    double[] battery(CarCloud.Snapshot cs) {
        if (testMode) return new double[]{socNow(), cs != null && cs.hasData() ? cs.capacityKwh : EnergyModel.usableKwh(), 0, 0};
        long now = DemoMode.wallClockMs();
        double real = cs == null ? Double.NaN : cs.soc(now, CarCloud.SOC_MAX_AGE_MS);
        if (Double.isNaN(real)) return new double[]{socNow(), EnergyModel.usableKwh(), 0, 0};
        // Dato viejo (y desenchufado): no se fía como «ahora»; se deja ajustar a mano, partiendo de ese %.
        if (CarCloud.socStale(cs, now)) {
            if (Double.isNaN(socNow())) setSoc(Math.round(real));
            return new double[]{socNow(), cs.capacityKwh, 0, 1};
        }
        double est = sinceReading(real, cs.capacityKwh, cs.dataTimeMs(), sensorSnapshot().kwhTotal);
        return new double[]{est, cs.capacityKwh, 1, 0};
    }

    /** El dato de la nube del que se parte y la energía del modelo en ese momento. */
    private long socAnchorDataMs = Long.MIN_VALUE;
    private double socAnchorKwh;
    private boolean socEstimateLogged;

    /**
     * El % de la nube menos lo que el modelo ha gastado desde que llegó. Si la nube falla (sin cobertura) o repite el
     * mismo dato un rato, el plan no se queda con el % de hace media hora: sigue bajando con lo que se conduce, y se
     * corrige con el siguiente dato real.
     */
    private double sinceReading(double soc, double capKwh, long dataMs, double kwhNow) {
        synchronized (socLock) {
            return sinceReadingLocked(soc, capKwh, dataMs, kwhNow);
        }
    }

    private final Object socLock = new Object();

    private double sinceReadingLocked(double soc, double capKwh, long dataMs, double kwhNow) {
        if (dataMs != socAnchorDataMs || kwhNow < socAnchorKwh) {
            socAnchorDataMs = dataMs;
            socAnchorKwh = kwhNow;
            socEstimateLogged = false;
        }
        double used = kwhNow - socAnchorKwh;
        double est = estimatedSoc(soc, capKwh, used);
        if (!socEstimateLogged && soc - est >= 2) {
            socEstimateLogged = true;
            L.i(String.format(Locale.US, "ruta: la nube no da un dato nuevo; batería estimada %.0f %% (el último real, %.0f %%, menos %.1f kWh "
                    + "gastados desde entonces)", est, soc, used));
        }
        return est;
    }

    /** Puro: % que queda tras gastar usedKwh desde un % real. */
    static double estimatedSoc(double soc, double capKwh, double usedKwh) {
        if (!(usedKwh > 0) || !(capKwh > 0)) return soc;
        return Math.max(0, soc - usedKwh / capKwh * 100);
    }

    /**
     * El plan de carga con el % de ahora (se rehace si cambia algo: el avance, el %, la tendencia del viaje, el filtro o
     * los márgenes; si no, el mismo). null sin ruta, sin % o en un REEV (el generador pone lo que falte). realSoc: el %
     * es el del coche (pasar del indicado al real no es un cambio del que avisar).
     */
    ChargePlanner.Result chargePlan(double soc, double capKwh, boolean realSoc, boolean reev, boolean charging) {
        Plan pl = plan();
        synchronized (chargeLock) {
            if (pl == null || pl.n < 2 || Double.isNaN(soc) || reev) {
                charge = null;
                chargeKey = "";
                return null;
            }
            if (pl != chargeFor) {
                chargeFor = pl;
                charge = null;
                chargeSettings = "";
                lastAlert = null;
            }
            // Las paradas elegidas a mano valen para este destino (también si la ruta se rehace por el camino).
            String dk = destKey(pl);
            if (!dk.equals(pinsDest)) {
                if (!pins.isEmpty()) L.i("ruta: paradas elegidas a mano olvidadas (otro destino)");
                pins.clear();
                pinsDest = dk;
                pinsVersion++;
            }
            Config c = new Config(ctx);
            int minKw = c.chargerMinKw();
            String nets = c.chargerNetworks();
            String marks = c.chargerMarks();
            boolean food = c.planPreferFood();
            String settings = minKw + "/" + c.chargerVolts() + "V/" + c.chargerMaxAdHocCt() + "ct/" + (c.chargerOnly24h() ? "24h/" : "") + nets + "/" + c.chargerIncludeUnknown() + "/" + c.planArrivePct() + "/" + c.planMaxPct() + "/" + Math.round(capKwh * 10)
                    + (realSoc ? "/real" : "/indicado") + "/c" + pl.chargerVersion + "/curva" + c.learnedChargeCurve() + "/m" + marks.hashCode() + (food ? "/f" + FoodNearby.version : "")
                    + "/p" + pinsVersion;
            int prog = Math.min(pl.progress, pl.n - 1);
            // El % del plan se mueve de SOC_STEP en SOC_STEP: unas décimas arriba y abajo (la estimación entre lecturas,
            // el redondeo de la nube) no lo rehacen ni lo hacen avisar.
            if (charge == null || Double.isNaN(chargeSoc) || Math.abs(soc - chargeSoc) >= SOC_STEP) chargeSoc = soc;
            soc = chargeSoc;
            double f = demo ? DemoMode.planTrend() : draft ? 1 : trend.factor();
            double mr = pl.mapsRatio;
            int cap = capFor(pl);
            double from0 = pl.km[prog];
            // El borrador del móvil no va con Maps: sin su recuadro.
            double[] near = testOrigin() == null && !draft ? nearSegment(pl, from0) : null;
            String key = settings + "/" + prog + "/" + Math.round(soc * 100) + "/" + Math.round(f * 100) + "/" + Math.round(mr * 100) + "/" + charging
                    + "/v" + cap + (near == null ? "" : "/n" + Math.round(near[1] * 100) + "@" + Math.round(near[0]));
            if (key.equals(chargeKey)) return charge;
            chargeKey = key;
            ChargePlanner.Settings s = planSettings(c, capKwh);
            lastCarVolts = s.carVolts;
            List<Charger> list = wantedChargers(pl, c);
            // Favoritos (y, si se prefiere, los que tienen dónde comer cerca): suman al elegir parada.
            s.favorites = ChargerMarks.favorites(list, ChargerMarks.parse(marks));
            if (food) s.food = withFood(list);
            s.pinned = pinnedIn(list);
            s.extra = extrasIn(pl);
            lastList = list;
            lastSettings = s;
            // Con los mismos ajustes, las paradas elegidas se mantienen mientras se lleguen (que el plan no baile).
            boolean same = settings.equals(chargeSettings) && charge != null;
            List<Charger> keep = new ArrayList<>();
            if (same) for (ChargePlanner.Stop st : charge.stops) keep.add(st.charger);
            double from = pl.km[prog];
            // Lo que falta, con la tendencia del viaje y los km de Google Maps (si guía y cuenta otros).
            // Con la velocidad elegida por el conductor («A 100 km/h, sin parar»), el gasto de esa velocidad en los tramos más rápidos.
            double[] base = capped(pl, cap, from);
            // Hasta la próxima parada de Maps, con los km de su recuadro; lo demás, con la proporción de toda la ruta.
            double[] kwh = near == null ? ChargePlanner.scaled(pl.km, base, from, f * mr)
                    : ChargePlanner.scaledTwo(pl.km, base, from, f * near[1], near[0], f * mr);
            ChargePlanner.Result r = ChargePlanner.plan(pl.km, kwh, from, soc, list, s, keep);
            r.trend = f;
            r.mapsRatio = mr;
            if (near != null) {
                r.nearUntilKm = near[0];
                r.nearRatio = near[1];
            }
            r.speedCap = base == pl.kwhCum ? 0 : cap;
            // Si yendo más despacio sale mejor (SpeedAdvice). Lo que cuestan las paradas lo calcula RouteTab al enseñarlo,
            // con el precio de ese momento.
            r.speed = r.speedCap > 0 ? null : SpeedAdvice.best(pl, r, list, s);
            logSpeed(r.speed);
            // Cargando (en una parada del plan o en otra), el plan cambia sin avisar: lo ha decidido el conductor.
            ChargePlanner.Change change = same && !charging ? ChargePlanner.change(charge, r) : ChargePlanner.Change.NONE;
            ChargePlanner.Result before = charge;
            charge = r;
            chargeSettings = settings;
            int sig = r.outcome.ordinal() * 100 + r.stops.size();
            if (sig != chargeLogged || change != ChargePlanner.Change.NONE) {
                chargeLogged = sig;
                L.i(String.format(Locale.US, "%s: plan de carga%s: %s, %d paradas, %.0f min cargando, llegada %.0f %%, gasto ×%.2f%s, %s",
                        draft ? "ruta del móvil" : "ruta",
                        change == ChargePlanner.Change.NONE ? "" : " recalculado (" + change.name().toLowerCase(Locale.ROOT) + ")",
                        r.outcome.name().toLowerCase(Locale.ROOT), r.stops.size(), r.chargeMinutes, r.arrivalPct, f,
                        mr == 1 ? "" : String.format(Locale.US, ", km de Maps ×%.2f", mr), curveNote(s)));
            }
            // El borrador no avisa (ni tarjeta ni voz) ni contesta a la tarjeta «Ruta a…» del viaje en curso.
            if (change != ChargePlanner.Change.NONE && !draft) alert(change, before, r);
            RouteOffer offer = draft ? null : routeOffer;
            if (offer != null && !demo) {
                // Destino leído de Maps, ya planificado: la tarjeta «Ruta a…» con lo que sale (y, con paradas, si se
                // añaden a Google Maps).
                routeOffer = null;
                ChargePlanner.Stop next = r.next();
                boolean stops = r.outcome == ChargePlanner.Outcome.PLANNED && next != null;
                if (guessed) {
                    L.i("ruta: ruta de Google Maps planificada (" + (stops ? r.stops.size() + " paradas: pregunto si las añado a Maps"
                            : r.outcome.name().toLowerCase(Locale.ROOT)) + ")");
                    DestGuessListener gl = destGuesses;
                    if (gl != null) gl.onMapsRoute(offer.name, offer.km, stops ? r.stops.size() : 0, stops ? next.charger.name : null,
                            r.outcome == ChargePlanner.Outcome.NO_STOPS ? r.arrivalPct : Double.NaN,
                            r.outcome == ChargePlanner.Outcome.NO_CHARGER);
                }
            }
            return r;
        }
    }

    // ------------------------------------------------------------------ paradas elegidas a mano

    /** Cuántas alternativas se enseñan al cambiar una parada (las más cercanas a ella). */
    static final int MAX_ALTERNATIVES = 24;
    /**
     * Paradas elegidas a mano en este viaje («Cambiar» en una parada del plan; con chargeLock): valen para este destino y
     * se olvidan al cambiar de destino (o al cerrar la app). Para preferir siempre un cargador están los favoritos.
     */
    private final List<ChargerMarks.Mark> pins = new ArrayList<>();
    private String pinsDest = "";
    private int pinsVersion;
    /** Los cargadores y los ajustes del último plan (para probar otras paradas con lo mismo). */
    private List<Charger> lastList;
    private ChargePlanner.Settings lastSettings;

    /** El destino de un plan (lat,lon redondeados a ~100 m). */
    private static String destKey(Plan pl) {
        return destKey(pl.destLat, pl.destLon);
    }

    private static String destKey(double lat, double lon) {
        return String.format(Locale.US, "%.3f,%.3f", lat, lon);
    }

    /** Las elegidas a mano que están en esta lista (por id o por estar en el mismo sitio). Con chargeLock. */
    private List<Charger> pinnedIn(List<Charger> list) {
        if (pins.isEmpty()) return java.util.Collections.emptyList();
        List<Charger> out = new ArrayList<>();
        for (ChargerMarks.Mark m : pins) {
            if (m.extra) continue;
            List<ChargerMarks.Mark> one = java.util.Collections.singletonList(m);
            for (Charger c : list) {
                if (ChargerMarks.find(one, c) != null) {
                    out.add(c);
                    break;
                }
            }
        }
        return out;
    }

    /**
     * Las paradas añadidas a mano («Añadir parada de carga») sobre el plan p: el cargador de la ruta si está (aunque el
     * filtro lo deje fuera: lo ha elegido el conductor) o, si no, uno hecho con la marca y puesto en la ruta (chargerAt).
     * Con chargeLock.
     */
    private List<Charger> extrasIn(Plan p) {
        List<Charger> out = new ArrayList<>();
        for (ChargerMarks.Mark m : pins) {
            if (!m.extra) continue;
            Charger found = null;
            List<ChargerMarks.Mark> one = java.util.Collections.singletonList(m);
            for (Charger c : p.chargers) {
                if (ChargerMarks.find(one, c) != null) {
                    found = c;
                    break;
                }
            }
            if (found == null && !Double.isNaN(m.lat)) found = chargerAt(p, m.name, m.lat, m.lon);
            if (found != null) out.add(found);
        }
        return out;
    }

    /** Un cargador en (lat, lon) puesto sobre la ruta p (su km es el del punto del trazado más cercano). */
    static Charger chargerAt(Plan p, String name, double lat, double lon) {
        int idx = nearest(p, lat, lon, -1);
        Charger c = new Charger();
        c.name = name == null || name.isEmpty() ? String.format(Locale.US, "%.4f, %.4f", lat, lon) : name;
        c.detail = "";
        c.lat = lat;
        c.lon = lon;
        c.kmAlong = p.km[idx];
        c.maxKw = 0;
        c.kwSource = ChargerFilter.KW_UNKNOWN;
        return c;
    }

    /** Distancia (km) de un cargador a la ruta del plan de ahora (NaN sin ruta). */
    double offRouteKm(Charger c) {
        Plan p = plan();
        if (p == null || p.n < 2) return Double.NaN;
        return distToRouteKm(p.lat, p.lon, nearest(p, c.lat, c.lon, -1), c.lat, c.lon);
    }

    /** Todos los cargadores a lo largo de la ruta de ahora, sin el filtro del usuario (para «Añadir parada de carga»). */
    List<Charger> allChargers() {
        Plan p = plan();
        return p == null || p.chargers == null ? new ArrayList<>() : new ArrayList<>(p.chargers);
    }

    /** ¿Es una parada añadida a mano? */
    boolean isAdded(Charger c) {
        synchronized (chargeLock) {
            ChargerMarks.Mark m = ChargerMarks.find(pins, c);
            return m != null && m.extra;
        }
    }

    /** Las paradas añadidas a mano de este viaje, puestas sobre la ruta de ahora. */
    List<Charger> addedStops() {
        synchronized (chargeLock) {
            Plan p = plan();
            return p == null || p.chargers == null ? new ArrayList<>() : extrasIn(p);
        }
    }

    /**
     * «Añadir parada de carga»: el conductor fija chosen como parada de este viaje, aunque el plan no la necesite; el plan
     * se rehace antes y después sin avisar de cambio.
     */
    void addStop(Charger chosen) {
        synchronized (chargeLock) {
            ChargerMarks.Mark dup = ChargerMarks.find(pins, chosen);
            if (dup != null) pins.remove(dup);
            ChargerMarks.Mark m = new ChargerMarks.Mark();
            m.id = ChargerMarks.key(chosen);
            m.name = chosen.name == null ? "" : chosen.name;
            m.lat = chosen.lat;
            m.lon = chosen.lon;
            m.kind = ChargerMarks.FAV;
            m.extra = true;
            pins.add(m);
            pinsVersion++;
            chargeKey = "";
        }
        L.i(String.format(Locale.US, "ruta: parada de carga añadida a mano en el km %.0f", chosen.kmAlong));
    }

    /** ¿La eligió el conductor a mano? */
    boolean isPinned(Charger c) {
        synchronized (chargeLock) {
            return ChargerMarks.find(pins, c) != null;
        }
    }

    /** Lo que sale cambiando la parada index del plan de ahora por cada cargador alcanzable de su tramo. */
    List<ChargePlanner.Alternative> stopAlternatives(int index) {
        synchronized (chargeLock) {
            if (charge == null || lastList == null || lastSettings == null) return new ArrayList<>();
            return ChargePlanner.alternatives(charge, index, lastList, lastSettings, lastSettings.pinned, MAX_ALTERNATIVES);
        }
    }

    /** El conductor elige chosen en lugar de la parada replaced: se rehace el plan con ella (sin aviso de cambio). */
    void pinStop(Charger replaced, Charger chosen) {
        synchronized (chargeLock) {
            ChargerMarks.Mark old = replaced == null ? null : ChargerMarks.find(pins, replaced);
            if (old != null) pins.remove(old);
            ChargerMarks.Mark dup = ChargerMarks.find(pins, chosen);
            if (dup != null) pins.remove(dup);
            ChargerMarks.Mark m = new ChargerMarks.Mark();
            m.id = ChargerMarks.key(chosen);
            m.name = chosen.name == null ? "" : chosen.name;
            m.lat = chosen.lat;
            m.lon = chosen.lon;
            m.kind = ChargerMarks.FAV;
            pins.add(m);
            pinsVersion++;
            chargeKey = "";
        }
        L.i(String.format(Locale.US, "ruta: parada elegida a mano: km %.0f%s", chosen.kmAlong,
                replaced == null ? "" : String.format(Locale.US, " en lugar de la del km %.0f", replaced.kmAlong)));
    }

    /** Quita la elección a mano de esa parada: el plan vuelve a elegir. */
    void unpin(Charger c) {
        synchronized (chargeLock) {
            ChargerMarks.Mark m = ChargerMarks.find(pins, c);
            if (m == null) return;
            pins.remove(m);
            pinsVersion++;
            chargeKey = "";
        }
        L.i(String.format(Locale.US, "ruta: quitada la parada elegida a mano del km %.0f", c.kmAlong));
    }

    private String speedLogged = "";

    /** El consejo de velocidad, al registro cuando cambia. */
    private void logSpeed(SpeedAdvice a) {
        String k = a == null ? "" : a.capKmh + "/" + a.stopsAfter + "/" + Math.round(a.gainMin());
        if (k.equals(speedLogged)) return;
        speedLogged = k;
        if (a == null) return;
        L.i(String.format(Locale.US, "%s: consejo de velocidad: a %d km/h, %d → %d paradas, +%.0f min conduciendo, %+.0f min "
                        + "cargando (%+.0f min en total)%s", draft ? "ruta del móvil" : "ruta", a.capKmh, a.stopsBefore, a.stopsAfter, a.extraDriveMin, -a.chargeSavedMin,
                -a.gainMin(), a.rescue ? ", y así se llega" : ""));
    }

    /** Para el registro: con qué curva de carga se hizo el plan (sin lugares). */
    private static String curveNote(ChargePlanner.Settings s) {
        String out = s.curve != null ? String.format(Locale.US, "curva aprendida (%d cargas)", s.curve.totalSessions) : "curva de fábrica";
        if (s.lowVoltsFactor != ChargePlanner.LOW_VOLTS_FACTOR) out += String.format(Locale.US, ", 400–500 V al %.0f %%", s.lowVoltsFactor * 100);
        return out;
    }

    /** Los márgenes del plan y lo que se sabe del coche (con lo aprendido de sus cargas, si está activo). */
    private ChargePlanner.Settings planSettings(Config c, double capKwh) {
        ChargePlanner.Settings s = new ChargePlanner.Settings();
        s.arriveMinPct = c.planArrivePct();
        s.maxChargePct = c.planMaxPct();
        s.capacityKwh = capKwh;
        s.carPeakKw = carPeakKw(capKwh);
        // La de 81,9 kWh es de 800 V: en los cargadores de 400–500 V (Supercharger, los de 50 kW de antes) carga a la mitad.
        s.carVolts = carVolts(capKwh);
        // Lo aprendido de las cargas de este coche (no en la demostración: ahí se carga con la curva de fábrica).
        if (!demo && c.learnedChargeCurve()) {
            try {
                ChargeCurveModel.Summary m = ChargeCurveModel.forCar(ctx, s.carPeakKw);
                if (m.curve.learned()) s.curve = m.curve;
                s.lowVoltsFactor = m.lowVolts.planFactor();
            } catch (RuntimeException e) {
                L.w("ruta: no se pudo leer la curva aprendida (" + e.getClass().getSimpleName() + ")");
            }
        }
        return s;
    }

    /** Los cargadores de la ruta que pasan el filtro, sin los vetados (ChargerMarks). */
    /** Vista previa («Cambiar» una parada): en la demostración, el plan con cualquier cargador (sin el filtro del usuario). */
    static volatile boolean previewAnyCharger;

    private static List<Charger> wantedChargers(Plan pl, Config c) {
        java.util.Set<String> want = ChargerFilter.parseNetworks(c.chargerNetworks());
        boolean any = previewAnyCharger && DemoMode.active();
        List<Charger> list = new ArrayList<>();
        for (Charger ch : pl.chargers) {
            if (any || ChargerFilter.accepts(ch, c.chargerMinKw(), c.chargerVolts(), want, c.chargerIncludeUnknown(),
                    c.chargerMaxAdHocCt(), c.chargerOnly24h())) list.add(ch);
        }
        return ChargerMarks.withoutBanned(list, ChargerMarks.parse(c.chargerMarks()));
    }

    /** Los de la lista con sitio para comer cerca, de lo ya sabido (FoodNearby: sin consultar nada aquí). */
    private static java.util.Set<Charger> withFood(List<Charger> list) {
        java.util.Set<Charger> out = new java.util.HashSet<>();
        for (Charger ch : list) if (FoodNearby.hasFood(ch)) out.add(ch);
        return out;
    }

    /**
     * Pico de carga rápida del coche (kW): la batería grande (81,9 kWh, 800 V) carga más rápido que la de 69,9 (84 kW):
     * 180 kW según la ficha de Leapmotor, del 30 al 80 % en 22 min (ChargePlanner.carPowerKw).
     */
    static double carPeakKw(double capKwh) {
        // El coche elegido manda (el T03, 45 kW; el REEV, 64): por la capacidad se confundirían (37,3 y 28,4 kWh).
        CarSpec car = CarSpec.current();
        if (car.isT03() || car.reev) return car.peakDcKw;
        return capKwh >= 80 ? CarSpec.C10_PROMAX.peakDcKw : CarSpec.C10.peakDcKw;
    }

    // ------------------------------------------------------------------ carga en directo

    /** El plan de justo antes de enchufar (para saber cuántas paradas quedaban después de esta). */
    private ChargePlanner.Result beforePlug;
    private String sessionKey = "";

    /** Puro: ¿el dato de la nube es reciente para empezar una carga? (el de un coche dormido no lo es). */
    static boolean freshForCharge(long nowMs, long dataMs) {
        return dataMs > 0 && nowMs - dataMs <= ChargeSession.STALE_MS;
    }

    /**
     * La carga en directo: al ver que el coche carga empieza una (ChargeWatch), con el % para seguir según el plan, y
     * le pasa cada lectura de la nube. p puede ser null (cargando sin ruta: sin objetivo).
     */
    private void followChargeSession(Plan p) {
        CarCloud.Snapshot cs = CarCloud.car();
        if (cs == null || !cs.hasData()) return;
        ChargeWatch.restore(ctx);
        ChargeSession s = ChargeWatch.session();
        // La misma regla que sin la app abierta (ChargeWatch.mayStart): cargando, dato reciente y no recién cerrada otra
        // con el coche aún enchufado.
        boolean charging = s == null && (cs.demo ? cs.status.charging() : ChargeWatch.mayStart(ctx, cs));
        if (s == null && !charging) {
            ChargePlanner.Result r = lastChargePlan();
            synchronized (chargeLock) {
                beforePlug = r;
            }
        }
        if (s == null && charging && !Double.isNaN(cs.status.socBest())) {
            double cap = cs.capacityKwh > 0 ? cs.capacityKwh : EnergyModel.usableKwh();
            Charger at = p == null ? null : chargerHere(p);
            s = ChargeWatch.newSession(cs, at);
            sessionKey = "";
            if (cs.demo) {
                // Demostración: la carga desde el principio (en las capturas, para que se vea la curva).
                List<double[]> hist = DemoMode.chargeHistory();
                long t0 = hist.isEmpty() ? cs.dataTimeMs() : (long) hist.get(0)[0];
                s = new ChargeSession(t0, DemoMode.CHARGE_SOC0, true, at, cap, carPeakKw(cap), carVolts(cap));
                for (double[] x : hist) s.observe((long) x[0], x[1], x[2], true, false, Double.NaN, (long) x[0]);
                s.demo = true;
            }
            // También fuera del coche, la rápida y la lenta (en casa: una lectura cada 5 min, para la notificación con su
            // barra). La demostración nunca (si no, sus avisos seguían en el móvil al salir de ella).
            ChargeWatch.begin(ctx, s, !cs.demo, cs.demo);
        }
        // Con el coche virtual, la ruta es de prueba (y su batería, la indicada): el coche de verdad cargando en casa no
        // tiene nada que ver con ella; sin «ya puedes seguir» por esa ruta (18-10: «llegas a Madrid… con 12 %»).
        if (s != null && p != null && p.n >= 2 && !testMode) sessionTarget(s, p);
        ChargeWatch.tick(ctx, cs);
    }

    /** Capturas de la demostración (reloj quieto, sin bucle): la carga en directo al pintar. */
    void demoChargeTick() {
        if (demo && !DemoMode.live()) followChargeSession(plan());
    }

    /** El cargador en el que se carga: la parada del plan que está aquí o, si no, el más cercano al móvil (300 m). */
    private Charger chargerHere(Plan p) {
        double here = p.km[Math.min(p.progress, p.n - 1)];
        ChargePlanner.Result before;
        synchronized (chargeLock) {
            before = beforePlug;
        }
        if (before != null) {
            for (ChargePlanner.Stop st : before.stops) if (Math.abs(st.km - here) <= ChargePlanner.HERE_KM) return st.charger;
        }
        CarSensors.Snapshot g = sensors.snapshot();
        if (Double.isNaN(g.lat)) return null;
        Charger best = null;
        double bestKm = 0.3;
        for (Charger c : p.chargers) {
            double km = segmentKm(c.lat, c.lon, c.lat, c.lon, g.lat, g.lon);
            if (km < bestKm) {
                bestKm = km;
                best = c;
            }
        }
        return best;
    }

    /**
     * El objetivo de la carga: el % mínimo (más un margen) para que el resto del viaje no necesite más paradas de las
     * que quedaban, a qué parada (o al destino) se llega y con cuánto, y el % que ahorra la siguiente parada. Se rehace
     * si cambia el plan, el filtro, la tendencia o el avance.
     */
    private void sessionTarget(ChargeSession s, Plan p) {
        ChargePlanner.Result before;
        synchronized (chargeLock) {
            before = beforePlug != null ? beforePlug : charge;
        }
        Config c = new Config(ctx);
        int prog = Math.min(p.progress, p.n - 1);
        double here = p.km[prog];
        double f = (demo ? DemoMode.planTrend() : trend.factor()) * p.mapsRatio;
        int ahead = 0;
        if (before != null) for (ChargePlanner.Stop st : before.stops) if (st.km > here + ChargePlanner.HERE_KM) ahead++;
        String key = System.identityHashCode(p) + "/" + p.chargerVersion + "/" + c.chargerMinKw() + "/" + c.chargerVolts() + "V/"
                + c.chargerMaxAdHocCt() + "ct/" + (c.chargerOnly24h() ? "24h/" : "") + c.chargerNetworks() + "/"
                + c.chargerIncludeUnknown() + "/" + c.planArrivePct() + "/" + c.planMaxPct() + "/" + Math.round(f * 100) + "/" + prog + "/"
                + ahead + "/" + c.chargerMarks().hashCode() + "/p" + pinsVersion;
        if (key.equals(sessionKey)) return;
        sessionKey = key;
        ChargePlanner.Settings set = planSettings(c, s.capacityKwh);
        List<Charger> all = wantedChargers(p, c);
        set.favorites = ChargerMarks.favorites(all, ChargerMarks.parse(c.chargerMarks()));
        synchronized (chargeLock) {
            set.pinned = pinnedIn(all);
            set.extra = extrasIn(p);
        }
        List<Charger> list = new ArrayList<>();
        for (Charger ch : all) if (Math.abs(ch.kmAlong - here) > ChargePlanner.HERE_KM) list.add(ch);
        double[] kwh = ChargePlanner.scaled(p.km, capped(p, speedCap(p), here), here, f);
        double ready = ChargePlanner.readyPct(p.km, kwh, here, 0, list, set, ahead);
        if (Double.isNaN(ready)) {
            s.setTarget(Double.NaN, Double.NaN, "");
            s.setSkip(Double.NaN, "", Double.NaN, Double.NaN);
            L.i("carga en directo: con el plan no hay % que valga (no se llega ni al 100 %)");
            return;
        }
        double target = Math.min(100, ready + ChargeSession.READY_MARGIN_PCT);
        ChargePlanner.Result after = ChargePlanner.plan(p.km, kwh, here, target, list, set);
        String name = p.destination == null ? "" : p.destination;
        double arrive = after.arrivalPct;
        if (!after.stops.isEmpty()) {
            name = after.stops.get(0).charger.name;
            arrive = after.stops.get(0).arrivePct;
        }
        s.setTarget(ready, arrive, name);
        double skipPct = Double.NaN;
        if (ahead >= 1 && !after.stops.isEmpty()) {
            double skip = ChargePlanner.readyPct(p.km, kwh, here, 0, list, set, ahead - 1);
            if (!Double.isNaN(skip)) skipPct = Math.min(100, skip + ChargeSession.READY_MARGIN_PCT);
        }
        if (!Double.isNaN(skipPct) && skipPct > target + 1) {
            ChargePlanner.Stop next = after.stops.get(0);
            double extra = s.minutesTo(skipPct) - s.minutesTo(target);
            s.setSkip(skipPct, next.charger.name, extra, next.minutes);
        } else {
            s.setSkip(Double.NaN, "", Double.NaN, Double.NaN);
        }
        L.i(String.format(Locale.US, "carga en directo: seguir con %.1f %% (%d paradas después; llegas a %s con %.0f %%)%s", target,
                ahead, name, arrive, Double.isNaN(s.skipPct) ? "" : String.format(Locale.US, "; con %.0f %% te ahorras %s", s.skipPct, s.skipName)));
    }

    /** Voltaje de la batería según su capacidad: la de 81,9 kWh del C10 es de 800 V; la de 69,9, de 400. */
    static double carVolts(double capKwh) {
        return capKwh >= 80 ? 800 : 400;
    }

    private volatile double lastCarVolts = 400;

    /** Voltaje de la batería del coche con el que se hizo el último plan (400 si aún no hay). */
    double carVolts() {
        return lastCarVolts;
    }

    /** El plan de carga ya calculado (sin rehacerlo), o null. */
    ChargePlanner.Result lastChargePlan() {
        synchronized (chargeLock) {
            return charge;
        }
    }

    /** El plan ha cambiado durante el viaje: aviso escrito (panel del coche y pestaña Ruta) y por voz. */
    private void alert(ChargePlanner.Change change, ChargePlanner.Result before, ChargePlanner.Result now) {
        String title = Str.get(change == ChargePlanner.Change.NO_CHARGER ? R.string.hql_plan_alert_fail_title : R.string.hql_plan_alert_title);
        String text = alertText(change, before, now);
        lastAlert = text;
        lastAlertAtMs = DemoMode.wallClockMs();
        ChargeAlertListener l = chargeAlerts;
        if (l != null) l.onChargeAlert(title, text, ALERT_WARN);
        long t = SystemClock.elapsedRealtime();
        boolean voice = new Config(ctx).planVoice() && (!demo || DemoMode.live());
        if (voice && (change == ChargePlanner.Change.NO_CHARGER || t - lastVoiceMs >= VOICE_GAP_MS)) {
            lastVoiceMs = t;
            VoiceAlert.say(ctx, title + ". " + text);
        }
    }

    /** «Gastas un 12 % más de lo previsto. Nueva parada: Zunder Écija, en 45 km (llegas con 14 %).» */
    static String alertText(ChargePlanner.Change change, ChargePlanner.Result before, ChargePlanner.Result now) {
        StringBuilder b = new StringBuilder();
        double pct = (now.trend - 1) * 100;
        if (pct >= 5) b.append(Str.get(R.string.hql_plan_alert_more, pct)).append(' ');
        else if (pct <= -5) b.append(Str.get(R.string.hql_plan_alert_less, -pct)).append(' ');
        ChargePlanner.Stop next = now.next();
        if (change == ChargePlanner.Change.NO_CHARGER) {
            b.append(Str.get(R.string.hql_plan_alert_fail));
        } else if (change == ChargePlanner.Change.FEWER) {
            ChargePlanner.Stop d = ChargePlanner.dropped(before, now);
            if (next == null) b.append(Str.get(R.string.hql_plan_alert_none, now.arrivalPct));
            else if (d != null) b.append(Str.get(R.string.hql_plan_alert_fewer, chargerName(d.charger)));
        } else {
            ChargePlanner.Stop a = ChargePlanner.added(before, now);
            if (a == null) a = next;
            if (a != null) b.append(Str.get(R.string.hql_plan_alert_stop, chargerName(a.charger), now.kmTo(a), a.arrivePct));
        }
        return b.toString().trim();
    }

    /** Nombre de un cargador para los avisos: el de OpenStreetMap o, si no tiene, el de su red. */
    static String chargerName(Charger c) {
        if (c.name != null && !c.name.trim().isEmpty()) return c.name.trim();
        return c.network == null || c.network.equals(ChargerFilter.OTHER) ? Str.get(R.string.hql_plan_charger) : ChargerFilter.label(c.network);
    }

    /**
     * Google Maps con las paradas del plan como puntos intermedios (Maps admite hasta 3 en el móvil: con más, se va a
     * las 3 primeras y se replanifica allí).
     */
    static void navigateWithStops(Context ctx, Plan p, ChargePlanner.Result cp) {
        NavApps.goWithStops(ctx, p, cp);
    }

    /**
     * La nota de la pestaña Ruta: como la de Google Maps, distinta de la suya, propia con paradas (la calcula la app por
     * tramos, aunque Maps guíe) o propia (Maps no guía).
     */
    static int sourceNote(Plan pl) {
        if (pl.googleMatched) return R.string.hql_route_source_google;
        if (pl.multi()) return R.string.hql_route_source_stops;
        if (pl.googleMismatch) return R.string.hql_route_source_differs;
        return R.string.hql_route_source_own;
    }

    /** Distancia al destino por debajo de la cual se da por llegado (km). */
    static final double ARRIVED_KM = 0.3;
    /**
     * Aparcar algo antes (un parking, otra calle): en línea recta a menos de esto del final, con menos de NEAR_ROUTE_KM de
     * ruta por delante, y parado STOPPED_MS (o con Maps ya sin navegar), también es llegar.
     */
    static final double NEAR_DEST_KM = 0.4;
    /** Ruta por delante como mucho para la llegada «cerca»: en una ida y vuelta, la salida también está junto al final. */
    static final double NEAR_ROUTE_KM = 3.0;
    static final double STOPPED_KMH = 3;
    static final long STOPPED_MS = 60_000;
    /** El dato del coche que cierra las cuentas: como mucho de esto antes de la llegada (si no, falta parte del viaje). */
    static final long LAST_DATA_MAX_MS = 120_000;
    /** Terminada la ruta, se espera su lectura del coche como mucho esto; si no llega, el viaje no cuenta para afinar. */
    static final long FINISH_WAIT_MS = 10 * 60_000L;

    /** La ruta ya terminada que espera el dato del coche para cerrar sus cuentas (null: ninguna). */
    private volatile Plan finishing;
    /** Desde cuándo está parado el coche (reloj de arranque; 0: en marcha). */
    private long stoppedSinceMs;
    /** Lo último medido al terminar una ruta: {previsto kWh, real kWh (NaN sin medir), km, hora de pared}; null nada. */
    private static volatile double[] lastArrival;

    /**
     * Puro: ¿se da por llegado? A menos de ARRIVED_KM por la ruta; o en línea recta a menos de NEAR_DEST_KM del final,
     * con menos de NEAR_ROUTE_KM de ruta por delante, y parado un rato o con Maps ya sin navegar.
     */
    static boolean arrived(double toGoKm, double straightKm, boolean stopped, boolean mapsEnded) {
        if (toGoKm <= ARRIVED_KM) return true;
        return straightKm <= NEAR_DEST_KM && toGoKm <= NEAR_ROUTE_KM && (stopped || mapsEnded);
    }

    /** Puro: lo previsto (kWh) entre dos puntos de la ruta (0 si no avanza). */
    static double predictedKwh(double[] kwhCum, int from, int to) {
        if (kwhCum == null || kwhCum.length == 0) return Double.NaN;
        int a = Math.max(0, Math.min(from, kwhCum.length - 1));
        int b = Math.max(0, Math.min(to, kwhCum.length - 1));
        return b <= a ? 0 : kwhCum[b] - kwhCum[a];
    }

    /** Puro: ¿sirve el dato del coche de la hora dataMs para un viaje que acabó en arrivedMs (horas de pared)? */
    static boolean freshEnough(long dataMs, long arrivedMs) {
        return dataMs > 0 && arrivedMs > 0 && dataMs >= arrivedMs - LAST_DATA_MAX_MS;
    }

    private static double straightToEndKm(Plan p, double lat, double lon) {
        return RoadInfo.dist(lat, lon, p.lat[p.n - 1], p.lon[p.n - 1]) / 1000.0;
    }

    /** La ruta se da por terminada aquí (llegada, o «Terminar ruta»): sus cuentas, con el próximo dato del coche. */
    private void markArrived(Plan p, double toGo, String why) {
        if (p.arrivedAtMs != 0 || p.arrivalDone) return;
        p.arrivedAtMs = System.currentTimeMillis();
        carry = null;
        p.endProgress = toGo <= ARRIVED_KM ? p.n - 1 : Math.min(p.progress, p.n - 1);
        L.i(String.format(Locale.US, "ruta: terminada (%s; quedaban %.2f km por la ruta)", why, toGo));
    }

    /**
     * Lo previsto frente a lo real: la primera lectura de la nube tras calcular la ruta marca el inicio; al llegar, la
     * primera lectura de después da lo real. Con una llegada que sirva, se ajusta la previsión de las siguientes rutas.
     */
    private void compareOnArrival(Plan p, CarSensors.Snapshot s) {
        if (p.arrivalDone || demo || testMode) return;
        CarCloud.Snapshot cs = CarCloud.car();
        if (cs == null || !cs.hasData() || cs.demo) return;
        LeapStatus st = cs.status;
        if (Double.isNaN(p.startSoc)) {
            if (cs.fetchedAtMs <= p.builtAtMs || Double.isNaN(st.socBest()) || Double.isNaN(st.odometerKm)) return;
            p.startSoc = st.socBest();
            p.startOdo = st.odometerKm;
            p.startCap = cs.capacityKwh;
            p.startFuel = st.fuelLiters;
            p.startProgress = p.progress;
            return;
        }
        if (st.charging() || st.pluggedIn() || st.socBest() > p.startSoc + 0.5) {
            p.arrivalDone = true; // cargó por el camino: no se compara
            return;
        }
        if (p.arrivedAtMs == 0) {
            if (Double.isNaN(s.lat)) return;
            long now = SystemClock.elapsedRealtime();
            if (s.speedKmh < STOPPED_KMH) {
                if (stoppedSinceMs == 0) stoppedSinceMs = now;
            } else {
                stoppedSinceMs = 0;
            }
            boolean stopped = stoppedSinceMs != 0 && now - stoppedSinceMs >= STOPPED_MS;
            double toGo = p.totalKm - p.km[Math.min(p.progress, p.n - 1)];
            if (!arrived(toGo, straightToEndKm(p, s.lat, s.lon), stopped, false)) return;
            markArrived(p, toGo, toGo <= ARRIVED_KM ? "a menos de 300 m por la ruta" : "parado junto al destino");
            return;
        }
        // La lectura de después de llegar (el coche sube el dato cada poco; se espera a una nueva y de esa hora).
        if (cs.fetchedAtMs < p.arrivedAtMs + 20_000 || !freshEnough(cs.dataTimeMs(), p.arrivedAtMs)) return;
        finishCompare(p, cs);
    }

    /** La ruta ya quitada que espera su dato: se cierra con él o, pasado FINISH_WAIT_MS, se deja sin contar. */
    private void finishPending(Plan f) {
        if (f.arrivalDone) {
            finishing = null;
            return;
        }
        if (System.currentTimeMillis() - f.arrivedAtMs > FINISH_WAIT_MS) {
            finishing = null;
            L.i("ruta: sin un dato del coche de cuando terminó la ruta: este viaje no cuenta para afinar");
            return;
        }
        CarCloud.Snapshot cs = CarCloud.car();
        if (cs == null || !cs.hasData() || cs.demo) return;
        if (cs.fetchedAtMs < f.arrivedAtMs + 20_000 || !freshEnough(cs.dataTimeMs(), f.arrivedAtMs)) return;
        finishCompare(f, cs);
        finishing = null;
    }

    /**
     * Fin de la sesión (se apaga el coche): la ruta terminada, o aparcada junto al destino sin llegar a contar, se cierra
     * con el último dato del coche si es de cuando se llegó (LAST_DATA_MAX_MS); si no, no cuenta (mejor que un dato malo).
     */
    private synchronized void finishOnStop() {
        if (demo || testMode) return;
        Plan f = finishing != null ? finishing : plan;
        if (f == null || f.arrivalDone || Double.isNaN(f.startSoc) || f.n < 2) return;
        if (f.arrivedAtMs == 0) {
            CarSensors.Snapshot s = sensors.snapshot();
            double[] here = Double.isNaN(s.lat) ? lastKnown(ctx) : new double[]{s.lat, s.lon, 0};
            if (here == null) return;
            double toGo = f.totalKm - f.km[Math.min(f.progress, f.n - 1)];
            if (!arrived(toGo, straightToEndKm(f, here[0], here[1]), true, false)) return;
            markArrived(f, toGo, "la sesión acaba junto al destino");
        }
        finishing = null;
        CarCloud.Snapshot cs = CarCloud.car();
        if (cs == null || !cs.hasData() || cs.demo) return;
        if (freshEnough(cs.dataTimeMs(), f.arrivedAtMs)) {
            finishCompare(f, cs);
        } else {
            f.arrivalDone = true;
            L.i("ruta: la sesión acaba al llegar sin un dato reciente del coche: este viaje no cuenta para afinar");
        }
    }

    /** Para el resumen del viaje en el móvil (TripNotice): cierra lo pendiente antes de leer lastArrival. */
    static void finishNow() {
        RoutePlanner r = instance;
        if (r != null) r.finishOnStop();
    }

    /**
     * Lo medido al terminar la última ruta desde sinceMs (hora de pared): {previsto kWh, real kWh, km, % previsto, % real,
     * lo que bajó la batería (puntos)}, o null.
     */
    static double[] lastArrival(long sinceMs) {
        double[] a = lastArrival;
        return a != null && a[3] >= sinceMs ? new double[]{a[0], a[1], a[2], a[4], a[5], a[6]} : null;
    }

    /** Puro: km por cada punto de batería gastado en lo que va de viaje; NaN hasta que hayan bajado 2 puntos y 3 km. */
    static double kmPerPctReal(double km, double dropPct) {
        return km >= 3 && dropPct >= 2 ? km / dropPct : Double.NaN;
    }

    /**
     * Lo real del viaje (nube Leapmotor) desde que se calculó la ruta, para la tarjeta flotante: NaN sin datos aún, en la
     * demo o el coche virtual, o si cargó por el camino (la bajada del % ya no es lo gastado).
     */
    double liveKmPerPct() {
        Plan p = plan;
        if (p == null || demo || testMode || Double.isNaN(p.startSoc)) return Double.NaN;
        CarCloud.Snapshot cs = CarCloud.car();
        if (cs == null || !cs.hasData() || cs.demo) return Double.NaN;
        LeapStatus st = cs.status;
        if (st.charging() || st.pluggedIn() || Double.isNaN(st.odometerKm) || Double.isNaN(st.socBest())) return Double.NaN;
        return kmPerPctReal(st.odometerKm - p.startOdo, p.startSoc - st.socBest());
    }

    /**
     * Puro: el resumen de la llegada en una línea: «Previsto 25 % (4,2 kWh) · real 27 % (3,6 kWh) · 12 km · 5,1 km por
     * cada 1 %» (18-10, idea de un usuario: los kWh junto a los % y cuántos km se hacen por cada punto de batería). Sin %,
     * solo los kWh; sin bajada de al menos un punto, sin los km por punto.
     */
    static String arrivalSummary(double predKwh, double realKwh, double predPct, double realPct, double km, double dropPct) {
        StringBuilder b = new StringBuilder();
        if (!Double.isNaN(predPct) && !Double.isNaN(realPct)) {
            b.append(Str.get(R.string.hql_arrival_pct, Math.max(0, predPct), predKwh, realPct, realKwh));
        } else {
            b.append(Str.get(R.string.hql_arrival_kwh, predKwh, realKwh));
        }
        if (km > 0) b.append(String.format(Locale.getDefault(), " · %.0f km", km));
        if (km > 0 && dropPct >= 1) b.append(" · ").append(Str.get(R.string.hql_km_per_pct, km / dropPct));
        return b.toString();
    }

    /** Las cuentas del viaje: lo previsto para lo hecho frente a lo que bajó la batería, y la tarjeta en el coche. */
    private void finishCompare(Plan p, CarCloud.Snapshot cs) {
        p.arrivalDone = true;
        LeapStatus st = cs.status;
        int end = p.endProgress >= 0 ? p.endProgress : p.n - 1;
        double predicted = predictedKwh(p.kwhCum, p.startProgress, end);
        double real = (p.startSoc - st.socBest()) / 100.0 * p.startCap;
        double km = st.odometerKm - p.startOdo;
        // REEV con el generador en marcha: la bajada del % no es lo gastado.
        boolean generator = !Double.isNaN(p.startFuel) && !Double.isNaN(st.fuelLiters) && p.startFuel - st.fuelLiters > 0.05;
        p.arrivalPredictedKwh = predicted;
        p.arrivalRealKwh = generator ? Double.NaN : real;
        double predPct = p.startSoc - predicted / p.startCap * 100;
        double realPct = st.socBest();
        double drop = p.startSoc - realPct;
        p.arrivalPredictedPct = predPct;
        p.arrivalRealPct = generator ? Double.NaN : realPct;
        p.arrivalKm = km;
        p.arrivalDropPct = generator ? Double.NaN : drop;
        boolean usable = !generator && RouteCalibration.usable(predicted, real, km);
        Config c = new Config(ctx);
        String note = "";
        if (usable) {
            java.util.List<RouteCalibration.Sample> all = RouteCalibration.add(RouteCalibration.fromJson(c.routeCalibration()),
                    new RouteCalibration.Sample(predicted, real, km, System.currentTimeMillis()));
            c.setRouteCalibration(RouteCalibration.toJson(all));
            note = String.format(Locale.US, "; la corrección pasa a ×%.2f (%d rutas)", RouteCalibration.residual(all), all.size());
        }
        L.i(String.format(Locale.US, "ruta: llegada: previsto %.2f kWh, real %s (nube Leapmotor, %.0f km)%s", predicted,
                generator ? "sin medir (el generador del REEV cargó)" : String.format(Locale.US, "%.2f kWh", real), km, note));
        lastArrival = new double[]{predicted, p.arrivalRealKwh, km, System.currentTimeMillis(), predPct, p.arrivalRealPct, p.arrivalDropPct};
        ChargeAlertListener l = chargeAlerts;
        if (l != null) {
            l.onChargeAlert(Str.get(R.string.hql_route_ended_title), generator
                    ? Str.get(R.string.hql_route_ended_generator, predicted, km)
                    : arrivalSummary(predicted, real, predPct, realPct, km, drop), ALERT_ENDED);
        }
    }

    /**
     * Coche › Ruta «Terminar ruta» y la ✕ de la tarjeta flotante: la ruta se da por terminada donde se esté (aparcado algo
     * antes del destino); sus cuentas, con lo previsto para lo hecho, y fuera la ruta. Con la de Google Maps, Maps sigue
     * guiando pero esa navegación no se vuelve a leer.
     */
    static void endRoute(String why) {
        RoutePlanner r = instance;
        Plan p = r == null ? null : r.plan;
        if (r != null && p != null && !r.demo && !testMode && !Double.isNaN(p.startSoc) && p.n >= 2) {
            synchronized (r) {
                r.markArrived(p, p.totalKm - p.km[Math.min(p.progress, p.n - 1)], why);
            }
        }
        L.i("ruta: terminada a mano (" + why + ")");
        if (guessed) guessAsked = true;
        routeOffer = null;
        setManualDestination(null);
    }

    /**
     * Factor de ajuste a la conducción real: parte del historial del coche (su consumo de los últimos viajes, según la
     * nube) y lo afinan las llegadas medidas. 1 sin nada de eso.
     */
    /** Gasto extra del coche (por viaje y por hora) según su historial de la nube; NONE sin él. */
    private RouteCalibration.Overhead overhead() {
        if (demo) return RouteCalibration.Overhead.NONE;
        return RouteCalibration.overhead(CarCloud.history(), 15);
    }

    /** Corrección que queda según las llegadas medidas con el modelo de ahora (1 sin ellas). */
    private double residualFactor() {
        if (demo) return 1;
        return RouteCalibration.residual(RouteCalibration.fromJson(new Config(ctx).routeCalibration()));
    }

    /**
     * Energía de arrancar y frenar en ciudad que no ve un modelo a velocidad constante (kWh en dkm): paradas por km según
     * la velocidad media del tramo, cada una con la energía cinética que no se recupera al frenar.
     */
    static double stopAndGoKwh(double speedKmh, double dkm) {
        double perKm = speedKmh < 35 ? 1.5 : speedKmh < 50 ? 1.0 : speedKmh < 70 ? 0.4 : 0;
        if (perKm == 0) return 0;
        double v = speedKmh / 3.6;
        double lost = 0.5 * EnergyModel.massKg() * v * v * (1 / EnergyModel.DRIVE_EFF - EnergyModel.REGEN_EFF);
        return perKm * dkm * lost / 3.6e6;
    }

    private void trackEnergy(CarSensors.Snapshot s) {
        double k = s.kwhTotal;
        if (k < lastKwhTotal) lastKwhTotal = 0; // los sensores se reiniciaron
        double d = k - lastKwhTotal;
        lastKwhTotal = k;
        if (d > 0) new Config(ctx).addSocUsedKwh(d);
    }

    // ------------------------------------------------------------------ construcción

    /**
     * La ruta a destination desde (lat0, lon0). wps: viaje de varios tramos (paradas, destino y, de ida y vuelta, la
     * vuelta), con destPlace el destino entre ellos (o null si ya se pasó); null: un solo destino (dLat, dLon, o NaN para
     * buscarlo por el nombre). departAtMs: la hora de salida (de pared) para el tiempo previsto de cada tramo; 0, ya.
     */
    private Plan build(String destination, double lat0, double lon0, double dLat, double dLon, List<Place> wps, Place destPlace,
                       long departAtMs) throws Exception {
        Plan p = new Plan();
        p.destination = destination;
        p.departAtMs = departAtMs;

        // 1. Destino → coordenadas (con preferencia por la zona actual), salvo que ya las tengamos.
        if (!Double.isNaN(dLat)) {
            p.destLat = dLat;
            p.destLon = dLon;
        }

        // 2. Ruta (OSRM) con alternativas, y la que encaja con la de Google: lo que falta según Google (Android Auto lo
        // manda) y las carreteras que anuncia. Si el destino no está claro (el texto puede valer para varios sitios), se
        // prueban hasta tres y se queda el que da una ruta como la de Google. Un viaje de varios tramos, de una vez y sin
        // comparar con Google (Google Maps va a su siguiente parada, no al final).
        boolean trip = wps != null && !wps.isEmpty();
        // El borrador del móvil no se compara con Google: lo que navegue Maps ahora no es ese viaje.
        Google gl = trip || mapsEnd != null || draft ? null : google(destination);
        double googleM = gl != null ? gl.remainingM : -1;
        List<double[]> places = new ArrayList<>();
        JSONObject route = null;
        double bestScore = Double.MAX_VALUE;
        if (trip) {
            String r = Http.get("https://router.project-osrm.org/route/v1/driving/" + osrmCoords(lat0, lon0, wps)
                    + "?overview=full&geometries=geojson&annotations=distance,duration&steps=false&alternatives=false");
            JSONArray routes = new JSONObject(r).getJSONArray("routes");
            if (routes.length() == 0) throw new IllegalStateException("sin ruta");
            route = routes.getJSONObject(0);
            Place d = destPlace != null ? destPlace : wps.get(wps.size() - 1);
            p.destLat = d.lat;
            p.destLon = d.lon;
            p.googleMismatch = true;
            p.waypoints = new ArrayList<>(wps);
            p.destIndex = destPlace == null ? -1 : wps.indexOf(destPlace);
            JSONArray legs = route.getJSONArray("legs");
            double[] legM = new double[legs.length()];
            for (int i = 0; i < legM.length; i++) legM[i] = legs.getJSONObject(i).optDouble("distance", 0);
            p.waypointKm = legEndsKm(legM);
        } else if (!Double.isNaN(dLat)) {
            places.add(new double[]{dLat, dLon});
        } else {
            String geo = Http.get("https://nominatim.openstreetmap.org/search?format=jsonv2&limit=" + (googleM > 0 ? 3 : 1) + "&q="
                    + Uri.encode(destination)
                    + String.format(Locale.US, "&viewbox=%.3f,%.3f,%.3f,%.3f", lon0 - 2, lat0 + 2, lon0 + 2, lat0 - 2));
            JSONArray ga = new JSONArray(geo);
            if (ga.length() == 0) throw new IllegalStateException("destino no encontrado");
            for (int i = 0; i < ga.length(); i++) places.add(new double[]{ga.getJSONObject(i).getDouble("lat"), ga.getJSONObject(i).getDouble("lon")});
        }
        java.util.Set<String> googleRoads = new java.util.HashSet<>();
        if (gl != null) googleRoads.addAll(gl.roads);
        int bestAlt = 0;
        int alts = 0;
        for (int c = 0; c < places.size(); c++) {
            double[] pl = places.get(c);
            String r = Http.get(String.format(Locale.US, "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f"
                    + "?overview=full&geometries=geojson&annotations=distance,duration&steps=true&alternatives=%s", lon0, lat0, pl[1], pl[0],
                    googleM > 0 ? "3" : "false"));
            JSONArray routes = new JSONObject(r).getJSONArray("routes");
            for (int i = 0; i < routes.length(); i++) {
                JSONObject ro = routes.getJSONObject(i);
                double score = googleM > 0 ? matchScore(ro.getDouble("distance"), googleM, roadHits(ro, googleRoads)) : i;
                if (score < bestScore) {
                    bestScore = score;
                    route = ro;
                    bestAlt = i;
                    alts = routes.length();
                    p.destLat = pl[0];
                    p.destLon = pl[1];
                }
            }
            // Con una que encaje bien (menos de un 3 % de diferencia) no hace falta probar más sitios.
            if (googleM <= 0 || bestScore < 0.03) break;
        }
        if (route == null) throw new IllegalStateException("sin ruta");
        if (googleM > 0) {
            L.i(String.format(Locale.US, "ruta: como la de Google (%s): alternativa %d de %d (%.1f km; Google %.1f km)", gl.source,
                    bestAlt + 1, alts, route.getDouble("distance") / 1000, googleM / 1000));
            // Ninguna se parece (más de un 25 %): Google va a otro sitio. No se insiste en igualarla con esta ruta.
            p.googleMismatch = bestScore > 0.25;
            p.googleMatched = !p.googleMismatch;
        }
        JSONArray coords = route.getJSONObject("geometry").getJSONArray("coordinates");
        // Metros y segundos de cada tramo entre puntos: los de todos los tramos del viaje, seguidos.
        double[][] ann = annotations(route, coords);
        double[] dist = ann[0];
        trace(p, coords, dist);
        double[] dur = ann[1];
        double totalM = route.getDouble("distance");
        // Maps ya guía esta ruta: su proporción de km desde el principio (luego se sigue al día con cada vuelta).
        if (p.googleMatched) p.mapsRatio = mapsRatio(totalM / 1000, googleM / 1000, 1);
        if (googleM > 0 && !p.googleMismatch) p.googleRatio0 = totalM / googleM;
        p.totalSeconds = Math.round(route.getDouble("duration"));
        double stepM = Math.max(200, totalM / 400);

        List<double[]> pts = new ArrayList<>(); // lat, lon, km, duración del tramo (s)
        JSONArray c0 = coords.getJSONArray(0);
        pts.add(new double[]{c0.getDouble(1), c0.getDouble(0), 0, 0});
        double accM = 0;
        double accS = 0;
        double km = 0;
        for (int i = 1; i < coords.length(); i++) {
            accM += dist[i - 1];
            accS += dur[i - 1];
            if (accM >= stepM || i == coords.length() - 1) {
                km += accM / 1000;
                JSONArray ci = coords.getJSONArray(i);
                pts.add(new double[]{ci.getDouble(1), ci.getDouble(0), km, accS});
                accM = 0;
                accS = 0;
            }
        }
        int n = pts.size();
        p.n = n;
        p.lat = new double[n];
        p.lon = new double[n];
        p.km = new double[n];
        double[] segS = new double[n];
        for (int i = 0; i < n; i++) {
            double[] q = pts.get(i);
            p.lat[i] = q[0];
            p.lon[i] = q[1];
            p.km[i] = q[2];
            segS[i] = q[3];
        }
        p.totalKm = p.km[n - 1];
        for (int i = 0; i < p.waypointKm.length; i++) p.waypointKm[i] = Math.min(p.totalKm, p.waypointKm[i]);
        if (p.waypointKm.length > 0) p.waypointKm[p.waypointKm.length - 1] = p.totalKm;
        // Los tiempos, los de Google (con el tráfico de ahora) si la ruta encaja con la suya: se reparte su hora de llegada
        // entre los tramos. Así la hora de cada parada y la velocidad de cada tramo (y su gasto) son las de hoy.
        if (gl != null && gl.remainingSec > 0 && googleM > 0 && bestScore < 0.15 && p.totalSeconds > 0
                && googleTimeFits(googleM / 1000.0, gl.remainingSec, mapsHasStops())) {
            double f = timeFactor(gl.remainingSec, p.totalSeconds);
            for (int i = 0; i < n; i++) segS[i] *= f;
            p.totalSeconds = Math.round(p.totalSeconds * f);
            p.googleTime = true;
        }
        p.segS = segS;

        // 3. Elevación (elevations: Open-Meteo, OpenTopoData de reserva o llana), suavizada.
        p.elev = elevations(p);
        double[] sm = new double[n];
        for (int i = 0; i < n; i++) {
            double a = 0;
            int c = 0;
            for (int k = Math.max(0, i - 2); k <= Math.min(n - 1, i + 2); k++) {
                a += p.elev[k];
                c++;
            }
            sm[i] = a / c;
        }
        p.elev = sm;

        // 4. Tiempo previsto a lo largo de la ruta, a la hora de paso por cada punto.
        double[] etaS = new double[n];
        for (int i = 1; i < n; i++) etaS[i] = etaS[i - 1] + segS[i];
        int k = Math.min(10, n);
        int[] sampleIdx = new int[k];
        for (int j = 0; j < k; j++) sampleIdx[j] = k == 1 ? n - 1 : Math.round(j * (n - 1) / (float) (k - 1));
        double[][] wx = weatherAt(p, sampleIdx, etaS, departAtMs); // por muestra: viento km/h, desde, temp, lluvia, código
        p.headwind = new double[n];
        p.temp = new double[n];
        for (int i = 0; i < n; i++) {
            int j = Math.min(k - 1, Math.round(i * (k - 1) / (float) Math.max(1, n - 1)));
            double[] w = wx[j];
            double brg = i == 0 ? bearing(p, 0, Math.min(1, n - 1)) : bearing(p, i - 1, i);
            p.headwind[i] = w[0] * Math.cos(Math.toRadians(w[1] - brg));
            p.temp[i] = w[2];
        }
        double[] last = wx[k - 1];
        p.destWind = last[0];
        p.destTemp = last[2];
        p.destRain = last[3];
        p.destCode = (int) last[4];

        // 5. Energía estimada por tramo: la de la conducción (ajustada a lo real) y la de las cuestas (física).
        EnergyModel m = new EnergyModel();
        // La conducción, con la corrección que queda; aparte, el gasto extra del coche (fijo al salir y por hora).
        double f = residualFactor();
        RouteCalibration.Overhead oh = overhead();
        p.factor = f;
        p.overheadKw = oh.kw;
        p.overheadTripKwh = oh.perTripKwh;
        p.kwhCum = new double[n];
        p.gravCum = new double[n];
        for (int i = 1; i < n; i++) {
            double dkm = p.km[i] - p.km[i - 1];
            double s = Math.max(1, segS[i]);
            double v = Math.max(5, Math.min(140, dkm / s * 3600));
            double grade = dkm > 0 ? Math.max(-15, Math.min(15, (p.elev[i] - p.elev[i - 1]) / (dkm * 1000) * 100)) : 0;
            double h = s / 3600;
            double kw = m.compute(v, grade, p.headwind[i], p.temp[i], 0);
            double flat = m.compute(v, 0, p.headwind[i], p.temp[i], 0);
            double drive = flat * h + stopAndGoKwh(v, dkm);
            double hills = (kw - flat) * h;
            p.kwhCum[i] = p.kwhCum[i - 1] + drive * f + oh.kw * h + hills + (i == 1 ? oh.perTripKwh : 0);
            p.gravCum[i] = p.gravCum[i - 1] + hills;
        }

        // 6. Cargadores a menos de 2,5 km de la ruta (OpenStreetMap).
        findChargers(p);
        p.progress = nearest(p, lat0, lon0, -1);
        return p;
    }

    // ------------------------------------------------------------------ viaje de varios tramos

    /**
     * Puro: los puntos del viaje tras la salida, en orden: las paradas intermedias, el destino y, de ida y vuelta, la
     * vuelta a la salida (origin).
     */
    static List<Place> tripPoints(Place origin, List<Place> via, Place dest, boolean round) {
        List<Place> out = new ArrayList<>();
        if (via != null) for (Place v : via) if (v != null) out.add(v);
        out.add(dest);
        if (round && origin != null) out.add(origin);
        return out;
    }

    /** Puro: los puntos del viaje que quedan por delante del km hereKm (los ya pasados, fuera; el último, siempre). */
    static List<Place> remaining(List<Place> wps, double[] wpKm, double hereKm) {
        List<Place> out = new ArrayList<>();
        for (int i = 0; i < wps.size(); i++) {
            boolean last = i == wps.size() - 1;
            if (last || (i < wpKm.length && wpKm[i] > hereKm + ARRIVED_KM)) out.add(wps.get(i));
        }
        return out;
    }

    /** Puro: el km de la ruta al final de cada tramo (las distancias de los tramos de OSRM, en m). */
    static double[] legEndsKm(double[] legM) {
        double[] out = new double[legM.length];
        double acc = 0;
        for (int i = 0; i < legM.length; i++) {
            acc += legM[i] / 1000;
            out[i] = acc;
        }
        return out;
    }

    /** Puro: las coordenadas para OSRM: la salida y los puntos del viaje («lon,lat;lon,lat…»). */
    static String osrmCoords(double lat0, double lon0, List<Place> wps) {
        StringBuilder b = new StringBuilder(String.format(Locale.US, "%.6f,%.6f", lon0, lat0));
        for (Place w : wps) b.append(String.format(Locale.US, ";%.6f,%.6f", w.lon, w.lat));
        return b.toString();
    }

    /**
     * Puro: metros y segundos de cada tramo entre los puntos del trazado ({distancias, duraciones}, uno menos que
     * puntos), seguidos los de todos los tramos del viaje. Si no cuadran con el trazado, las distancias en línea recta
     * entre sus puntos y el tiempo total repartido por ellas.
     */
    static double[][] annotations(JSONObject route, JSONArray coords) {
        int segs = Math.max(0, coords.length() - 1);
        double[] dist = new double[segs];
        double[] dur = new double[segs];
        JSONArray legs = route.optJSONArray("legs");
        int k = 0;
        boolean ok = legs != null;
        for (int l = 0; ok && l < legs.length(); l++) {
            JSONObject a = legs.optJSONObject(l) == null ? null : legs.optJSONObject(l).optJSONObject("annotation");
            JSONArray d = a == null ? null : a.optJSONArray("distance");
            JSONArray t = a == null ? null : a.optJSONArray("duration");
            if (d == null || t == null || k + d.length() > segs) {
                ok = false;
                break;
            }
            for (int i = 0; i < d.length(); i++, k++) {
                dist[k] = d.optDouble(i, 0);
                dur[k] = t.optDouble(i, 0);
            }
        }
        if (ok && k == segs) return new double[][]{dist, dur};
        double total = 0;
        for (int i = 0; i < segs; i++) {
            JSONArray a = coords.optJSONArray(i);
            JSONArray b = coords.optJSONArray(i + 1);
            dist[i] = a == null || b == null ? 0 : RoadInfo.dist(a.optDouble(1), a.optDouble(0), b.optDouble(1), b.optDouble(0));
            total += dist[i];
        }
        double sec = route.optDouble("duration", 0);
        for (int i = 0; i < segs; i++) dur[i] = total > 0 ? sec * dist[i] / total : 0;
        return new double[][]{dist, dur};
    }

    /** Puntos de la ruta a los que se piden alturas, como mucho (el resto, interpolados por km). */
    static final int ELEV_SAMPLES = 400;

    /**
     * Alturas de los puntos de la ruta. Se piden como mucho ELEV_SAMPLES (cuatro peticiones de 100; antes todos los puntos,
     * 15-20 peticiones en una ruta larga) y el resto se interpola. Open-Meteo limita por IP y con datos móviles la IP es
     * compartida (CGNAT): a ratos responde HTTP 429 a todo, y la ruta entera fallaba. Entonces: un reintento, después
     * OpenTopoData y, si tampoco, la ruta llana (sin cuestas, Plan.flatElevation) en vez de no salir.
     */
    private double[] elevations(Plan p) {
        int[] idx = sampleIdx(p.n, ELEV_SAMPLES);
        double[] lat = new double[idx.length];
        double[] lon = new double[idx.length];
        for (int j = 0; j < idx.length; j++) {
            lat[j] = p.lat[idx[j]];
            lon[j] = p.lon[idx[j]];
        }
        String why = "";
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                double[] e = attempt < 2 ? elevOpenMeteo(lat, lon) : elevOpenTopo(lat, lon);
                if (attempt > 0) L.i("ruta: alturas de " + (attempt < 2 ? "Open-Meteo al reintentar" : "OpenTopoData (Open-Meteo no respondía: " + why + ")"));
                return interpolate(p.km, idx, e);
            } catch (Exception ex) {
                why = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                if (attempt == 0) SystemClock.sleep(1500);
            }
        }
        p.flatElevation = true;
        L.w("ruta: sin alturas (" + why + "): la ruta sale llana, sin cuestas");
        return new double[p.n];
    }

    /** Open-Meteo: 100 puntos por petición. */
    private static double[] elevOpenMeteo(double[] lat, double[] lon) throws Exception {
        double[] out = new double[lat.length];
        for (int from = 0; from < lat.length; from += 100) {
            int to = Math.min(lat.length, from + 100);
            StringBuilder la = new StringBuilder();
            StringBuilder lo = new StringBuilder();
            for (int i = from; i < to; i++) {
                if (i > from) {
                    la.append(',');
                    lo.append(',');
                }
                la.append(String.format(Locale.US, "%.5f", lat[i]));
                lo.append(String.format(Locale.US, "%.5f", lon[i]));
            }
            JSONArray e = new JSONObject(Http.get("https://api.open-meteo.com/v1/elevation?latitude=" + la + "&longitude=" + lo))
                    .getJSONArray("elevation");
            for (int i = from; i < to; i++) out[i] = e.optDouble(i - from, 0);
        }
        return out;
    }

    /** OpenTopoData (SRTM 90 m, servicio público): 100 puntos por petición y como mucho una por segundo. */
    private static double[] elevOpenTopo(double[] lat, double[] lon) throws Exception {
        double[] out = new double[lat.length];
        for (int from = 0; from < lat.length; from += 100) {
            if (from > 0) SystemClock.sleep(1100);
            int to = Math.min(lat.length, from + 100);
            StringBuilder q = new StringBuilder();
            for (int i = from; i < to; i++) {
                if (i > from) q.append("%7C");
                q.append(String.format(Locale.US, "%.5f,%.5f", lat[i], lon[i]));
            }
            JSONArray r = new JSONObject(Http.get("https://api.opentopodata.org/v1/srtm90m?locations=" + q)).getJSONArray("results");
            for (int i = from; i < to; i++) {
                JSONObject o = r.optJSONObject(i - from);
                out[i] = o == null || o.isNull("elevation") ? 0 : o.optDouble("elevation", 0);
            }
        }
        return out;
    }

    /** Puro: índices de como mucho max puntos repartidos por igual entre 0 y n-1 (los dos extremos incluidos). */
    static int[] sampleIdx(int n, int max) {
        if (n <= max) {
            int[] all = new int[n];
            for (int i = 0; i < n; i++) all[i] = i;
            return all;
        }
        int[] out = new int[max];
        for (int j = 0; j < max; j++) out[j] = (int) Math.round(j * (n - 1) / (double) (max - 1));
        return out;
    }

    /** Puro: los valores de los puntos idx (en orden) llevados a todos los puntos, interpolando por km. */
    static double[] interpolate(double[] km, int[] idx, double[] vals) {
        double[] out = new double[km.length];
        int j = 0;
        for (int i = 0; i < km.length; i++) {
            while (j < idx.length - 2 && idx[j + 1] <= i) j++;
            int a = idx[j];
            int b = idx[Math.min(j + 1, idx.length - 1)];
            if (b == a || i <= a) {
                out[i] = vals[j];
            } else if (i >= b) {
                out[i] = vals[Math.min(j + 1, vals.length - 1)];
            } else {
                double span = km[b] - km[a];
                double f = span > 0 ? (km[i] - km[a]) / span : (i - a) / (double) (b - a);
                out[i] = vals[j] + (vals[j + 1] - vals[j]) * f;
            }
        }
        return out;
    }

    /**
     * El tiempo previsto (Open-Meteo) en los puntos idx de la ruta a la hora de paso por cada uno: la de salida (departAtMs;
     * 0 o ya pasada, ahora) más lo que se tarda hasta allí (etaS). Con una salida de mañana se piden más días de previsión.
     */
    private double[][] weatherAt(Plan p, int[] idx, double[] etaS, long departAtMs) {
        long now = System.currentTimeMillis();
        long depart = Math.max(now, departAtMs);
        double[][] out = defaultWeather(idx.length);
        try {
            StringBuilder la = new StringBuilder();
            StringBuilder lo = new StringBuilder();
            for (int j = 0; j < idx.length; j++) {
                if (j > 0) {
                    la.append(',');
                    lo.append(',');
                }
                la.append(String.format(Locale.US, "%.4f", p.lat[idx[j]]));
                lo.append(String.format(Locale.US, "%.4f", p.lon[idx[j]]));
            }
            String body = Http.get("https://api.open-meteo.com/v1/forecast?latitude=" + la + "&longitude=" + lo
                    + "&hourly=temperature_2m,wind_speed_10m,wind_direction_10m,precipitation,weather_code"
                    + "&wind_speed_unit=kmh&forecast_days=" + forecastDays(now, depart, etaS.length == 0 ? 0 : etaS[etaS.length - 1])
                    + "&timeformat=unixtime");
            out = pickWeather(body, idx, etaS, depart / 1000);
        } catch (Exception e) {
            L.w("ruta: sin tiempo previsto: " + Http.safeError(e));
        }
        return out;
    }

    /** Sin previsión: sin viento, 15 °C, sin lluvia y sin código. */
    private static double[][] defaultWeather(int n) {
        double[][] out = new double[n][];
        for (int j = 0; j < n; j++) out[j] = new double[]{0, 0, 15, 0, -1};
        return out;
    }

    /** Días de previsión que da Open-Meteo como mucho. */
    static final int MAX_FORECAST_DAYS = 16;

    /**
     * Puro: días de previsión que pedir para llegar al final de un viaje que sale a departMs y dura tripS: Open-Meteo los
     * cuenta desde las 00:00 (UTC, con timeformat=unixtime) de hoy. Como poco 2 (lo de siempre) y como mucho 16.
     */
    static int forecastDays(long nowMs, long departMs, double tripS) {
        long day = 86_400_000L;
        long today = nowMs - Math.floorMod(nowMs, day);
        long end = Math.max(nowMs, departMs) + Math.round(Math.max(0, tripS) * 1000);
        int days = (int) ((end - today) / day) + 1;
        return Math.max(2, Math.min(MAX_FORECAST_DAYS, days));
    }

    /**
     * Puro: de la respuesta de Open-Meteo (un objeto por punto, o uno solo), por cada punto idx el viento a la altura del
     * coche, de dónde sopla, la temperatura, la lluvia y el código del tiempo de la hora más cercana a su paso: la de
     * salida (departSec, segundos de pared) más etaS. Lo que falte, sin viento y a 15 °C.
     */
    static double[][] pickWeather(String body, int[] idx, double[] etaS, long departSec) throws org.json.JSONException {
        double[][] out = defaultWeather(idx.length);
        JSONArray arr = body.trim().startsWith("[") ? new JSONArray(body) : new JSONArray().put(new JSONObject(body));
        for (int j = 0; j < idx.length && j < arr.length(); j++) {
            JSONObject h = arr.getJSONObject(j).getJSONObject("hourly");
            JSONArray t = h.getJSONArray("time");
            long when = departSec + Math.round(etaS[idx[j]]);
            int best = 0;
            for (int q = 1; q < t.length(); q++) {
                if (Math.abs(t.getLong(q) - when) < Math.abs(t.getLong(best) - when)) best = q;
            }
            // A la altura del coche el viento es ~0,7 del medido a 10 m.
            out[j] = new double[]{
                    h.getJSONArray("wind_speed_10m").optDouble(best, 0) * 0.7,
                    h.getJSONArray("wind_direction_10m").optDouble(best, 0),
                    h.getJSONArray("temperature_2m").optDouble(best, 15),
                    h.getJSONArray("precipitation").optDouble(best, 0),
                    h.getJSONArray("weather_code").optDouble(best, -1)};
        }
        return out;
    }

    /**
     * Cargadores junto a la ruta: recuadros pequeños a lo largo de ella (ROUTE_BOX_KM, con CHARGER_RADIUS_KM de margen),
     * varios por consulta, y luego solo los que están de verdad a menos de CHARGER_RADIUS_KM de la carretera. La
     * consulta «alrededor de la línea» (around con la polilínea) es de las más pesadas de Overpass: en rutas largas
     * los servidores públicos la cortaban (504/500) y se perdían tramos enteros de cargadores.
     */
    static final double ROUTE_BOX_KM = 20;
    static final double CHARGER_RADIUS_KM = 2.5;
    /** Recuadros por consulta (unos 240 km de ruta). */
    static final int BOXES_PER_QUERY = 12;

    /** Cuadrículas por consulta a Overpass. */
    static final int TILES_PER_QUERY = 10;
    /** Con cuadrículas sin datos, se reintentan cada tanto mientras dure la ruta. */
    static final long CHARGER_RETRY_MS = 45_000;
    private long lastChargerRetryMs;

    private void findChargers(Plan p) {
        p.routeTiles = ChargerCache.tilesFor(routeBoxes(p.lat, p.lon, p.km, ROUTE_BOX_KM, CHARGER_RADIUS_KM));
        // En España, los del registro oficial (con potencia y voltaje); si aún no están en el móvil o son viejos, se
        // descargan aparte y, mientras, valen los de OpenStreetMap.
        if (!demo && DgtChargers.nearSpain(p.lat, p.lon)) {
            // La primera vez se esperan (unos segundos: ~3 MB): mejor que pedir toda la ruta a Overpass, que se satura.
            if (DgtChargers.sites(ctx) == null) {
                if (DgtChargers.stale(ctx)) DgtChargers.refresh(ctx);
            } else {
                DgtChargers.refreshIfStale(ctx);
            }
        }
        // En Alemania, el registro de la Bundesnetzagentur: nunca se espera (~55 MB, solo con Wi-Fi); mientras no esté,
        // OpenStreetMap.
        if (!demo && BnetzaChargers.nearGermany(p.lat, p.lon)) {
            BnetzaChargers.sites(ctx);
            BnetzaChargers.want(ctx);
            // Y los precios ad hoc de sus cargadores (pocos KB por zona, con cualquier red); llegan en otro hilo.
            p.adHocTiles = AdHocPrices.tilesForCacheTiles(p.routeTiles);
            AdHocPrices.want(ctx, p.adHocTiles);
        }
        // En Suiza, los de la Oficina Federal de Energía (~1,1 MB, con cualquier red; mientras, OpenStreetMap) y, mientras
        // dure la ruta, su estado en directo (step).
        p.swiss = !demo && SwissChargers.nearSwitzerland(p.lat, p.lon);
        if (p.swiss) {
            SwissChargers.sites(ctx);
            SwissChargers.refreshIfStale(ctx);
        }
        // Con lo que ya hay (DGT y caché) el plan sale ya; lo que falte se pide a OpenStreetMap en otro hilo y la lista se
        // rehace al llegar. Antes se esperaba aquí: con Overpass saturado, la ruta tardaba minutos en salir.
        rebuildChargers(p);
        chargersInBackground(p, true);
    }

    private volatile boolean chargersBusy;

    /** refreshChargers en otro hilo (uno a la vez): el bucle del planificador no espera a OpenStreetMap. */
    private void chargersInBackground(Plan p, boolean all) {
        if (demo || chargersBusy) return;
        chargersBusy = true;
        Thread t = new Thread(() -> {
            try {
                refreshChargers(p, all);
            } catch (RuntimeException e) {
                L.w("ruta: cargadores: " + Http.safeError(e));
            } finally {
                chargersBusy = false;
            }
        }, "hql-chargers");
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    /**
     * Pide a Overpass las cuadrículas de la ruta sin ningún dato (ni de la DGT ni en la caché; all: todas las tandas; si
     * no, hasta el primer fallo) y rehace la lista de cargadores de la ruta. Las que ya tienen los de la DGT se completan
     * con OpenStreetMap en segundo plano (sin esperar a Overpass, que se satura a ratos).
     */
    private void refreshChargers(Plan p, boolean all) {
        long now = System.currentTimeMillis();
        List<String> missing = new ArrayList<>();
        for (String t : p.routeTiles) if (OfficialChargers.inTile(t) == null && ChargerCache.get(ctx, t, now) == null) missing.add(t);
        int cached = p.routeTiles.size() - missing.size();
        int fetched = 0;
        for (int i = 0; i < missing.size(); i += TILES_PER_QUERY) {
            List<String> part = missing.subList(i, Math.min(missing.size(), i + TILES_PER_QUERY));
            try {
                fetchTiles(part, now);
                fetched += part.size();
            } catch (Exception e) {
                L.w("ruta: cargadores: " + part.size() + " zonas sin respuesta de OpenStreetMap (" + Http.safeError(e) + ")");
                // En pausa (Overpass saturado o sin red): no tiene sentido seguir con las demás tandas ahora.
                if (!all || e instanceof Http.OverpassPausedException) break;
            }
        }
        // Se llama desde otro hilo: la lista se rehace con el planificador quieto, y solo si sigue siendo su ruta.
        synchronized (this) {
            if (plan != p) return;
            rebuildChargers(p);
        }
        L.i(String.format(Locale.US, "%s: cargadores: %d zonas con datos, %d pedidas ahora, %d sin datos · %d junto a la ruta "
                + "(%d de la DGT; %d zonas por completar con OpenStreetMap)", draft ? "ruta del móvil" : "ruta", cached, fetched, p.missingTiles.size(), p.chargers.size(),
                p.dgtCount, p.osmPending.size()));
        if (!p.osmPending.isEmpty()) fetchOsmInBackground(p);
    }

    /** Si falló, se vuelven a pedir los de OpenStreetMap que completan los de la DGT pasado esto. */
    static final long OSM_EXTRA_RETRY_MS = 120_000;
    private volatile boolean osmBusy;
    private volatile long lastOsmExtraMs;

    /** Los cargadores de OpenStreetMap de las cuadrículas que ya tienen los de la DGT, en otro hilo; luego, la lista. */
    private void fetchOsmInBackground(Plan p) {
        if (osmBusy || demo) return;
        List<String> tiles = new ArrayList<>(p.osmPending);
        if (tiles.isEmpty()) return;
        osmBusy = true;
        lastOsmExtraMs = SystemClock.elapsedRealtime();
        Thread t = new Thread(() -> {
            long now = System.currentTimeMillis();
            int ok = 0;
            try {
                for (int i = 0; i < tiles.size(); i += TILES_PER_QUERY) {
                    List<String> part = tiles.subList(i, Math.min(tiles.size(), i + TILES_PER_QUERY));
                    try {
                        fetchTiles(part, now);
                        ok += part.size();
                    } catch (Exception e) {
                        L.w("ruta: cargadores de OpenStreetMap (además de la DGT): " + part.size() + " zonas sin respuesta ("
                                + Http.safeError(e) + ")");
                        if (e instanceof Http.OverpassPausedException) break;
                    }
                }
                if (ok > 0) {
                    synchronized (RoutePlanner.this) {
                        if (plan == p) rebuildChargers(p);
                    }
                    L.i(String.format(Locale.US, "ruta: cargadores con OpenStreetMap: %d zonas · %d junto a la ruta (%d de la DGT)", ok,
                            p.chargers.size(), p.dgtCount));
                }
            } finally {
                osmBusy = false;
            }
        }, "hql-osm");
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    // ------------------------------------------------------------------ cargadores cerca (sin ruta)

    /** Distancia en línea recta (km). */
    static double distanceKm(double la1, double lo1, double la2, double lo2) {
        double r = 6371.0;
        double dLa = Math.toRadians(la2 - la1);
        double dLo = Math.toRadians(lo2 - lo1);
        double a = Math.sin(dLa / 2) * Math.sin(dLa / 2)
                + Math.cos(Math.toRadians(la1)) * Math.cos(Math.toRadians(la2)) * Math.sin(dLo / 2) * Math.sin(dLo / 2);
        return 2 * r * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    /** Las cuadrículas (ChargerCache) que cubren un círculo de radiusKm alrededor de un punto. */
    static List<String> tilesAround(double lat, double lon, double radiusKm) {
        double dLat = radiusKm / 111.32;
        double dLon = radiusKm / (111.32 * Math.max(0.2, Math.cos(Math.toRadians(lat))));
        List<double[]> box = new ArrayList<>();
        box.add(new double[]{lat - dLat, lon - dLon, lat + dLat, lon + dLon});
        return ChargerCache.tilesFor(box);
    }

    /**
     * Los cargadores a menos de radiusKm de un punto, de más cerca a más lejos, con la distancia en kmAlong: en España,
     * los de la DGT (potencia y voltaje oficiales) más los de OpenStreetMap que no estén; fuera, los de OpenStreetMap que
     * haya en el móvil (missing: las cuadrículas sin datos, para pedirlas con fetchNearby).
     */
    List<Charger> nearby(double lat, double lon, double radiusKm, List<String> missing) {
        if (!demo) OfficialChargers.load(ctx);
        if (!demo && SwissChargers.inSwitzerland(lat, lon)) {
            SwissChargers.refreshIfStale(ctx);
            SwissChargers.statusIfDue(ctx);
        }
        // En Alemania, los precios ad hoc de la zona (llegan en otro hilo; la próxima vez ya están).
        if (!demo && BnetzaChargers.nearGermany(new double[]{lat}, new double[]{lon})) {
            AdHocPrices.want(ctx, AdHocPrices.tilesAround(lat, lon, radiusKm));
        }
        long now = System.currentTimeMillis();
        List<Charger> official = new ArrayList<>();
        List<Charger> extra = new ArrayList<>();
        List<Charger> list = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (String t : tilesAround(lat, lon, radiusKm)) {
            List<DgtChargers.Site> dgt = OfficialChargers.inTile(t);
            if (dgt != null) {
                for (DgtChargers.Site s : dgt) {
                    double d = distanceKm(lat, lon, s.lat, s.lon);
                    if (d > radiusKm) continue;
                    Charger c = s.toCharger();
                    c.kmAlong = d;
                    official.add(c);
                }
            }
            List<ChargerCache.Item> items = ChargerCache.get(ctx, t, now);
            if (items == null) {
                if (dgt == null && missing != null) missing.add(t);
                continue;
            }
            for (ChargerCache.Item it : items) {
                if (!it.id.isEmpty() && !seen.add(it.id)) continue;
                double d = distanceKm(lat, lon, it.lat, it.lon);
                if (d > radiusKm) continue;
                Charger c = it.toCharger();
                c.kmAlong = d;
                (dgt != null ? extra : list).add(c);
            }
        }
        list.addAll(mergeSources(official, extra));
        java.util.Collections.sort(list, (a, b) -> Double.compare(a.kmAlong, b.kmAlong));
        if (!demo) AdHocPrices.attach(list, now);
        return list;
    }

    /** Pide a OpenStreetMap las cuadrículas que faltan (fuera de España), en otro hilo; luego, done en ese hilo. */
    void fetchNearby(List<String> tiles, Runnable done) {
        if (tiles.isEmpty() || demo) return;
        Thread t = new Thread(() -> {
            long now = System.currentTimeMillis();
            for (int i = 0; i < tiles.size(); i += TILES_PER_QUERY) {
                List<String> part = tiles.subList(i, Math.min(tiles.size(), i + TILES_PER_QUERY));
                try {
                    fetchTiles(part, now);
                } catch (Exception e) {
                    L.w("cargadores cerca: " + part.size() + " zonas sin respuesta de OpenStreetMap (" + Http.safeError(e) + ")");
                    if (e instanceof Http.OverpassPausedException) break;
                }
            }
            done.run();
        }, "hql-near");
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    private static int adHocCount(List<Charger> list) {
        int n = 0;
        for (Charger c : list) if (!Double.isNaN(c.adHocKwh)) n++;
        return n;
    }

    /** Un cargador de OpenStreetMap a menos de esto de uno de la DGT de la misma red es el mismo (km). */
    static final double SAME_SITE_NETWORK_KM = 0.4;
    /** …y a menos de esto, aunque no se sepa su red (km). */
    static final double SAME_SITE_KM = 0.12;

    /**
     * Junta los de la DGT (mandan: potencia y voltaje oficiales) con los de OpenStreetMap de las mismas zonas: de estos,
     * solo los que no están ya (el mismo sitio, también entre ellos) y dicen algo útil (su potencia o su red); los demás son el ruido de
     * «potencia sin confirmar». Hay operadores que no han dado de alta todos sus puntos en el registro (un hub de Zunder
     * de 250 kW en la A-2 no está) y OpenStreetMap sí los tiene.
     */
    static List<Charger> mergeSources(List<Charger> official, List<Charger> osm) {
        List<Charger> out = new ArrayList<>(official);
        for (Charger o : osm) {
            boolean useful = (o.kwSource == ChargerFilter.KW_TAGGED && o.maxKw > 0) || o.kwSource == ChargerFilter.KW_NETWORK
                    || !ChargerFilter.OTHER.equals(o.network);
            // Uno que no dice ni potencia ni red aún puede decir el horario del oficial que está ahí mismo.
            if (!useful && o.hours == ChargerFilter.HOURS_UNKNOWN) continue;
            boolean dup = false;
            // Contra los de la DGT y contra los ya añadidos (OpenStreetMap repite a veces una estación: nodo y área).
            for (Charger d : out) {
                if (Math.abs(d.lat - o.lat) > 0.01 || Math.abs(d.lon - o.lon) > 0.015) continue;
                double km = segmentKm(d.lat, d.lon, d.lat, d.lon, o.lat, o.lon);
                boolean sameNet = !ChargerFilter.OTHER.equals(o.network) && o.network.equals(d.network);
                if (km < SAME_SITE_KM || (sameNet && km < SAME_SITE_NETWORK_KM)) {
                    dup = true;
                    if (d.hours == ChargerFilter.HOURS_UNKNOWN) d.hours = o.hours;
                    break;
                }
            }
            if (!dup && useful) out.add(o);
        }
        return out;
    }

    /**
     * La lista de cargadores de la ruta (a menos de CHARGER_RADIUS_KM) y los huecos: en cada cuadrícula, los de la DGT si
     * tiene alguno (España), completados con los de OpenStreetMap que falten (mergeSources); si no, los de OpenStreetMap.
     */
    private void rebuildChargers(Plan p) {
        long now = System.currentTimeMillis();
        List<Charger> list = new ArrayList<>();
        List<Charger> official = new ArrayList<>();
        List<Charger> extra = new ArrayList<>();
        java.util.Set<String> missing = new java.util.LinkedHashSet<>();
        List<String> osmPending = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        int dgtVersion = OfficialChargers.version();
        for (String t : p.routeTiles) {
            List<DgtChargers.Site> dgt = OfficialChargers.inTile(t);
            if (dgt != null) {
                for (DgtChargers.Site s : dgt) {
                    // Suiza: con todos sus puntos fuera de servicio ahora mismo, el plan no lo usa.
                    if (SwissChargers.allOut(s)) continue;
                    int idx = nearest(p, s.lat, s.lon, -1);
                    if (distToRouteKm(p.lat, p.lon, idx, s.lat, s.lon) > CHARGER_RADIUS_KM) continue;
                    Charger c = s.toCharger();
                    c.kmAlong = p.km[idx];
                    official.add(c);
                }
            }
            List<ChargerCache.Item> items = ChargerCache.get(ctx, t, now);
            if (items == null) {
                if (dgt == null) missing.add(t);
                else osmPending.add(t);
                continue;
            }
            for (ChargerCache.Item it : items) {
                if (!it.id.isEmpty() && !seen.add(it.id)) continue;
                int idx = nearest(p, it.lat, it.lon, -1);
                if (distToRouteKm(p.lat, p.lon, idx, it.lat, it.lon) > CHARGER_RADIUS_KM) continue;
                Charger c = it.toCharger();
                c.kmAlong = p.km[idx];
                (dgt != null ? extra : list).add(c);
            }
        }
        list.addAll(mergeSources(official, extra));
        java.util.Collections.sort(list, (a, b) -> Double.compare(a.kmAlong, b.kmAlong));
        if (!demo) AdHocPrices.attach(list, System.currentTimeMillis());
        p.chargers = list;
        p.dgtVersion = dgtVersion;
        p.dgtCount = official.size();
        p.osmPending = osmPending;
        p.missingTiles = new ArrayList<>(missing);
        p.chargerGaps = ChargerCache.gaps(p.lat, p.lon, p.km, missing);
        p.chargerVersion++;
    }

    /** Recuadros [sur, oeste, norte, este, km desde, km hasta] que cubren la ruta a tramos de segKm, con padKm de margen. */
    static List<double[]> routeBoxes(double[] lat, double[] lon, double[] km, double segKm, double padKm) {
        List<double[]> out = new ArrayList<>();
        int n = lat.length;
        int start = 0;
        while (start < n - 1) {
            double s = lat[start], w = lon[start], no = lat[start], e = lon[start];
            int i = start;
            while (i < n - 1 && km[i + 1] - km[start] <= segKm) {
                i++;
                s = Math.min(s, lat[i]);
                no = Math.max(no, lat[i]);
                w = Math.min(w, lon[i]);
                e = Math.max(e, lon[i]);
            }
            if (i == start) i++; // un tramo más largo que segKm: al menos hasta el punto siguiente
            s = Math.min(s, lat[i]);
            no = Math.max(no, lat[i]);
            w = Math.min(w, lon[i]);
            e = Math.max(e, lon[i]);
            double dLat = padKm / 111.32;
            double dLon = padKm / (111.32 * Math.max(0.2, Math.cos(Math.toRadians((s + no) / 2))));
            out.add(new double[]{s - dLat, w - dLon, no + dLat, e + dLon, km[start], km[i]});
            start = i;
        }
        return out;
    }

    /** Distancia (km) de un punto a la ruta junto al punto i (los tramos i-1..i e i..i+1). */
    static double distToRouteKm(double[] lat, double[] lon, int i, double la, double lo) {
        double best = Double.MAX_VALUE;
        for (int k = Math.max(0, i - 1); k <= Math.min(lat.length - 2, i); k++) {
            best = Math.min(best, segmentKm(lat[k], lon[k], lat[k + 1], lon[k + 1], la, lo));
        }
        if (lat.length == 1) best = segmentKm(lat[0], lon[0], lat[0], lon[0], la, lo);
        return best;
    }

    /** Distancia (km) del punto (la, lo) al tramo a-b, en plano local (vale para unos pocos km). */
    static double segmentKm(double laA, double loA, double laB, double loB, double la, double lo) {
        double cos = Math.cos(Math.toRadians(la));
        double ax = (loA - lo) * cos * 111.32, ay = (laA - la) * 111.32;
        double bx = (loB - lo) * cos * 111.32, by = (laB - la) * 111.32;
        double dx = bx - ax, dy = by - ay;
        double len2 = dx * dx + dy * dy;
        double t = len2 <= 0 ? 0 : Math.max(0, Math.min(1, -(ax * dx + ay * dy) / len2));
        double px = ax + t * dx, py = ay + t * dy;
        return Math.sqrt(px * px + py * py);
    }

    /** Una tanda de cuadrículas a Overpass; se guardan todas (también las que no tienen cargadores). */
    private void fetchTiles(List<String> keys, long nowMs) throws Exception {
        StringBuilder q = new StringBuilder("[out:json][timeout:50];(");
        java.util.Map<String, List<ChargerCache.Item>> got = new java.util.HashMap<>();
        for (String k : keys) {
            double[] b = ChargerCache.tileBox(k);
            q.append(String.format(Locale.US, "nwr[\"amenity\"=\"charging_station\"](%.4f,%.4f,%.4f,%.4f);", b[0], b[1], b[2], b[3]));
            got.put(k, new ArrayList<>());
        }
        // Nodos y también áreas (algunas estaciones están dibujadas como superficie): de esas, su centro.
        q.append(");out center tags;");
        JSONArray els = new JSONObject(Http.overpass(q.toString())).getJSONArray("elements");
        for (int i = 0; i < els.length(); i++) {
            ChargerCache.Item it = parseItem(els.getJSONObject(i));
            if (it == null) continue;
            List<ChargerCache.Item> l = got.get(ChargerCache.tileOf(it.lat, it.lon));
            if (l != null) l.add(it);
        }
        ChargerCache.put(ctx, got, nowMs);
    }

    /** Un elemento de OpenStreetMap (amenity=charging_station) como cargador guardado, o null si no sirve. */
    static ChargerCache.Item parseItem(JSONObject e) {
        JSONObject tags = e.optJSONObject("tags");
        if (tags == null) return null;
        ChargerCache.Item c = new ChargerCache.Item();
        c.id = e.optString("type") + e.optLong("id");
        JSONObject center = e.optJSONObject("center");
        c.lat = center != null ? center.optDouble("lat") : e.optDouble("lat");
        c.lon = center != null ? center.optDouble("lon") : e.optDouble("lon");
        if (Double.isNaN(c.lat) || Double.isNaN(c.lon)) return null;
        c.network = ChargerFilter.classify(tags.optString("brand"), tags.optString("network"), tags.optString("operator"),
                tags.optString("name"));
        c.name = DgtChargers.withoutCountry(firstNonEmpty(tags.optString("name"), tags.optString("operator"), tags.optString("brand"),
                Str.get(R.string.hql_charge_point)), c.network);
        StringBuilder sockets = new StringBuilder();
        java.util.Iterator<String> it = tags.keys();
        while (it.hasNext()) {
            String key = it.next();
            String val = tags.optString(key);
            if (key.matches("socket:[a-z0-9_]+") && !val.equals("no")) {
                String name = key.substring(7).replace("type2_combo", "CCS").replace("type2", Str.get(R.string.hql_type2))
                        .replace("chademo", "CHAdeMO").replace("schuko", "Schuko");
                if (sockets.indexOf(name) < 0) sockets.append(sockets.length() > 0 ? " · " : "").append(name);
            }
            if (key.endsWith(":output") || key.equals("maxpower")) c.kw = Math.max(c.kw, parseKw(val));
            if (key.matches("socket:(type2_combo|chademo|type1_combo|tesla_supercharger|tesla_supercharger_ccs|nacs):voltage")) {
                c.volts = Math.max(c.volts, parseVolts(val));
            }
            if (key.matches("socket:[a-z0-9_]+") && !val.equals("no")) c.sockets |= ChargerFilter.socketKind(key.substring(7));
        }
        c.hours = ChargerFilter.osmHours(tags.optString("opening_hours"));
        String op = tags.optString("operator");
        c.detail = sockets + (op.isEmpty() || op.equals(c.name) ? "" : (sockets.length() > 0 ? " · " : "") + op);
        return c;
    }

    private static double parseVolts(String v) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("([0-9]+(?:[.,][0-9]+)?)").matcher(v);
        double best = 0;
        while (m.find()) best = Math.max(best, Double.parseDouble(m.group(1).replace(',', '.')));
        return best > 1500 ? 0 : best;
    }

    private static double parseKw(String v) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("([0-9]+(?:[.,][0-9]+)?)\\s*(kW|kw|KW|W)?").matcher(v);
        double best = 0;
        while (m.find()) {
            double x = Double.parseDouble(m.group(1).replace(',', '.'));
            if ("W".equals(m.group(2))) x /= 1000;
            best = Math.max(best, x);
        }
        return best > 1000 ? 0 : best;
    }

    private static String firstNonEmpty(String... s) {
        for (String x : s) if (x != null && !x.isEmpty()) return x;
        return "";
    }

    // ------------------------------------------------------------------ geometría

    static int nearest(Plan p, double lat, double lon, int hint) {
        int from = hint < 0 ? 0 : Math.max(0, hint - 20);
        int to = hint < 0 ? p.n : Math.min(p.n, hint + 300);
        int best = from;
        double bd = Double.MAX_VALUE;
        double cos = Math.cos(Math.toRadians(lat));
        for (int i = from; i < to; i++) {
            double dy = p.lat[i] - lat;
            double dx = (p.lon[i] - lon) * cos;
            double d = dx * dx + dy * dy;
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        return best;
    }

    /** Separación mínima entre puntos del trazado con detalle (m). */
    static final double TRACE_STEP_M = 25;

    /** El trazado con detalle del plan (Plan.traceLat…): los puntos de OSRM, dejando uno cada TRACE_STEP_M como poco. */
    static void trace(Plan p, JSONArray coords, double[] dist) throws org.json.JSONException {
        int n = coords.length();
        double[] la = new double[n];
        double[] lo = new double[n];
        double[] km = new double[n];
        int k = 0;
        double acc = 0;
        double since = 0;
        for (int i = 0; i < n; i++) {
            if (i > 0) {
                double d = i - 1 < dist.length ? dist[i - 1] : 0;
                acc += d;
                since += d;
            }
            if (i == 0 || i == n - 1 || since >= TRACE_STEP_M) {
                JSONArray c = coords.getJSONArray(i);
                la[k] = c.getDouble(1);
                lo[k] = c.getDouble(0);
                km[k] = acc / 1000;
                k++;
                since = 0;
            }
        }
        p.traceLat = java.util.Arrays.copyOf(la, k);
        p.traceLon = java.util.Arrays.copyOf(lo, k);
        p.traceKm = java.util.Arrays.copyOf(km, k);
    }

    /**
     * Velocidad máxima que ha elegido el conductor para esta ruta (km/h; 0: la de la ruta): «A 100 km/h, sin parar». El
     * plan de carga se hace con ella; si va más rápido, la tendencia del viaje lo nota y el plan vuelve a poner paradas
     * (con su aviso). Vale para el destino speedCapFor; otro viaje la quita.
     */
    private static volatile int speedCapKmh;
    private static volatile String speedCapFor;

    /** La velocidad máxima elegida para este plan (km/h), o 0. */
    static int speedCap(Plan p) {
        int c = speedCapKmh;
        return c > 0 && p != null && p.destination != null && p.destination.equals(speedCapFor) ? c : 0;
    }

    /** El conductor elige ir como mucho a kmh (0: quitarlo) en la ruta de ahora: el plan de carga se rehace con ella. */
    static void setSpeedCap(int kmh) {
        RoutePlanner r = get();
        Plan p = r == null ? null : r.plan();
        speedCapKmh = p == null ? 0 : Math.max(0, kmh);
        speedCapFor = p == null ? null : p.destination;
        L.i(kmh > 0 ? "ruta: el conductor elige ir a " + kmh + " km/h como mucho (plan de carga con esa velocidad)"
                : "ruta: el conductor quita el límite de velocidad del plan");
        if (r != null) {
            synchronized (r.chargeLock) {
                r.chargeKey = "";
            }
        }
    }

    /** Puro: diferencia entre dos rumbos (grados, de −180 a 180). */
    static double angleDiff(double a, double b) {
        double d = ((a - b) % 360 + 540) % 360 - 180;
        return d;
    }

    static double bearing(Plan p, int a, int b) {
        double la1 = Math.toRadians(p.lat[a]);
        double la2 = Math.toRadians(p.lat[b]);
        double dl = Math.toRadians(p.lon[b] - p.lon[a]);
        double y = Math.sin(dl) * Math.cos(la2);
        double x = Math.cos(la1) * Math.sin(la2) - Math.sin(la1) * Math.cos(la2) * Math.cos(dl);
        return (Math.toDegrees(Math.atan2(y, x)) + 360) % 360;
    }
}
