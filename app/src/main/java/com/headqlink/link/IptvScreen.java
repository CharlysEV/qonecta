package com.headqlink.link;

import com.andrerinas.openheadunit.R;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.io.BufferedReader;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TV por internet: listas M3U/M3U8 o la JSON de TDTChannels (tv.json) (URL o archivo elegido en el móvil, ver
 * Config.m3uLists; arriba se elige cuál), canales por grupos y reproducción con ExoPlayer (HLS, TS…). Un canal repetido en
 * la lista sale una vez, con sus fuentes de reserva (si la primera falla, la siguiente). Los canales que solo están en
 * YouTube o en una web (los de tv.json) se ven con su reproductor en una WebView. Si la lista trae guía de programación
 * (Epg), debajo de cada canal sale lo que ponen ahora.
 * Pendiente (fases finales): bloquear el vídeo con el coche en marcha.
 */
final class IptvScreen implements CarScreen {
    static final class Channel {
        String name;
        String logo;
        String group;
        String url;
        /** Todas sus fuentes, la principal primero; las de YouTube o web llevan delante WEB. */
        final List<String> urls = new ArrayList<>();
        /** Su id en la guía de programación (tvg-id en la M3U, epg_id en la JSON); null si no lo trae. */
        String epg;
        /**
         * El usuario de su lista y su id (M3uSource.Logins): en una lista Xtream va dentro de la URL de cada canal, y en
         * favoritos se guarda sin él (M3uSource.hideLogin). Vacíos si la lista no pide.
         */
        M3uSource.Login login = M3uSource.Login.NONE;
        String loginId = "";
        /**
         * En la pestaña ★: su URL tal como está guardada en favoritos (con marcas si es de una lista con usuario), su
         * clave para marcarlo y quitarlo aunque su usuario ya no exista; null en las demás.
         */
        String favKey;
    }

    /** Delante de una fuente que no es un vídeo directo (YouTube, Twitch, la web de la cadena). */
    static final String WEB = "web:";
    /**
     * Origen con el que se cargan los reproductores incrustados (YouTube pide uno; Twitch, que coincida con «parent»).
     */
    static final String EMBED_BASE = "https://charlysev.github.io/";
    private static final String EMBED_HOST = "charlysev.github.io";

    private static final Pattern ATTR = Pattern.compile("([a-zA-Z-]+)=\"([^\"]*)\"");
    private static final int COLUMNS = 4;

    private Host host;
    private final List<Channel> all = new ArrayList<>();
    private final List<Channel> shown = new ArrayList<>();
    private RecyclerView.Adapter<RecyclerView.ViewHolder> adapter;
    private View listView;
    private ExoPlayer player;
    private MediaFocus mediaFocus;
    private PlaybackMetadata metadata;
    /** Reproductor web (canales de YouTube o de una web), si hay uno abierto. */
    private android.webkit.WebView webPlayer;
    private volatile boolean destroyed;
    /** Las listas guardadas (Config.m3uLists) y la que se ve; arriba se cambia de una a otra si hay varias. */
    private String[][] lists;
    private int sel;
    private int loadSeq;
    /** Guía de programación de la lista que se ve (llega después que los canales); null si no hay. */
    private Epg epg;
    /** «Lista convertida: …» encima de los canales, si al cargarla se cambió su URL (página conocida); null si no. */
    private String convertedNotice;
    /** HTTP Basic de la lista que se ve: su servidor y la cabecera, que llevan también sus canales de ese servidor. */
    private String basicHost;
    private String basicHeader;
    private final java.text.DateFormat timeFmt = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT);
    private static final long EPG_TICK_MS = 60_000;

    @Override
    public View create(Host h) {
        host = h;
        Context c = h.context();
        Config cfg = new Config(c);
        lists = cfg.m3uLists(Config.IPTV);
        favs = Favorites.load(cfg, Favorites.TV);
        if (lists.length == 0) {
            return CarStyle.message(c, Str.get(R.string.hql_tv_setup_list));
        }
        return load(c, cfg.m3uSelected(Config.IPTV));
    }

    /**
     * Lee la lista i (en segundo plano) y la pone; devuelve la vista de «cargando». Una página web o algo que no es una
     * lista (foro #299), un mensaje claro en vez de canales basura; una página conocida, su lista de verdad (M3uSource),
     * que se queda guardada.
     */
    private View load(Context c, int i) {
        sel = i;
        int seq = ++loadSeq;
        String src = lists[i][1];
        String loginId = Config.m3uLoginId(lists[i]);
        all.clear();
        shown.clear();
        epg = null;
        convertedNotice = null;
        basicHost = null;
        basicHeader = null;
        FrameLayout loading = new FrameLayout(c);
        loading.addView(CarStyle.message(c, Str.get(R.string.hql_tv_loading)), CarStyle.match());
        View first = withLists(c, loading);
        Host h = host;
        new Thread(() -> {
            List<Channel> list;
            String error = null;
            String[] epgUrl = new String[1];
            M3uSource.Loaded got = null;
            try {
                got = M3uSource.load(c, src, loginId);
                list = readText(got.text, epgUrl);
                for (Channel ch : list) {
                    ch.login = got.login;
                    ch.loginId = loginId;
                }
            } catch (Exception e) {
                list = new ArrayList<>();
                M3uSource.ListError le = M3uSource.ListError.of(e, got != null ? got.login : null);
                error = le.text(R.string.hql_tv_read_failed);
                L.w("IPTV: no se pudo leer la lista: " + le);
            }
            List<Channel> fl = list;
            String fe = error;
            M3uSource.Loaded fg = got;
            h.post(() -> {
                if (destroyed || seq != loadSeq) return;
                if (fl.isEmpty()) {
                    host.setContent(withLists(c, CarStyle.message(c, fe != null ? fe : Str.get(R.string.hql_tv_empty))));
                    return;
                }
                if (fg.converted != null) {
                    // Página conocida (o país sin lista): se guarda la buena, que también se ve ya en el móvil, y se avisa.
                    Config cfg = new Config(c);
                    cfg.replaceM3uSource(Config.IPTV, src, fg.converted);
                    lists = cfg.m3uLists(Config.IPTV);
                    convertedNotice = Str.get(R.string.hql_list_converted, fg.converted);
                    L.i("IPTV: la lista " + (i + 1) + " era una página conocida: cambiada por su lista");
                }
                basicHost = fg.authHost;
                basicHeader = fg.authHeader;
                // Favoritos de antes de esta lista con el usuario dentro de la URL: ya sin él.
                if (M3uSource.hideInFavorites(favs, fg.login, loginId) > 0) Favorites.save(new Config(c), Favorites.TV, favs);
                all.addAll(fl);
                listView = withLists(c, buildList(c));
                host.setContent(listView);
                if (epgUrl[0] != null) loadEpg(c, epgUrl[0], seq);
            });
        }, "iptv-load").start();
        return first;
    }

    /** La guía de programación, en segundo plano; al llegar, los canales enseñan lo que ponen ahora. */
    private void loadEpg(Context c, String url, int seq) {
        Host h = host;
        new Thread(() -> {
            Epg e = Epg.load(c.getApplicationContext(), url);
            if (e == null) return;
            h.post(() -> {
                if (destroyed || seq != loadSeq) return;
                epg = e;
                refreshEpg();
            });
        }, "iptv-epg").start();
    }

    @SuppressWarnings("NotifyDataSetChanged")
    private void refreshEpg() {
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    /** Lo que ponen ahora en el canal («Telediario 1 · hasta 15:30»); null si no hay guía o no sale. */
    private String nowOn(Channel ch) {
        if (epg == null) return null;
        Epg.Prog p = epg.now(ch.epg, ch.name, System.currentTimeMillis());
        return p == null ? null : Epg.label(p, timeFmt);
    }

    /** Encima de la vista, una fila con las listas para pasar de una a otra (solo si hay más de una). */
    private View withLists(Context c, View body) {
        if (lists.length < 2) return body;
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        String[] names = new String[lists.length];
        for (int i = 0; i < lists.length; i++) names[i] = lists[i][0];
        hs.addView(CarStyle.tabs(c, names, sel, i -> {
            if (i == sel) return;
            new Config(c).setM3uSelected(Config.IPTV, i);
            L.i("IPTV: lista " + (i + 1) + " de " + lists.length);
            host.setContent(load(c, i));
        }));
        col.addView(hs);
        col.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return col;
    }

    @Override
    public void destroy() {
        destroyed = true;
        stopVoice();
        releasePlayer();
    }

    /** Con un canal puesto, no se corta al pasar de día a noche. */
    @Override
    public boolean keepOnThemeChange() {
        return player != null || webPlayer != null;
    }

    private View buildList(Context c) {
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        if (convertedNotice != null) {
            TextView notice = CarStyle.text(c, convertedNotice, 20, CarStyle.TEXT_DIM);
            notice.setSingleLine(true);
            notice.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
            notice.setPadding(24, 8, 24, 4);
            col.addView(notice);
        }

        Set<String> groups = new LinkedHashSet<>();
        for (Channel ch : all) if (ch.group != null && !ch.group.isEmpty()) groups.add(ch.group);
        HorizontalScrollView hs = new HorizontalScrollView(c);
        LinearLayout chips = CarStyle.bar(c);
        hs.addView(chips);
        List<TextView> chipViews = new ArrayList<>();
        List<String> names = new ArrayList<>();
        // ★ (favoritos, de cualquier lista), Todos y los grupos de la lista.
        names.add(FAV_GROUP);
        names.add(null);
        names.addAll(groups);
        // 🎤 (foro #198): decir el canal; con uno solo, se pone; con varios, quedan a la vista.
        TextView mic = CarStyle.pill(c, MIC);
        mic.setOnClickListener(v -> {
            for (TextView o : chipViews) o.setBackground(CarStyle.round(CarStyle.PILL_BG, 28));
            listenForChannel(c, mic);
        });
        chips.addView(mic);
        for (String g : names) {
            TextView chip = CarStyle.pill(c, g == null ? Str.get(R.string.hql_all) : FAV_GROUP.equals(g) ? "★" : g);
            chipViews.add(chip);
            chip.setOnClickListener(v -> {
                for (TextView o : chipViews) o.setBackground(CarStyle.round(o == chip ? CarStyle.ACCENT_BG : CarStyle.PILL_BG, 28));
                filter(g);
            });
            chips.addView(chip);
        }
        if (chipViews.size() > 1) chipViews.get(1).setBackground(CarStyle.round(CarStyle.ACCENT_BG, 28));
        col.addView(hs);

        RecyclerView rv = new RecyclerView(c);
        // En una pantalla pequeña (T03), 3 columnas: celdas más anchas para el texto más grande.
        int cols = CarStyle.gridColumns(COLUMNS, host.width(), CarStyle.MIN_CELL_SCREEN_PX);
        rv.setLayoutManager(new GridLayoutManager(c, cols));
        int cellW = host.width() / cols;
        adapter = new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
                LinearLayout item = new LinearLayout(parent.getContext());
                item.setOrientation(LinearLayout.HORIZONTAL);
                item.setGravity(Gravity.CENTER_VERTICAL);
                item.setPadding(14, 10, 14, 10);
                RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(cellW - 12, 110);
                lp.setMargins(6, 6, 6, 6);
                item.setLayoutParams(lp);
                item.setBackground(CarStyle.round(CarStyle.ITEM_BG, 16));
                ImageView logo = new ImageView(parent.getContext());
                logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
                item.addView(logo, new LinearLayout.LayoutParams(110, 80));
                LinearLayout texts = new LinearLayout(parent.getContext());
                texts.setOrientation(LinearLayout.VERTICAL);
                texts.setPadding(14, 0, 0, 0);
                TextView name = CarStyle.text(parent.getContext(), "", 24, CarStyle.TEXT);
                name.setMaxLines(2);
                name.setEllipsize(android.text.TextUtils.TruncateAt.END);
                texts.addView(name);
                // Lo que ponen ahora (guía de programación), en una línea.
                TextView now = CarStyle.text(parent.getContext(), "", 18, CarStyle.TEXT_DIM);
                now.setSingleLine(true);
                now.setEllipsize(android.text.TextUtils.TruncateAt.END);
                now.setVisibility(View.GONE);
                texts.addView(now);
                item.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                return new RecyclerView.ViewHolder(item) {
                };
            }

            @Override
            public void onBindViewHolder(RecyclerView.ViewHolder vh, int pos) {
                Channel ch = shown.get(pos);
                LinearLayout item = (LinearLayout) vh.itemView;
                ImageView logo = (ImageView) item.getChildAt(0);
                boolean fav = isFavorite(ch);
                LinearLayout texts = (LinearLayout) item.getChildAt(1);
                TextView name = (TextView) texts.getChildAt(0);
                TextView now = (TextView) texts.getChildAt(1);
                name.setText(fav ? "★ " + ch.name : ch.name);
                Epg.Prog p = epg == null ? null : epg.now(ch.epg, ch.name, System.currentTimeMillis());
                name.setMaxLines(p == null ? 2 : 1);
                now.setText(p == null ? "" : p.title);
                now.setVisibility(p == null ? View.GONE : View.VISIBLE);
                if (ch.logo != null && !ch.logo.isEmpty()) {
                    Glide.with(c.getApplicationContext()).load(ch.logo).into(logo);
                } else {
                    logo.setImageDrawable(null);
                }
                item.setOnClickListener(v -> {
                    int i = vh.getBindingAdapterPosition();
                    if (i >= 0) play(i);
                });
                // Mantener pulsado: entra o sale de favoritos.
                item.setOnLongClickListener(v -> {
                    int i = vh.getBindingAdapterPosition();
                    if (i >= 0) toggleFavorite(c, shown.get(i));
                    return true;
                });
            }

            @Override
            public int getItemCount() {
                return shown.size();
            }
        };
        rv.setAdapter(adapter);
        col.addView(rv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        filter(null);
        // Con guía, cada minuto se repasa lo que ponen ahora (solo si la lista está a la vista).
        Runnable tick = new Runnable() {
            @Override
            public void run() {
                if (destroyed) return;
                if (epg != null && rv.isAttachedToWindow()) refreshEpg();
                rv.postDelayed(this, EPG_TICK_MS);
            }
        };
        rv.postDelayed(tick, EPG_TICK_MS);
        return col;
    }

    private static final String MIC = "🎤";
    /** «Grupo» de lo encontrado por voz: [filter] no lo rellena, lo hace [showVoiceMatches]. */
    private static final String VOICE_GROUP = "\u0000voz";
    private android.speech.SpeechRecognizer speech;

    /** Buscar un canal hablando, con el reconocimiento de voz y el micrófono del móvil (como el buscador de destinos). */
    private void listenForChannel(Context c, TextView mic) {
        if (c.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            mic.setText(MIC + " " + Str.get(R.string.hql_search_voice_permission));
            return;
        }
        if (!android.speech.SpeechRecognizer.isRecognitionAvailable(c)) {
            mic.setText(MIC + " " + Str.get(R.string.hql_search_voice_none));
            return;
        }
        stopVoice();
        mic.setText(MIC + " " + Str.get(R.string.hql_tv_voice_listening));
        speech = android.speech.SpeechRecognizer.createSpeechRecognizer(c);
        speech.setRecognitionListener(new android.speech.RecognitionListener() {
            @Override
            public void onResults(android.os.Bundle b) {
                java.util.ArrayList<String> r = b == null ? null : b.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
                stopVoice();
                if (destroyed) return;
                String said = r == null || r.isEmpty() ? "" : r.get(0).trim();
                if (said.isEmpty()) {
                    mic.setText(MIC + " " + Str.get(R.string.hql_search_voice_nothing));
                    return;
                }
                List<String> names = new ArrayList<>();
                for (Channel ch : all) names.add(ch.name);
                List<Integer> found = voiceMatches(names, said);
                // Sin el texto dicho: el log se exporta.
                L.i("TV: canal buscado por voz, " + found.size() + " encontrados");
                if (found.isEmpty()) {
                    mic.setText(MIC + " " + Str.get(R.string.hql_tv_voice_none, said));
                    return;
                }
                mic.setText(MIC + " «" + said + "»");
                showVoiceMatches(found);
            }

            @Override
            public void onError(int error) {
                stopVoice();
                if (destroyed) return;
                L.i("TV: la voz no entendió nada (error " + error + ")");
                mic.setText(MIC + " " + Str.get(error == android.speech.SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
                        ? R.string.hql_search_voice_permission : R.string.hql_search_voice_nothing));
            }

            @Override
            public void onReadyForSpeech(android.os.Bundle params) {
            }

            @Override
            public void onPartialResults(android.os.Bundle b) {
            }

            @Override
            public void onBeginningOfSpeech() {
            }

            @Override
            public void onRmsChanged(float rmsdB) {
            }

            @Override
            public void onBufferReceived(byte[] buffer) {
            }

            @Override
            public void onEndOfSpeech() {
            }

            @Override
            public void onEvent(int eventType, android.os.Bundle params) {
            }
        });
        android.content.Intent in = new android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        in.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        in.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, java.util.Locale.getDefault().toLanguageTag());
        in.putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        try {
            speech.startListening(in);
        } catch (RuntimeException e) {
            stopVoice();
            mic.setText(MIC + " " + Str.get(R.string.hql_search_voice_none));
        }
    }

    private void stopVoice() {
        if (speech == null) return;
        try {
            speech.cancel();
            speech.destroy();
        } catch (RuntimeException ignored) {
            // Ya parado.
        }
        speech = null;
    }

    /** Lo encontrado por voz, a la vista; si es uno solo (o varios iguales: el mismo canal de varias fuentes), se pone. */
    @SuppressWarnings("NotifyDataSetChanged")
    private void showVoiceMatches(List<Integer> found) {
        currentGroup = VOICE_GROUP;
        shown.clear();
        for (int i : found) shown.add(all.get(i));
        if (adapter != null) adapter.notifyDataSetChanged();
        boolean sameChannel = true;
        String first = voiceKey(shown.get(0).name);
        for (Channel ch : shown) sameChannel &= voiceKey(ch.name).equals(first);
        if (sameChannel) play(0);
    }

    private static final java.util.Map<String, String> NUMBER_WORDS = new java.util.HashMap<>();
    private static final Set<String> COMMAND_WORDS = new java.util.HashSet<>(java.util.Arrays.asList(
            "pon", "ponme", "poner", "quiero", "ver", "metti", "mettere", "guarda", "vedere", "apri", "abre", "play", "watch",
            "put", "on", "zeig", "zeige", "spiel", "spiele", "coloca", "colocar", "assistir",
            "canal", "canale", "channel", "kanal", "sender"));
    private static final Set<String> QUALITY_WORDS = new java.util.HashSet<>(java.util.Arrays.asList(
            "hd", "fhd", "uhd", "sd", "4k", "hevc", "h265", "1080p", "720p"));

    static {
        String[][] w = {
                {"uno", "una", "one", "eins", "um", "uma"}, {"dos", "due", "two", "zwei", "dois", "duas"},
                {"tres", "tre", "three", "drei"}, {"cuatro", "quattro", "four", "vier", "quatro"},
                {"cinco", "cinque", "five", "funf"}, {"seis", "sei", "six", "sechs"},
                {"siete", "sette", "seven", "sieben", "sete"}, {"ocho", "otto", "eight", "acht", "oito"},
                {"nueve", "nove", "nine", "neun"}, {"diez", "dieci", "ten", "zehn", "dez"},
        };
        for (int n = 0; n < w.length; n++) for (String word : w[n]) NUMBER_WORDS.put(word, String.valueOf(n + 1));
    }

    /** Palabras sin acentos ni signos, con los números dichos en cifra («Rai uno» = «Rai 1»). */
    static List<String> voiceWords(String s) {
        String t = java.text.Normalizer.normalize(s == null ? "" : s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        List<String> out = new ArrayList<>();
        if (t.isEmpty()) return out;
        for (String word : t.split(" ")) {
            String n = NUMBER_WORDS.get(word);
            out.add(n != null ? n : word);
        }
        return out;
    }

    private static String joinWithoutQuality(List<String> words) {
        StringBuilder b = new StringBuilder();
        for (String w : words) if (!QUALITY_WORDS.contains(w)) b.append(w);
        return b.toString();
    }

    /** El nombre de un canal sin la calidad («La 1 HD» = «la1»). */
    static String voiceKey(String name) {
        return joinWithoutQuality(voiceWords(name));
    }

    /**
     * Los canales que encajan con lo dicho, solo los del mejor nivel: nombre igual, luego que empiece así, luego que lo
     * contenga o que tenga todas las palabras dichas. Las palabras de orden del principio («pon», «metti», «canal») no
     * cuentan.
     */
    static List<Integer> voiceMatches(List<String> names, String said) {
        List<String> all = voiceWords(said);
        List<String> words = new ArrayList<>(all);
        while (words.size() > 1 && COMMAND_WORDS.contains(words.get(0))) words.remove(0);
        String query = joinWithoutQuality(words);
        // Tal cual se dijo, por si la palabra de orden es parte del nombre («Canal Sur»).
        String whole = joinWithoutQuality(all);
        List<Integer> out = new ArrayList<>();
        if (query.isEmpty()) return out;
        int best = 0;
        for (int i = 0; i < names.size(); i++) {
            String key = voiceKey(names.get(i));
            if (key.isEmpty()) continue;
            int score = 0;
            if (key.equals(whole) || key.equals(query)) score = 3;
            else if (key.startsWith(whole) || key.startsWith(query)) score = 2;
            else if (query.length() >= 2 && key.contains(query)) score = 1;
            else if (new java.util.HashSet<>(voiceWords(names.get(i))).containsAll(words)) score = 1;
            if (score == 0 || score < best) continue;
            if (score > best) {
                best = score;
                out.clear();
            }
            out.add(i);
        }
        return out;
    }

    /** Grupo de la pestaña ★ (los favoritos, Favorites.TV). */
    static final String FAV_GROUP = "\u0000fav";
    private JSONArray favs = new JSONArray();
    private String currentGroup;

    @SuppressWarnings("NotifyDataSetChanged")
    private void filter(String group) {
        currentGroup = group;
        shown.clear();
        if (FAV_GROUP.equals(group)) {
            M3uSource.Logins logins = null;
            java.util.Map<String, M3uSource.Login> known = new java.util.HashMap<>();
            for (int i = 0; i < favs.length(); i++) {
                JSONObject o = favs.optJSONObject(i);
                if (o == null) continue;
                Channel ch = new Channel();
                ch.name = o.optString("name");
                ch.logo = o.optString("logo");
                ch.group = o.optString("group");
                // De una lista con usuario: guardado sin él (marcas); aquí, con el de su lista.
                ch.loginId = o.optString("login", "");
                if (!ch.loginId.isEmpty()) {
                    if (logins == null) logins = new M3uSource.Logins(host.context());
                    M3uSource.Login l = known.get(ch.loginId);
                    if (l == null) known.put(ch.loginId, l = logins.get(ch.loginId));
                    ch.login = l;
                }
                for (String u : Favorites.urls(o)) ch.urls.add(ch.loginId.isEmpty() ? u : M3uSource.showLogin(u, ch.login));
                ch.url = ch.urls.get(0);
                ch.favKey = o.optString("url");
                ch.epg = o.optString("epg", null);
                shown.add(ch);
            }
        } else {
            for (Channel ch : all) if (group == null || group.equals(ch.group)) shown.add(ch);
        }
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    /** En favoritos: guardado sin el usuario de su lista (o, de antes, con él); en la pestaña ★, por su clave guardada. */
    private boolean isFavorite(Channel ch) {
        return M3uSource.favoriteIndex(favs, ch.favKey, ch.url, ch.login) >= 0;
    }

    @SuppressWarnings("NotifyDataSetChanged")
    private void toggleFavorite(Context c, Channel ch) {
        // Con usuario (Xtream: va en la URL de cada canal), se guarda sin él y con el id de su lista.
        List<String> urls = new ArrayList<>();
        for (String u : ch.urls) urls.add(M3uSource.hideLogin(u, ch.login));
        String key = M3uSource.hideLogin(ch.url, ch.login);
        JSONObject item = Favorites.item(ch.name, key, ch.logo, ch.group, urls);
        try {
            if (ch.epg != null) item.put("epg", ch.epg);
            if (!ch.loginId.isEmpty() && !ch.login.isEmpty()) item.put("login", ch.loginId);
        } catch (org.json.JSONException ignored) {
            // No pasa con cadenas.
        }
        boolean in;
        // Ya dentro (también uno de antes con el usuario en la URL, o en ★ uno cuya lista ya no tiene usuario): quitarlo.
        int saved = M3uSource.favoriteIndex(favs, ch.favKey, ch.url, ch.login);
        if (saved >= 0) {
            favs.remove(saved);
            in = false;
        } else {
            in = Favorites.toggle(favs, item);
        }
        Favorites.save(new Config(c), Favorites.TV, favs);
        L.i("TV: " + (in ? "favorito añadido" : "favorito quitado") + " (" + favs.length() + ")");
        if (FAV_GROUP.equals(currentGroup)) filter(currentGroup);
        else if (adapter != null) adapter.notifyDataSetChanged();
    }

    private void play(int index) {
        play(index, 0);
    }

    /** source: cuál de sus fuentes (ch.urls); si falla, la siguiente. */
    private void play(int index, int source) {
        Context c = host.context();
        Channel ch = shown.get(index);
        releasePlayer();
        String src = ch.urls.isEmpty() ? ch.url : ch.urls.get(Math.min(source, ch.urls.size() - 1));
        if (src.startsWith(WEB)) {
            playWeb(index, source, src.substring(WEB.length()));
            return;
        }
        FrameLayout f = new FrameLayout(c);
        f.setBackgroundColor(Color.BLACK);
        // Con FFmpeg de reserva para el audio: hay canales con AC-3 o E-AC-3 que el móvil no sabe decodificar. Con una
        // lista con HTTP Basic, sus vídeos de ese mismo servidor llevan también el usuario.
        player = VideoPlayer.newTvPlayer(c, basicHost, basicHeader);
        // A pantalla completa, el vídeo al coche va al ritmo del canal (25 o 50 fps en Europa).
        VideoPlayer.followMovie(player);
        player.setAudioAttributes(new androidx.media3.common.AudioAttributes.Builder()
                .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC).build(), false);
        mediaFocus = MediaFocus.bind(c, player);
        metadata = new PlaybackMetadata(c, player, "TV", () -> {
            player.seekToDefaultPosition();
            player.prepare();
            player.play();
        }, () -> {
            releasePlayer();
            host.setFullscreen(false);
            host.setContent(listView);
        }, () -> play((index - 1 + shown.size()) % shown.size()),
                () -> play((index + 1) % shown.size()));
        metadata.setChannel(ch.name, "TV", ch.logo);
        PlayerView pv = CarStyle.player(c);
        pv.setPlayer(player);
        f.addView(pv, CarStyle.match());
        LinearLayout overlay = new LinearLayout(c);
        overlay.setOrientation(LinearLayout.VERTICAL);
        overlay.setPadding(16, 16, 16, 8);
        String on = nowOn(ch);
        String title = on != null ? ch.name + " · " + on : ch.name;
        TextView status = CarStyle.text(c, source > 0 ? title + " · " + Str.get(R.string.hql_tv_backup) : title, 26, Color.WHITE);
        status.setShadowLayer(6, 0, 0, Color.BLACK);
        status.setPadding(8, 12, 8, 8);
        status.setSingleLine(true);
        status.setEllipsize(android.text.TextUtils.TruncateAt.END);

        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.HORIZONTAL);
        TextView back = CarStyle.pill(c, "‹  " + Str.get(R.string.hql_channels));
        TextView prev = CarStyle.pill(c, Str.get(R.string.hql_channel) + " −");
        TextView next = CarStyle.pill(c, Str.get(R.string.hql_channel) + " +");
        TextView fill = CarStyle.pill(c, Str.get(R.string.hql_tv_fill));
        top.addView(back);
        top.addView(prev);
        top.addView(next);
        top.addView(fill);
        HorizontalScrollView options = new HorizontalScrollView(c);
        options.setHorizontalScrollBarEnabled(false);
        options.addView(top);
        overlay.addView(options);
        overlay.addView(status);
        f.addView(overlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START));
        TvPlayerControls.bind(c, pv, overlay, fill);
        back.setOnClickListener(v -> {
            releasePlayer();
            host.setFullscreen(false);
            host.setContent(listView);
        });
        prev.setOnClickListener(v -> play((index - 1 + shown.size()) % shown.size()));
        next.setOnClickListener(v -> play((index + 1) % shown.size()));

        ExoPlayer p = player;
        player.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(PlaybackException e) {
                L.w("IPTV: " + ch.name + ": " + e);
                if (source + 1 < ch.urls.size()) {
                    // La lista trae otra fuente para este canal: se prueba sola.
                    L.i("IPTV: " + ch.name + ": pruebo la fuente " + (source + 2) + " de " + ch.urls.size());
                    host.post(() -> {
                        if (!destroyed && player == p) play(index, source + 1);
                    });
                    return;
                }
                status.setText(ch.name + " · " + Str.get(R.string.hql_cannot_play, e.getErrorCodeName()));
                pv.showController();
            }

            @Override
            public void onPlayWhenReadyChanged(boolean playWhenReady, int reason) {
                // Se ha ido el Bluetooth del coche o unos auriculares: en pausa (newPlayer), no por el altavoz; ▶ sigue.
                if (!VideoPlayer.outputGone(playWhenReady, reason)) return;
                L.i("TV: se ha ido la salida de audio (Bluetooth del coche o auriculares): en pausa, no sigue por el altavoz");
                pv.showController();
            }
        });
        player.setMediaItem(MediaItem.fromUri(src));
        player.prepare();
        player.play();
        host.setContent(f);
        host.setFullscreen(true);
        pv.showController();
    }

    /**
     * Canal de YouTube o de una web (tv.json de TDTChannels): su reproductor en una WebView, con la barra de canales
     * encima (no tapa el vídeo). YouTube y Twitch, incrustados (embedFor); el resto, la página tal cual.
     */
    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    private void playWeb(int index, int source, String url) {
        Context c = host.context();
        Channel ch = shown.get(index);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(Color.BLACK);
        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(16, 10, 16, 10);
        TextView back = CarStyle.pill(c, "‹  " + Str.get(R.string.hql_channels));
        TextView prev = CarStyle.pill(c, Str.get(R.string.hql_channel) + " −");
        TextView next = CarStyle.pill(c, Str.get(R.string.hql_channel) + " +");
        top.addView(back);
        top.addView(prev);
        top.addView(next);
        if (source + 1 < ch.urls.size()) {
            TextView other = CarStyle.pill(c, Str.get(R.string.hql_tv_other_source));
            other.setOnClickListener(v -> play(index, source + 1));
            top.addView(other);
        }
        String on = nowOn(ch);
        TextView name = CarStyle.text(c, on != null ? ch.name + " · " + on : ch.name, 24, Color.WHITE);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setPadding(16, 0, 0, 0);
        top.addView(name);
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(top);
        col.addView(hs);
        FrameLayout box = new FrameLayout(c);
        android.webkit.WebView w = new android.webkit.WebView(c);
        w.setBackgroundColor(Color.BLACK);
        android.webkit.WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        // Canales web (YouTube y webs de las cadenas): el mismo bloqueo de anuncios que el navegador, si está encendido.
        boolean adblock = WebScreen.adblockOn(c);
        boolean early = adblock && AdBlockJs.install(w) != null;
        if (adblock) AdBlock.ensure(c);
        w.setWebViewClient(new android.webkit.WebViewClient() {
            @Override
            public void onPageStarted(android.webkit.WebView v, String url, android.graphics.Bitmap favicon) {
                if (adblock && !early) AdBlockJs.late(v);
            }

            @Override
            public android.webkit.WebResourceResponse shouldInterceptRequest(android.webkit.WebView v,
                                                                              android.webkit.WebResourceRequest req) {
                if (!adblock || req.getUrl() == null || !AdBlock.isAd(req.getUrl().getHost())) return null;
                return new android.webkit.WebResourceResponse("text/plain", "utf-8", new java.io.ByteArrayInputStream(new byte[0]));
            }
        });
        View[] custom = new View[1];
        w.setWebChromeClient(new android.webkit.WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                // Pantalla completa del reproductor: encima de la barra.
                custom[0] = view;
                box.addView(view, CarStyle.match());
            }

            @Override
            public void onHideCustomView() {
                if (custom[0] != null) box.removeView(custom[0]);
                custom[0] = null;
            }

            @Override
            public void onPermissionRequest(android.webkit.PermissionRequest r) {
                // Solo el contenido protegido (Widevine, el de las webs de las cadenas); cámara y micrófono, no.
                for (String res : r.getResources()) {
                    if (android.webkit.PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID.equals(res)) {
                        r.grant(new String[]{res});
                        return;
                    }
                }
                r.deny();
            }
        });
        box.addView(w, CarStyle.match());
        col.addView(box, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        webPlayer = w;
        back.setOnClickListener(v -> {
            releasePlayer();
            host.setFullscreen(false);
            host.setContent(listView);
        });
        prev.setOnClickListener(v -> play((index - 1 + shown.size()) % shown.size()));
        next.setOnClickListener(v -> play((index + 1) % shown.size()));
        String embed = embedFor(url);
        if (embed != null) w.loadDataWithBaseURL(EMBED_BASE, embedHtml(embed), "text/html", "utf-8", null);
        else w.loadUrl(url);
        L.i("IPTV: " + ch.name + ": reproductor web" + (embed != null ? " (incrustado)" : ""));
        host.setContent(col);
        host.setFullscreen(true);
    }

    private static final Pattern YT_CHANNEL = Pattern.compile("youtube\\.com/channel/([\\w-]+)/live");
    private static final Pattern YT_VIDEO = Pattern.compile("youtube\\.com/(?:live/|watch\\?v=|embed/)([\\w-]{6,})");

    /** Puro: el reproductor incrustado de YouTube (directo de un canal o un vídeo) o de Twitch; null si no lo es. */
    static String embedFor(String url) {
        Matcher m = YT_CHANNEL.matcher(url);
        if (m.find()) return "https://www.youtube.com/embed/live_stream?channel=" + m.group(1) + "&autoplay=1&playsinline=1";
        m = YT_VIDEO.matcher(url);
        if (m.find()) return "https://www.youtube.com/embed/" + m.group(1) + "?autoplay=1&playsinline=1";
        if (url.startsWith("https://player.twitch.tv/") || url.startsWith("http://player.twitch.tv/")) {
            // Twitch solo se deja incrustar si «parent» es el sitio que lo incrusta: el nuestro (EMBED_BASE).
            String u = url.replaceAll("([?&])parent=[^&]*&?", "$1").replaceAll("[?&]$", "");
            return u + (u.contains("?") ? "&" : "?") + "parent=" + EMBED_HOST + "&autoplay=true&muted=false";
        }
        return null;
    }

    /** Puro: página negra con el reproductor incrustado a todo el tamaño. */
    static String embedHtml(String src) {
        String a = src.replace("&", "&amp;").replace("\"", "&quot;");
        return "<!doctype html><html><head><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<style>html,body{margin:0;height:100%;background:#000;overflow:hidden}iframe{border:0;width:100%;height:100%}"
                + "</style></head><body><iframe src=\"" + a + "\" allow=\"autoplay; encrypted-media; fullscreen; picture-in-picture\""
                + " allowfullscreen referrerpolicy=\"strict-origin-when-cross-origin\"></iframe></body></html>";
    }

    private void releasePlayer() {
        if (webPlayer != null) {
            android.webkit.WebView w = webPlayer;
            webPlayer = null;
            w.loadUrl("about:blank");
            if (w.getParent() instanceof ViewGroup) ((ViewGroup) w.getParent()).removeView(w);
            w.destroy();
        }
        if (player != null) {
            metadata.close();
            metadata = null;
            mediaFocus.close();
            mediaFocus = null;
            player.release();
            player = null;
            VideoPipeline.setMovie(-1);
        }
    }

    /** La lista src sin usuario (archivo del móvil o URL), entera (M3uSource.download: redirecciones, como mucho 24 MB). */
    static InputStream open(Context c, String src) throws Exception {
        return new java.io.ByteArrayInputStream(M3uSource.download(c, src, M3uSource.Login.NONE, M3uSource.MAX_BYTES).body);
    }

    /** La lista leída: M3U, o la JSON de TDTChannels (empieza por «{»), con los canales repetidos juntos (merge). */
    static List<Channel> read(InputStream in) throws Exception {
        return read(in, null);
    }

    /**
     * Igual, y en epgUrl[0] (si no es null) la URL de su guía de programación, si la trae. Lo bajado, comprobado
     * (M3uSource.text: gzip, BOM…): una página web o algo que no es una lista lanza M3uSource.ListError.
     */
    static List<Channel> read(InputStream in, String[] epgUrl) throws Exception {
        byte[] b;
        try (InputStream i = in) {
            b = Http.readAll(i);
        }
        return readText(M3uSource.text(b, null, M3uSource.Login.NONE), epgUrl);
    }

    /** Puro: los canales de una lista ya comprobada (M3uSource.text), como read. */
    static List<Channel> readText(String text, String[] epgUrl) throws Exception {
        String t = text.trim();
        if (t.startsWith("\uFEFF")) t = t.substring(1).trim();
        boolean json = t.startsWith("{");
        List<Channel> out = json ? parseTdtJson(t) : parse(t);
        if (epgUrl != null) epgUrl[0] = json ? jsonEpgUrl(t) : m3uEpgUrl(t);
        return merge(out);
    }

    private static final Pattern TVG_URL = Pattern.compile("(?:url-tvg|x-tvg-url)=\"([^\"]+)\"");

    /** Puro: la guía que anuncia la cabecera de una M3U (url-tvg o x-tvg-url en las líneas #EXTM3U; la primera). */
    static String m3uEpgUrl(String text) {
        int n = 0;
        for (String line : text.split("\n", 50)) {
            String l = line.trim();
            if (l.startsWith("#EXTINF") || ++n > 40) break;
            if (!l.startsWith("#EXTM3U")) continue;
            Matcher m = TVG_URL.matcher(l);
            if (m.find()) {
                String u = m.group(1).split(",")[0].trim();
                if (u.startsWith("http")) return u;
            }
        }
        return null;
    }

    /** Puro: la guía de la JSON de TDTChannels ({"epg":{"xml.gz":…,"xml":…}}); la comprimida, que pesa menos. */
    static String jsonEpgUrl(String json) {
        try {
            JSONObject e = new JSONObject(json).optJSONObject("epg");
            if (e == null) return null;
            String u = e.optString("xml.gz", e.optString("xml", ""));
            return u.startsWith("http") ? u : null;
        } catch (org.json.JSONException ex) {
            return null;
        }
    }

    /**
     * TDTChannels (tv.json): países › ámbitos (el grupo) › canales con sus opciones. Primero los vídeos directos (m3u8),
     * luego YouTube y webs (con WEB delante). Los canales sin ninguna opción (no hay emisión abierta), con la web de su
     * directo si la trae (Mediaset: mitele); si tampoco, fuera.
     */
    static List<Channel> parseTdtJson(String json) throws org.json.JSONException {
        List<Channel> out = new ArrayList<>();
        org.json.JSONArray countries = new org.json.JSONObject(json).optJSONArray("countries");
        if (countries == null) return out;
        for (int i = 0; i < countries.length(); i++) {
            org.json.JSONObject country = countries.optJSONObject(i);
            org.json.JSONArray ambits = country == null ? null : country.optJSONArray("ambits");
            if (ambits == null) continue;
            for (int j = 0; j < ambits.length(); j++) {
                org.json.JSONObject ambit = ambits.optJSONObject(j);
                org.json.JSONArray chans = ambit == null ? null : ambit.optJSONArray("channels");
                if (chans == null) continue;
                String group = ambit.optString("name").trim();
                for (int k = 0; k < chans.length() && out.size() < 20_000; k++) {
                    org.json.JSONObject o = chans.optJSONObject(k);
                    if (o == null) continue;
                    Channel ch = new Channel();
                    ch.name = o.optString("name").trim();
                    ch.logo = o.isNull("logo") ? null : o.optString("logo").trim();
                    ch.group = group;
                    String eid = o.isNull("epg_id") ? "" : o.optString("epg_id").trim();
                    if (!eid.isEmpty()) ch.epg = eid;
                    List<String> web = new ArrayList<>();
                    org.json.JSONArray opts = o.optJSONArray("options");
                    for (int n = 0; opts != null && n < opts.length(); n++) {
                        org.json.JSONObject op = opts.optJSONObject(n);
                        if (op == null || op.isNull("url")) continue;
                        String f = op.optString("format");
                        String u = op.optString("url").trim();
                        if (u.isEmpty()) continue;
                        if ("m3u8".equals(f) || looksLikeVideo(u)) ch.urls.add(u);
                        else if ("youtube".equals(f) || "stream".equals(f)) web.add(WEB + u);
                    }
                    ch.urls.addAll(web);
                    // Sin emisión abierta (Mediaset y otras): la web de su directo, si la trae.
                    String site = o.isNull("web") ? "" : o.optString("web").trim();
                    if (ch.urls.isEmpty() && site.startsWith("http")) ch.urls.add(WEB + site);
                    if (ch.name.isEmpty() || ch.urls.isEmpty()) continue;
                    ch.url = ch.urls.get(0);
                    out.add(ch);
                }
            }
        }
        return out;
    }

    /** Puro: un vídeo directo que ExoPlayer puede abrir (por la extensión). */
    static boolean looksLikeVideo(String url) {
        String p = url.toLowerCase(java.util.Locale.ROOT).replaceFirst("[?#].*$", "");
        return p.endsWith(".m3u8") || p.endsWith(".mpd") || p.endsWith(".ts") || p.endsWith(".mp4");
    }

    /** Puro: los canales con el mismo nombre y grupo, uno solo con todas sus fuentes (la primera, la principal). */
    static List<Channel> merge(List<Channel> in) {
        java.util.Map<String, Channel> by = new java.util.LinkedHashMap<>();
        for (Channel ch : in) {
            String key = (ch.group == null ? "" : ch.group) + "\u0000"
                    + (ch.name == null ? "" : ch.name.trim().toLowerCase(java.util.Locale.ROOT));
            Channel first = by.get(key);
            if (first == null) {
                by.put(key, ch);
                continue;
            }
            for (String u : ch.urls) if (!first.urls.contains(u)) first.urls.add(u);
            if ((first.logo == null || first.logo.isEmpty()) && ch.logo != null) first.logo = ch.logo;
            if (first.epg == null) first.epg = ch.epg;
        }
        return new ArrayList<>(by.values());
    }

    /** M3U extendido de un flujo (gzip, BOM o Latin-1: M3uSource.decode), como parse(String). */
    static List<Channel> parse(InputStream in) throws Exception {
        try (InputStream i = in) {
            return parse(M3uSource.decode(Http.readAll(i)));
        }
    }

    /** M3U extendido: #EXTINF:-1 tvg-logo="…" group-title="…",Nombre y en la línea siguiente la URL. */
    static List<Channel> parse(String text) throws java.io.IOException {
        List<Channel> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new java.io.StringReader(text))) {
            Channel pending = null;
            String line;
            while ((line = r.readLine()) != null && out.size() < 20_000) {
                line = line.trim();
                // Un BOM que quedara delante de #EXTM3U: si no, esa línea salía como un canal.
                if (line.startsWith("\uFEFF")) line = line.substring(1).trim();
                if (line.isEmpty()) continue;
                if (line.regionMatches(true, 0, "#EXTINF", 0, 7)) {
                    pending = new Channel();
                    int comma = line.lastIndexOf(',');
                    pending.name = comma >= 0 ? line.substring(comma + 1).trim() : Str.get(R.string.hql_channel);
                    Matcher m = ATTR.matcher(comma >= 0 ? line.substring(0, comma) : line);
                    while (m.find()) {
                        if ("tvg-logo".equals(m.group(1))) pending.logo = m.group(2);
                        else if ("group-title".equals(m.group(1))) pending.group = m.group(2);
                        else if ("tvg-id".equals(m.group(1)) && !m.group(2).trim().isEmpty()) pending.epg = m.group(2).trim();
                    }
                } else if (!line.startsWith("#")) {
                    Channel ch = pending != null ? pending : new Channel();
                    if (ch.name == null) ch.name = line;
                    ch.url = line;
                    ch.urls.add(line);
                    out.add(ch);
                    pending = null;
                }
            }
        }
        return out;
    }
}
