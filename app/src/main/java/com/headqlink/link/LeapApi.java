/*
 * HeadQLink: datos reales del coche (cuenta Leapmotor), solo lectura.
 *
 * Portado de LMB10 (lib/leapmotor_engine.dart: login, restoreSession, exportSession, tokenRefresh, withTokenRetry,
 * _baseHeaders, _signedHeaders, _parseBody, getVehicleList, getVehicleStatus y Vehicle.statusPath), de txurtxil:
 * https://github.com/txurtxil/LPB10 (GPL-3.0). HeadQLink (AGPL-3.0) lo incorpora según la sección 13 de ambas licencias.
 *
 * SOLO LECTURA salvo unas órdenes opcionales: de LMB10 se ha portado únicamente el login, la sesión, la lista de coches
 * y el estado, y la capa de transporte se niega a pedir cualquier ruta que no sea de las de lectura (ALLOWED_PATHS). Las
 * órdenes al coche son las de COMMANDS (con el ajuste «Órdenes desde el widget»: cerrar y abrir, maletero, clima y
 * localizar; el cable, el plan de carga y calentar la batería), y solo si el usuario ha guardado a propósito el PIN del coche: entonces, y solo dentro de remote(),
 * se permiten las cuatro rutas de REMOTE_PATHS. Nada más (ventanillas, carga, aparcar…) existe aquí. El flujo
 * (certificado, PIN cifrado, orden y confirmación) y los cuerpos de las órdenes siguen leapmotor-api (markoceri,
 * AGPL-3.0).
 *
 * El historial de viajes (mileage/daily/detail/page, con los kWh y los litros de cada viaje según el coche) y el consumo
 * semanal (getLastNweeks100kmECAndRank) siguen lo documentado por leapmotor-mate (ProtossBlaster) y leapmotor-api
 * (markoceri), los dos AGPL-3.0: rutas, campos y la firma (pageNum y pageSize se firman como texto y van como número).
 */
package com.headqlink.link;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/** Cliente de solo lectura de la nube internacional de Leapmotor. No es seguro entre hilos: lo serializa quien lo use. */
final class LeapApi {
    static final String HOST = "appgateway.leapmotor-international.de";
    static final String BASE_URL = "https://" + HOST;
    /**
     * Protocolo nuevo (el de la app oficial V1.16.4-1, contratos de leapmotor-mate, AGPL-3.0): servidor global para el
     * login, la renovación y la lista de coches. Lo demás va a las rutas de siempre con sus cabeceras y su firma.
     */
    static final String V2_GLOBAL_ORIGIN = "https://app-gw-global-master.leapmotor-international.de";
    static final String V2_PATH_LOGIN = "/base/base-user/account/v1/login";
    static final String V2_PATH_REFRESH = "/base/base-user/token/v1/refresh";
    static final String V2_PATH_VEHICLES = "/app/app-global-service/v1/vehicle/list";
    static final String V2_PATH_ROUTE = "/app/app-global-service/v1/vehicle/getCarRoute";
    /** Las rutas del servidor global que se piden. */
    static final List<String> V2_GLOBAL_PATHS = Collections.unmodifiableList(java.util.Arrays.asList(
            V2_PATH_LOGIN, V2_PATH_REFRESH, V2_PATH_VEHICLES, V2_PATH_ROUTE));
    /** «Session unavailable» del protocolo nuevo (leapmotor-mate): la sesión ya no vale. */
    static final int V2_SESSION_GONE_CODE = 302002004;

    static final String PATH_LOGIN = "/carownerservice/oversea/acct/v1/login";
    static final String PATH_REFRESH = "/carownerservice/oversea/acct/v1/token/refresh";
    static final String PATH_VEHICLES = "/carownerservice/oversea/vehicle/v1/list";
    static final String PATH_STATUS = "/carownerservice/oversea/vehicle/v1/status/get/";
    /** Viajes del coche por días (los kWh y, en un REEV, los litros de cada uno). Va en JSON, sin «oversea». */
    static final String PATH_TRIPS = "/carownerservice/mileage/daily/detail/page";
    /** Consumo medio de las últimas semanas según el coche (kWh/100 km). */
    static final String PATH_WEEKLY_EC = "/carownerservice/oversea/drivingRecord/v1/getLastNweeks100kmECAndRank";
    /**
     * «Consumo» de la app oficial (28-10): la energía de una ventana cualquiera (segundos) repartida en conducción, clima
     * y otros (kWh). Pese al nombre, vale cualquier ventana (leapmotor-api, markoceri; leapmotor-ha, kerniger).
     */
    static final String PATH_ENERGY_SPLIT = "/carownerservice/oversea/drivingRecord/v1/getLastweekEC";
    /** Los km de una ventana (milisegundos, firmados) y los de cada día (leapmotor-api). */
    static final String PATH_MILEAGE = "/carownerservice/oversea/drivingRecord/v1/mileage/energy/detail";

    /**
     * El plan de carga guardado en el coche (10-11, «Carga barata»): con cmdId 190 devuelve el límite y la ventana. Solo
     * lee y no pide el PIN (leapmotor-api, get_charge_schedule).
     */
    static final String PATH_APPOINTMENT = "/carownerservice/oversea/vehicle/v1/app/remote/ctl/getAppointment";

    /** Las únicas rutas que se piden. Todas leen; ninguna manda nada al coche. */
    static final List<String> ALLOWED_PATHS = Collections.unmodifiableList(java.util.Arrays.asList(
            PATH_LOGIN, PATH_REFRESH, PATH_VEHICLES, PATH_STATUS, PATH_TRIPS, PATH_WEEKLY_EC, PATH_ENERGY_SPLIT, PATH_MILEAGE,
            PATH_APPOINTMENT));

    // Órdenes (opcionales, con el PIN del coche): sincronizar el certificado, comprobar el PIN, la orden y su resultado.
    static final String PATH_CERT_SYNC = "/carownerservice/oversea/vehicle/v1/cert/sync";
    static final String PATH_OPER_VERIFY = "/carownerservice/oversea/vehicle/v1/operPwd/verify";
    static final String PATH_REMOTE_CTL = "/carownerservice/oversea/vehicle/v1/app/remote/ctl";
    static final String PATH_REMOTE_RESULT = "/carownerservice/oversea/vehicle/v1/app/remote/ctl/result/query";
    static final List<String> REMOTE_PATHS = Collections.unmodifiableList(java.util.Arrays.asList(
            PATH_CERT_SYNC, PATH_OPER_VERIFY, PATH_REMOTE_CTL, PATH_REMOTE_RESULT));
    /** Widget «Coche» (CarCommand): cerrar y abrir, localizar (pitido y luces), maletero y clima. */
    static final String CMD_LOCK = "110";
    static final String CMD_FIND = "120";
    static final String CMD_TRUNK = "130";
    static final String CMD_CLIMATE = "170";
    /**
     * Desbloquear el cable de carga (29-10, LPMFF: lo único que aún pedía la app de Leapmotor); de leapmotor-mate y
     * leapmotor-ha (MIT). El T03 no la tiene.
     */
    static final String CMD_CHARGE_CABLE = "192";
    /** El plan de carga: el límite y la ventana, en una sola orden que sustituye el plan entero (ChargePlan). */
    static final String CMD_CHARGE_PLAN = "190";
    /**
     * Calentar la batería (11-11, «Batería caliente para el cargador»): {"value":"ptcon"} la enciende y "ptcoff" la apaga;
     * de leapmotor-mate y leapmotor-ha (MIT). Sin probar aún en el coche; el que no la tiene contesta «No such permission».
     */
    static final String CMD_BATTERY_HEAT = "160";
    /**
     * Las ventanillas (#168): {"value":"0"} las cierra; para abrir, B10 y C10 leen 0-10 y solo mueven el cristal con 2, 5
     * o 10, el T03 lee %. De Companion (#142, leapmotor-ha discussion #47).
     */
    static final String CMD_WINDOWS = "230";
    /** Las únicas órdenes que se mandan. */
    static final List<String> COMMANDS = Collections.unmodifiableList(java.util.Arrays.asList(
            CMD_LOCK, CMD_FIND, CMD_TRUNK, CMD_CLIMATE, CMD_CHARGE_CABLE, CMD_CHARGE_PLAN, CMD_BATTERY_HEAT,
            CMD_WINDOWS));

    /** true si la ruta es una de las de lectura (el estado, con el modelo detrás: /status/get/c10). */
    static boolean allowed(String path) {
        if (path == null) return false;
        if (path.equals(PATH_LOGIN) || path.equals(PATH_REFRESH) || path.equals(PATH_VEHICLES) || path.equals(PATH_TRIPS)
                || path.equals(PATH_APPOINTMENT) || path.equals(PATH_WEEKLY_EC) || path.equals(PATH_ENERGY_SPLIT) || path.equals(PATH_MILEAGE)) {
            return true;
        }
        return path.startsWith(PATH_STATUS) && path.substring(PATH_STATUS.length()).matches("[a-z0-9_-]{1,24}");
    }

    // ------------------------------------------------------------------ transporte

    /** Respuesta HTTP: código y cuerpo. */
    static final class Response {
        final int code;
        final String body;

        Response(int code, String body) {
            this.code = code;
            this.body = body == null ? "" : body;
        }
    }

    /**
     * POST de formulario a BASE_URL + path con TLS mutuo: identity es el certificado con el que se presenta el móvil
     * (el del usuario para el login; el de cuenta para lo demás). Las pruebas ponen uno de mentira.
     */
    interface Transport {
        Response post(LeapTls.Identity identity, String path, Map<String, String> headers, String body) throws IOException;

        /** Protocolo nuevo: GET o POST (JSON) a origin + pathAndQuery, solo el servidor global (V2_GLOBAL_PATHS). */
        default Response send(LeapTls.Identity identity, String method, String origin, String pathAndQuery,
                              Map<String, String> headers, String body) throws IOException {
            throw new IOException("este transporte no habla el protocolo nuevo");
        }
    }

    // ------------------------------------------------------------------ errores

    /** La nube contestó con un error (code != 0 o HTTP != 200). */
    static class ApiException extends IOException {
        final int httpCode;
        final int apiCode;
        final String serverMessage;

        ApiException(int httpCode, int apiCode, String serverMessage) {
            super("HTTP " + httpCode + ", código " + apiCode + (serverMessage.isEmpty() ? "" : ": " + serverMessage));
            this.httpCode = httpCode;
            this.apiCode = apiCode;
            this.serverMessage = serverMessage;
        }

        /**
         * Como esErrorDeToken de LMB10: el mensaje habla del token, la nube contesta 401, o el código 17 (su «sesión no
         * válida» genérico, que no siempre lleva «token» en el mensaje).
         */
        boolean tokenProblem() {
            return httpCode == 401 || apiCode == TOKEN_ERROR_CODE || apiCode == V2_SESSION_GONE_CODE
                    || serverMessage.toLowerCase(Locale.ROOT).contains("token");
        }

        /**
         * La nube no ha dicho nada de la sesión: un fallo suyo (HTTP 5xx) o una respuesta que no es JSON (una página de
         * mantenimiento, un proxy). Al renovar el token, eso no es un rechazo: se reintenta luego.
         */
        boolean serverTrouble() {
            return httpCode >= 500 || apiCode == -1;
        }
    }

    /** «Token generation error»: sesión no válida o, a veces, un fallo pasajero del servidor (SessionRejectPolicy). */
    static final int TOKEN_ERROR_CODE = 17;

    /** «Incorrect account or password» al entrar. */
    static final int BAD_CREDENTIALS_CODE = 302010108;

    /**
     * La sesión ya no vale (el refresco falló): hay que volver a entrar con el correo y la contraseña. apiCode es el código
     * con el que la nube rechazó la renovación, o -1 si no lo rechazó ella (no había con qué renovar).
     */
    static final class SessionExpiredException extends IOException {
        final int apiCode;

        SessionExpiredException(String why) {
            this(why, -1);
        }

        SessionExpiredException(String why, int apiCode) {
            super(why);
            this.apiCode = apiCode;
        }
    }

    /**
     * La nube rechazó la renovación, pero todavía no lo bastante como para dar la sesión por cerrada (SessionRejectPolicy):
     * error pasajero, se reintenta y la sesión guardada sigue en pie.
     */
    static final class SessionShakyException extends IOException {
        SessionShakyException(String why) {
            super(why);
        }
    }

    // ------------------------------------------------------------------ sesión y coches

    /** Lo que hace falta para seguir sin volver a entrar (SessionData de LMB10). Se guarda cifrado. */
    static final class Session {
        String userId = "";
        String token = "";
        String refreshToken = "";
        String deviceId = "";
        String signIkm = "";
        String signSalt = "";
        String signInfo = "";
        String accountId = "";
        String uid = "";
        String base64Cert = "";
        /** 1: el protocolo de siempre (signIkm). 2: el nuevo (la clave sale del token y de r2 y r3). */
        int proto = 1;
        String r2 = "";
        String r3 = "";

        boolean v2() {
            return proto == 2;
        }

        JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("userId", userId);
            o.put("token", token);
            o.put("refreshToken", refreshToken);
            o.put("deviceId", deviceId);
            o.put("signIkm", signIkm);
            o.put("signSalt", signSalt);
            o.put("signInfo", signInfo);
            o.put("accountId", accountId);
            o.put("uid", uid);
            o.put("base64Cert", base64Cert);
            if (proto == 2) {
                o.put("proto", 2);
                o.put("r2", r2);
                o.put("r3", r3);
            }
            return o;
        }

        static Session fromJson(JSONObject o) {
            Session s = new Session();
            s.userId = o.optString("userId");
            s.token = o.optString("token");
            s.refreshToken = o.optString("refreshToken");
            s.deviceId = o.optString("deviceId");
            s.signIkm = o.optString("signIkm");
            s.signSalt = o.optString("signSalt");
            s.signInfo = o.optString("signInfo");
            s.accountId = o.optString("accountId");
            s.uid = o.optString("uid");
            s.base64Cert = o.optString("base64Cert");
            s.proto = o.optInt("proto", 1) == 2 ? 2 : 1;
            s.r2 = o.optString("r2");
            s.r3 = o.optString("r3");
            return s;
        }

        boolean usable() {
            if (userId.isEmpty() || token.isEmpty() || base64Cert.isEmpty()) return false;
            return proto == 2 ? !r2.isEmpty() && !r3.isEmpty() : !signIkm.isEmpty();
        }
    }

    /** Un coche de la cuenta (propio o compartido). */
    static final class Vehicle {
        final String vin;
        final String carType;
        final String nickName;
        final boolean shared;

        Vehicle(String vin, String carType, String nickName, boolean shared) {
            this.vin = vin;
            this.carType = carType;
            this.nickName = nickName;
            this.shared = shared;
        }

        /** Ruta del estado: el B10 y el B11 usan la del C10; los demás, su modelo en minúsculas. */
        String statusPath() {
            return statusPath(carType);
        }

        static String statusPath(String carType) {
            String t = carType == null ? "" : carType.toLowerCase(Locale.ROOT);
            return t.equals("b10") || t.equals("b11") ? "c10" : t;
        }
    }

    // ------------------------------------------------------------------ cliente

    /** Reloj de pared (ms): el del sistema o, en las pruebas, uno fijo. */
    interface Clock {
        long nowMs();
    }

    private final Transport http;
    private final LeapTls.Identity clientIdentity;
    private final Clock clockMs;
    private final Random rnd;
    private Session session;
    private byte[] signKey;
    private LeapTls.Identity accountIdentity;
    private String deviceId;
    /** Solo dentro de remote() (y en su hilo): se permiten las rutas de REMOTE_PATHS, aquí y en la capa de red. */
    private static final ThreadLocal<Boolean> REMOTE_NOW = new ThreadLocal<>();

    /** Para la capa de red (LeapHttps): la ruta es de una orden pedida ahora desde remote(), en este hilo. */
    static boolean remoteAllowedNow(String path) {
        return Boolean.TRUE.equals(REMOTE_NOW.get()) && REMOTE_PATHS.contains(path);
    }
    private boolean certSynced;
    /** Espera entre consultas del resultado de una orden (en las pruebas, ninguna). */
    interface Sleeper {
        void sleep(long ms) throws InterruptedException;
    }

    Sleeper sleeper = Thread::sleep;
    /**
     * Una orden que no llegó a salir del móvil (sin DNS o sin conexión un momento) se repite hasta REMOTE_RETRIES veces,
     * cada REMOTE_RETRY_MS (30-10: «Abrir» desde el widget falló a la primera con «Unable to resolve host» al salir de casa).
     */
    static final int REMOTE_RETRIES = 4;
    static final long REMOTE_RETRY_MS = 3000;
    /** Los reintentos que necesitó la última orden (para el log). */
    int lastRemoteRetries;
    /** Sube cada vez que cambia la sesión (login o refresco): quien la guarda sabe si tiene que volver a hacerlo. */
    private int sessionVersion;

    /**
     * clientIdentity: el certificado de cliente del usuario. deviceId: el guardado o, la primera vez, null (se crea uno
     * al azar como en LMB10; tras el login pasa a ser el del token).
     */
    LeapApi(Transport http, LeapTls.Identity clientIdentity, Clock clockMs, Random rnd, String deviceId) {
        this.http = http;
        this.clientIdentity = clientIdentity;
        this.clockMs = clockMs;
        this.rnd = rnd;
        this.deviceId = deviceId != null && !deviceId.isEmpty() ? deviceId : LeapCrypto.newDeviceId(new SecureRandom());
    }

    Session session() {
        return session;
    }

    int sessionVersion() {
        return sessionVersion;
    }

    boolean loggedIn() {
        return session != null && accountIdentity != null;
    }

    /** Entra con el correo y la contraseña de la cuenta de Leapmotor. La contraseña no se guarda en ningún sitio. */
    Session login(String email, String password) throws IOException, GeneralSecurityException {
        String nonce = LeapCrypto.nonce(rnd);
        String ts = String.valueOf(clockMs.nowMs());
        String sign = LeapCrypto.loginSign(deviceId, email, nonce, password, ts);
        String body = "isRecoverAcct=0&password=" + LeapCrypto.encodeComponent(password) + "&policyId=" + LeapCrypto.POLICY_ID
                + "&loginMethod=1&email=" + LeapCrypto.encodeComponent(email);
        JSONObject data = parse(call(clientIdentity, PATH_LOGIN, baseHeaders(nonce, ts, sign), body), "login");
        JSONObject d = data.optJSONObject("data");
        if (d == null) throw new ApiException(200, 0, "login sin datos");
        Session s = new Session();
        s.userId = str(d, "id");
        s.token = str(d, "token");
        s.refreshToken = str(d, "refreshToken");
        s.signIkm = str(d, "signIkm");
        s.signSalt = str(d, "signSalt");
        s.signInfo = str(d, "signInfo");
        s.accountId = str(d, "id");
        s.uid = str(d, "uid");
        s.base64Cert = str(d, "base64Cert");
        s.deviceId = LeapCrypto.sessionDeviceId(s.token, deviceId);
        if (s.base64Cert.isEmpty()) throw new ApiException(200, 0, "login sin certificado de cuenta");
        restore(s);
        return s;
    }

    /**
     * ¿Merece la pena probar el login nuevo tras este fallo del antiguo? Sí cuando la nube contesta pero no ha mirado la
     * contraseña (su «Error occurred», -1); no si dice que el correo o la contraseña están mal, ni si es un fallo suyo.
     */
    static boolean triesNewLogin(ApiException e) {
        return e != null && e.httpCode == 200 && e.apiCode != BAD_CREDENTIALS_CODE;
    }

    /** Para el log tras loginV2: los nombres de los campos que trajo la respuesta (nunca sus valores). */
    String lastLoginShape = "";

    /**
     * Entra con el protocolo nuevo: servidor global, cuerpo JSON y «sign» SHA-256. La sesión que deja es del protocolo
     * nuevo (proto 2): todo lo demás se firma con su clave y lleva sus cabeceras. La contraseña no se guarda.
     */
    Session loginV2(String email, String password) throws IOException, GeneralSecurityException {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("identifier", email);
        body.put("identifierType", "2");
        body.put("security", password);
        Map<String, String> core = v2Core();
        Map<String, String> signed = new LinkedHashMap<>(core);
        signed.putAll(body);
        Map<String, String> h = new LinkedHashMap<>(core);
        h.put("sign", LeapCrypto.loginSignV2(signed));
        h.put("carvin", "");
        h.put("cartype", "");
        v2Extra(h, true);
        JSONObject data = parse(http.send(clientIdentity, "POST", V2_GLOBAL_ORIGIN, V2_PATH_LOGIN, h,
                new JSONObject(body).toString()), "login nuevo", true);
        JSONObject d = data.optJSONObject("data");
        if (d == null) throw new ApiException(200, 0, "login nuevo sin datos");
        JSONObject sp = d.optJSONObject("signParam");
        lastLoginShape = "campos " + keys(d) + (sp == null ? ", sin signParam" : ", signParam " + keys(sp));
        Session s = new Session();
        s.proto = 2;
        s.token = str(d, "accessToken");
        if (s.token.isEmpty()) s.token = str(d, "token");
        s.refreshToken = str(d, "refreshToken");
        s.accountId = str(d, "accountId");
        if (s.accountId.isEmpty()) s.accountId = str(d, "id");
        s.userId = s.accountId;
        s.uid = str(d, "uid");
        s.base64Cert = str(d, "base64Cert");
        s.r2 = sp == null ? "" : str(sp, "r2");
        s.r3 = sp == null ? "" : str(sp, "r3");
        s.deviceId = LeapCrypto.sessionDeviceId(s.token, deviceId);
        if (s.token.isEmpty() || s.accountId.isEmpty()) throw new ApiException(200, 0, "login nuevo sin token o sin cuenta");
        if (s.r2.isEmpty() || s.r3.isEmpty()) throw new ApiException(200, 0, "login nuevo sin clave de firma");
        if (s.base64Cert.isEmpty()) throw new ApiException(200, 0, "login nuevo sin certificado de cuenta");
        restore(s);
        return s;
    }

    /** Los nombres de los campos, ordenados (nunca sus valores). */
    static String keys(JSONObject o) {
        List<String> k = new ArrayList<>();
        for (java.util.Iterator<String> it = o.keys(); it.hasNext(); ) k.add(it.next());
        Collections.sort(k);
        return k.toString();
    }

    /** Sigue con una sesión guardada sin volver a entrar (carga el PKCS#12 de cuenta con su contraseña derivada). */
    void restore(Session s) throws GeneralSecurityException, IOException {
        byte[] p12 = android.util.Base64.decode(s.base64Cert, android.util.Base64.DEFAULT);
        char[] pw = LeapCrypto.accountP12Password(s.accountId, s.uid).toCharArray();
        LeapTls.Identity acct = LeapTls.loadPkcs12(p12, pw);
        byte[] k = s.proto == 2 ? LeapCrypto.signKeyV2(s.token, s.r2, s.r3) : LeapCrypto.signKey(s.signIkm, s.signSalt, s.signInfo);
        if (k == null) throw new GeneralSecurityException("sin clave de firma del protocolo nuevo");
        signKey = k;
        accountIdentity = acct;
        session = s;
        deviceId = s.deviceId;
        // El protocolo nuevo no sincroniza el certificado antes de una orden (leapmotor-mate).
        if (s.proto == 2) certSynced = true;
        sessionVersion++;
    }

    /** Refresca el token con el refreshToken (sin pedir la contraseña). Si la nube lo rechaza, la sesión caducó. */
    void refresh() throws IOException {
        Session s = requireSession();
        if (s.refreshToken.isEmpty()) throw new SessionExpiredException("sin refreshToken");
        JSONObject res;
        try {
            res = refreshCall(s);
        } catch (ApiException first) {
            // Un fallo del servidor no cierra la sesión (antes, un 502 o una página de mantenimiento al renovar pedía
            // volver a entrar): sale como un error de red y se reintenta.
            if (first.serverTrouble()) throw first;
            // Como LMB10 beta.40: el 17 a veces es pasajero; otra vez a los pocos segundos antes de darlo por rechazo.
            ApiException e = first;
            try {
                sleepQuietly(refreshRetryDelayMs);
                res = refreshCall(s);
                e = null;
            } catch (ApiException again) {
                if (again.serverTrouble()) throw again;
                e = again;
                res = null;
            }
            if (e != null) {
                // Para el log: lo que contestó la nube al refresco y a la llamada que lo pidió (qué significa el 17).
                String why = lastTokenProblem;
                throw new SessionExpiredException("refresco rechazado dos veces (" + e.apiCode + ", HTTP " + e.httpCode
                        + (e.serverMessage.isEmpty() ? "" : ": " + shortMessage(e.serverMessage)) + ")"
                        + (why == null ? "" : " tras «" + why + "»"), e.apiCode);
            }
        }
        JSONObject d = res.optJSONObject("data");
        String token = d == null ? "" : str(d, s.proto == 2 ? "accessToken" : "token");
        if (token.isEmpty() && d != null) token = str(d, "token");
        if (token.isEmpty()) throw new SessionExpiredException("refresco sin token");
        if (s.proto == 2) {
            // La renovación trae una sesión entera: token, renovación y los parámetros de la firma (leapmotor-mate, 27-09).
            JSONObject sp = d.optJSONObject("signParam");
            String r2 = sp == null ? "" : str(sp, "r2");
            String r3 = sp == null ? "" : str(sp, "r3");
            byte[] k = LeapCrypto.signKeyV2(token, r2, r3);
            if (k == null) throw new SessionExpiredException("refresco sin clave de firma");
            s.r2 = r2;
            s.r3 = r3;
            signKey = k;
            s.deviceId = LeapCrypto.sessionDeviceId(token, s.deviceId);
            deviceId = s.deviceId;
        }
        s.token = token;
        // LMB10 lo deja vacío si no llega otro; aquí se conserva el anterior.
        String rt = str(d, "refreshToken");
        if (!rt.isEmpty()) s.refreshToken = rt;
        sessionVersion++;
    }

    /** Espera antes de repetir una renovación rechazada (en las pruebas, 0). */
    static volatile long refreshRetryDelayMs = 4_000L;

    private JSONObject refreshCall(Session s) throws IOException {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("refreshToken", s.refreshToken);
        Map<String, String> h = signedHeaders(null, params);
        h.putAll(authHeaders(s));
        if (s.proto == 2) {
            h.put("cartype", "");
            h.put("Content-Type", "application/json");
            JSONObject body = new JSONObject();
            try {
                body.put("refreshToken", s.refreshToken);
            } catch (JSONException e) {
                throw new IOException(e);
            }
            return parse(http.send(accountIdentity, "POST", V2_GLOBAL_ORIGIN, V2_PATH_REFRESH, h, body.toString()),
                    "token refresh", true);
        }
        return parse(call(accountIdentity, PATH_REFRESH, h, "refreshToken=" + LeapCrypto.encodeComponent(s.refreshToken)),
                "token refresh");
    }

    private static void sleepQuietly(long ms) throws IOException {
        if (ms <= 0) return;
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new java.io.InterruptedIOException("renovación interrumpida");
        }
    }

    /** Coches de la cuenta: los propios (bindcars) y los compartidos (sharedcars). */
    List<Vehicle> vehicles() throws IOException {
        return withTokenRetry(() -> {
            Session s = requireSession();
            Map<String, String> h = signedHeaders(null, null);
            h.putAll(authHeaders(s));
            JSONObject res;
            if (s.proto == 2) {
                // Protocolo nuevo: la lista está en el servidor global (GET); los mismos «bindcars» y «sharedcars».
                h.put("Content-Type", "application/json");
                res = parse(http.send(accountIdentity, "GET", V2_GLOBAL_ORIGIN, V2_PATH_VEHICLES, h, ""), "vehicle list", true);
            } else {
                res = parse(call(accountIdentity, PATH_VEHICLES, h, ""), "vehicle list");
            }
            JSONObject d = res.optJSONObject("data");
            List<Vehicle> out = new ArrayList<>();
            if (d == null) return out;
            for (String bucket : new String[]{"bindcars", "sharedcars"}) {
                JSONArray a = d.optJSONArray(bucket);
                if (a == null) continue;
                for (int i = 0; i < a.length(); i++) {
                    JSONObject v = a.optJSONObject(i);
                    if (v == null) continue;
                    String nick = v.isNull("nickName") ? "" : v.optString("nickName");
                    out.add(new Vehicle(v.optString("vin"), v.optString("carType"), nick, bucket.equals("sharedcars")));
                }
            }
            return out;
        });
    }

    /** Estado del coche: el objeto «data» de la respuesta (lo interpreta LeapStatus). */
    JSONObject status(String vin, String carType) throws IOException {
        return withTokenRetry(() -> {
            Session s = requireSession();
            // Protocolo nuevo: la cabecera «cartype» lleva el modelo del coche (desde aquí, en todas las lecturas).
            if (carType != null && !carType.trim().isEmpty()) carTypeHeader = carType.trim().toUpperCase(Locale.ROOT);
            Map<String, String> h = signedHeaders(vin, null);
            h.putAll(authHeaders(s));
            JSONObject res = parse(call(accountIdentity, PATH_STATUS + Vehicle.statusPath(carType), h,
                    "vin=" + LeapCrypto.encodeComponent(vin)), "vehicle status");
            JSONObject d = res.optJSONObject("data");
            return d != null ? d : new JSONObject();
        });
    }

    /** Filas por página del historial de viajes (la nube solo admite 20). */
    static final int TRIPS_PAGE_SIZE = 20;

    /**
     * Una página del historial de viajes entre fromS y toS (segundos de época): el objeto «data» (pageNum, totalPage,
     * total y list). Va en JSON; pageNum y pageSize se firman como texto y se envían como número (si no, la firma no
     * cuadra).
     */
    JSONObject tripsPage(String vin, long fromS, long toS, int page) throws IOException {
        return withTokenRetry(() -> {
            Session s = requireSession();
            Map<String, String> params = new LinkedHashMap<>();
            params.put("startTime", String.valueOf(fromS));
            params.put("endTime", String.valueOf(toS));
            params.put("pageNum", String.valueOf(page));
            params.put("pageSize", String.valueOf(TRIPS_PAGE_SIZE));
            Map<String, String> h = signedHeaders(vin, params);
            h.putAll(authHeaders(s));
            h.put("carvin", vin);
            h.put("Content-Type", "application/json");
            JSONObject body = new JSONObject();
            try {
                body.put("vin", vin);
                body.put("startTime", String.valueOf(fromS));
                body.put("endTime", String.valueOf(toS));
                body.put("pageNum", page);
                body.put("pageSize", TRIPS_PAGE_SIZE);
            } catch (JSONException e) {
                throw new IOException(e);
            }
            JSONObject res = parse(call(accountIdentity, PATH_TRIPS, h, body.toString()), "trip history", true);
            JSONObject d = res.optJSONObject("data");
            return d != null ? d : new JSONObject();
        });
    }

    /** Consumo de las últimas semanas según el coche: el objeto «data» (rankResult y weeklyEC). */
    JSONObject weeklyConsumption(String vin) throws IOException {
        return withTokenRetry(() -> {
            Session s = requireSession();
            Map<String, String> params = new LinkedHashMap<>();
            params.put("carvin", vin);
            Map<String, String> h = signedHeaders(null, params);
            h.putAll(authHeaders(s));
            JSONObject res = parse(call(accountIdentity, PATH_WEEKLY_EC, h, "carvin=" + LeapCrypto.encodeComponent(vin)),
                    "weekly consumption");
            JSONObject d = res.optJSONObject("data");
            return d != null ? d : new JSONObject();
        });
    }

    /** La energía entre fromS y toS (segundos) repartida según el coche: el objeto «data» (driverEC, acEC, otherEC). */
    JSONObject energySplit(String vin, long fromS, long toS) throws IOException {
        return withTokenRetry(() -> {
            Session s = requireSession();
            Map<String, String> params = new LinkedHashMap<>();
            params.put("begintime", String.valueOf(fromS));
            params.put("endtime", String.valueOf(toS));
            params.put("carvin", vin);
            Map<String, String> h = signedHeaders(null, params);
            h.putAll(authHeaders(s));
            String body = "endtime=" + toS + "&begintime=" + fromS + "&carvin=" + LeapCrypto.encodeComponent(vin);
            JSONObject res = parse(call(accountIdentity, PATH_ENERGY_SPLIT, h, body), "energy split");
            JSONObject d = res.optJSONObject("data");
            return d != null ? d : new JSONObject();
        });
    }

    /** Los km entre fromMs y toMs (milisegundos, firmados con el VIN): el objeto «data» (totalAccumulatedMileage, detail). */
    JSONObject mileage(String vin, long fromMs, long toMs) throws IOException {
        return withTokenRetry(() -> {
            Session s = requireSession();
            Map<String, String> params = new LinkedHashMap<>();
            params.put("begintime", String.valueOf(fromMs));
            params.put("endtime", String.valueOf(toMs));
            Map<String, String> h = signedHeaders(vin, params);
            h.putAll(authHeaders(s));
            String body = "endtime=" + toMs + "&begintime=" + fromMs + "&vin=" + LeapCrypto.encodeComponent(vin);
            JSONObject res = parse(call(accountIdentity, PATH_MILEAGE, h, body), "mileage");
            JSONObject d = res.optJSONObject("data");
            return d != null ? d : new JSONObject();
        });
    }

    /**
     * El plan de carga guardado en el coche (getAppointment, cmdId 190): un objeto plano con los nombres de la orden, o
     * vacío si no hay plan. «data» llega como texto con el JSON dentro. No pide el PIN.
     */
    JSONObject savedPlan(String vin) throws IOException {
        return withTokenRetry(() -> {
            Session s = requireSession();
            Map<String, String> params = new LinkedHashMap<>();
            params.put("cmdId", CMD_CHARGE_PLAN);
            Map<String, String> h = signedHeaders(vin, params);
            h.putAll(authHeaders(s));
            JSONObject res = parse(call(accountIdentity, PATH_APPOINTMENT, h,
                    "vin=" + LeapCrypto.encodeComponent(vin) + "&cmdId=" + CMD_CHARGE_PLAN), "charge plan");
            Object d = res.opt("data");
            if (d instanceof JSONObject) return (JSONObject) d;
            if (d instanceof String && !((String) d).isEmpty()) {
                try {
                    return new JSONObject((String) d);
                } catch (JSONException e) {
                    throw new ApiException(200, -1, "charge plan: el plan no es JSON");
                }
            }
            return new JSONObject();
        });
    }

    // ------------------------------------------------------------------ piezas

    private interface Call<T> {
        T run() throws IOException;
    }

    /** Si la nube dice que el token no vale, se refresca y se repite una vez (withTokenRetry de LMB10). */
    private <T> T withTokenRetry(Call<T> c) throws IOException {
        try {
            return c.run();
        } catch (ApiException e) {
            if (!e.tokenProblem()) throw e;
            lastTokenProblem = "HTTP " + e.httpCode + ", código " + e.apiCode
                    + (e.serverMessage.isEmpty() ? "" : ": " + shortMessage(e.serverMessage));
            refresh();
            return c.run();
        }
    }

    /** Lo que contestó la nube a la llamada que pidió el último refresco (para el log si el refresco falla). */
    private String lastTokenProblem;

    /** Puro: el mensaje de la nube recortado para el log (una línea, como mucho 80 caracteres). */
    static String shortMessage(String m) {
        String s = m.replaceAll("\\s+", " ").trim();
        return s.length() > 80 ? s.substring(0, 80) + "…" : s;
    }

    /**
     * Manda una orden al coche (una de COMMANDS) con el PIN: certificado (una vez), PIN, orden y su resultado. true si el
     * coche la confirma; false si no contesta a tiempo (puede aplicarse igualmente). El PIN no se guarda aquí ni va al
     * log.
     */
    boolean remote(String vin, String cmdId, String cmdContent, String pin) throws IOException {
        if (!COMMANDS.contains(cmdId)) throw new IOException("orden no permitida");
        if (pin == null || pin.isEmpty()) throw new IOException("sin PIN del coche");
        REMOTE_NOW.set(Boolean.TRUE);
        try {
            for (int t = 0; ; t++) {
                lastRemoteRetries = t;
                try {
                    return withTokenRetry(() -> remoteOnce(vin, cmdId, cmdContent, pin));
                } catch (IOException e) {
                    if (t >= REMOTE_RETRIES || !notSent(e)) throw e;
                }
                try {
                    sleeper.sleep(REMOTE_RETRY_MS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException("orden interrumpida");
                }
            }
        } finally {
            REMOTE_NOW.remove();
        }
    }

    /**
     * Sin red antes de que la petición salga (no se encuentra el servidor, conexión rechazada o sin ruta): se puede repetir
     * sin mandar la orden dos veces. Un tiempo agotado leyendo la respuesta no: la orden pudo llegar.
     */
    static boolean notSent(Throwable e) {
        for (Throwable c = e; c != null; c = c.getCause()) {
            if (c instanceof java.net.UnknownHostException || c instanceof java.net.ConnectException
                    || c instanceof java.net.NoRouteToHostException) return true;
            if (c instanceof java.net.SocketTimeoutException && String.valueOf(c.getMessage()).startsWith("failed to connect")) {
                return true;
            }
        }
        return false;
    }

    /** Un intento de remote(): certificado (una vez), PIN, orden y su resultado. */
    private boolean remoteOnce(String vin, String cmdId, String cmdContent, String pin) throws IOException {
        Session s = requireSession();
        String op;
        try {
            op = LeapCrypto.operatePassword(pin, s.token);
        } catch (GeneralSecurityException e) {
            throw new IOException("no se pudo cifrar el PIN");
        }
        if (!certSynced) {
            Map<String, String> h = signedHeaders(null, null);
            h.putAll(authHeaders(s));
            parse(call(clientIdentity, PATH_CERT_SYNC, h, ""), "cert sync");
            certSynced = true;
        }
        Map<String, String> p = new LinkedHashMap<>();
        p.put("operatePassword", op);
        Map<String, String> h = signedHeaders(vin, p);
        h.putAll(authHeaders(s));
        parse(call(accountIdentity, PATH_OPER_VERIFY, h, "operatePassword=" + LeapCrypto.encodeComponent(op) + "&vin="
                + LeapCrypto.encodeComponent(vin)), "PIN");
        p = new LinkedHashMap<>();
        p.put("cmdContent", cmdContent);
        p.put("cmdId", cmdId);
        p.put("operatePassword", op);
        h = signedHeaders(vin, p);
        h.putAll(authHeaders(s));
        JSONObject res = parse(call(accountIdentity, PATH_REMOTE_CTL, h, "cmdContent=" + LeapCrypto.encodeComponent(cmdContent)
                + "&vin=" + LeapCrypto.encodeComponent(vin) + "&cmdId=" + LeapCrypto.encodeComponent(cmdId)
                + "&operatePassword=" + LeapCrypto.encodeComponent(op)), "remote");
        JSONObject d = res.optJSONObject("data");
        String id = d == null ? "" : d.optString("remoteCtlId");
        // Sin número de orden no se puede preguntar si el coche la recibió: no se da por confirmada.
        if (id.isEmpty()) return false;
        long timeout = Math.max(1000, d.optLong("queryRemoteCtlResultTimeout", 30_000));
        long interval = Math.max(250, d.optLong("queryInterval", 2000));
        for (long waited = 0; waited <= timeout; waited += interval) {
            p = new LinkedHashMap<>();
            p.put("remoteCtlId", id);
            h = signedHeaders(null, p);
            h.putAll(authHeaders(s));
            try {
                JSONObject r = parse(call(accountIdentity, PATH_REMOTE_RESULT, h,
                        "remoteCtlId=" + LeapCrypto.encodeComponent(id)), "remote result");
                Object v = r.opt("data");
                if (v instanceof Number && ((Number) v).intValue() == 1) return true;
            } catch (ApiException e) {
                throw e;
            } catch (IOException e) {
                // La orden ya salió: sin red un momento, se sigue preguntando (sin respuesta, «sin confirmar»).
            }
            try {
                sleeper.sleep(interval);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return false;
    }

    private Session requireSession() throws IOException {
        if (session == null || accountIdentity == null) throw new SessionExpiredException("sin sesión");
        return session;
    }

    private Response call(LeapTls.Identity id, String path, Map<String, String> headers, String body) throws IOException {
        if (!allowed(path) && !remoteAllowedNow(path)) throw new IOException("ruta no permitida (solo lectura)");
        return http.post(id, path, headers, body);
    }

    /** Cabeceras comunes (_baseHeaders). */
    Map<String, String> baseHeaders(String nonce, String ts, String sign) {
        Map<String, String> h = new LinkedHashMap<>();
        h.put("acceptLanguage", LeapCrypto.LANGUAGE);
        h.put("channel", LeapCrypto.CHANNEL);
        h.put("deviceType", LeapCrypto.DEVICE_TYPE);
        h.put("source", LeapCrypto.SOURCE);
        h.put("version", LeapCrypto.APP_VERSION);
        h.put("nonce", nonce);
        h.put("deviceId", deviceId);
        h.put("timestamp", ts);
        h.put("sign", sign);
        h.put("X-P12_ENC_ALG", LeapCrypto.P12_ENC_ALG);
        h.put("Content-Type", "application/x-www-form-urlencoded");
        return h;
    }

    /** ¿La sesión cargada es del protocolo nuevo? */
    boolean v2() {
        return session != null && session.proto == 2;
    }

    /** Protocolo nuevo, cabecera «cartype»: el modelo del coche leído; hasta entonces «B10», como leapmotor-mate. */
    private String carTypeHeader = "B10";

    /** Protocolo nuevo: las cabeceras que se firman (las de la app oficial V1.16.4-1). */
    private Map<String, String> v2Core() {
        Map<String, String> c = new LinkedHashMap<>();
        c.put("source", LeapCrypto.SOURCE);
        c.put("channel", LeapCrypto.CHANNEL);
        c.put("acceptLanguage", LeapCrypto.LANGUAGE_V2);
        c.put("version", LeapCrypto.APP_VERSION_V2);
        c.put("deviceType", LeapCrypto.DEVICE_TYPE_V2);
        c.put("nonce", LeapCrypto.nonce(rnd));
        c.put("timestamp", String.valueOf(clockMs.nowMs()));
        c.put("deviceId", deviceId);
        return c;
    }

    /** Protocolo nuevo: las cabeceras fijas. */
    private static void v2Extra(Map<String, String> h, boolean json) {
        h.put("Content-Type", json ? "application/json" : "application/x-www-form-urlencoded");
        h.put("x-region", "EU");
        h.put("x-api-signature-version", "2.0");
        h.put("X-P12_ENC_ALG", LeapCrypto.P12_ENC_ALG);
    }

    /** Protocolo nuevo: HMAC con la clave nueva de las cabeceras firmadas, el VIN y los campos del cuerpo. */
    private Map<String, String> signedHeadersV2(String vin, Map<String, String> bodyParams) {
        Map<String, String> core = v2Core();
        Map<String, String> f = new LinkedHashMap<>(core);
        if (vin != null) f.put("vin", vin);
        if (bodyParams != null) f.putAll(bodyParams);
        Map<String, String> h = new LinkedHashMap<>(core);
        h.put("sign", LeapCrypto.sign(signKey, f));
        String car = vin != null ? vin : bodyParams == null ? null : bodyParams.get("carvin");
        h.put("carvin", car == null ? "" : car);
        h.put("cartype", carTypeHeader);
        v2Extra(h, false);
        return h;
    }

    /** Cabeceras firmadas (_signedHeaders): HMAC de los campos comunes, el VIN y los del cuerpo. */
    Map<String, String> signedHeaders(String vin, Map<String, String> bodyParams) {
        if (v2()) return signedHeadersV2(vin, bodyParams);
        String nonce = LeapCrypto.nonce(rnd);
        String ts = String.valueOf(clockMs.nowMs());
        Map<String, String> f = new LinkedHashMap<>();
        f.put("acceptLanguage", LeapCrypto.LANGUAGE);
        f.put("channel", LeapCrypto.CHANNEL);
        f.put("deviceId", deviceId);
        f.put("deviceType", LeapCrypto.DEVICE_TYPE);
        f.put("nonce", nonce);
        f.put("source", LeapCrypto.SOURCE);
        f.put("timestamp", ts);
        f.put("version", LeapCrypto.APP_VERSION);
        if (vin != null) f.put("vin", vin);
        if (bodyParams != null) f.putAll(bodyParams);
        return baseHeaders(nonce, ts, LeapCrypto.sign(signKey, f));
    }

    private static Map<String, String> authHeaders(Session s) {
        Map<String, String> h = new LinkedHashMap<>();
        h.put("userId", s.userId);
        h.put("token", s.token);
        return h;
    }

    /** _parseBody: JSON con code 0 y HTTP 200; si no, ApiException (sin copiar el cuerpo: puede llevar datos). */
    static JSONObject parse(Response r, String label) throws ApiException {
        return parse(r, label, false);
    }

    static JSONObject parse(Response r, String label, boolean textCodeOk) throws ApiException {
        JSONObject o;
        try {
            o = new JSONObject(r.body);
        } catch (JSONException e) {
            throw new ApiException(r.code, -1, label + ": la respuesta no es JSON");
        }
        // El servidor global del protocolo nuevo puede traer «result» en vez de «code».
        Object code = o.has("code") ? o.opt("code") : o.opt("result");
        // El historial de viajes puede mandar el código como texto («0»): solo ahí se admite (leapmotor-mate).
        if (textCodeOk && code instanceof String && ((String) code).trim().matches("-?[0-9]{1,12}")) {
            code = Long.parseLong(((String) code).trim());
        }
        boolean ok = code instanceof Number && ((Number) code).doubleValue() == 0;
        if (r.code != 200 || !ok) {
            int c = code instanceof Number ? ((Number) code).intValue() : -1;
            String msg = o.isNull("message") ? "" : o.optString("message");
            if (msg.length() > 120) msg = msg.substring(0, 120);
            throw new ApiException(r.code, c, msg.isEmpty() ? label + " failed" : msg);
        }
        return o;
    }

    /** Un campo como texto, como el toString() de Dart (null y lo que falte: vacío). */
    static String str(JSONObject o, String k) {
        if (o == null || o.isNull(k)) return "";
        return String.valueOf(o.opt(k));
    }

    static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }
}
