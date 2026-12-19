package com.headqlink.link;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Servidores IPTV estilo «Xtream Codes»: muchos bloquean la lista M3U (get.php contesta 403) pero dejan entrar a los
 * reproductores por su API JSON (player_api.php). Si la lista falla, se pide a la API la cuenta, las categorías y los
 * canales en directo, y se monta con ellos la misma lista M3U (cada canal en servidor/live/usuario/clave/id.m3u8 y, de
 * reserva, .ts). Nunca se escribe en el log una URL de aquí: llevan la contraseña.
 */
final class XtreamApi {
    /** Muchos proveedores solo contestan a reproductores conocidos: la lista y los canales se piden como VLC. */
    static final String PLAYER_UA = "VLC/3.0.20 LibVLC/3.0.20";
    static final int CONNECT_TIMEOUT_MS = 20_000;
    /** Los paneles montan las listas grandes al pedirlas: decenas de segundos hasta el primer byte es normal. */
    static final int READ_TIMEOUT_MS = 60_000;
    private static final int MAX_REDIRECTS = 6;
    private static final int MAX_SMALL = 4 << 20;
    static final int MAX_CHANNELS = 20_000;

    private XtreamApi() {
    }

    /** Una cuenta: el servidor (con su carpeta), el usuario y la contraseña. */
    static final class Account {
        final String base;
        final String user;
        final String pass;

        Account(String base, String user, String pass) {
            this.base = base;
            this.user = user;
            this.pass = pass;
        }

        String api(String action) {
            return base + "/player_api.php?username=" + enc(user) + "&password=" + enc(pass)
                    + (action != null ? "&action=" + action : "");
        }

        String liveUrl(String id, String ext) {
            return base + "/live/" + seg(user) + "/" + seg(pass) + "/" + id + "." + ext;
        }
    }

    /** Puro: una URL get.php o player_api.php con username y password, como cuenta; otra cosa, null. */
    static Account parse(String url) {
        if (url == null) return null;
        URI u;
        try {
            u = new URI(url.trim());
        } catch (Exception e) {
            return null;
        }
        String scheme = u.getScheme() == null ? "" : u.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) return null;
        String authority = u.getRawAuthority();
        if (authority == null || authority.isEmpty()) return null;
        String path = u.getRawPath() == null ? "" : u.getRawPath();
        String lower = path.toLowerCase(Locale.ROOT);
        String dir;
        if (lower.endsWith("/get.php")) dir = path.substring(0, path.length() - "get.php".length());
        else if (lower.endsWith("/player_api.php")) dir = path.substring(0, path.length() - "player_api.php".length());
        else return null;
        while (dir.endsWith("/")) dir = dir.substring(0, dir.length() - 1);
        if (u.getRawQuery() == null) return null;
        Map<String, String> q = query(u.getRawQuery());
        String user = q.get("username");
        String pass = q.get("password");
        if (user == null || user.isEmpty() || pass == null) return null;
        return new Account(scheme + "://" + authority + dir, user, pass);
    }

    private static Map<String, String> query(String raw) {
        Map<String, String> out = new HashMap<>();
        for (String p : raw.split("&")) {
            if (p.isEmpty()) continue;
            int eq = p.indexOf('=');
            String k = dec(eq >= 0 ? p.substring(0, eq) : p).toLowerCase(Locale.ROOT);
            String v = eq >= 0 ? dec(p.substring(eq + 1)) : "";
            if (!out.containsKey(k)) out.put(k, v);
        }
        return out;
    }

    private static String dec(String s) {
        try {
            return URLDecoder.decode(s, "UTF-8");
        } catch (Exception e) {
            return s;
        }
    }

    private static String enc(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return s;
        }
    }

    /** Un trozo de ruta: como enc pero con los espacios en %20, nunca «+». */
    private static String seg(String s) {
        return enc(s).replace("+", "%20");
    }

    /**
     * Puro: lo que dice player_api.php de la cuenta: null si vale (auth = 1 y status Active o ninguno); si no, las
     * palabras del servidor («Expired», «Banned», «auth 0»…), para que se vea que es la cuenta.
     */
    static String refusal(String json) {
        try {
            JSONObject ui = new JSONObject(json.trim()).optJSONObject("user_info");
            if (ui == null) return "auth";
            Object a = ui.opt("auth");
            String auth = a == null ? "" : String.valueOf(a).trim();
            String status = ui.optString("status", "").trim();
            boolean active = status.isEmpty() || status.equalsIgnoreCase("Active");
            if (auth.equals("1") && active) return null;
            if (!active) return status.length() > 40 ? status.substring(0, 40) : status;
            return ("auth " + auth).trim();
        } catch (Exception e) {
            return "auth";
        }
    }

    /** Puro: category_id → category_name de get_live_categories. */
    static Map<String, String> categories(String json) {
        Map<String, String> out = new HashMap<>();
        try {
            JSONArray arr = new JSONArray(json.trim());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Object id = o.opt("category_id");
                String name = o.optString("category_name", "").trim();
                if (id != null && !name.isEmpty()) out.put(String.valueOf(id).trim(), name);
            }
        } catch (Exception ignored) {
            // Sin categorías: los canales van todos juntos.
        }
        return out;
    }

    /**
     * get_live_streams, leído según llega (listas de miles de canales), escrito como lista M3U: cada canal con su
     * enlace .m3u8 y, repetido con el mismo nombre, el .ts (la pantalla de TV junta los repetidos como reserva).
     */
    static String toM3u(Reader reader, Account acc, Map<String, String> cats, int max) throws IOException {
        StringBuilder out = new StringBuilder("#EXTM3U\n");
        int count = 0;
        android.util.JsonReader jr = new android.util.JsonReader(reader);
        try {
            jr.setLenient(true);
            if (jr.peek() != android.util.JsonToken.BEGIN_ARRAY) return out.toString();
            jr.beginArray();
            while (jr.hasNext() && count < max) {
                if (jr.peek() != android.util.JsonToken.BEGIN_OBJECT) {
                    jr.skipValue();
                    continue;
                }
                String name = "", id = "", icon = "", cat = "", type = "";
                jr.beginObject();
                while (jr.hasNext()) {
                    String key = jr.nextName();
                    if (jr.peek() == android.util.JsonToken.NULL) {
                        jr.nextNull();
                        continue;
                    }
                    switch (key) {
                        case "name": name = scalar(jr); break;
                        case "stream_id": id = scalar(jr); break;
                        case "stream_icon": icon = scalar(jr); break;
                        case "category_id": cat = scalar(jr); break;
                        case "stream_type": type = scalar(jr); break;
                        default: jr.skipValue();
                    }
                }
                jr.endObject();
                id = id.trim();
                if (id.isEmpty() || !safeId(id)) continue;
                if (!type.trim().isEmpty() && !type.equalsIgnoreCase("live") && !type.equalsIgnoreCase("created_live")) continue;
                String title = clean(name.trim().isEmpty() ? "Canal " + id : name.trim());
                String group = cats.get(cat.trim());
                String attrs = (icon.trim().isEmpty() ? "" : " tvg-logo=\"" + attr(icon.trim()) + "\"")
                        + " group-title=\"" + attr(group != null ? group : "TV") + "\"";
                out.append("#EXTINF:-1").append(attrs).append(',').append(title).append('\n')
                        .append(acc.liveUrl(id, "m3u8")).append('\n');
                out.append("#EXTINF:-1").append(attrs).append(',').append(title).append('\n')
                        .append(acc.liveUrl(id, "ts")).append('\n');
                count++;
            }
        } finally {
            jr.close();
        }
        return out.toString();
    }

    private static boolean safeId(String id) {
        for (int i = 0; i < id.length(); i++) {
            char ch = id.charAt(i);
            if (!Character.isLetterOrDigit(ch) && ch != '-' && ch != '_') return false;
        }
        return true;
    }

    private static String clean(String s) {
        return s.replace('\n', ' ').replace('\r', ' ');
    }

    private static String attr(String s) {
        return clean(s).replace('"', '\'');
    }

    private static String scalar(android.util.JsonReader jr) throws IOException {
        switch (jr.peek()) {
            case STRING:
            case NUMBER:
                return jr.nextString();
            case BOOLEAN:
                return String.valueOf(jr.nextBoolean());
            default:
                jr.skipValue();
                return "";
        }
    }

    /** Por qué falló, sin la URL: «HTTP 403», «SocketTimeoutException»…; account: el servidor rechaza la cuenta en sí. */
    static final class Failure extends IOException {
        final boolean account;

        Failure(String reason, boolean account) {
            super(reason);
            this.account = account;
        }
    }

    /** Lo abierto: la conexión (para cerrarla) y lo que llega, ya sin gzip. */
    static final class Opened {
        final HttpURLConnection conn;
        final InputStream in;

        Opened(HttpURLConnection conn, InputStream in) {
            this.conn = conn;
            this.in = in;
        }
    }

    /**
     * Abre url como un reproductor (VLC, esperas largas) y sigue las redirecciones a mano, también de http a https, que
     * HttpURLConnection no hace solo. Failure con el código HTTP si no es 2xx.
     */
    static Opened open(String url) throws IOException {
        String current = url;
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            HttpURLConnection con = (HttpURLConnection) new URL(current).openConnection();
            con.setInstanceFollowRedirects(false);
            con.setConnectTimeout(CONNECT_TIMEOUT_MS);
            con.setReadTimeout(READ_TIMEOUT_MS);
            con.setRequestProperty("User-Agent", PLAYER_UA);
            con.setRequestProperty("Accept", "*/*");
            con.setRequestProperty("Accept-Encoding", "gzip");
            int code;
            try {
                code = con.getResponseCode();
            } catch (IOException e) {
                con.disconnect();
                throw new Failure(e.getClass().getSimpleName(), false);
            }
            if (code >= 300 && code < 400) {
                String to = con.getHeaderField("Location");
                con.disconnect();
                if (to == null || to.isEmpty()) throw new Failure("HTTP " + code, false);
                current = new URL(new URL(current), to).toString();
                continue;
            }
            if (code < 200 || code > 299) {
                con.disconnect();
                throw new Failure("HTTP " + code, false);
            }
            InputStream in = con.getInputStream();
            if ("gzip".equalsIgnoreCase(con.getContentEncoding())) in = new GZIPInputStream(in);
            return new Opened(con, in);
        }
        throw new Failure("HTTP 3xx", false);
    }

    private static String small(String url) throws IOException {
        Opened o = open(url);
        try (InputStream in = o.in) {
            return new String(M3uSource.readUpTo(in, MAX_SMALL), StandardCharsets.UTF_8);
        } catch (Failure f) {
            throw f;
        } catch (IOException e) {
            throw new Failure(e.getClass().getSimpleName(), false);
        } finally {
            o.conn.disconnect();
        }
    }

    /** Toda la lista de canales en directo por la API, como M3U: primero la cuenta (si está cerrada, dice por qué). */
    static String liveM3u(Account acc) throws IOException {
        String why = refusal(small(acc.api(null)));
        if (why != null) throw new Failure(why, true);
        Map<String, String> cats;
        try {
            cats = categories(small(acc.api("get_live_categories")));
        } catch (IOException e) {
            cats = new HashMap<>();
        }
        Opened o = open(acc.api("get_live_streams"));
        try (Reader r = new BufferedReader(new InputStreamReader(o.in, StandardCharsets.UTF_8), 32 * 1024)) {
            return toM3u(r, acc, cats, MAX_CHANNELS);
        } catch (Failure f) {
            throw f;
        } catch (IOException | RuntimeException e) {
            throw new Failure(e.getClass().getSimpleName(), false);
        } finally {
            o.conn.disconnect();
        }
    }
}
