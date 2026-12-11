package com.headqlink.link;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Lo que se guarda de la cuenta de Leapmotor:
 * - cifrado con una clave AES-GCM del Android Keystore (no sale del móvil ni entra en las copias de seguridad), en la
 *   carpeta sin copia de seguridad: el certificado de cliente con su clave y la sesión (tokens, material de firma,
 *   PKCS#12 de cuenta, el VIN y el correo). La contraseña de la cuenta NO se guarda: si la sesión caduca, se vuelve a
 *   entrar a mano.
 * - en claro (SharedPreferences propias): si está activado, el perfil de batería, el modelo del coche, el correo
 *   enmascarado para enseñarlo y las claves del servidor que el usuario haya aceptado. Nada de eso es secreto.
 */
final class CarCloudStore {
    /** Cifra y descifra (Android Keystore en el móvil; en las pruebas, una clave en memoria). */
    interface Box {
        byte[] seal(byte[] plain) throws GeneralSecurityException;

        byte[] open(byte[] sealed) throws GeneralSecurityException;

        /** Borra la clave (Cerrar sesión y borrar datos). */
        void destroy();
    }

    static final String PREFS = "hql_carcloud";
    private static final String DIR = "carcloud";
    private static final String F_IDENTITY = "identity.bin";
    private static final String F_SESSION = "session.bin";
    /** Historial de la nube (viajes con sus kWh y litros, consumo semanal): cifrado como lo demás. */
    private static final String F_HISTORY = "history.bin";
    /** PIN del coche (solo si el usuario lo guarda, para las órdenes del widget). Cifrado como la sesión. */
    private static final String F_PIN = "pin.bin";
    /**
     * Con «Proteger el PIN con huella» (apagado de serie): el PIN, cifrado con una clave del Keystore que solo se abre si
     * el usuario desbloqueó el móvil en los últimos {@link PinLockedException#VALID_SECONDS} s.
     */
    private static final String F_PIN_AUTH = "pin_auth.bin";
    /** Marca del ajuste «Proteger el PIN con huella» (un fichero vacío, en la carpeta sin copia de seguridad). */
    private static final String F_PIN_LOCK_ON = "pin_user_lock.flag";
    private static final String K_ENABLED = "enabled";
    private static final String K_PROFILE = "profile";
    private static final String K_CUSTOM_KWH = "custom_kwh";
    private static final String K_CAR_TYPE = "car_type";
    private static final String K_EMAIL_MASKED = "email_masked";
    private static final String K_PINS = "server_pins";

    // Perfiles de batería (capacidad para pasar de % a kWh).
    static final String PROFILE_C10_LIFE = "c10_life";
    static final String PROFILE_C10_PROMAX = "c10_promax";
    static final String PROFILE_CUSTOM = "custom";
    /** Autonomía extendida (generador de gasolina): se elige sola si el coche manda el depósito. */
    static final String PROFILE_C10_REEV = "c10_reev";
    static final double KWH_C10_LIFE = 69.9;
    static final double KWH_C10_PROMAX = 81.9;
    static final double KWH_C10_REEV = 28.4;
    /** Leapmotor T03 (CarSpec.T03): se elige solo si la cuenta dice que el coche es un T03. */
    static final String PROFILE_T03 = "t03";
    static final double KWH_T03 = 37.3;

    private final File dir;
    private final SharedPreferences sp;
    private final Box box;
    /** La caja del PIN protegido: pide haber desbloqueado el móvil hace poco. null sin bloqueo de pantalla. */
    private final Box pinBox;

    /** Solo pruebas: la caja de todos los almacenes que se abren con un Context (null: la del Keystore). */
    static Box boxForTest;
    /** Solo pruebas: la caja del PIN protegido (null: la del Keystore si el móvil tiene bloqueo de pantalla). */
    static Box pinBoxForTest;

    CarCloudStore(Context ctx) {
        this(new File(noBackupDir(ctx), DIR), ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE),
                boxForTest != null ? boxForTest : new KeystoreBox(),
                pinBoxForTest != null ? pinBoxForTest : (deviceSecure(ctx) ? new KeystoreBox(KeystoreBox.ALIAS_PIN, true) : null));
    }

    CarCloudStore(File dir, SharedPreferences sp, Box box) {
        this(dir, sp, box, null);
    }

    CarCloudStore(File dir, SharedPreferences sp, Box box, Box pinBox) {
        this.dir = dir;
        this.sp = sp;
        this.box = box;
        this.pinBox = pinBox;
    }

    /** ¿Tiene el móvil bloqueo de pantalla (PIN, patrón, contraseña)? Sin él no hay clave atada al usuario. */
    static boolean deviceSecure(Context ctx) {
        if (Build.VERSION.SDK_INT < 23) return false;
        android.app.KeyguardManager km = (android.app.KeyguardManager) ctx.getSystemService(Context.KEYGUARD_SERVICE);
        return km != null && km.isDeviceSecure();
    }

    /** El PIN está protegido y el usuario no desbloqueó el móvil hace poco: hay que pedir la huella (o el código). */
    static final class PinLockedException extends GeneralSecurityException {
        /** Tras desbloquear el móvil, la clave del PIN sirve durante este tiempo. */
        static final int VALID_SECONDS = 30;

        PinLockedException() {
            super("desbloquea el móvil para usar el PIN");
        }
    }

    private static File noBackupDir(Context ctx) {
        return Build.VERSION.SDK_INT >= 21 ? ctx.getNoBackupFilesDir() : ctx.getFilesDir();
    }

    /** La lectura de la nube necesita Android 6 (el Keystore con AES-GCM). */
    static boolean supported() {
        return Build.VERSION.SDK_INT >= 23;
    }

    // ------------------------------------------------------------------ ajustes en claro

    boolean enabled() {
        return sp.getBoolean(K_ENABLED, true);
    }

    void setEnabled(boolean on) {
        sp.edit().putBoolean(K_ENABLED, on).apply();
    }

    /** Perfil de batería elegido ("" si aún no). */
    String profile() {
        return sp.getString(K_PROFILE, "");
    }

    double customKwh() {
        return sp.getFloat(K_CUSTOM_KWH, 0f);
    }

    void setProfile(String id, double customKwh) {
        SharedPreferences.Editor e = sp.edit().putString(K_PROFILE, id == null ? "" : id);
        if (PROFILE_CUSTOM.equals(id)) e.putFloat(K_CUSTOM_KWH, (float) clampKwh(customKwh));
        e.apply();
        CarSpec.use(CarSpec.forProfile(id));
    }

    static double clampKwh(double kwh) {
        return Math.max(10, Math.min(200, kwh));
    }

    /** Capacidad de la batería del perfil (kWh). Sin elegir, la del C10 Life (69,9). */
    double capacityKwh() {
        return capacityFor(profile(), customKwh());
    }

    static double capacityFor(String profile, double customKwh) {
        if (PROFILE_C10_PROMAX.equals(profile)) return KWH_C10_PROMAX;
        if (PROFILE_C10_REEV.equals(profile)) return KWH_C10_REEV;
        if (PROFILE_T03.equals(profile)) return KWH_T03;
        if (PROFILE_CUSTOM.equals(profile) && customKwh >= 10) return clampKwh(customKwh);
        return KWH_C10_LIFE;
    }

    /**
     * El coche manda el depósito de gasolina (REEV): si el perfil es de una batería de eléctrico puro (o no hay), se pasa
     * al REEV. Un perfil «a mano» se respeta. true si ha cambiado.
     */
    boolean adoptReev() {
        String p = profile();
        if (PROFILE_C10_REEV.equals(p) || PROFILE_CUSTOM.equals(p)) return false;
        setProfile(PROFILE_C10_REEV, 0);
        return true;
    }

    /**
     * La cuenta dice qué coche es: si es un T03 y el perfil no es el suyo (ni uno «a mano»), se pasa al del T03. true si
     * ha cambiado.
     */
    boolean adoptCarType(String type) {
        if (!isT03(type)) return false;
        String p = profile();
        if (PROFILE_T03.equals(p) || PROFILE_CUSTOM.equals(p)) return false;
        setProfile(PROFILE_T03, 0);
        return true;
    }

    /**
     * Puro: el perfil que corresponde al CarType del CAR_INFO del coche: «2D6» es el T03 (visto el 2026-10-13); «2D4» y
     * «2D5» el C10 (volante a la izquierda o a la derecha; no distingue Life, ProMax ni REEV). null: no se sabe.
     */
    static String profileForCarType(String code) {
        if (code == null) return null;
        String c = code.trim().toUpperCase(java.util.Locale.ROOT);
        if ("2D6".equals(c)) return PROFILE_T03;
        if ("2D4".equals(c) || "2D5".equals(c)) return PROFILE_C10_LIFE;
        return null;
    }

    /**
     * Puro: con el perfil de ahora y el CarType del coche, el perfil que debería haber, o null si se deja como está: sin
     * perfil, el del coche; un T03 con perfil de C10 (o al revés), el del coche; un perfil «a mano», nunca. Entre Life,
     * ProMax y REEV no se cambia (el código no los distingue).
     */
    static String adoptFor(String current, String code) {
        String want = profileForCarType(code);
        if (want == null || PROFILE_CUSTOM.equals(current)) return null;
        if (current == null || current.isEmpty()) return want;
        boolean curT03 = PROFILE_T03.equals(current);
        boolean wantT03 = PROFILE_T03.equals(want);
        return curT03 != wantT03 ? want : null;
    }

    /** El coche dice qué es (CAR_INFO CarType): si hace falta, se pasa a su perfil. true si ha cambiado. */
    boolean adoptCarInfoType(String code) {
        String p = adoptFor(profile(), code);
        if (p == null) return false;
        setProfile(p, 0);
        return true;
    }

    /** Puro: ¿el «carType» de la cuenta de Leapmotor es un T03? */
    static boolean isT03(String type) {
        return type != null && type.trim().toUpperCase(java.util.Locale.ROOT).startsWith("T03");
    }

    String carType() {
        return sp.getString(K_CAR_TYPE, "");
    }

    String maskedEmail() {
        return sp.getString(K_EMAIL_MASKED, "");
    }

    Set<String> acceptedPins() {
        return Collections.unmodifiableSet(new HashSet<>(sp.getStringSet(K_PINS, Collections.<String>emptySet())));
    }

    void acceptPin(String pin) {
        Set<String> s = new HashSet<>(sp.getStringSet(K_PINS, Collections.<String>emptySet()));
        s.add(pin);
        sp.edit().putStringSet(K_PINS, s).apply();
    }

    // ------------------------------------------------------------------ cifrado

    boolean hasIdentity() {
        return new File(dir, F_IDENTITY).isFile();
    }

    LeapTls.Identity identity() throws IOException, GeneralSecurityException {
        byte[] b = readSealed(F_IDENTITY);
        if (b == null) return null;
        try {
            return LeapTls.Identity.fromJson(new JSONObject(new String(b, StandardCharsets.UTF_8)));
        } catch (JSONException e) {
            throw new IOException("certificado guardado ilegible");
        }
    }

    void saveIdentity(LeapTls.Identity id) throws IOException, GeneralSecurityException {
        writeSealed(F_IDENTITY, id.toJson().toString().getBytes(StandardCharsets.UTF_8));
    }

    void deleteIdentity() {
        wipeFile(F_IDENTITY);
    }

    /** La sesión guardada: la de la nube, el coche elegido y el correo. */
    static final class Saved {
        LeapApi.Session session;
        String vin = "";
        String carType = "";
        String email = "";
    }

    boolean hasSession() {
        return new File(dir, F_SESSION).isFile();
    }

    Saved session() throws IOException, GeneralSecurityException {
        byte[] b = readSealed(F_SESSION);
        if (b == null) return null;
        try {
            JSONObject o = new JSONObject(new String(b, StandardCharsets.UTF_8));
            Saved s = new Saved();
            s.session = LeapApi.Session.fromJson(o.getJSONObject("session"));
            s.vin = o.optString("vin");
            s.carType = o.optString("carType");
            s.email = o.optString("email");
            return s;
        } catch (JSONException e) {
            throw new IOException("sesión guardada ilegible");
        }
    }

    void saveSession(Saved s) throws IOException, GeneralSecurityException {
        try {
            JSONObject o = new JSONObject();
            o.put("session", s.session.toJson());
            o.put("vin", s.vin);
            o.put("carType", s.carType);
            o.put("email", s.email);
            writeSealed(F_SESSION, o.toString().getBytes(StandardCharsets.UTF_8));
        } catch (JSONException e) {
            throw new IOException("no se pudo guardar la sesión");
        }
        // Guardar una sesión nueva (entrar, o un token renovado) es la prueba de que vale: fuera el «vuelve a entrar».
        sp.edit().putString(K_CAR_TYPE, s.carType).putString(K_EMAIL_MASKED, maskEmail(s.email)).remove(K_RELOGIN)
                .remove(K_REJECT_COUNT).remove(K_REJECT_FIRST).remove(K_REJECT_LAST).apply();
    }

    /**
     * Config en claro: por qué hay que volver a entrar («renovación rechazada (17…)», «sesión guardada ilegible…»), sin
     * tokens ni datos. Mientras esté, no se pide nada a la nube con la sesión guardada (ni se renueva en bucle): se espera
     * a que el usuario vuelva a entrar. La sesión guardada NO se borra (el correo sigue puesto en el formulario).
     */
    private static final String K_RELOGIN = "relogin";

    /** Por qué hay que volver a entrar, o null si la sesión guardada vale (o no hay). */
    String reloginReason() {
        return sp.getString(K_RELOGIN, null);
    }

    void markRelogin(String why) {
        String w = why == null || why.isEmpty() ? "sin motivo" : why;
        sp.edit().putString(K_RELOGIN, w.length() > 200 ? w.substring(0, 200) : w).apply();
    }

    /** Racha de renovaciones rechazadas sin cerrar aún la sesión (SessionRejectPolicy), en claro: solo cuentas y horas. */
    private static final String K_REJECT_COUNT = "reject_count";
    private static final String K_REJECT_FIRST = "reject_first_ms";
    private static final String K_REJECT_LAST = "reject_last_ms";

    SessionRejectPolicy.Run rejectRun() {
        int n = sp.getInt(K_REJECT_COUNT, 0);
        if (n <= 0) return null;
        return new SessionRejectPolicy.Run(n, sp.getLong(K_REJECT_FIRST, 0), sp.getLong(K_REJECT_LAST, 0));
    }

    void saveRejectRun(SessionRejectPolicy.Run r) {
        sp.edit().putInt(K_REJECT_COUNT, r.count).putLong(K_REJECT_FIRST, r.firstMs).putLong(K_REJECT_LAST, r.lastMs).apply();
    }

    /**
     * Puro: lo guardado no se podrá abrir nunca con esta clave (la etiqueta GCM no cuadra: otra clave o el fichero
     * estropeado; o la clave invalidada). Lo demás (el Keystore ocupado o sin arrancar tras una actualización) puede ser
     * pasajero: se reintenta sin dar la sesión por perdida.
     */
    static boolean lostForGood(GeneralSecurityException e) {
        if (e instanceof javax.crypto.BadPaddingException) return true; // también AEADBadTagException
        // Por nombre: la clase es de Android 6 y la variante de GitHub arranca en Android 4.1.
        return "KeyPermanentlyInvalidatedException".equals(e.getClass().getSimpleName());
    }

    /** El historial guardado de la nube, o null. */
    JSONObject history() {
        try {
            byte[] b = readSealed(F_HISTORY);
            return b == null ? null : new JSONObject(new String(b, StandardCharsets.UTF_8));
        } catch (IOException | GeneralSecurityException | JSONException e) {
            return null;
        }
    }

    void saveHistory(JSONObject o) throws IOException, GeneralSecurityException {
        writeSealed(F_HISTORY, o.toString().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * El PIN del coche guardado, o null. Con «Proteger el PIN con huella», lanza {@link PinLockedException} si hay que
     * desbloquear el móvil antes (y es entonces cuando un PIN sin proteger pasa a la clave protegida).
     */
    String pin() throws PinLockedException {
        if (pinBox != null && new File(dir, F_PIN_AUTH).isFile()) {
            try {
                byte[] b = readSealedWith(pinBox, F_PIN_AUTH);
                return b == null ? null : new String(b, StandardCharsets.UTF_8);
            } catch (GeneralSecurityException e) {
                if (userNotAuthenticated(e)) throw new PinLockedException();
                // Clave invalidada (se quitó el bloqueo de pantalla o cambiaron las huellas) o fichero roto.
                L.w("nube Leapmotor: el PIN protegido ya no se puede abrir (" + e.getClass().getSimpleName() + "); hay que volver a escribirlo");
                wipeFile(F_PIN_AUTH);
                return null;
            } catch (IOException e) {
                return null;
            }
        }
        String plain;
        try {
            byte[] b = readSealed(F_PIN);
            plain = b == null ? null : new String(b, StandardCharsets.UTF_8);
        } catch (IOException | GeneralSecurityException e) {
            return null;
        }
        if (plain == null || plain.isEmpty() || !pinUserLock()) return plain;
        try {
            writeSealedWith(pinBox, F_PIN_AUTH, plain.getBytes(StandardCharsets.UTF_8));
            wipeFile(F_PIN);
            L.i("nube Leapmotor: PIN pasado a la clave que pide desbloquear el móvil");
            return plain;
        } catch (GeneralSecurityException e) {
            if (userNotAuthenticated(e)) throw new PinLockedException();
            return plain;
        } catch (IOException e) {
            return plain;
        }
    }

    /** Hay PIN guardado (sin abrirlo: abrirlo puede pedir la huella). */
    boolean hasPin() {
        return new File(dir, F_PIN_AUTH).isFile() || new File(dir, F_PIN).isFile();
    }

    /** ¿Se puede proteger el PIN con huella? (El móvil tiene bloqueo de pantalla.) */
    boolean canLockPin() {
        return pinBox != null;
    }

    /** El ajuste «Proteger el PIN con huella» (apagado de serie). */
    boolean pinUserLock() {
        return pinBox != null && new File(dir, F_PIN_LOCK_ON).isFile();
    }

    /** ¿Usar el PIN pide haber desbloqueado el móvil? */
    boolean pinNeedsUser() {
        return hasPin() && (pinUserLock() || (pinBox != null && new File(dir, F_PIN_AUTH).isFile()));
    }

    /** El PIN sirve sin nadie delante (cerrar al alejarse, batería caliente, carga barata): hay PIN y no está protegido. */
    boolean pinWorksUnattended() {
        return hasPin() && !pinNeedsUser();
    }

    /**
     * Enciende o apaga «Proteger el PIN con huella». Encender solo marca el ajuste (el PIN pasa a la clave protegida al
     * usarlo tras desbloquear); apagar saca el PIN de la clave protegida, así que lanza {@link PinLockedException} si el
     * usuario no desbloqueó el móvil hace poco.
     */
    void setPinUserLock(boolean on) throws IOException, GeneralSecurityException {
        if (on) {
            if (pinBox == null) throw new GeneralSecurityException("sin bloqueo de pantalla");
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("sin carpeta privada");
            File f = new File(dir, F_PIN_LOCK_ON);
            if (!f.isFile() && !f.createNewFile()) throw new IOException("no se pudo guardar el ajuste");
            return;
        }
        if (pinBox != null && new File(dir, F_PIN_AUTH).isFile()) {
            byte[] b;
            try {
                b = readSealedWith(pinBox, F_PIN_AUTH);
            } catch (GeneralSecurityException e) {
                if (userNotAuthenticated(e)) throw new PinLockedException();
                b = null;
            }
            if (b != null) writeSealed(F_PIN, b);
            wipeFile(F_PIN_AUTH);
        }
        //noinspection ResultOfMethodCallIgnored
        new File(dir, F_PIN_LOCK_ON).delete();
    }

    /** Guarda el PIN. Protegido, lanza {@link PinLockedException} si el móvil no se desbloqueó hace poco. */
    void savePin(String pin) throws IOException, GeneralSecurityException {
        if (pinUserLock()) {
            try {
                writeSealedWith(pinBox, F_PIN_AUTH, pin.getBytes(StandardCharsets.UTF_8));
            } catch (GeneralSecurityException e) {
                if (userNotAuthenticated(e)) throw new PinLockedException();
                throw e;
            }
            wipeFile(F_PIN);
            return;
        }
        writeSealed(F_PIN, pin.getBytes(StandardCharsets.UTF_8));
        wipeFile(F_PIN_AUTH);
    }

    void deletePin() {
        wipeFile(F_PIN);
        wipeFile(F_PIN_AUTH);
    }

    private static boolean userNotAuthenticated(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof PinLockedException) return true;
            if (Build.VERSION.SDK_INT >= 23 && t instanceof android.security.keystore.UserNotAuthenticatedException) return true;
        }
        return false;
    }

    private static final String K_DEVICE_ID = "device_id";

    /** El deviceId de la última sesión (sobrevive a «Cerrar sesión»; «borrar datos» lo quita), o null. */
    String lastDeviceId() {
        return sp.getString(K_DEVICE_ID, null);
    }

    void rememberDeviceId(String id) {
        if (id != null && !id.isEmpty() && !id.equals(lastDeviceId())) sp.edit().putString(K_DEVICE_ID, id).apply();
    }

    /** Cerrar sesión: fuera la sesión (y el coche y el correo). El certificado se queda. */
    void deleteSession() {
        wipeFile(F_SESSION);
        wipeFile(F_HISTORY);
        wipeFile(F_PIN);
        wipeFile(F_PIN_AUTH);
        sp.edit().remove(K_CAR_TYPE).remove(K_EMAIL_MASKED).remove(K_RELOGIN)
                .remove(K_REJECT_COUNT).remove(K_REJECT_FIRST).remove(K_REJECT_LAST).apply();
    }

    /** «Cerrar sesión y borrar datos»: todo, incluidos el certificado, los ajustes y la clave del Keystore. */
    void wipeAll() {
        wipeFile(F_IDENTITY);
        wipeFile(F_SESSION);
        wipeFile(F_HISTORY);
        wipeFile(F_PIN);
        wipeFile(F_PIN_AUTH);
        //noinspection ResultOfMethodCallIgnored
        new File(dir, F_PIN_LOCK_ON).delete();
        sp.edit().clear().apply();
        box.destroy();
        if (pinBox != null) pinBox.destroy();
    }

    private byte[] readSealed(String name) throws IOException, GeneralSecurityException {
        return readSealedWith(box, name);
    }

    private byte[] readSealedWith(Box b, String name) throws IOException, GeneralSecurityException {
        File f = new File(dir, name);
        if (!f.isFile()) return null;
        byte[] sealed = readAll(f);
        return b.open(sealed);
    }

    private void writeSealed(String name, byte[] plain) throws IOException, GeneralSecurityException {
        writeSealedWith(box, name, plain);
    }

    private void writeSealedWith(Box b, String name, byte[] plain) throws IOException, GeneralSecurityException {
        byte[] sealed = b.seal(plain);
        java.util.Arrays.fill(plain, (byte) 0);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("sin carpeta privada");
        File tmp = new File(dir, name + ".tmp");
        try (FileOutputStream o = new FileOutputStream(tmp)) {
            o.write(sealed);
            o.getFD().sync();
        }
        File f = new File(dir, name);
        if (!tmp.renameTo(f)) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
            if (!tmp.renameTo(f)) throw new IOException("no se pudo guardar " + name);
        }
    }

    private void wipeFile(String name) {
        File f = new File(dir, name);
        if (!f.isFile()) return;
        // Sobrescribir antes de borrar (lo que se pueda: el cifrado es la protección de verdad).
        try (FileOutputStream o = new FileOutputStream(f)) {
            o.write(new byte[(int) Math.min(f.length(), 1 << 20)]);
        } catch (IOException ignored) {
        }
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }

    private static byte[] readAll(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
            return o.toByteArray();
        }
    }

    /** «c***@c***.es»: para enseñar con qué cuenta se entró (y en el log), sin el correo entero. */
    static String maskEmail(String email) {
        if (email == null) return "";
        String e = email.trim().toLowerCase(Locale.ROOT);
        int at = e.indexOf('@');
        if (at <= 0) return e.isEmpty() ? "" : e.charAt(0) + "***";
        String domain = e.substring(at + 1);
        int dot = domain.lastIndexOf('.');
        String tld = dot > 0 ? domain.substring(dot) : "";
        String host = dot > 0 ? domain.substring(0, dot) : domain;
        return e.charAt(0) + "***@" + (host.isEmpty() ? "" : host.charAt(0) + "***") + tld.toLowerCase(Locale.ROOT);
    }

    // ------------------------------------------------------------------ Android Keystore

    /**
     * AES-256-GCM con una clave del Android Keystore. Sin autenticación del usuario: el sondeo funciona con el móvil
     * bloqueado en el coche. Formato: largo del IV (1 byte), el IV (12) y el texto cifrado con su etiqueta (16).
     */
    static final class KeystoreBox implements Box {
        private static final String ALIAS_CLOUD = "hql_carcloud_v1";
        /** La del PIN protegido: solo sirve si el usuario desbloqueó el móvil hace poco. */
        static final String ALIAS_PIN = "hql_carcloud_pin_v1";
        private static final String KS = "AndroidKeyStore";
        /** Cada uso con su clave (la nube y Home Assistant): borrar una no estropea la otra. */
        private final String ALIAS;
        private final boolean userAuth;

        KeystoreBox() {
            this(ALIAS_CLOUD);
        }

        KeystoreBox(String alias) {
            this(alias, false);
        }

        KeystoreBox(String alias, boolean userAuth) {
            this.ALIAS = alias;
            this.userAuth = userAuth;
        }

        private SecretKey key() throws GeneralSecurityException {
            try {
                KeyStore ks = KeyStore.getInstance(KS);
                ks.load(null);
                KeyStore.Entry e = ks.getEntry(ALIAS, null);
                if (e instanceof KeyStore.SecretKeyEntry) return ((KeyStore.SecretKeyEntry) e).getSecretKey();
                KeyGenerator g = KeyGenerator.getInstance("AES", KS);
                android.security.keystore.KeyGenParameterSpec.Builder b = new android.security.keystore.KeyGenParameterSpec.Builder(ALIAS,
                        android.security.keystore.KeyProperties.PURPOSE_ENCRYPT | android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .setRandomizedEncryptionRequired(true);
                if (userAuth) {
                    b.setUserAuthenticationRequired(true);
                    if (Build.VERSION.SDK_INT >= 30) {
                        b.setUserAuthenticationParameters(PinLockedException.VALID_SECONDS,
                                android.security.keystore.KeyProperties.AUTH_BIOMETRIC_STRONG
                                        | android.security.keystore.KeyProperties.AUTH_DEVICE_CREDENTIAL);
                    } else {
                        //noinspection deprecation
                        b.setUserAuthenticationValidityDurationSeconds(PinLockedException.VALID_SECONDS);
                    }
                }
                g.init(b.build());
                return g.generateKey();
            } catch (IOException e) {
                throw new GeneralSecurityException("Keystore: " + e.getClass().getSimpleName());
            }
        }

        @Override
        public byte[] seal(byte[] plain) throws GeneralSecurityException {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, key());
            byte[] iv = c.getIV();
            byte[] ct = c.doFinal(plain);
            byte[] out = new byte[1 + iv.length + ct.length];
            out[0] = (byte) iv.length;
            System.arraycopy(iv, 0, out, 1, iv.length);
            System.arraycopy(ct, 0, out, 1 + iv.length, ct.length);
            return out;
        }

        @Override
        public byte[] open(byte[] sealed) throws GeneralSecurityException {
            // Un fichero estropeado no se arregla reintentando (CarCloudStore.lostForGood).
            if (sealed.length < 1 + 12 + 16) throw new javax.crypto.BadPaddingException("datos cifrados cortos");
            int ivLen = sealed[0] & 0xFF;
            if (ivLen < 12 || ivLen > 16 || sealed.length < 1 + ivLen + 16) throw new javax.crypto.BadPaddingException("formato");
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, sealed, 1, ivLen));
            return c.doFinal(sealed, 1 + ivLen, sealed.length - 1 - ivLen);
        }

        @Override
        public void destroy() {
            try {
                KeyStore ks = KeyStore.getInstance(KS);
                ks.load(null);
                ks.deleteEntry(ALIAS);
            } catch (Exception e) {
                L.w("nube Leapmotor: no se pudo borrar la clave del Keystore: " + e.getClass().getSimpleName());
            }
        }
    }
}
