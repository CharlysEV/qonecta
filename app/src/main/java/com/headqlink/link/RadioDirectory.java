package com.headqlink.link;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** El directorio abierto radio-browser.info: qué se le pide y cómo se lee lo que contesta (RadioScreen). Todo puro. */
final class RadioDirectory {
    /** Como mucho, por cada pregunta. */
    static final int LIMIT = 150;
    /** Con menos letras encajaría medio directorio. */
    static final int MIN_QUERY = 2;

    private RadioDirectory() {
    }

    /** Las más escuchadas del país cc. */
    static String popularPath(String cc) throws UnsupportedEncodingException {
        return "/json/stations/search?countrycode=" + enc(cc) + tail();
    }

    /** Las que llevan q en el nombre: las del país cc o, con cc vacío, las de todo el mundo. */
    static String searchPath(String q, String cc) throws UnsupportedEncodingException {
        return "/json/stations/search?name=" + enc(q.trim()) + (cc.isEmpty() ? "" : "&countrycode=" + enc(cc)) + tail();
    }

    private static String tail() {
        return "&order=clickcount&reverse=true&hidebroken=true&limit=" + LIMIT;
    }

    private static String enc(String s) throws UnsupportedEncodingException {
        return URLEncoder.encode(s, "UTF-8");
    }

    /** Lo escrito da para preguntar al directorio. */
    static boolean searchable(String q) {
        return q != null && q.trim().length() >= MIN_QUERY;
    }

    /** Las emisoras de una respuesta; sin nombre o sin dirección, fuera. */
    static List<RadioPlayer.Station> parse(String json) throws JSONException {
        JSONArray a = new JSONArray(json);
        List<RadioPlayer.Station> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            RadioPlayer.Station s = new RadioPlayer.Station();
            s.name = o.optString("name").trim();
            s.url = o.optString("url_resolved").trim();
            if (s.url.isEmpty()) s.url = o.optString("url").trim();
            s.logo = o.optString("favicon");
            s.group = o.optString("tags");
            if (!s.name.isEmpty() && !s.url.isEmpty()) out.add(s);
        }
        return out;
    }

    /** Las de first y, detrás, las de more que no estén ya (por dirección). */
    static List<RadioPlayer.Station> merge(List<RadioPlayer.Station> first, List<RadioPlayer.Station> more) {
        Set<String> urls = new HashSet<>();
        List<RadioPlayer.Station> out = new ArrayList<>();
        for (RadioPlayer.Station s : first) {
            if (urls.add(s.url)) out.add(s);
        }
        for (RadioPlayer.Station s : more) {
            if (urls.add(s.url)) out.add(s);
        }
        return out;
    }
}
