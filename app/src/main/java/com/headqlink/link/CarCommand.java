package com.headqlink.link;

import com.andrerinas.openheadunit.R;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Una orden al coche por la nube de Leapmotor (widget «Coche» y voz): cerrar, abrir, maletero, clima, desempañar,
 * apagar el clima, localizar, desbloquear el cable de carga y ventanillas (#168). Los cmdId y cuerpos son los documentados por
 * leapmotor-api (markoceri, AGPL-3.0, docs/api.md «Remote Commands»); el del cable, por leapmotor-ha (kerniger, MIT).
 * Abrir el coche, el maletero, las ventanillas y soltar el cable piden confirmación (por si la voz entiende mal).
 *
 * Calentar la batería (BATTERY_HEAT_ON/OFF, orden 160 de leapmotor-mate y leapmotor-ha) no sale del widget ni de la voz:
 * la manda sola «Batería caliente para el cargador» (BatteryHeat) antes de una parada de carga rápida.
 */
final class CarCommand {
    enum Kind { LOCK, UNLOCK, TRUNK_OPEN, TRUNK_CLOSE, CLIMATE_ON, CLIMATE_OFF, DEFROST, FIND, CABLE_UNLOCK, BATTERY_HEAT_ON,
        BATTERY_HEAT_OFF, WINDOWS_OPEN, WINDOWS_CLOSE }

    /** Clima: automático (el coche decide), frío o calefacción. */
    enum Mode { AUTO, COLD, HEAT }

    static final int TEMP_MIN = 18;
    static final int TEMP_MAX = 32;
    static final int TEMP_DEFAULT = 22;

    final Kind kind;
    /** Clima: la temperatura pedida (°C). */
    final int tempC;
    /** Clima: el modo. */
    final Mode mode;
    /** Ventanillas: cuánto se abren (%): del todo 100, a la mitad 50, un poco 20 (#168). */
    final int openPct;
    /** Clima: el ventilador al máximo («clima al massimo», #229). */
    final boolean maxFan;
    /** Clima: el aire de dentro (recirculación, #229). */
    final boolean recirculate;

    CarCommand(Kind kind) {
        this(kind, TEMP_DEFAULT, Mode.AUTO);
    }

    CarCommand(Kind kind, int tempC) {
        this(kind, tempC, Mode.AUTO);
    }

    CarCommand(Kind kind, int tempC, Mode mode) {
        this(kind, tempC, mode, 100);
    }

    private CarCommand(Kind kind, int tempC, Mode mode, int openPct) {
        this(kind, tempC, mode, openPct, false, false);
    }

    private CarCommand(Kind kind, int tempC, Mode mode, int openPct, boolean maxFan, boolean recirculate) {
        this.maxFan = maxFan;
        this.recirculate = recirculate;
        this.kind = kind;
        this.tempC = Math.max(TEMP_MIN, Math.min(TEMP_MAX, tempC));
        this.mode = mode == null ? Mode.AUTO : mode;
        this.openPct = Math.max(0, Math.min(100, openPct));
    }

    /** El clima con el ventilador al máximo o el aire de dentro. Hacia dónde sale no se puede: la nube solo admite «all». */
    static CarCommand climateOn(int tempC, Mode mode, boolean maxFan, boolean recirculate) {
        return new CarCommand(Kind.CLIMATE_ON, tempC, mode, 100, maxFan, recirculate);
    }

    /** Abrir las ventanillas un pct % (100 del todo, 50 a la mitad, 20 un poco). */
    static CarCommand windowsOpen(int pct) {
        return new CarCommand(Kind.WINDOWS_OPEN, TEMP_DEFAULT, Mode.AUTO, pct);
    }

    /**
     * Modelos cuyas ventanillas leen 0-10 y solo mueven el cristal con 2, 5 o 10 (B10 y C10: «5» abre la mitad, «50» o
     * «100» no hacen nada; #142, un C10 REEV se abrió del todo con «10»). Solo el T03 lee %. Igual que en Companion.
     */
    static boolean tenStepWindows(String carType) {
        return !CarCloudStore.isT03(carType);
    }

    /** El valor para abrir un pct %: el escalón que mueve el cristal (2/5/10), o el % en un T03. */
    static String windowValue(String carType, int pct) {
        if (!tenStepWindows(carType)) return Integer.toString(pct);
        return pct <= 30 ? "2" : pct <= 70 ? "5" : "10";
    }

    /** Lo que se abre pide un toque de confirmación. */
    boolean needsConfirm() {
        return kind == Kind.UNLOCK || kind == Kind.TRUNK_OPEN || kind == Kind.CABLE_UNLOCK || kind == Kind.WINDOWS_OPEN;
    }

    String cmdId() {
        switch (kind) {
            case LOCK:
            case UNLOCK:
                return LeapApi.CMD_LOCK;
            case TRUNK_OPEN:
            case TRUNK_CLOSE:
                return LeapApi.CMD_TRUNK;
            case FIND:
                return LeapApi.CMD_FIND;
            case CABLE_UNLOCK:
                return LeapApi.CMD_CHARGE_CABLE;
            case BATTERY_HEAT_ON:
            case BATTERY_HEAT_OFF:
                return LeapApi.CMD_BATTERY_HEAT;
            case WINDOWS_OPEN:
            case WINDOWS_CLOSE:
                return LeapApi.CMD_WINDOWS;
            default:
                return LeapApi.CMD_CLIMATE;
        }
    }

    /**
     * El cuerpo de la orden. El clima, en el modo elegido: frío o calefacción, manuales; automático, operate «auto» (el
     * coche decide) con el modo según el interior (interiorC; NaN sin dato: frío). El apagado depende del modelo (el T03
     * quiere el cuerpo entero).
     */
    String content(String carType, double interiorC) {
        switch (kind) {
            case LOCK:
                return "{\"value\":\"lock\"}";
            case UNLOCK:
                return "{\"value\":\"unlock\"}";
            case TRUNK_OPEN:
            case FIND:
                return "{\"value\":\"true\"}";
            case TRUNK_CLOSE:
                return "{\"value\":\"false\"}";
            case CABLE_UNLOCK:
                return "{\"operation\":\"unlock\"}";
            case BATTERY_HEAT_ON:
                return "{\"value\":\"ptcon\"}";
            case BATTERY_HEAT_OFF:
                return "{\"value\":\"ptcoff\"}";
            case WINDOWS_OPEN:
                return "{\"value\":\"" + windowValue(carType, openPct) + "\"}";
            case WINDOWS_CLOSE:
                return "{\"value\":\"0\"}";
            case DEFROST:
                return climate("in", "hot", 32, 7, 1);
            case CLIMATE_OFF:
                return CarCloudStore.isT03(carType)
                        ? "{\"circle\":\"out\",\"mode\":\"wind\",\"operate\":\"off\",\"position\":\"all\",\"temperature\":\"26\",\"windlevel\":\"3\",\"wshld\":\"0\"}"
                        : "{\"operate\":\"off\"}";
            default:
                String circle = recirculate ? "in" : "out";
                int wind = maxFan ? 7 : 4;
                switch (mode) {
                    case COLD:
                        return climate(circle, "cold", "manual", tempC, wind, 0);
                    case HEAT:
                        return climate(circle, "hot", "manual", tempC, wind, 0);
                    default:
                        boolean hot = !Double.isNaN(interiorC) && interiorC < tempC;
                        // En «auto» el ventilador lo decide el coche: para tenerlo al máximo, manual.
                        return maxFan ? climate(circle, hot ? "hot" : "cold", "manual", tempC, wind, 0)
                                : climate(circle, hot ? "hot" : "cold", "auto", tempC, 3, 0);
                }
        }
    }

    private static String climate(String circle, String mode, int temp, int wind, int wshld) {
        return climate(circle, mode, "manual", temp, wind, wshld);
    }

    private static String climate(String circle, String mode, String operate, int temp, int wind, int wshld) {
        return String.format(Locale.ROOT, "{\"circle\":\"%s\",\"mode\":\"%s\",\"operate\":\"%s\",\"position\":\"all\","
                + "\"temperature\":\"%d\",\"windlevel\":\"%d\",\"wshld\":\"%d\"}", circle, mode, operate, temp, wind, wshld);
    }

    /** Lo que se hace, para la pantalla («Abrir el maletero», «Clima a 21 °C»). */
    String label() {
        switch (kind) {
            case LOCK:
                return Str.get(R.string.hql_cc_lock);
            case UNLOCK:
                return Str.get(R.string.hql_cc_unlock);
            case TRUNK_OPEN:
                return Str.get(R.string.hql_cc_trunk_open);
            case TRUNK_CLOSE:
                return Str.get(R.string.hql_cc_trunk_close);
            case CLIMATE_OFF:
                return Str.get(R.string.hql_cc_climate_off);
            case DEFROST:
                return Str.get(R.string.hql_cc_defrost);
            case FIND:
                return Str.get(R.string.hql_cc_find);
            case CABLE_UNLOCK:
                return Str.get(R.string.hql_cc_cable_unlock);
            case BATTERY_HEAT_ON:
                return Str.get(R.string.hql_cc_battery_heat_on);
            case BATTERY_HEAT_OFF:
                return Str.get(R.string.hql_cc_battery_heat_off);
            case WINDOWS_OPEN:
                return Str.get(openPct >= 100 ? R.string.hql_cc_windows_open
                        : openPct >= 50 ? R.string.hql_cc_windows_half : R.string.hql_cc_windows_vent);
            case WINDOWS_CLOSE:
                return Str.get(R.string.hql_cc_windows_close);
            default:
                return Str.get(mode == Mode.COLD ? R.string.hql_cc_climate_cold : mode == Mode.HEAT ? R.string.hql_cc_climate_heat
                        : R.string.hql_cc_climate_on, tempC)
                        + (maxFan ? " · " + Str.get(R.string.hql_cc_max_fan) : "")
                        + (recirculate ? " · " + Str.get(R.string.hql_cc_recirculate) : "");
        }
    }

    /** Para el log (sin traducir). */
    @Override
    public String toString() {
        if (kind == Kind.WINDOWS_OPEN) return "WINDOWS_OPEN " + openPct + " %";
        return kind == Kind.CLIMATE_ON ? "CLIMATE_ON " + mode + " " + tempC + " °C"
                + (maxFan ? " max" : "") + (recirculate ? " recirc" : "") : kind.name();
    }

    /** Los botones del widget (extra de CarControlActivity), o null. */
    static CarCommand fromButton(String name) {
        if (name == null) return null;
        switch (name) {
            case "lock":
                return new CarCommand(Kind.LOCK);
            case "unlock":
                return new CarCommand(Kind.UNLOCK);
            case "trunk":
                return new CarCommand(Kind.TRUNK_OPEN);
            case "climate":
                return new CarCommand(Kind.CLIMATE_ON);
            case "find":
                return new CarCommand(Kind.FIND);
            case "cable":
                return new CarCommand(Kind.CABLE_UNLOCK);
            default:
                return null;
        }
    }

    private static final Pattern NUMBER = Pattern.compile("\\b(\\d{2})\\b");

    /** Puro: como parse(spoken, defTemp, defMode), con 22 °C y automático si no se dicen. */
    static CarCommand parse(String spoken) {
        return parse(spoken, TEMP_DEFAULT, Mode.AUTO);
    }

    /** «clima automático», «Klima auf Automatik», «clima in auto»… pero no «apri l'auto» ni «öffne das Auto». */
    private static final Pattern AUTO_MODE = Pattern.compile(
            " automati| (clima|aire|aria|klima|climate|air|ac|ar) (en |in |a |auf |em |no |on |to )?auto ");

    /**
     * Puro: la orden de una frase dicha («cierra el coche», «abre el maletero», «pon el clima a 21», «frío a 20»,
     * «calefacción», «clima automático», «desempaña», «apaga el aire», «dónde está el coche»), o null si no se entiende.
     * Sin temperatura o sin modo dichos, los de la última vez (defTemp, defMode).
     * En castellano, inglés, italiano, alemán y portugués. «Auto» a secas es el coche (it, de, pt), no el clima
     * automático: «apri l'auto» encendía el clima (#151).
     */
    static CarCommand parse(String spoken, int defTemp, Mode defMode) {
        if (spoken == null) return null;
        String t = Normalizer.normalize(spoken.toLowerCase(Locale.ROOT).replace("ß", "ss"), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        t = " " + t.replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim() + " ";
        boolean close = has(t, " cierra", " cerrar", " cierre", " bloquea", " close", " lock ",
                " chiudi", " chiudere", " blocca",
                " schliess", " abschliess", " zuschliess", " verriegel", " sperr", " zusperr", " absperr",
                " fecha o", " fecha a", " fechar", " feche", " tranca", " bloqueia");
        boolean open = has(t, " abre", " abrir", " desbloquea", " unlock", " open",
                " apri", " aprire", " sblocca",
                " offne", " oeffne", " offnen", " oeffnen", " aufschliess", " entriegel", " entsperr", " aufsperr",
                " destranca", " desbloqueia");
        // #151: la voz de Google oye a menudo «chiedi l'auto» por «chiudi l'auto».
        if (!close && has(t, " chiedi") && has(t, " auto ", " macchina", " vettura", " portiere", " porte ")) close = true;
        // Verbos separables del alemán: «schließ das Auto auf» abre, «mach den Kofferraum zu» cierra.
        if (has(t, " auf ") && has(t, " schliess", " sperr", " mach", " riegel")) {
            close = false;
            open = true;
        } else if (has(t, " zu ") && has(t, " mach", " schliess", " sperr")) {
            close = true;
        }
        boolean off = has(t, " apaga", " apagar", " quita", " para el", " parar", " desconecta", " off ", " stop ",
                " spegni", " spegnere", " ferma ", " disattiva",
                " aus ", " ausschalt", " abschalt", " ausmach", " stopp",
                " desliga", " desligar", " para o");
        if (has(t, " cable", " conector", " manguera", " charging plug", " charge plug",
                " cavo", " connettore", " spina", " kabel", " ladekabel", " stecker", " ladestecker", " cabo ", " ficha")
                && has(t, " desbloque", " suelta", " soltar", " libera", " quita", " unlock", " release",
                " sblocca", " rilascia", " stacca", " entriegel", " freigeb", " entsperr", " losen", " solta", " liberta")) {
            return new CarCommand(Kind.CABLE_UNLOCK);
        }
        // #168: las ventanillas, del todo, a la mitad o un poco («ventila»).
        if (has(t, " ventanill", " ventana", " cristal", " window", " finestrin", " finestr", " fenster", " vidro",
                " vidros", " janela")) {
            boolean up = has(t, " sube", " subir", " roll up", " raise", " alza", " solleva", " hoch", " sobe", " subir");
            boolean down = has(t, " baja", " bajar", " roll down", " lower", " abbassa", " runter", " baixa", " baixar");
            if (close || (up && !down)) return new CarCommand(Kind.WINDOWS_CLOSE);
            if (down) open = true;
            boolean vent = has(t, " ventila", " un poco", " poquito", " a bit", " a little", " crack", " vent ",
                    " un po", " arieggia", " spiraglio", " etwas", " bisschen", " spalt", " luften", " lueften",
                    " um pouco", " pouco", " areja");
            boolean half = has(t, " mitad", " medio", " half", " meta", " mezz", " halb", " meio", " metade");
            if (open || vent || half) return windowsOpen(vent ? 20 : half ? 50 : 100);
        }
        if (has(t, " maleter", " porton", " trunk", " boot ", " tailgate",
                " bagagliaio", " baule", " portellone", " kofferraum", " heckklappe", " porta malas", " bagageira")) {
            return new CarCommand(close ? Kind.TRUNK_CLOSE : Kind.TRUNK_OPEN);
        }
        if (has(t, " desempan", " desempen", " luna", " parabrisas", " defrost", " windshield",
                " sbrina", " parabrezza", " disappann", " enteis", " entfrost", " windschutzscheibe", " frontscheibe",
                " desembac", " para brisas")) {
            return off ? new CarCommand(Kind.CLIMATE_OFF) : new CarCommand(Kind.DEFROST);
        }
        // «clima sul vetro» es la luna; «apri il vetro», una ventanilla, no.
        if (!open && !close && !off && has(t, " clima", " aria ") && has(t, " vetro", " vetri")) return new CarCommand(Kind.DEFROST);
        boolean warm = has(t, " calienta", " calentar", " calefac", " calor", " warm", " heat",
                " riscalda", " scalda", " caldo", " heiz", " waerm", " aquec", " quente");
        boolean cool = has(t, " enfria", " enfriar", " refresca", " frio", " fresco", " cool", " cold",
                " raffredda", " rinfresca", " freddo", " kuhl", " kuehl", " kalt", " arrefec", " esfria");
        boolean auto = AUTO_MODE.matcher(t).find();
        // #229: el aire de dentro, solo o con lo demás («clima al massimo con ricircolo»).
        boolean recirc = has(t, " recircul", " recirc", " ricircol", " circolazione interna", " umluft");
        if (recirc && off && !has(t, " clima", " klima", " climate")) {
            return climateOn(defTemp, defMode, false, false); // «quita la recirculación»: el clima sigue, con aire de fuera
        }
        if (warm || cool || auto || recirc || has(t, " clima", " aire", " temperatura", " grados", " climate", " air ", " ac ",
                " aria ", " gradi", " klima", " luftung", " lueftung", " grad ", " temperatur", " ar ", " graus")) {
            if (off || close) return new CarCommand(Kind.CLIMATE_OFF);
            Matcher m = NUMBER.matcher(t);
            Mode mode = warm ? Mode.HEAT : cool ? Mode.COLD : auto ? Mode.AUTO : defMode;
            boolean max = has(t, " maxim", " a tope", " al massimo", " massima", " max ", " full ", " voll ", " volle ");
            // Al máximo sin decir grados: frío o calor del todo si se pide uno de los dos; si no, la temperatura de siempre.
            int temp = m.find() ? Integer.parseInt(m.group(1)) : !max ? defTemp : warm ? TEMP_MAX : cool ? TEMP_MIN : defTemp;
            return climateOn(temp, mode, max, recirc);
        }
        if (has(t, " localiza", " donde esta", " encuentra", " busca", " pita", " pite", " pitar", " claxon", " bocina", " find", " where ",
                " trova", " dove ", " dov e ", " suona", " clacson", " finde", " wo ist", " wo steht", " hupe",
                " onde esta", " encontra", " procura", " buzina")) {
            return new CarCommand(Kind.FIND);
        }
        if (close) return new CarCommand(Kind.LOCK);
        if (open) return new CarCommand(Kind.UNLOCK);
        return null;
    }

    private static boolean has(String t, String... words) {
        for (String w : words) if (t.contains(w)) return true;
        return false;
    }
}
