package com.headqlink.link;

/**
 * La contraseña tal como la manda la app oficial de Leapmotor, que la retoca antes de enviarla: quita los espacios de
 * los bordes y su campo solo guarda los 16 primeros caracteres (lo pegado de más se corta sin avisar; los puntos lo
 * tapan). Una contraseña válida tiene de 8 a 16 caracteres, así que mandar más nunca puede valer. Sin esto, una
 * contraseña que entra en la app oficial sale aquí «Incorrect account or password» (302010108). Reglas averiguadas en
 * leapmotor-mate (ProtossBlaster, AGPL-3.0), incidencia 482 y versión 4.31.0.
 */
final class LeapPassword {
    static final int MAX_LEN = 16;
    /** Los signos que admite la app oficial, además de letras y cifras ASCII. */
    static final String SYMBOLS = "@$!%*?&_-";

    private LeapPassword() {}

    /** Lo que mandaría la app oficial con lo tecleado. */
    static String asTheAppSends(String typed) {
        if (typed == null) return "";
        String p = typed.trim();
        return p.length() > MAX_LEN ? p.substring(0, MAX_LEN) : p;
    }

    /** Para el log tras un rechazo, sin nada de la contraseña: su forma (largo, bordes y si lleva signos que la app no admite). */
    static String shape(String typed) {
        if (typed == null) return "sin contraseña";
        String t = typed.trim();
        boolean odd = false;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            boolean ok = (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || SYMBOLS.indexOf(c) >= 0;
            if (!ok) odd = true;
        }
        return "contraseña de " + t.length() + " caracteres"
                + (t.length() > MAX_LEN ? " (se mandan los " + MAX_LEN + " primeros, como la app oficial)" : "")
                + (t.length() != typed.length() ? ", con espacios en los bordes (se quitan)" : "")
                + (odd ? ", con signos que la app oficial no admite" : "");
    }
}
