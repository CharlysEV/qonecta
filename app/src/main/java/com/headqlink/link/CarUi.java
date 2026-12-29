package com.headqlink.link;

import android.app.Presentation;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Display;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;
import android.view.ViewGroup;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.andrerinas.openheadunit.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Interfaz propia en la pantalla del coche (modo "Android Auto ampliado"): un panel fijo a la
 * izquierda, del lado del conductor (botones y batería del móvil) y, a su derecha, Android Auto o
 * una pantalla nuestra (fotos, vídeos, web, TV, juegos). Se dibuja en un VirtualDisplay
 * propio que GlFrameRelay mezcla con la imagen de AA; los toques del coche se entregan
 * directamente a estas vistas. El color del panel se ajusta desde el móvil para fundirse con las
 * barras del coche.
 *
 * Pendiente (fases finales): bloquear el vídeo con el coche en marcha.
 */
final class CarUi {
    /** Qué se ve en la zona de contenido. */
    interface Listener {
        void onAaVisible(boolean visible);

        /** Ancho del panel junto a AA (completo, o la pestaña si se ha ocultado). */
        default void onPanelWidth(int width) {
        }

        /**
         * Zona de AA en la pantalla del coche: desde x, w de ancho (hasta el borde derecho, o la mitad con la pantalla
         * partida).
         */
        default void onAaRegion(int x, int w) {
            onPanelWidth(x);
        }

        /** Color del panel (fondo de las esquinas redondeadas de AA). */
        default void onPanelColor(int color) {
        }

        /**
         * Tarjetas sobre AA: cada una {x, y, ancho, alto} en px de la pantalla del coche, o null si no hay ninguna. Sus
         * trozos de nuestra interfaz se pintan encima de la imagen de AA (GlFrameRelay) y sus toques vienen aquí.
         */
        default void onFloatRects(int[][] rects) {
        }
    }

    /** Instancia en marcha, para ajustar el color del panel en vivo desde el móvil. */
    private static volatile CarUi current;

    private final Context ctx;
    private final int width;
    private final int height;
    private final int panelW;
    private final int dpi;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());

    private VirtualDisplay vd;
    /** Dibuja la interfaz en el vídeo con la pantalla del móvil apagada (Android deja de componer la pantalla virtual). */
    private PhoneOffRenderer phoneOff;
    private Presentation pres;
    private FrameLayout content;
    private View panel;
    private int panelColor;
    /** El gris del panel elegido en Ajustes (el de noche; de día el panel es claro: CarTheme.panelColor). */
    private int panelGray;
    private TextView battery;
    /** Batería del móvil (ACTION_BATTERY_CHANGED), para la barra de iconos: -1 si aún no se sabe. */
    private int phoneLevel = -1;
    private boolean phoneCharging;
    private final List<LinearLayout> navButtons = new ArrayList<>();
    /** Los botones de Home Assistant fijados en la barra (HomeAssistant.pinned), al final de la lista. */
    private final List<LinearLayout> haButtons = new ArrayList<>();
    /** Ancho del panel reducido (solo iconos) mientras algo ocupa la pantalla grande. */
    private static final int COMPACT_W = 96;
    /** «Tamaño de los iconos de la barra» (Config.railIcons: 0 normal, 1 grande, 2 muy grande) y el ancho que da. */
    private int railIcons;
    private int railPx = COMPACT_W;
    private boolean compact;
    /**
     * Juego a pantalla completa (Juegos › consola › «Pantalla completa»): ni panel ni barra de iconos, y nuestra pantalla
     * ocupa todo el ancho. Solo con una pantalla nuestra (no con AA ni con la pantalla partida); al abrir otra se quita.
     */
    private boolean immersive;
    /**
     * Panel minimizado (con AA en pantalla): queda la barra de iconos. No una pestaña en el borde: el
     * coche puede quedarse los toques de su borde izquierdo para su propio gesto. Se despliega con «»», tocando el icono de AA o deslizando hacia la derecha.
     */
    private static final long AUTO_HIDE_MS = 8000;
    private boolean autoHide;
    private boolean hidden;
    private View expand;
    /** «Barra lateral siempre visible» (Config.railAlways, #195); apagado, la pestaña del borde saca y guarda el panel. */
    private boolean railAlways = true;
    private TextView edgeTab;
    private int[] edgeTabRect;
    private View radioMini;
    private ImageView radioLogo;
    private FrameLayout root;
    private float swipeX = -1;
    private final Runnable radioChanged = () -> main.post(this::renderRadioMini);
    /** «Seguir con la radio al conectar»: unos segundos después de abrir, cuando el audio del coche ya está. */
    private final Runnable resumeRadio = this::resumeRadioNow;
    static final long RADIO_RESUME_DELAY_MS = 3000;
    // Aviso del plan de carga (RoutePlanner): tarjeta ámbar abajo en el panel, por encima de Android Auto.
    private LinearLayout alertCard;
    private TextView alertTitle;
    private AlertIcon alertIcon;
    private TextView alertText;
    private View alertGo;
    /** «Cancelar» (solo con el aviso de la batería calentándose) y «Ruta» (no en los de la batería). */
    private View alertCancel;
    private View alertRoute;
    private boolean alertPending;
    /**
     * El aviso ya se vio (estuvo a la vista y el panel se recogió): no vuelve a salir al cambiar de pantalla; queda el
     * botón Coche en ámbar hasta abrirla o hasta ALERT_KEEP_MS.
     */
    private boolean alertSeen;
    /** El panel se despliega para enseñar el aviso y se vuelve a ocultar pasado esto (si se oculta solo). */
    private static final long ALERT_SHOW_MS = 20_000;
    /** Sin tocarlo, el aviso se quita pasado esto (sigue en la pestaña Ruta). */
    private static final long ALERT_KEEP_MS = 10 * 60_000L;
    private final Runnable alertExpire = this::clearAlert;
    /** Pasado ALERT_SHOW_MS a la vista, el aviso cuenta como visto aunque el panel no se recoja (sin ocultado automático). */
    private final Runnable alertSeenTask = () -> {
        if (!alertPending || alertSeen) return;
        alertSeen = true;
        renderAlert();
    };
    private final RoutePlanner.ChargeAlertListener chargeAlert = (title, text, kind) -> main.post(() -> {
        if (kind == RoutePlanner.ALERT_ENDED) showTripEnded(title, text);
        else showAlert(title, text, kind);
    });
    // Destino de Google Maps y sus preguntas: tarjeta flotante encima de AA (el panel no se despliega: AA no se recoloca).
    private LinearLayout guessCard;
    private static final int GUESS_W = 480;
    /**
     * La tarjeta del planificador que se ve ahora, para volver a pintarla al rehacer la interfaz (día o noche): la nueva
     * nace vacía. replaying: se está volviendo a pintar (no se reinician la cuenta atrás ni el tiempo de la tarjeta).
     */
    private Runnable guessReplay;
    private boolean replaying;
    /** Qué tarjeta del planificador es (para el log, sin su texto) y dónde se puso la última vez. */
    private String guessKind = "";
    private String guessPlaced = "";
    /** El aviso del plan que se ve ahora (título, texto, tipo), por lo mismo. */
    private Object[] alertShown;
    private TextView guessTitle;
    private TextView guessText;
    private LinearLayout guessBtns;
    private boolean guessPending;
    private final Runnable guessExpire = this::clearGuess;
    private final RoutePlanner.DestGuessListener destGuess = new RoutePlanner.DestGuessListener() {
        @Override
        public void onDestAsk(java.util.List<DestGuess.Candidate> options, double mapsKm) {
            main.post(() -> showGuess(options, mapsKm));
        }

        @Override
        public void onMapsRoute(String name, double mapsKm, int stops, String first, double arrivalPct, boolean noCharger) {
            main.post(() -> showMapsRoute(name, mapsKm, stops, first, arrivalPct, noCharger));
        }

        @Override
        public void onDestStopsFailed() {
            main.post(CarUi.this::showGuessStopsFailed);
        }

        @Override
        public void onPlannedTrip(String name, int stops) {
            main.post(() -> showPlannedTrip(name, stops));
        }

        @Override
        public void onMapsGone() {
            main.post(() -> {
                if (!guessPending) return;
                L.i("CarUi: Google Maps ya no navega: quito la tarjeta «" + guessKind + "»");
                clearGuess();
            });
        }

    };
    private final Runnable hideTask = () -> setHidden(true);
    /** AA ya ha dado imagen; antes, en su zona se ve la animación de carga. */
    private boolean aaReady;
    private SplashView splash;
    private volatile boolean aaShown = true;
    /** Tarjeta flotante sobre AA (próxima parada) y la zona de AA en la que se mueve. */
    private FloatCard floatCard;
    private int aaRegX;
    private int aaRegW;
    /**
     * Los trozos de nuestra capa encima de AA, uno por tarjeta, sin pisarse: la de la próxima parada (floatRect), la del
     * planificador (guessRect, en la misma columna de la derecha, debajo o encima de la otra) y el cartel de la imagen
     * (infoRect, arriba en el centro). sentRects: lo último que se mandó al relay.
     */
    private volatile int[] floatRect;
    private volatile int[] guessRect;
    private volatile int[] infoRect;
    private int[][] sentRects;
    /** Se está arrastrando la tarjeta de la próxima parada: ni se recoloca sola ni se apunta cada paso en el log. */
    private boolean dragging;
    private int dragLeft;
    private int dragTop;
    private static final int FLOAT_MARGIN = 20;
    /** La tarjeta flotante recién puesta tarda un par de fotogramas en estar pintada: su trozo va al relay pasado esto. */
    private static final long FLOAT_DRAW_MS = 150;
    private long floatShownAtMs;
    private final Runnable floatLater = this::refreshFloat;
    private static final long FLOAT_TICK_MS = 5000;
    private final Runnable floatTick = new Runnable() {
        @Override
        public void run() {
            refreshFloat();
            main.postDelayed(this, FLOAT_TICK_MS);
        }
    };
    /**
     * Pantalla partida (lo pide el usuario con el botón de la barra en Web, Vídeos o TV): AA a la izquierda, junto a la
     * barra, y nuestra pantalla a la derecha (splitAaWidth). Dura la sesión con el coche: al volver a una de esas
     * pantallas, sigue partida; en la sesión siguiente empieza sin partir.
     */
    private static volatile boolean split;
    private LinearLayout splitButton;
    /** Aviso de la pantalla partida abierto (o null). */
    private View splitWarning;
    /** Aviso aceptado en esta sesión: se pide una vez por sesión con el coche. */
    private boolean splitAccepted;
    /**
     * Pantalla partida con la sección Coche: sus tarjetas están pensadas para todo el ancho y en la mitad se montan. La
     * sección se dibuja a NARROW_MIN_W (o más) y se escala a lo que hay (contentScale < 1); el Host le da ese ancho
     * virtual.
     */
    static final int NARROW_MIN_W = 1100;
    private float contentScale = 1f;

    /** Puro: escala de la sección Coche para un ancho de contenido dado (1 si cabe). */
    static float narrowScale(String name, int contentW) {
        // Ya no se encoge: las pestañas de Coche se ponen en una columna a tamaño real (CarKit.narrow).
        return 1f;
    }
    /** Panel a la derecha (Ajustes): AA y nuestras pantallas a su izquierda. */
    private boolean panelRight;
    /** Pantalla partida con AA en la otra mitad (Ajustes o el botón ⇄): nuestra pantalla junto al panel. */
    private boolean aaRight;
    private LinearLayout swapButton;
    /** Datos en la barra de iconos (hora, temperatura exterior y batería del coche), solo con el panel reducido. */
    private LinearLayout railInfo;
    private TextView railTemp;
    private TextView railSoc;
    private TextView railCarSoc;
    private final Runnable railTick = () -> {
        if (renderRailInfo()) fitPanelButtons(true, layoutPanelW());
        else if (renderPanelBattery()) fitPanelButtons(false, layoutPanelW());
    };
    private CarScreen screen;
    private String screenName = "aa";
    /**
     * Día o noche, como Android Auto: AapService avisa cada vez que le manda a AA el modo (NightModeManager). Al cambiar,
     * la interfaz se rehace entera con la otra paleta (CarTheme) y vuelve a la misma pantalla.
     */
    private final BroadcastReceiver nightReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            boolean isNight = i.getBooleanExtra("isNight", true);
            main.post(() -> applyNight(isNight));
        }
    };
    private boolean nightRegistered;

    private void applyNight(boolean isNight) {
        if (!CarTheme.apply(isNight) || pres == null) return;
        // Con un vídeo, una página o un juego en curso, rehacer la pantalla los cortaría (un túnel cambiaba a noche y el
        // navegador volvía a su inicio en mitad de un vídeo): los colores nuevos, al salir de ella (open).
        if (screen != null && screen.keepOnThemeChange()) {
            themePending = true;
            L.i("CarUi: modo " + (isNight ? "noche" : "día") + " (como Android Auto): al salir de " + screenName);
            return;
        }
        themePending = false;
        L.i("CarUi: modo " + (isNight ? "noche" : "día") + " (como Android Auto)");
        rebuild();
    }

    /** Cambio de día o noche aplazado (applyNight): se aplica al abrir otra pantalla. */
    private boolean themePending;

    /** Rehace la interfaz entera con los colores de ahora (CarTheme) y vuelve a la misma pantalla. */
    private void rebuild() {
        panelColor = CarTheme.panelColor(panelGray);
        listener.onPanelColor(panelColor);
        String name = screenName == null ? "aa" : screenName;
        boolean wasHidden = hidden;
        // Un juego a pantalla completa se cierra con la interfaz vieja: el panel vuelve en la nueva y, con él, el aviso
        // del plan que esperaba (al final). Así el juego, al pararse, no recoloca la interfaz que se tira.
        boolean fromImmersive = immersive;
        immersive = false;
        if (screen != null) screen.destroy();
        screen = null;
        if (splash != null) splash.stop();
        splash = null;
        // El aviso abierto se va con la interfaz vieja, y el deslizamiento del panel con el panel viejo.
        splitWarning = null;
        stopPanelSlide();
        // El cartel de la imagen también: el siguiente se crea en la interfaz nueva. Si no, se escribía en el viejo (ya
        // fuera de pantalla) y el relay pintaba encima de AA ese hueco de nuestra capa: un recuadro del color del fondo.
        main.removeCallbacks(hideVideoInfo);
        hideVideoInfo.run();
        videoInfo = null;
        // Si el cartel estaba a la vista (un mensaje de Claude, la resolución…), vuelve en la interfaz nueva.
        if (infoText != null && android.os.SystemClock.uptimeMillis() < infoUntil) {
            String again = infoText;
            // Tras el marcador (que se vuelve a poner con un post más abajo), para quedar debajo de él.
            main.postDelayed(() -> showVideoInfoNow(again), 100);
        }
        main.removeCallbacks(hideCableHint);
        cableHint = null;
        // El marcador de la imagen, también: se vuelve a crear en la interfaz nueva.
        main.removeCallbacks(hudTick);
        hudView = null;
        hudRect = null;
        main.post(hudTick);
        pres.setContentView(buildRoot(pres.getContext()));
        open(name);
        if (wasHidden && "aa".equals(name)) setHidden(true);
        // Las tarjetas nuevas nacen vacías: se vuelven a pintar las que se veían, con los colores de ahora.
        replaying = true;
        try {
            if (alertPending && alertShown != null) showAlert((String) alertShown[0], (String) alertShown[1], (Integer) alertShown[2]);
            if (guessPending && guessReplay != null) guessReplay.run();
        } finally {
            replaying = false;
        }
        if (fromImmersive) alertAfterImmersive();
    }

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            showBattery(i);
        }
    };

    // Gesto en curso (los toques del coche llegan como acciones sueltas).
    private long downTime;

    CarUi(Context ctx, int width, int height, int panelW, int dpi, Listener listener) {
        this(ctx, width, height, panelW, dpi, 1f, listener);
    }

    /**
     * width x height: el lienzo de la interfaz; uiScale: lienzo → pantalla del coche (UiScale, 1 en el C10). Con la
     * interfaz reducida, CarStyle agranda lo que se toca y el texto pequeño (touch, textPx).
     */
    CarUi(Context ctx, int width, int height, int panelW, int dpi, float uiScale, Listener listener) {
        // Pantalla pequeña: la que con la escala automática se reduciría (la del coche es el lienzo por la escala).
        CarStyle.setUiScale(uiScale, UiScale.forCar(UiScale.toCar(width, uiScale), UiScale.toCar(height, uiScale), 0) < 1f);
        splitRoom = UiScale.toCar(width, uiScale) >= SPLIT_MIN_CAR_W;
        this.ctx = ctx.getApplicationContext();
        this.width = width;
        this.height = height;
        this.panelW = panelW;
        this.dpi = dpi;
        this.listener = listener;
        Config cfg = new Config(ctx);
        CarTheme.setFixedPanel(cfg.panelFixedColor());
        CarTheme.setPanelAlpha(cfg.panelAlpha());
        this.panelRight = cfg.panelRight();
        this.aaRight = cfg.splitAaRight();
        this.panelGray = cfg.panelColor();
        this.panelColor = CarTheme.panelColor(panelGray);
        this.autoHide = cfg.panelAutoHide();
        this.railIcons = cfg.railIcons();
        this.railPx = railWidth(railIcons);
        this.railAlways = cfg.railAlways();
        // Sesión nueva: sin partir, hasta aceptar otra vez el aviso.
        split = false;
    }

    /** Color del panel en vivo (ajuste del móvil); no hace nada si el modo ampliado no está en marcha. */
    static void applyPanelColor(int color) {
        CarUi ui = current;
        if (ui != null) ui.main.post(() -> {
            ui.panelGray = color;
            ui.panelColor = CarTheme.panelColor(color);
            if (ui.panel != null) ui.panel.setBackgroundColor(ui.panelColor);
            if (ui.content != null) ui.content.setBackgroundColor(ui.panelColor);
            ui.listener.onPanelColor(ui.panelColor);
            ui.markNav();
        });
    }

    /** Primer frame de AA: fuera la animación de carga (AA ya la tapa; así deja de dibujarse). */
    void onAaReady() {
        main.post(() -> {
            aaReady = true;
            if (splash != null) {
                splash.stop();
                if (splash.getParent() == content) content.removeView(splash);
                splash = null;
            }
        });
    }

    /** Cambia a la pestaña de AA con el panel ya minimizado. */
    static void switchToAa() {
        CarUi ui = current;
        if (ui != null) ui.main.post(() -> {
            // Pantalla partida: el navegador ya se ve en AA, al lado; se queda partida (no a pantalla completa).
            if (ui.splitActive()) {
                L.i("CarUi: navegador abierto con la pantalla partida: sigue partida (AA ya se ve)");
                return;
            }
            ui.open("aa");
            ui.setHidden(true);
        });
    }

    /** Ocultar el panel solo: en vivo desde Ajustes (coche o móvil). */
    /** Color fijo de la barra (0 = automático) elegido en Ajustes: se aplica al momento rehaciendo la interfaz. */
    static void applyPanelFixed(int color) {
        CarTheme.setFixedPanel(color);
        CarUi ui = current;
        if (ui != null) ui.main.post(() -> {
            L.i("CarUi: color de la barra " + (color == 0 ? "automático (día y noche)" : String.format("fijo #%06X", color & 0xFFFFFF)));
            if (ui.pres != null) ui.rebuild();
        });
    }

    /** Transparencia del panel (0-100) elegida en Ajustes: al momento. */
    static void applyPanelAlpha(int pct) {
        CarTheme.setPanelAlpha(pct);
        CarUi ui = current;
        if (ui != null) ui.main.post(() -> {
            L.i("CarUi: transparencia del panel " + pct + " %");
            if (ui.pres != null) ui.rebuild();
        });
    }

    /** Panel a la derecha o a la izquierda (Ajustes): se rehace la interfaz y AA se recoloca. */
    static void applyPanelRight(boolean right) {
        CarUi ui = current;
        if (ui != null) ui.main.post(() -> {
            ui.panelRight = right;
            L.i("CarUi: panel a la " + (right ? "derecha" : "izquierda"));
            if (ui.pres != null) ui.rebuild();
        });
    }

    /** «Tamaño de los iconos de la barra» (Ajustes): la barra cambia de ancho, la interfaz se rehace y AA se recoloca. */
    static void applyRailIcons(int level) {
        CarUi ui = current;
        if (ui != null) ui.main.post(() -> {
            if (ui.railIcons == level) return;
            ui.railIcons = level;
            ui.railPx = railWidth(level);
            L.i("CarUi: iconos de la barra " + (level >= 2 ? "muy grandes" : level == 1 ? "grandes" : "normales")
                    + " (barra de " + ui.railPx + " px)");
            if (ui.pres != null) ui.rebuild();
        });
    }

    /** «Barra lateral siempre visible» (Ajustes, #195): al momento; AA se recoloca una sola vez, al cambiar la opción. */
    static void applyRailAlways(boolean on) {
        CarUi ui = current;
        if (ui != null) ui.main.post(() -> {
            if (ui.railAlways == on) return;
            ui.railAlways = on;
            L.i("CarUi: barra lateral siempre visible " + (on ? "sí" : "no"));
            if (ui.pres == null) return;
            ui.stopPanelSlide();
            ui.applyLayout();
            ui.scheduleHide();
        });
    }

    /**
     * ¿Toca la barra que desaparece? Con AA a pantalla completa, y en la Web, la TV y los vídeos (lo pidió el del #195),
     * nunca con la pantalla partida. Lo de debajo se queda con todo el ancho, esté el panel fuera o recogido, así que
     * sacarlo y guardarlo no lo rehace.
     */
    private boolean railAway() {
        return !railAlways && !splitActive() && (panelOverAa() || !aaShown && railAwayScreen(screenName));
    }

    /**
     * Puro: nuestras pantallas en las que la barra puede desaparecer. Los juegos no: ya tienen su pantalla completa, y la
     * pestaña caería encima de la cruceta; las demás (Coche, Ajustes…) llevan contenido pegado a ese borde.
     */
    static boolean railAwayScreen(String name) {
        return "web".equals(name) || "tv".equals(name) || "videos".equals(name);
    }

    /** Lo que se ve del panel recogido encima de AA: la barra de iconos o, si desaparece, nada. */
    private int foldedW() {
        return railAway() ? 0 : railPx;
    }

    /** Puro: la pestaña del borde, {x, y, w, h}: pegada a lo que se ve del panel (shown px), centrada en alto. */
    static int[] edgeTabPlace(int width, int height, int shown, int w, int h, boolean panelRight) {
        return new int[]{panelRight ? width - shown - w : shown, (height - h) / 2, w, h};
    }

    private View buildEdgeTab(Context c) {
        // Más clara (o más oscura) que el panel: encima de un mapa tiene que verse.
        boolean dark = CarTheme.isDark(panelColor);
        TextView t = CarStyle.text(c, "", 64, dark ? 0xFFFFFFFF : 0xFF1B1D20);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setBackgroundColor(dark ? 0xFF43474D : 0xFFD3D7DC);
        t.setContentDescription(Str.get(R.string.hql_rail_always));
        t.setVisibility(View.GONE);
        t.setOnClickListener(v -> {
            setHidden(!hidden);
            scheduleHide();
        });
        edgeTab = t;
        return t;
    }

    /** Coloca la pestaña del borde junto al panel (o la quita) y deja su trozo listo para el relay. */
    private void placeEdgeTab() {
        if (edgeTab == null) return;
        if (!railAway() || immersive) {
            edgeTab.setVisibility(View.GONE);
            edgeTabRect = null;
            return;
        }
        int shown = slideW >= 0 ? slideW : hidden ? 0 : layoutPanelW();
        int[] r = edgeTabPlace(width, height, shown, CarStyle.touch(48), CarStyle.touch(150), panelRight);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) edgeTab.getLayoutParams();
        lp.leftMargin = r[0];
        lp.topMargin = r[1];
        lp.width = r[2];
        lp.height = r[3];
        edgeTab.setLayoutParams(lp);
        // La flecha apunta hacia donde irá el panel.
        edgeTab.setText(hidden != panelRight ? "›" : "‹");
        edgeTab.setVisibility(View.VISIBLE);
        edgeTabRect = r;
    }

    /** Puro: ancho de la barra de iconos (px del lienzo) para cada tamaño de iconos: 0 normal, 1 grande, 2 muy grande. */
    static int railWidth(int level) {
        return level >= 2 ? 144 : level == 1 ? 120 : COMPACT_W;
    }

    /** «Android Auto a la derecha» de la pantalla partida (Ajustes): AA cambia de mitad al momento, sin rehacerse. */
    static void applySplitAaRight(boolean right) {
        CarUi ui = current;
        if (ui != null) ui.main.post(() -> {
            if (ui.aaRight == right) return;
            ui.aaRight = right;
            L.i("CarUi: pantalla partida con AA a la " + (right ? "derecha" : "izquierda"));
            if (ui.pres != null) ui.applyLayout();
        });
    }

    /** Botones del panel (cuáles y en qué orden) cambiados en Ajustes: se rehace el panel. */
    static void applyPanelButtons() {
        CarUi ui = current;
        if (ui != null) ui.main.post(() -> {
            L.i("CarUi: botones del panel " + new Config(ui.ctx).panelButtons());
            if (ui.pres != null) ui.rebuild();
        });
    }

    /** La interfaz propia está en marcha (la radio puesta desde Android Auto la para ella al cerrarse, no él). */
    static boolean running() {
        return current != null;
    }

    /** Fotogramas por segundo de la sesión (los del vídeo al coche: 30 o 60 según la fluidez); 30 si no hay sesión. */
    static int frameRate() {
        CarUi ui = current;
        return ui != null && ui.refreshHz > 0 ? Math.round(ui.refreshHz) : 30;
    }

    /** Juego NES en marcha (o no): la interfaz la dibuja HeadQLink con cada fotograma (PhoneOffRenderer forzado). */
    static void gameDrawing(boolean on) {
        // Con un emulador, el vídeo al coche sube a 60 fps; sin él, 30 (VideoPipeline.contentCap).
        VideoPipeline.setGameMode(on);
        gaming = on;
        CarUi g = current;
        if (g != null) g.main.post(g::aaForGame);
        // Con mando Bluetooth, la pantalla del móvil negra y quieta (cada botón la encendería: TouchService.gameCover).
        TouchService.gameCover(on);
        CarUi ui = current;
        if (ui != null) ui.main.post(() -> {
            if (ui.phoneOff != null) ui.phoneOff.setForced(on);
        });
    }

    /** Hay un juego en marcha (gameDrawing). */
    private static volatile boolean gaming;
    /** El vídeo de AA está en pausa por un juego a pantalla completa (foco de vídeo en nativo). */
    private boolean aaPausedForGame;

    /**
     * Hilo principal: con un juego, o con la TV o un vídeo a pantalla completa, AA no se ve pero seguía mandando y
     * decodificándose su vídeo (GPU, calor y tirones): se le quita el foco de vídeo. Al acabar, o con la pantalla partida
     * (AA a la vista), se le devuelve y manda una imagen nueva. Con el resto de pantallas AA sigue vivo (16-10: el
     * conductor lo quiere siempre activo salvo con lo pesado).
     */
    private void aaForGame() {
        boolean video = compact && ("tv".equals(screenName) || "videos".equals(screenName));
        boolean want = (gaming || video) && !splitActive();
        if (want == aaPausedForGame) return;
        com.andrerinas.openheadunit.connection.CommManager cm = com.andrerinas.openheadunit.App.Companion.provide(ctx).getCommManager();
        if (!cm.isConnected()) {
            aaPausedForGame = false;
            return;
        }
        aaPausedForGame = want;
        aaGameGen = cm.getTransportGeneration();
        cm.send(new com.andrerinas.openheadunit.aap.protocol.messages.VideoFocusEvent(!want, true));
        L.i("CarUi: vídeo de Android Auto " + (want ? "en pausa mientras " + (gaming ? "se juega" : "se ve la TV o un vídeo") + " a pantalla completa"
                : "de vuelta (fin del juego o del vídeo, otra pantalla o pantalla partida)"));
        main.removeCallbacks(aaGamePing);
        if (want) main.postDelayed(aaGamePing, AA_GAME_PING_MS);
    }

    /**
     * Con el vídeo de AA en pausa por el juego: un ping cada 5 s (sin vídeo ni nada que oír, AA se cerraba a los ~17 s:
     * 16/10, 14:06), y si AA se ha relanzado igualmente (otra conexión), se le vuelve a quitar el vídeo.
     */
    private static final long AA_GAME_PING_MS = 5_000;
    private int aaGameGen;
    private final Runnable aaGamePing = new Runnable() {
        @Override
        public void run() {
            // Solo la interfaz en uso (si no, este ping es de una interfaz vieja y ya no hay nada que pausar).
            if (!aaPausedForGame || current != CarUi.this) {
                aaPausedForGame = false;
                return;
            }
            com.andrerinas.openheadunit.connection.CommManager cm = com.andrerinas.openheadunit.App.Companion.provide(ctx).getCommManager();
            if (cm.isConnected()) {
                if (cm.getTransportGeneration() != aaGameGen) {
                    aaGameGen = cm.getTransportGeneration();
                    cm.send(new com.andrerinas.openheadunit.aap.protocol.messages.VideoFocusEvent(false, true));
                    L.i("CarUi: Android Auto se ha relanzado durante el juego: su vídeo, otra vez en pausa");
                }
                AaPark.ping(cm);
            }
            main.postDelayed(this, AA_GAME_PING_MS);
        }
    };

    /** Hilo principal: el juego tiene fotograma nuevo; se dibuja ya, sin esperar al ritmo de la pantalla del móvil. */
    static void gameFrame() {
        CarUi ui = current;
        if (ui != null && ui.phoneOff != null) ui.phoneOff.requestDraw();
    }

    static void applyAutoHide(boolean on) {
        CarUi ui = current;
        if (ui != null) ui.main.post(() -> {
            ui.autoHide = on;
            if (!on) ui.main.removeCallbacks(ui.hideTask);
        });
    }

    int contentWidth() {
        int pw = layoutPanelW();
        return width - sideW() - (splitActive() ? splitAaWidth(width, height, pw, dpi) : 0);
    }

    /**
     * Pantallas que se pueden poner junto a AA: la sección Coche (instrumentos: vale en marcha), la guía del camino y las de
     * ocio.
     */
    static boolean splitCapable(String name) {
        return splitRoom && ("car".equals(name) || "guide".equals(name) || "web".equals(name) || "videos".equals(name)
                || "tv".equals(name) || "karaoke".equals(name) || "companion".equals(name));
    }

    /**
     * Ancho de la pantalla del coche (px) por debajo del cual no se parte: en el T03 (1024) la columna de Qonecta+ se
     * quedaba en ~340 px con la letra diminuta, y Android Auto, estrecho.
     */
    static final int SPLIT_MIN_CAR_W = 1280;
    /** La pantalla de esta sesión es lo bastante ancha para partirla (CarUi, al crearse). */
    private static volatile boolean splitRoom = true;

    /**
     * El aviso (mejor parado, bajo tu responsabilidad) es para el ocio; la sección Coche y la guía del camino (se escucha
     * y se mira de un vistazo) son para ir conduciendo.
     */
    static boolean splitNeedsWarning(String name) {
        return splitCapable(name) && !"car".equals(name) && !"guide".equals(name);
    }

    /**
     * Ancho mínimo de AA con la pantalla partida. Más estrecho, AA pasa a su diseño de tarjetas (mapa arriba, tiempo y
     * música debajo) y Google Maps se queda en modo reducido: no se mueve ni deja buscar, porque cada toque solo le pide a
     * AA más sitio (requestIncreaseContentArea) y AA no se lo da. Medido en el C10 (1920x882, 200 dpi): falla a 912 px y
     * va bien a 950. Con margen: 800 dp y 1,15 veces el alto.
     */
    static final int SPLIT_MIN_AA_DP = 800;
    static final float SPLIT_MIN_AA_ASPECT = 1.15f;
    /** Lo mínimo que se deja a nuestra pantalla al lado. */
    static final int SPLIT_MIN_SCREEN_W = 560;

    /** Ancho de AA con la pantalla partida: la mitad de lo que deja la barra, sin bajar del mínimo de Maps (puro). */
    static int splitAaWidth(int width, int height, int railW, int dpi) {
        int free = width - railW;
        int min = Math.max(Math.round(SPLIT_MIN_AA_DP * dpi / 160f), Math.round(height * SPLIT_MIN_AA_ASPECT));
        return Math.min(Math.max(free / 2, min), Math.max(free / 2, free - SPLIT_MIN_SCREEN_W));
    }

    /**
     * Puro: dónde empiezan AA y nuestra pantalla (px del lienzo): {x de AA, x de nuestra pantalla}. side: lo que ocupa el
     * panel o la barra; aaW: ancho de AA con la pantalla partida (0 sin partir). De serie AA va junto al panel y nuestra
     * pantalla detrás; con aaRight (solo partida), al revés: nuestra pantalla junto al panel y AA en la otra mitad.
     */
    static int[] splitPlaces(int width, int side, int aaW, boolean panelRight, boolean aaRight) {
        int start = panelRight ? 0 : side;
        if (aaW > 0 && aaRight) return new int[]{start + width - side - aaW, start};
        return new int[]{start, start + aaW};
    }

    /** ¿Se ve ahora la pantalla partida? (pedida y con una pantalla que la admite abierta) */
    private boolean splitActive() {
        return split && screen != null && splitCapable(screenName);
    }

    /** Pantalla partida con AA en la otra mitad (AaPassthroughSource: AA conserva su ancho al cambiar de lado). */
    boolean aaOnFarSide() {
        return aaRight && splitActive();
    }

    /** ¿Se ve AA? Sola o junto a nuestra pantalla (partida). */
    boolean aaVisible() {
        return aaShown || splitActive();
    }

    /** Ancho de la barra o del panel tal como se colocan ahora (con la pantalla partida, la barra de iconos). */
    private int layoutPanelW() {
        return splitActive() ? railPx : currentPanelW();
    }

    /** Barra de iconos: con una pantalla propia a lo grande (compact) o con el panel minimizado (hidden). */
    private boolean rail() {
        return hidden || compact;
    }

    private int currentPanelW() {
        return rail() ? railPx : panelW;
    }

    /**
     * Con AA a pantalla completa (sin partir ni pantalla nuestra), el panel desplegado va encima de AA: AA se queda con el
     * tamaño de la barra de iconos y no se rehace al abrir o cerrar el panel (16-10: «pasa de 0 a 1»). El panel se desliza
     * (slidePanel) y el relay pinta su trozo de nuestra capa encima de AA (panelRect).
     */
    private boolean panelOverAa() {
        return aaShown && !splitActive() && !compact;
    }

    /**
     * Lo que ocupa el panel al lado de AA o de nuestra pantalla: con el panel encima de AA, solo la barra; con un juego a
     * pantalla completa, nada.
     */
    private int sideW() {
        if (immersive) return 0;
        if (railAway()) return 0;
        return panelOverAa() ? railPx : layoutPanelW();
    }

    /** Recoloca panel y contenido y pone el panel como barra de iconos o completo. */
    private void applyLayout() {
        boolean sp = splitActive();
        int pw = layoutPanelW();
        boolean rail = sp || rail();
        panel.getLayoutParams().width = pw;
        panel.requestLayout();
        // Juego a pantalla completa: sin panel (ni barra de iconos); el resto se coloca igual, para cuando vuelva.
        panel.setVisibility(immersive || railAway() && hidden ? View.GONE : View.VISIBLE);
        for (LinearLayout b : labelledButtons()) {
            b.getChildAt(1).setVisibility(rail ? View.GONE : View.VISIBLE);
            b.setGravity(rail ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
            b.setPadding(rail ? 0 : 18, 0, rail ? 0 : 14, 0);
        }
        battery.setVisibility(rail ? View.GONE : View.VISIBLE);
        railInfo.setVisibility(rail ? View.VISIBLE : View.GONE);
        if (rail) renderRailInfo();
        else renderPanelBattery();
        expand.setVisibility(hidden ? View.VISIBLE : View.GONE);
        renderAlert();
        // Con la interfaz reducida, la barra de iconos con menos margen: los botones, más anchos (mínimo táctil).
        int railPad = CarStyle.scaled() ? 6 : 12;
        panel.setPadding(rail ? railPad : 20, 20, rail ? railPad : 20, 20);
        renderRadioMini();
        int aaW = sp ? splitAaWidth(width, height, pw, dpi) : 0;
        // Con el panel encima de AA, AA y el contenido empiezan tras la barra aunque el panel esté desplegado.
        int side = sideW();
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) content.getLayoutParams();
        // Con el panel a la derecha, AA va pegado al borde izquierdo y nuestra pantalla entre AA y el panel; con la pantalla
        // partida y AA en la otra mitad, nuestra pantalla junto al panel (splitPlaces).
        int[] at = splitPlaces(width, side, aaW, panelRight, aaRight);
        int aaX = at[0];
        lp.leftMargin = at[1];
        lp.width = width - side - aaW;
        content.setLayoutParams(lp);
        renderSplitButton(rail);
        fitPanelButtons(rail, pw);
        // Solo importa a AA cuando se ve: con una pantalla nuestra delante, AA se queda como estaba. Cada cambio de márgenes
        // lo reinicia (16-10: pantalla negra con su logo al volver de Coche, Web, TV o Juegos).
        if (sp) {
            listener.onAaRegion(aaX, aaW);
            aaRegX = aaX;
            aaRegW = aaW;
        } else if (aaShown) {
            listener.onAaRegion(aaX, width - side);
            aaRegX = aaX;
            aaRegW = width - side;
        }
        updatePanelRect();
        refreshFloat();
    }

    /** En la barra reducida, todos los botones guardan la misma separación y cabe la flecha inferior. */
    private void fitPanelButtons(boolean rail, int panelWidth) {
        int buttonHeight = 72;
        int buttons = navButtons.size() + haButtons.size() + (splitButton.getVisibility() == View.VISIBLE ? 1 : 0)
                + (swapButton != null && swapButton.getVisibility() == View.VISIBLE ? 1 : 0);
        if (rail) {
            railInfo.measure(View.MeasureSpec.makeMeasureSpec(Math.max(1, panelWidth - 24), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int footer = railInfo.getMeasuredHeight() + (hidden ? CarStyle.touch(72) : 0);
            buttonHeight = navButtonHeight(CarStyle.uiScale(), true, height - 40 - footer, buttons, railIcons);
        } else if (CarStyle.scaled()) {
            // Interfaz reducida (T03): los botones crecen hasta el mínimo táctil si caben (con la batería y la radio).
            battery.measure(View.MeasureSpec.makeMeasureSpec(Math.max(1, panelWidth - 40), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int footer = battery.getMeasuredHeight() + (radioMini != null && radioMini.getVisibility() == View.VISIBLE
                    ? radioMini.getLayoutParams().height + 6 : 0);
            buttonHeight = navButtonHeight(CarStyle.uiScale(), false, height - 40 - footer, buttons, railIcons);
        } else if (railIcons > 0) {
            buttonHeight = navButtonHeight(1f, false, height, buttons, railIcons);
        }
        int iconSz = panelIconSize(buttonHeight, rail, CarStyle.uiScale(), railIcons);
        for (LinearLayout button : labelledButtons()) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) button.getLayoutParams();
            if (lp.height != buttonHeight) {
                lp.height = buttonHeight;
                button.setLayoutParams(lp);
            }
            resizeButtonIcon(button, iconSz);
        }
        for (LinearLayout action : new LinearLayout[]{splitButton, swapButton}) {
            if (action == null) continue;
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) action.getLayoutParams();
            if (lp.height != buttonHeight) {
                lp.height = buttonHeight;
                action.setLayoutParams(lp);
            }
            resizeButtonIcon(action, iconSz);
        }
    }

    /** Puro: lado de la ficha de icono (px) dentro de un botón de buttonHeight px, dejando aire para el halo activo. */
    static int panelIconSize(int buttonHeight, boolean rail) {
        return panelIconSize(buttonHeight, rail, 1f);
    }

    /**
     * Puro: como panelIconSize(buttonHeight, rail), con la escala de la interfaz. Reducida (scale < 1, el T03) los
     * iconos se quedaban en 50 px del lienzo, unos 30 de la pantalla, aunque el botón midiera 80: demasiado pequeños
     * (#171). Ahí llenan el botón: hasta 72 en la barra (mide 96 de ancho) y 60 en el panel completo.
     */
    static int panelIconSize(int buttonHeight, boolean rail, float scale) {
        if (scale >= 1f || scale <= 0f) return Math.max(30, Math.min(rail ? 50 : 48, buttonHeight - (rail ? 12 : 16)));
        return Math.max(30, Math.min(rail ? 72 : 60, buttonHeight - 8));
    }

    /**
     * Puro: como panelIconSize(buttonHeight, rail, scale), con el tamaño elegido en Ajustes (#171). Normal (0), lo de
     * siempre. Grande (1) y muy grande (2): 88 y 112 px en la barra (que mide 120 y 144) y 72 y 84 en el panel
     * completo, en cualquier pantalla; nunca más que el botón menos el aire del halo.
     */
    static int panelIconSize(int buttonHeight, boolean rail, float scale, int level) {
        if (level <= 0) return panelIconSize(buttonHeight, rail, scale);
        int want = rail ? (level >= 2 ? 112 : 88) : (level >= 2 ? 84 : 72);
        return Math.max(30, Math.min(want, buttonHeight - 12));
    }

    private static void resizeButtonIcon(LinearLayout button, int iconSz) {
        View icon = button.getChildAt(0);
        if (icon == null) return;
        ViewGroup.LayoutParams ilp = icon.getLayoutParams();
        if (ilp != null && (ilp.width != iconSz || ilp.height != iconSz)) {
            ilp.width = iconSz;
            ilp.height = iconSz;
            icon.setLayoutParams(ilp);
        }
    }

    /**
     * Puro: alto de los botones del panel (px del lienzo) con avail px para buttons botones. En la barra de iconos, lo que
     * quepa entre 40 y 72; el panel completo, 72. Con la interfaz reducida (scale < 1, el T03), hasta el mínimo táctil
     * (CarStyle.touch) si cabe, también en el panel completo; si no cabe, lo que quepa (nunca menos de 40).
     */
    static int navButtonHeight(float scale, boolean rail, int avail, int buttons) {
        int fit = avail / Math.max(1, buttons) - 6;
        if (scale >= 1f) return rail ? Math.max(40, Math.min(72, fit)) : 72;
        return Math.max(40, Math.min(CarStyle.touch(scale, 72), fit));
    }

    /**
     * Puro: como navButtonHeight(scale, rail, avail, buttons), con el tamaño de iconos elegido en Ajustes (#171). Normal
     * (0), lo de siempre. Grande y muy grande: el botón que pide ese icono (100 y 124 en la barra, 84 y 96 en el panel
     * completo) aunque no quepan todos: no se encogen, la lista se desliza.
     */
    static int navButtonHeight(float scale, boolean rail, int avail, int buttons, int level) {
        if (level <= 0) return navButtonHeight(scale, rail, avail, buttons);
        return rail ? (level >= 2 ? 124 : 100) : (level >= 2 ? 96 : 84);
    }

    /** Botón «Partir pantalla» de la barra: solo en las pantallas que lo admiten; marcado con la pantalla partida. */
    private void renderSplitButton(boolean rail) {
        LinearLayout b = splitButton;
        if (b == null) return;
        boolean dark = CarTheme.isDark(panelColor);
        b.setVisibility(splitCapable(screenName) && screen != null ? View.VISIBLE : View.GONE);
        b.getChildAt(1).setVisibility(rail ? View.GONE : View.VISIBLE);
        b.setGravity(rail ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
        b.setPadding(rail ? 0 : 18, 0, rail ? 0 : 14, 0);
        ((TextView) b.getChildAt(1)).setText(Str.get(split ? R.string.hql_split_off : R.string.hql_split_on));
        int fg = split ? (dark ? 0xFFFFFFFF : 0xFF004D40) : CarTheme.navText();
        b.setBackground(split ? PanelIcons.activePill(dark, panelRight) : null);
        updateIconTile((ImageView) b.getChildAt(0), split, false, dark);
        ((TextView) b.getChildAt(1)).setTextColor(fg);
        LinearLayout s = swapButton;
        if (s == null) return;
        s.setVisibility(splitActive() ? View.VISIBLE : View.GONE);
        s.getChildAt(1).setVisibility(rail ? View.GONE : View.VISIBLE);
        s.setGravity(rail ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
        s.setPadding(rail ? 0 : 18, 0, rail ? 0 : 14, 0);
        int nav = CarTheme.navText();
        updateIconTile((ImageView) s.getChildAt(0), false, false, dark);
        ((TextView) s.getChildAt(1)).setTextColor(nav);
    }

    /**
     * El botón ⇄: AA a la otra mitad y nuestra pantalla a la suya. AA conserva su ancho, así que solo se mueve (no se
     * rehace); queda guardado como la opción de Ajustes para las próximas veces.
     */
    private void swapSides() {
        aaRight = !aaRight;
        new Config(ctx).putBool(Config.SPLIT_AA_RIGHT, aaRight);
        L.i("CarUi: pantalla partida con AA a la " + (aaRight ? "derecha" : "izquierda") + " (botón)");
        applyLayout();
    }

    /** El botón de la barra: AA junto a nuestra pantalla, o nuestra pantalla sola otra vez. */
    private void toggleSplit() {
        if (!split && !splitAccepted && splitNeedsWarning(screenName)) {
            showSplitWarning();
            return;
        }
        split = !split;
        main.post(this::aaForGame);
        L.i("CarUi: pantalla partida " + (split ? "sí" : "no") + " (" + screenName + ")");
        if ("car".equals(screenName)) {
            // La sección Coche cambia de escala con el ancho: se vuelve a abrir (las de ocio conservan su página).
            open("car");
            return;
        }
        applyLayout();
        listener.onAaVisible(aaVisible());
    }

    /**
     * Aviso de la pantalla partida, la primera vez de cada sesión: mejor con el coche parado, y bajo la
     * responsabilidad de quien la usa. Hay que aceptarlo; «Cancelar» deja la pantalla como estaba.
     */
    private void showSplitWarning() {
        if (splitWarning != null || root == null) return;
        Context c = root.getContext();
        FrameLayout scrim = new FrameLayout(c);
        scrim.setBackgroundColor(0xB3000000);
        // Se queda con todos los toques mientras está abierto.
        scrim.setClickable(true);
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(36, 32, 36, 28);
        card.setBackground(CarStyle.round(CarTheme.alertBg(false), 28));
        card.setClickable(true);
        TextView title = CarStyle.text(c, Str.get(R.string.hql_split_warn_title), 28, CarKit.AMBER);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        card.addView(title);
        TextView text = CarStyle.text(c, Str.get(R.string.hql_split_warn_text), 23, CarStyle.TEXT);
        text.setPadding(0, 18, 0, 26);
        card.addView(text);
        LinearLayout btns = new LinearLayout(c);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setGravity(Gravity.END);
        TextView cancel = CarKit.pill(c, Str.get(R.string.hql_cancel), false);
        cancel.setOnClickListener(v -> {
            L.i("CarUi: aviso de la pantalla partida: cancelado");
            dismissSplitWarning();
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.rightMargin = 14;
        btns.addView(cancel, clp);
        TextView accept = CarKit.pill(c, Str.get(R.string.hql_split_accept), true);
        accept.setOnClickListener(v -> {
            L.i("CarUi: aviso de la pantalla partida: aceptado");
            splitAccepted = true;
            dismissSplitWarning();
            toggleSplit();
        });
        btns.addView(accept);
        card.addView(btns);
        scrim.addView(card, new FrameLayout.LayoutParams(Math.min(780, width - 80), ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));
        root.addView(scrim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        splitWarning = scrim;
        L.i("CarUi: aviso de la pantalla partida");
    }

    private void dismissSplitWarning() {
        View w = splitWarning;
        splitWarning = null;
        if (w != null && root != null) root.removeView(w);
    }

    /**
     * Minimiza o despliega el panel con AA en pantalla: AA se recoloca sobre la marcha (márgenes
     * nuevos) para ocupar el hueco.
     */
    private void setHidden(boolean on) {
        if (panel == null || on == hidden) return;
        if (MapsReader.busy()) {
            // Leyendo la tarjeta de Maps: que Android Auto no cambie de sitio entre la copia y el toque. Luego.
            main.postDelayed(() -> setHidden(on), 500);
            return;
        }
        if (panelOverAa()) {
            slidePanel(on);
            return;
        }
        hidden = on;
        applyLayout();
        L.i("CarUi: panel " + (hidden ? "minimizado" : "desplegado"));
    }

    /** Lo que dura el deslizamiento entero del panel encima de AA. */
    static final long PANEL_SLIDE_MS = 220;
    /** El panel desplegado encima de AA (lo pinta el relay y sus toques vienen aquí); null si no. */
    private int[] panelRect;
    /** Ancho del panel que se ve mientras se desliza (-1: sin deslizar). */
    private int slideW = -1;
    /** Deslizamiento en curso: de slideFrom a slideTo px, desde slideStart (reloj de arranque), en slideMs. */
    private boolean sliding;
    private boolean slideHide;
    private int slideFrom;
    private int slideTo;
    private long slideStart;
    private long slideMs;
    /**
     * Cada paso del deslizamiento, con el reloj y no con un ValueAnimator: con la pantalla del móvil apagada Android no da
     * el ritmo de las animaciones (no compone la pantalla virtual y dibujamos nosotros), y se quedaría a medias.
     */
    private final Runnable slideTick = new Runnable() {
        @Override
        public void run() {
            if (!sliding) return;
            float t = Math.min(1f, (SystemClock.uptimeMillis() - slideStart) / (float) Math.max(1, slideMs));
            float e = 1f - (1f - t) * (1f - t);
            clipPanel(Math.round(slideFrom + (slideTo - slideFrom) * e));
            if (t < 1f) {
                main.postDelayed(this, 16);
                return;
            }
            sliding = false;
            slideW = -1;
            panel.setClipBounds(null);
            if (slideHide) hidden = true;
            applyLayout();
            L.i("CarUi: panel " + (slideHide ? "minimizado" : "desplegado") + " (encima de AA)");
        }
    };

    /**
     * Despliega o recoge el panel encima de AA deslizándolo: se ve recortado, del ancho de la barra al entero o al revés.
     * AA no cambia de tamaño (solo el trozo de nuestra capa que el relay pinta encima).
     */
    private void slidePanel(boolean hide) {
        int from = slideW >= 0 ? slideW : hidden ? foldedW() : panelW;
        stopPanelSlide();
        slideW = from;
        if (!hide) {
            // Ya desplegado (con sus textos); se ve solo lo que lleva el deslizamiento.
            hidden = false;
            applyLayout();
        }
        clipPanel(from);
        slideHide = hide;
        slideFrom = from;
        slideTo = hide ? foldedW() : panelW;
        slideMs = Math.max(60, PANEL_SLIDE_MS * Math.abs(slideTo - from) / Math.max(1, panelW - foldedW()));
        slideStart = SystemClock.uptimeMillis();
        sliding = true;
        main.post(slideTick);
    }

    /** El trozo del panel que se ve (w de ancho desde su borde), y el que el relay pinta encima de AA. */
    private void clipPanel(int w) {
        slideW = w;
        panel.setClipBounds(new android.graphics.Rect(panelRight ? panelW - w : 0, 0, panelRight ? panelW : w, height));
        updatePanelRect();
    }

    /** Corta un deslizamiento a medias (pantalla nueva, interfaz rehecha): el panel queda como diga hidden. */
    private void stopPanelSlide() {
        sliding = false;
        main.removeCallbacks(slideTick);
        if (slideW >= 0 && panel != null) panel.setClipBounds(null);
        slideW = -1;
    }

    /** El trozo del panel encima de AA (desplegado o deslizándose), al relay y a los toques (floatHit). */
    private void updatePanelRect() {
        int[] r = null;
        if (panelOverAa() && !hidden) {
            int w = slideW >= 0 ? slideW : panelW;
            // A cero de ancho (la barra que desaparece, al empezar o acabar) no hay trozo que pintar.
            if (w > 0) r = new int[]{panelRight ? width - w : 0, 0, w, height};
        }
        panelRect = r;
        placeEdgeTab();
        pushRects();
    }

    /**
     * Programa el ocultado tras un rato sin tocar nuestra interfaz: con AA y también con nuestras pantallas (fotos, TV,
     * juegos…), que ganan el ancho del panel.
     */
    private void scheduleHide() {
        main.removeCallbacks(hideTask);
        if (autoHide && !hidden) main.postDelayed(hideTask, AUTO_HIDE_MS);
    }

    /** Inicio de un gesto en el coche; toUi: va a nuestra interfaz (si no, a AA). */
    void noteTouch(boolean toUi) {
        lastTouchMs = android.os.SystemClock.elapsedRealtime();
        if (toUi) main.post(this::scheduleHide);
    }

    /** Último toque en la pantalla del coche (AA o nuestra interfaz), reloj de arranque. */
    private static volatile long lastTouchMs;

    static long lastTouchMs() {
        return lastTouchMs;
    }

    /**
     * Pantalla grande (vídeo, TV): el panel se queda en una barra de iconos y el contenido ocupa el
     * resto. Solo con una pantalla propia: con AA visible el panel conserva su ancho (AA tiene sus
     * márgenes fijados para él).
     */
    private void setCompact(boolean on) {
        if (on == compact || panel == null) return;
        compact = on && !aaShown;
        applyLayout();
        L.i("CarUi: pantalla grande " + (compact ? "sí" : "no"));
        aaForGame();
    }

    /**
     * Juego a pantalla completa (NesScreen): el panel desaparece del todo, también la barra de iconos, y nuestra pantalla
     * ocupa toda la del coche. Solo con una pantalla nuestra delante y sin partir; al salir, el panel vuelve como estaba
     * (desplegado o en barra) y se recoge solo como siempre.
     */
    private void applyImmersive(boolean on) {
        boolean want = on && !aaShown && !splitActive();
        if (want == immersive || panel == null) return;
        stopPanelSlide();
        immersive = want;
        swipeX = -1;
        // El aviso del plan que no se ha visto ni cuenta como visto ni caduca mientras no hay panel (alertAfterImmersive).
        if (immersive && alertPending && !alertSeen) {
            main.removeCallbacks(alertSeenTask);
            main.removeCallbacks(alertExpire);
        }
        applyLayout();
        L.i("CarUi: juego a pantalla completa " + (immersive ? "sí (sin panel)" : "no"));
        // El panel que vuelve desplegado se recoge solo, como al abrir una pantalla (no si la interfaz se está cerrando),
        // salvo que traiga el aviso que esperaba: ese se queda a la vista como uno recién llegado.
        if (!immersive && current == this && !alertAfterImmersive()) scheduleHide();
    }

    /**
     * Vuelve el panel tras un juego a pantalla completa: el aviso del plan que llegó (o estaba) sin verse se enseña ahora,
     * como recién llegado (panel desplegado y sus ALERT_SHOW_MS a la vista). false si no había ninguno.
     */
    private boolean alertAfterImmersive() {
        if (!alertPending || alertSeen || alertShown == null) return false;
        L.i("CarUi: aviso del plan que esperaba a la pantalla completa");
        showAlert((String) alertShown[0], (String) alertShown[1], (Integer) alertShown[2]);
        return true;
    }

    /** ¿Ocupa nuestra interfaz la zona de contenido (y por tanto recibe sus toques)? */
    boolean ownScreenActive() {
        return !aaShown;
    }

    /** fps del vídeo al coche: la pantalla virtual se pide a ese ritmo (llamar antes de start). */
    private float refreshHz;

    void setRefreshRate(float hz) {
        refreshHz = hz;
    }

    /**
     * Pantalla virtual para nuestra interfaz. Android 15+: a la frecuencia del vídeo, para que las
     * animaciones (juegos, desplazamientos) no se dibujen al ritmo del móvil (hasta 120 Hz) y se
     * descarten la mitad de forma irregular. En Android 14 no: 21-10, en un Galaxy A52s (Android 14), al liberar una
     * pantalla virtual con frecuencia pedida se caía surfaceflinger y el móvil recargaba el escritorio y todas las apps
     * (al llegar la primera imagen de AA, con la de carga, y al desconectar).
     */
    static VirtualDisplay createDisplay(Context ctx, String name, int w, int h, int dpi, Surface surface, float hz) {
        DisplayManager dm = ctx.getSystemService(DisplayManager.class);
        int flags = DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY;
        if (hz > 0 && requestRefreshRate(android.os.Build.VERSION.SDK_INT)) {
            try {
                android.hardware.display.VirtualDisplayConfig cfg = new android.hardware.display.VirtualDisplayConfig.Builder(name, w, h, dpi)
                        .setSurface(surface).setFlags(flags).setRequestedRefreshRate(hz).build();
                VirtualDisplay vd = dm.createVirtualDisplay(cfg, null, null);
                L.i("pantalla virtual " + name + " a " + hz + " Hz (pedido)");
                return vd;
            } catch (RuntimeException e) {
                L.w("pantalla virtual sin frecuencia propia: " + e.getMessage());
            }
        }
        return dm.createVirtualDisplay(name, w, h, dpi, surface, flags);
    }

    /** Puro: ¿se pide frecuencia a la pantalla virtual en este Android? Solo desde el 15 (ver createDisplay). */
    static boolean requestRefreshRate(int sdk) {
        return sdk >= 35;
    }

    /** Sin el dibujo propio con la pantalla del móvil apagada (vista previa). */
    void start(Surface surface) {
        start(surface, null, null);
    }

    /**
     * surface: entrada normal de la capa (la pantalla virtual compone ahí). manual y useManual: entrada y conmutador de la
     * capa dibujada por HeadQLink con la pantalla del móvil apagada (PhoneOffRenderer); null sin ese modo.
     */
    void start(Surface surface, Surface manual, java.util.function.Consumer<Boolean> useManual) {
        main.post(() -> {
            vd = createDisplay(ctx, "HeadQLink-ui", width, height, dpi, surface, refreshHz);
            Display d = vd.getDisplay();
            pres = new Presentation(ctx, d, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen) {
                @Override
                protected void onCreate(Bundle b) {
                    super.onCreate(b);
                    setContentView(buildRoot(getContext()));
                }
            };
            try {
                pres.show();
                L.i("CarUi: interfaz propia en display " + d.getDisplayId() + " " + width + "x" + height + " panel " + panelW);
            } catch (RuntimeException e) {
                L.e("CarUi: no se pudo mostrar la interfaz propia", e);
                return;
            }
            if (manual != null && useManual != null) {
                Presentation shown = pres;
                phoneOff = new PhoneOffRenderer(ctx, main, manual, useManual, width, height,
                        () -> shown.getWindow() != null ? shown.getWindow().getDecorView() : null);
                phoneOff.start();
            }
            ctx.registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            listenNight();
            RadioPlayer.addListener(radioChanged);
            current = this;
            main.post(hudTick);
            // Sección Coche: viajes, ruta y datos de la vía, mientras dure el modo ampliado (y los datos reales del coche
            // de la cuenta de Leapmotor, si está configurada: CarCloud).
            CarCloud.acquire(ctx, "ui");
            // Coche virtual (sin coche): sin guardar viajes.
            if (!RoutePlanner.testMode()) TripLog.start(ctx);
            RoutePlanner.start(ctx);
            RoutePlanner.chargeAlerts = chargeAlert;
            RoutePlanner.destGuesses = destGuess;
            // La ruta planificada en el móvil (pestaña Ruta): unos segundos después, «¿Usar la ruta que planificaste?».
            RoutePlanner.offerPlanned(ctx, RoutePlanner.PLANNED_AFTER_MS);
            RoadInfo.start(ctx);
            if (!resumeScreen()) {
                open("aa");
                if (autoHide) setHidden(true);
            }
            main.postDelayed(floatTick, FLOAT_TICK_MS);
            if (new Config(ctx).radioResume()) main.postDelayed(resumeRadio, RADIO_RESUME_DELAY_MS);
        });
    }

    private void resumeRadioNow() {
        RadioPlayer.resumeSaved(ctx);
    }

    /** Guarda qué se veía (sección, pestaña de Coche y pantalla partida) por si la conexión vuelve enseguida (TripCarry). */
    private void saveScreen() {
        if (RoutePlanner.testMode()) return;
        try {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("screen", screenName == null ? "aa" : screenName);
            o.put("tab", CarHubScreen.lastTab());
            o.put("split", split);
            o.put("splitAccepted", splitAccepted);
            TripCarry.put(ctx, "screen", o);
        } catch (Exception ignored) {
        }
    }

    /**
     * Si la conexión anterior se cortó hace menos de TripCarry.CONTINUE_MS, vuelve lo que se veía: la sección, la
     * pestaña de Coche y la pantalla partida. false: no había nada que recuperar (se abre AA, como siempre).
     */
    static final long RESUME_GUARD_MS = 90_000;

    private boolean resumeScreen() {
        if (RoutePlanner.testMode()) return false;
        org.json.JSONObject o = TripCarry.take(ctx, "screen");
        TripCarry.clear(ctx, "screen");
        if (o == null) return false;
        // Como mucho una vez cada RESUME_GUARD_MS: si recuperar la pantalla hiciera caer la app, la conexión siguiente
        // abre Android Auto en vez de repetirlo en bucle (pasó con Estado en la pantalla partida, 16-10).
        android.content.SharedPreferences g = ctx.getSharedPreferences("hql_trip_carry", Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        long last = g.getLong("screenResumedAt", 0);
        if (now - last >= 0 && now - last < RESUME_GUARD_MS) {
            L.w("CarUi: la pantalla ya se recuperó hace " + (now - last) / 1000 + " s: esta vez, Android Auto");
            return false;
        }
        g.edit().putLong("screenResumedAt", now).commit();
        String name = o.optString("screen", "aa");
        if ("aa".equals(name) || name.isEmpty()) return false;
        CarHubScreen.selectTab(o.optInt("tab", 0));
        splitAccepted = o.optBoolean("splitAccepted");
        split = o.optBoolean("split") && splitCapable(name);
        L.i("CarUi: la conexión se cortó hace poco: vuelvo a " + name + (split ? " (pantalla partida)" : ""));
        open(name);
        return true;
    }

    /** Escucha el día y la noche de AA y pide el estado de ahora (si AA ya está conectado, llega enseguida). */
    private void listenNight() {
        if (nightRegistered) return;
        androidx.core.content.ContextCompat.registerReceiver(ctx, nightReceiver,
                new IntentFilter(com.andrerinas.openheadunit.aap.AapService.ACTION_NIGHT_MODE_CHANGED),
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);
        nightRegistered = true;
        ctx.sendBroadcast(new Intent(com.andrerinas.openheadunit.aap.AapService.ACTION_REQUEST_NIGHT_MODE_UPDATE)
                .setPackage(ctx.getPackageName()));
    }

    void stop() {
        main.post(() -> {
            if (current == this) current = null;
            main.removeCallbacks(hideTask);
            main.removeCallbacks(alertExpire);
            main.removeCallbacks(alertSeenTask);
            main.removeCallbacks(guessExpire);
            main.removeCallbacks(twoKTick);
            main.removeCallbacks(hideCableHint);
            main.removeCallbacks(hudTick);
            // 20-10: el ping del juego seguía vivo en la interfaz vieja y, en la sesión siguiente, al ver otra conexión
            // de AA le quitaba el vídeo (Android Auto quieto y sin toques, sin ningún juego abierto).
            main.removeCallbacks(aaGamePing);
            aaPausedForGame = false;
            stopPanelSlide();
            main.removeCallbacks(railTick);
            main.removeCallbacks(floatTick);
            floatRect = null;
            guessRect = null;
            infoRect = null;
            edgeTabRect = null;
            pushRects();
            if (RoutePlanner.chargeAlerts == chargeAlert) RoutePlanner.chargeAlerts = null;
            if (RoutePlanner.destGuesses == destGuess) RoutePlanner.destGuesses = null;
            SspSession.setDrivingUi(true);
            try {
                ctx.unregisterReceiver(batteryReceiver);
            } catch (IllegalArgumentException ignored) {
            }
            if (nightRegistered) {
                try {
                    ctx.unregisterReceiver(nightReceiver);
                } catch (IllegalArgumentException ignored) {
                }
                nightRegistered = false;
            }
            saveScreen();
            // Como en open(): el juego a pantalla completa, al pararse, ya no devuelve el panel. Si no, applyLayout (con
            // el panel en barra) volvía a programar railTick cada 30 s y la interfaz vieja quedaba viva para siempre.
            immersive = false;
            if (screen != null) screen.destroy();
            screen = null;
            RadioPlayer.removeListener(radioChanged);
            main.removeCallbacks(resumeRadio);
            if (new Config(ctx).radioResume()) RadioPlayer.saveForResume(ctx);
            RadioPlayer.stop();
            TripLog.stop();
            CarCloud.release("ui");
            RoutePlanner.stop();
            RoadInfo.stop();
            if (phoneOff != null) phoneOff.stop();
            phoneOff = null;
            if (pres != null) pres.dismiss();
            if (vd != null) vd.release();
            pres = null;
            vd = null;
        });
    }

    /** Toque del coche en píxeles de la pantalla (1 down, 2 up, 3 move). */
    void touch(int action, float x, float y) {
        main.post(() -> touchNow(action, x, y));
    }

    /**
     * Un toque a nuestra interfaz del coche. Si la presentación se está cerrando (ya sin ventana), se descarta: 19-10, un
     * Galaxy A52s, NullPointerException en PhoneWindow.superDispatchTouchEvent y la app cerrada.
     */
    private void dispatchToPres(MotionEvent ev) {
        Presentation p = pres;
        if (p == null || !p.isShowing() || p.getWindow() == null || p.getWindow().peekDecorView() == null) return;
        try {
            p.dispatchTouchEvent(ev);
            if (phoneOff != null) phoneOff.requestDrawAfterTouch();
        } catch (NullPointerException e) {
            L.w("CarUi: toque descartado: la pantalla del coche se estaba cerrando");
        }
    }

    /** Un dedo, en el hilo principal: el MotionEvent y el gesto de desplegar el panel desde el borde. */
    private void touchNow(int action, float x, float y) {
        {
            if (pres == null) return;
            long now = SystemClock.uptimeMillis();
            int a;
            // Panel minimizado: deslizar hacia la derecha desde la barra lo despliega (con un juego a pantalla completa no
            // hay barra: ese borde es del juego).
            boolean atEdge = panelRight ? x > width - railPx : x < railPx;
            if (action == 1) swipeX = hidden && !immersive && atEdge ? x : -1;
            if (action == 3 && swipeX >= 0 && (panelRight ? swipeX - x : x - swipeX) > 70) {
                swipeX = -1;
                setHidden(false);
                scheduleHide();
            }
            switch (action) {
                case 1:
                    downTime = now;
                    a = MotionEvent.ACTION_DOWN;
                    break;
                case 2:
                    a = MotionEvent.ACTION_UP;
                    break;
                default:
                    a = MotionEvent.ACTION_MOVE;
            }
            MotionEvent ev = MotionEvent.obtain(downTime, now, a, x, y, 0);
            ev.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            dispatchToPres(ev);
            ev.recycle();
        }
    }

    /** Dedos en contacto con nuestra interfaz (id del coche → x, y), en orden de llegada. */
    private final java.util.LinkedHashMap<Integer, float[]> uiDown = new java.util.LinkedHashMap<>();

    /**
     * Varios dedos a la vez (el coche manda hasta 3): un MotionEvent con todos los punteros, con DOWN/POINTER_DOWN,
     * MOVE y POINTER_UP/UP según el dedo que cambia. El primer dedo lleva además el gesto de desplegar el panel.
     */
    void touchMulti(Proto.Finger[] fingers) {
        Proto.Finger[] copy = new Proto.Finger[fingers.length];
        for (int i = 0; i < fingers.length; i++) {
            if (fingers[i] == null) continue;
            Proto.Finger f = new Proto.Finger();
            f.id = fingers[i].id;
            f.action = fingers[i].action;
            f.x = fingers[i].x;
            f.y = fingers[i].y;
            copy[i] = f;
        }
        // Toque del coche: cuánto espera al hilo principal (LagMeter, «hilo principal»).
        TouchLag.Stamp stamp = TouchLag.current();
        main.post(() -> {
            if (stamp != null) stamp.done(LagMeter.Stage.PANTALLA);
            if (pres == null) return;
            Proto.Finger first = null;
            for (Proto.Finger f : copy) if (f != null) { first = f; break; }
            if (first == null) return;
            // Un solo dedo: el camino de siempre (gesto del panel incluido).
            int count = 0;
            for (Proto.Finger f : copy) if (f != null) count++;
            if (count == 1 && uiDown.size() <= 1 && (first.action != 1 || uiDown.isEmpty())) {
                if (first.action == 1) uiDown.clear();
                uiDown.put(first.id, new float[]{first.x, first.y});
                if (first.action == 2) uiDown.remove(first.id);
                touchNow(first.action, first.x, first.y);
                return;
            }
            long now = SystemClock.uptimeMillis();
            int changed = -1;
            int changedAction = 3;
            for (Proto.Finger f : copy) {
                if (f == null) continue;
                if (f.action == 1 || uiDown.containsKey(f.id)) uiDown.put(f.id, new float[]{f.x, f.y});
                if (f.action != 3 && changed < 0) {
                    changed = f.id;
                    changedAction = f.action;
                }
            }
            if (uiDown.isEmpty()) return;
            int n = uiDown.size();
            MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[n];
            MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[n];
            int index = 0;
            int i = 0;
            for (java.util.Map.Entry<Integer, float[]> e : uiDown.entrySet()) {
                if (e.getKey() == changed) index = i;
                props[i] = new MotionEvent.PointerProperties();
                props[i].id = e.getKey();
                props[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
                coords[i] = new MotionEvent.PointerCoords();
                coords[i].x = e.getValue()[0];
                coords[i].y = e.getValue()[1];
                coords[i].pressure = 1f;
                coords[i].size = 1f;
                i++;
            }
            int a;
            if (changedAction == 1) {
                if (n == 1) downTime = now;
                a = n == 1 ? MotionEvent.ACTION_DOWN : MotionEvent.ACTION_POINTER_DOWN | (index << MotionEvent.ACTION_POINTER_INDEX_SHIFT);
            } else if (changedAction == 2) {
                a = n == 1 ? MotionEvent.ACTION_UP : MotionEvent.ACTION_POINTER_UP | (index << MotionEvent.ACTION_POINTER_INDEX_SHIFT);
            } else {
                a = MotionEvent.ACTION_MOVE;
            }
            MotionEvent ev = MotionEvent.obtain(downTime, now, a, n, props, coords, 0, 0, 1f, 1f, 0, 0,
                    InputDevice.SOURCE_TOUCHSCREEN, 0);
            dispatchToPres(ev);
            ev.recycle();
            if (changedAction == 2) uiDown.remove(changed);
        });
    }

    /**
     * Solo para las capturas en el PC (Robolectric): la interfaz en una vista normal, sin pantalla virtual ni
     * Presentation. Se cierra con stop().
     */
    View attachOffscreen(Context c) {
        View r = buildRoot(c);
        current = this;
        CarCloud.acquire(ctx, "ui");
        TripLog.start(ctx);
        RoutePlanner.start(ctx);
        RoutePlanner.chargeAlerts = chargeAlert;
        RoutePlanner.destGuesses = destGuess;
        RoadInfo.start(ctx);
        open("aa");
        return r;
    }

    /**
     * Solo para la vista previa (PreviewActivity) y las capturas: abre una pantalla por nombre (aa, car, car-N con la
     * pestaña N de Coche, photos, videos, web, tv, radio, games, settings, aa-rail, radio-mini, game-N).
     */
    void showForPreview(String name) {
        main.post(() -> {
            // "car-N": sección Coche en la pestaña N.
            if (name.equals("aa-rail")) {
                setHidden(true);
            } else if (name.equals("radio-mini")) {
                RadioPlayer.Station st = new RadioPlayer.Station();
                st.name = "Radio";
                st.url = "";
                st.logo = "";
                RadioPlayer.previewOnly(st);
                open("radio");
            } else if (name.startsWith("game-")) {
                GamesScreen.previewGame = Integer.parseInt(name.substring(5));
                open("games");
            } else if (name.startsWith("car-")) {
                // "car-N" o "car-N-detalle" (Viajes con un viaje abierto) o "car-N-buscar" (Ruta con el buscador).
                String[] parts = name.split("-", 3);
                // «…-precios»: con precios ad hoc inventados en los cargadores de la demostración y el móvil en
                // Alemania (para ver el filtro y los precios; la demostración normal no los tiene).
                if (parts.length > 2 && parts[2].endsWith("-precios")) {
                    parts[2] = parts[2].substring(0, parts[2].length() - "-precios".length());
                    DemoMode.previewAdHocPrices();
                    RouteTab.previewCountry = "de";
                }
                CarHubScreen.selectTab(Integer.parseInt(parts[1]));
                if (parts.length > 2 && parts[2].endsWith("detalle")) TripsTab.previewDetail = true;
                if (parts.length > 2 && parts[2].equals("buscar")) RouteTab.previewQuery = "electrolinera";
                // "car-N-partida": con la pantalla partida (AA a la izquierda); "…-cargadores": con su lista abierta.
                if (parts.length > 2 && parts[2].endsWith("cargadores")) RouteTab.previewChargers = true;
                // "…-filtro": con el filtro de cargadores abierto.
                if (parts.length > 2 && parts[2].endsWith("filtro")) RouteTab.previewFilter = true;
                // «car-0-cambiar»: «Cambiar» en la primera parada del plan.
                // «car-0-paradas»: la tarjeta bajada hasta las paradas; «…-fijada», con la primera cambiada a mano.
                if (parts.length > 2 && parts[2].startsWith("paradas")) {
                    RouteTab.previewStops = true;
                    RouteTab.previewPin = parts[2].endsWith("fijada");
                    RoutePlanner.previewAnyCharger = true;
                }
                if (parts.length > 2 && parts[2].equals("cambiar")) {
                    RouteTab.previewChange = true;
                    RoutePlanner.previewAnyCharger = true;
                }
                // «…-filtro-redes»: el filtro, bajado hasta las redes; «…-filtro-redes-de», como si el móvil estuviera en
                // Alemania (las redes de allí).
                if (parts.length > 2 && parts[2].contains("filtro-redes")) {
                    RouteTab.previewFilter = true;
                    RouteTab.previewFilterNets = true;
                    if (parts[2].endsWith("-de")) RouteTab.previewCountry = "de";
                }
                split = parts.length > 2 && parts[2].startsWith("partida");
                // "…-partida-derecha": con AA en la otra mitad (solo para la captura, no se guarda).
                if (split && parts[2].contains("derecha")) aaRight = true;
                splitAccepted = true;
                open("car");
            } else {
                open(name);
            }
        });
    }

    // ------------------------------------------------------------------ vistas

    private View buildRoot(Context c) {
        root = new FrameLayout(c);
        root.setBackgroundColor(CarStyle.BG);
        // El contenido debajo del panel: con AA a la vista, el panel desplegado se pone encima (panelOverAa).
        content = new FrameLayout(c);
        content.setBackgroundColor(panelColor);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(contentWidth(), height);
        lp.leftMargin = panelRight ? 0 : panelW;
        root.addView(content, lp);
        panel = buildPanel(c);
        int side = panelRight ? Gravity.RIGHT : Gravity.LEFT;
        root.addView(panel, new FrameLayout.LayoutParams(panelW, height, side));
        FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(panelW - 24, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | side);
        alp.leftMargin = 12;
        alp.rightMargin = 12;
        alp.bottomMargin = 12;
        root.addView(buildAlert(c), alp);
        root.addView(buildGuess(c), new FrameLayout.LayoutParams(GUESS_W, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.LEFT));
        floatCard = new FloatCard(c, new FloatCard.Listener() {
            @Override
            public void onTap() {
                // A la ruta (sección Coche, pestaña Ruta).
                CarHubScreen.selectTab(0);
                open("car");
            }

            @Override
            public void onEnd() {
                RoutePlanner.endRoute("tarjeta flotante");
                refreshFloat();
            }

            @Override
            public void onDrag(float dx, float dy) {
                int[] r = floatRect;
                if (r == null) return;
                dragging = true;
                placeFloatAt(dragLeft + Math.round(dx), dragTop + Math.round(dy));
            }

            @Override
            public void onDrop() {
                dragging = false;
                int[] r = floatRect;
                if (r == null) return;
                // Se guarda como fracción de la zona de AA: vale con el panel recogido o desplegado.
                int spanX = Math.max(1, aaRegW - FloatCard.W - 2 * FLOAT_MARGIN);
                int spanY = Math.max(1, height - FloatCard.H - 2 * FLOAT_MARGIN);
                float fx = Math.max(0f, Math.min(1f, (r[0] - aaRegX - FLOAT_MARGIN) / (float) spanX));
                float fy = Math.max(0f, Math.min(1f, (r[1] - FLOAT_MARGIN) / (float) spanY));
                new Config(ctx).setFloatPos(fx, fy);
                L.i(String.format(java.util.Locale.ROOT, "CarUi: tarjeta flotante movida a %.2f, %.2f", fx, fy));
                dragLeft = r[0];
                dragTop = r[1];
                // La del planificador se aparta si ha quedado debajo.
                if (guessPending) placeGuess();
            }
        });
        floatCard.setVisibility(View.GONE);
        root.addView(floatCard, new FrameLayout.LayoutParams(FloatCard.W, FloatCard.H, Gravity.TOP | Gravity.LEFT));
        root.addView(buildEdgeTab(c), new FrameLayout.LayoutParams(1, 1, Gravity.TOP | Gravity.LEFT));
        return root;
    }

    /** ¿Cae (x, y) en la tarjeta flotante? Hilo del coche: sus toques van a nuestra interfaz, no a AA. */
    boolean floatHit(float x, float y) {
        return inside(panelRect, x, y) || inside(edgeTabRect, x, y) || inside(floatRect, x, y) || inside(guessRect, x, y) || inside(infoRect, x, y);
    }

    private static boolean inside(int[] r, float x, float y) {
        return r != null && x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3];
    }

    /** Puro: ¿se pisan dos rectángulos {x, y, w, h} (con un margen m entre ellos)? */
    static boolean overlaps(int[] a, int[] b, int m) {
        return a != null && b != null && a[0] < b[0] + b[2] + m && b[0] < a[0] + a[2] + m
                && a[1] < b[1] + b[3] + m && b[1] < a[1] + a[3] + m;
    }

    /**
     * Puro: la altura (y) de una tarjeta de alto h en la columna de la derecha (x, w): en el centro; si pisa la otra
     * tarjeta (other, la de la próxima parada), justo debajo de ella o, si no cabe, justo encima; si tampoco, en el centro.
     */
    static int stackY(int x, int w, int h, int height, int[] other, int margin) {
        int center = Math.max(0, (height - h) / 2);
        if (!overlaps(new int[]{x, center, w, h}, other, margin)) return center;
        int below = other[1] + other[3] + margin;
        if (below + h <= height - margin) return below;
        int above = other[1] - margin - h;
        if (above >= margin) return above;
        return center;
    }

    /** Manda al relay los trozos que hay ahora (si han cambiado). */
    private void pushRects() {
        java.util.List<int[]> l = new java.util.ArrayList<>();
        for (int[] r : new int[][]{panelRect, edgeTabRect, floatRect, guessRect, infoRect, hudRect}) if (r != null) l.add(r);
        int[][] now = l.isEmpty() ? null : l.toArray(new int[0][]);
        if (java.util.Arrays.deepEquals(now, sentRects)) return;
        sentRects = now;
        if (!dragging && !sliding) logFloatRects(now);
        listener.onFloatRects(now);
    }

    /** La tarjeta flotante desde Ajustes (encendida o apagada). */
    static void applyFloatCard() {
        CarUi ui = current;
        if (ui != null) ui.main.post(ui::refreshFloat);
    }

    /** Enseña u oculta la tarjeta flotante (solo con AA a la vista, sin pantalla partida y con plan) y la coloca. */
    private void refreshFloat() {
        if (floatCard == null) return;
        boolean show = aaShown && !splitActive() && !compact && aaRegW > FloatCard.W + 2 * FLOAT_MARGIN
                && new Config(ctx).floatCard() && floatCard.update();
        boolean wasShown = floatCard.getVisibility() == View.VISIBLE;
        if (show != wasShown) {
            L.i("CarUi: tarjeta de la próxima parada " + (show ? "a la vista" : "fuera"));
        }
        if (show && !wasShown) floatShownAtMs = SystemClock.uptimeMillis();
        floatCard.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) {
            setFloatRect(null);
            if (guessPending) placeGuess();
            return;
        }
        // En pleno arrastre manda el dedo, no la posición guardada.
        if (dragging) return;
        Config cfg = new Config(ctx);
        float fx = cfg.floatX();
        float fy = cfg.floatY();
        // Sin posición guardada: arriba a la derecha, donde AA (Maps) no pone nada.
        int spanX = Math.max(0, aaRegW - FloatCard.W - 2 * FLOAT_MARGIN);
        int spanY = Math.max(0, height - FloatCard.H - 2 * FLOAT_MARGIN);
        int left = aaRegX + FLOAT_MARGIN + Math.round((fx < 0 ? 1f : fx) * spanX);
        int top = FLOAT_MARGIN + Math.round((fy < 0 ? 0f : fy) * spanY);
        long sinceShown = SystemClock.uptimeMillis() - floatShownAtMs;
        if (sinceShown < FLOAT_DRAW_MS) {
            // Recién puesta: aún no está pintada en nuestra capa. Se coloca ya, pero su trozo va al relay unos fotogramas
            // después; si no, se veía un instante el fondo de la capa (un recuadro rojo en el coche virtual, 18-10).
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) floatCard.getLayoutParams();
            lp.leftMargin = Math.max(aaRegX + FLOAT_MARGIN, Math.min(aaRegX + aaRegW - FloatCard.W - FLOAT_MARGIN, left));
            lp.topMargin = Math.max(FLOAT_MARGIN, Math.min(height - FloatCard.H - FLOAT_MARGIN, top));
            floatCard.setLayoutParams(lp);
            main.removeCallbacks(floatLater);
            main.postDelayed(floatLater, FLOAT_DRAW_MS - sinceShown + 10);
            return;
        }
        placeFloatAt(left, top);
        int[] r = floatRect;
        if (r != null) {
            dragLeft = r[0];
            dragTop = r[1];
        }
        // La del planificador, en la misma columna sin pisarla.
        if (guessPending) placeGuess();
    }

    /** Coloca la tarjeta (dentro de la zona de AA) y avisa de su rectángulo. */
    private void placeFloatAt(int left, int top) {
        int minX = aaRegX + FLOAT_MARGIN;
        int maxX = aaRegX + aaRegW - FloatCard.W - FLOAT_MARGIN;
        int x = Math.max(minX, Math.min(maxX, left));
        int y = Math.max(FLOAT_MARGIN, Math.min(height - FloatCard.H - FLOAT_MARGIN, top));
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) floatCard.getLayoutParams();
        if (lp.leftMargin != x || lp.topMargin != y) {
            lp.leftMargin = x;
            lp.topMargin = y;
            floatCard.setLayoutParams(lp);
        }
        // Con la del planificador a la vista, se recoloca también y las dos van al relay de una vez (sin un fotograma pisadas).
        floatRect = new int[]{x, y, FloatCard.W, FloatCard.H};
        if (guessPending && !dragging) placeGuess();
        else pushRects();
    }

    private void setFloatRect(int[] r) {
        floatRect = r;
        pushRects();
    }

    private void setGuessRect(int[] r) {
        guessRect = r;
        pushRects();
    }

    /** Tarjeta del aviso del plan de carga: qué ha cambiado, «Ir» (Google Maps con las paradas nuevas) y «Ruta». */
    private View buildAlert(Context c) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(18, 16, 18, 16);
        card.setBackground(CarStyle.round(CarTheme.alertBg(false), 24));
        card.setClickable(true);
        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        alertIcon = new AlertIcon(c);
        top.addView(alertIcon, new LinearLayout.LayoutParams(40, 40));
        alertTitle = CarStyle.text(c, "", 22, CarKit.AMBER);
        alertTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        alertTitle.setPadding(12, 0, 0, 0);
        alertTitle.setMaxLines(2);
        top.addView(alertTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(top);
        alertText = CarStyle.text(c, "", 20, CarStyle.TEXT);
        alertText.setMaxLines(6);
        alertText.setPadding(0, 10, 0, 12);
        card.addView(alertText);
        LinearLayout btns = new LinearLayout(c);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        TextView go = CarKit.pill(c, Str.get(R.string.hql_go), true);
        go.setOnClickListener(v -> {
            RoutePlanner r = RoutePlanner.get();
            RoutePlanner.Plan p = r == null ? null : r.plan();
            ChargePlanner.Result cp = r == null ? null : r.lastChargePlan();
            clearAlert();
            if (p != null && cp != null) RoutePlanner.navigateWithStops(ctx, p, cp);
        });
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.rightMargin = 12;
        btns.addView(go, glp);
        alertGo = go;
        // «Batería caliente para el cargador»: «Cancelar» apaga el calentamiento (en otro hilo: es una orden por la nube).
        TextView cancel = CarKit.pill(c, Str.get(R.string.hql_cancel), true);
        cancel.setOnClickListener(v -> {
            clearAlert();
            BatteryHeat.cancelAsync(ctx);
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.rightMargin = 12;
        btns.addView(cancel, clp);
        cancel.setVisibility(View.GONE);
        alertCancel = cancel;
        TextView route = CarKit.pill(c, Str.get(R.string.hql_tab_route), false);
        route.setOnClickListener(v -> {
            clearAlert();
            CarHubScreen.selectTab(0);
            open("car");
        });
        btns.addView(route);
        alertRoute = route;
        card.addView(btns);
        card.setVisibility(View.GONE);
        alertCard = card;
        return card;
    }

    /**
     * El plan de carga ha cambiado o la carga es lenta (ámbar), o ya puedes seguir (verde): se despliega el panel con el
     * aviso un rato (y el botón Coche queda en ámbar).
     */
    private void showAlert(String title, String text, int kind) {
        if (alertCard == null) return;
        alertShown = new Object[]{title, text, kind};
        boolean heat = kind == RoutePlanner.ALERT_HEAT || kind == RoutePlanner.ALERT_HEAT_NOTE;
        boolean ok = kind == RoutePlanner.ALERT_READY || kind == RoutePlanner.ALERT_HEAT;
        alertCard.setBackground(CarStyle.round(CarTheme.alertBg(ok), 24));
        alertTitle.setTextColor(ok ? CarKit.GREEN : CarKit.AMBER);
        alertIcon.setColor(ok ? CarKit.GREEN : CarKit.AMBER);
        alertTitle.setText(title);
        alertText.setText(text);
        RoutePlanner r = RoutePlanner.get();
        ChargePlanner.Result cp = r == null ? null : r.lastChargePlan();
        alertGo.setVisibility(!heat && cp != null && cp.next() != null ? View.VISIBLE : View.GONE);
        alertCancel.setVisibility(kind == RoutePlanner.ALERT_HEAT ? View.VISIBLE : View.GONE);
        alertRoute.setVisibility(heat ? View.GONE : View.VISIBLE);
        alertPending = true;
        if (!replaying) {
            alertSeen = false;
            main.removeCallbacks(alertExpire);
            main.removeCallbacks(alertSeenTask);
            // Con un juego a pantalla completa no se ve: las cuentas empiezan cuando vuelva el panel (alertAfterImmersive).
            if (!immersive) {
                main.postDelayed(alertExpire, ALERT_KEEP_MS);
                main.postDelayed(alertSeenTask, ALERT_SHOW_MS);
            }
        }
        if (hidden && !replaying) setHidden(false);
        renderAlert();
        markNav();
        if (!replaying) {
            main.removeCallbacks(hideTask);
            if (autoHide && aaVisible()) main.postDelayed(hideTask, ALERT_SHOW_MS);
        }
    }

    private void clearAlert() {
        alertPending = false;
        alertSeen = false;
        alertShown = null;
        main.removeCallbacks(alertExpire);
        main.removeCallbacks(alertSeenTask);
        renderAlert();
        markNav();
    }

    /**
     * El aviso solo con el panel completo (en la barra de iconos no cabe: queda el botón Coche en ámbar). La tarjeta del
     * planificador flota encima de AA, esté el panel como esté.
     */
    private void renderAlert() {
        if (alertCard != null) {
            // Con un juego a pantalla completa no hay panel: el aviso espera (sin darse por visto) a que vuelva.
            boolean show = alertPending && !alertSeen && !rail() && !immersive;
            if (show) placeAlert();
            if (show != (alertCard.getVisibility() == View.VISIBLE)) {
                L.i("CarUi: aviso del plan " + (show ? "a la vista" : "fuera"));
                // Visto: al recogerse el panel ya no vuelve (antes salía otra vez con cada pantalla abierta). Tapado por la
                // pantalla completa, no: sale otra vez al volver el panel.
                if (!show && alertPending && !immersive) alertSeen = true;
            }
            alertCard.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (guessCard == null) return;
        if (guessPending) {
            placeGuess();
        } else if (guessCard.getVisibility() != View.GONE) {
            guessCard.setVisibility(View.GONE);
            L.i("CarUi: tarjeta «" + guessKind + "» fuera");
            guessPlaced = "";
            setGuessRect(null);
        }
    }

    /**
     * El aviso, abajo en el panel; con la pantalla partida el panel es la barra de iconos y no cabe: abajo a la izquierda
     * de nuestra pantalla (antes quedaba encima de AA, en la esquina inferior izquierda).
     */
    private void placeAlert() {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) alertCard.getLayoutParams();
        boolean sp = splitActive();
        int w = panelW - 24;
        int gravity = Gravity.BOTTOM | (panelRight ? Gravity.RIGHT : Gravity.LEFT);
        int left = 12;
        if (sp) {
            int pw = layoutPanelW();
            gravity = Gravity.BOTTOM | Gravity.LEFT;
            left = splitPlaces(width, pw, splitAaWidth(width, height, pw, dpi), panelRight, aaRight)[1] + 12;
            w = Math.min(contentWidth() - 24, GUESS_W);
        }
        if (lp.width != w || lp.gravity != gravity || lp.leftMargin != left) {
            lp.width = w;
            lp.gravity = gravity;
            lp.leftMargin = left;
            alertCard.setLayoutParams(lp);
        }
    }

    /**
     * Coloca la tarjeta del planificador: a la derecha de la zona de AA y centrada en alto, lejos del recuadro de Maps y
     * de su tarjeta del viaje (a la izquierda); el relay pinta ese trozo de nuestra capa encima de AA y sus toques vienen
     * aquí (floatHit). Con una pantalla nuestra delante, en el mismo sitio de esa pantalla.
     */
    private void placeGuess() {
        if (guessCard == null || root == null) return;
        boolean overAa = aaVisible() && aaRegW >= GUESS_W + 2 * FLOAT_MARGIN;
        int areaX;
        int areaW;
        if (overAa) {
            areaX = aaRegX;
            areaW = aaRegW;
        } else {
            areaX = ((FrameLayout.LayoutParams) content.getLayoutParams()).leftMargin;
            areaW = contentWidth();
        }
        guessCard.measure(View.MeasureSpec.makeMeasureSpec(GUESS_W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.AT_MOST));
        int h = Math.min(height, guessCard.getMeasuredHeight());
        int x = Math.max(areaX, areaX + areaW - GUESS_W - FLOAT_MARGIN);
        // Lo más a la derecha posible, en el centro; con la de la próxima parada a la vista, sin pisarla.
        int[] other = overAa && floatCard != null && floatCard.getVisibility() == View.VISIBLE ? floatRect : null;
        int y = stackY(x, GUESS_W, h, height, other, FLOAT_MARGIN);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) guessCard.getLayoutParams();
        if (lp.leftMargin != x || lp.topMargin != y) {
            lp.leftMargin = x;
            lp.topMargin = y;
            guessCard.setLayoutParams(lp);
        }
        if (guessCard.getVisibility() != View.VISIBLE) {
            guessCard.setVisibility(View.VISIBLE);
            guessCard.bringToFront();
        }
        String placed = guessKind + "|" + x + "," + y + "," + h + "|" + overAa;
        if (!placed.equals(guessPlaced)) {
            guessPlaced = placed;
            L.i("CarUi: tarjeta «" + guessKind + "» en " + x + "," + y + " " + GUESS_W + "x" + h
                    + (overAa ? " encima de AA" : " encima de nuestra pantalla") + (replaying ? " (repintada)" : ""));
        }
        setGuessRect(overAa ? new int[]{x, y, GUESS_W, h} : null);
    }

    /** Tarjeta del destino de Google Maps: «Ruta a Casa», ya planificada, con «No es», o «¿A dónde vas?» con opciones. */
    private View buildGuess(Context c) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(18, 16, 18, 16);
        card.setBackground(CarStyle.round(CarTheme.alertBg(true), 24));
        card.setClickable(true);
        guessTitle = CarStyle.text(c, "", 22, CarKit.GREEN);
        guessTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        guessTitle.setMaxLines(2);
        card.addView(guessTitle);
        guessText = CarStyle.text(c, "", 20, CarStyle.TEXT);
        guessText.setMaxLines(7);
        guessText.setPadding(0, 8, 0, 12);
        card.addView(guessText);
        guessBtns = new LinearLayout(c);
        guessBtns.setOrientation(LinearLayout.VERTICAL);
        card.addView(guessBtns);
        card.setVisibility(View.GONE);
        guessCard = card;
        return card;
    }

    private TextView guessPill(String text, boolean primary, Runnable onTap) {
        TextView b = CarKit.pill(guessCard.getContext(), text, primary);
        b.setSingleLine(true);
        b.setEllipsize(android.text.TextUtils.TruncateAt.END);
        b.setOnClickListener(v -> onTap.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = 8;
        guessBtns.addView(b, lp);
        return b;
    }

    /**
     * Google Maps navega y el planificador no sabe a dónde (no se pudo leer o no cuadra): «¿A dónde vas?», tarjeta
     * flotante encima de AA. Todo con un toque en la pantalla del coche.
     */
    private void showGuess(java.util.List<DestGuess.Candidate> options, double km) {
        if (guessCard == null) return;
        guessReplay = () -> showGuess(options, km);
        guessKind = "destino sin leer";
        guessBtns.removeAllViews();
        String dist = String.format(java.util.Locale.getDefault(), "%.0f km", km);
        guessCard.setBackground(CarStyle.round(CarTheme.alertBg(false), 24));
        guessTitle.setTextColor(CarKit.AMBER);
        guessTitle.setText(Str.get(R.string.hql_guess_ask_title));
        guessText.setText(Str.get(R.string.hql_guess_ask_text, dist));
        int n = 0;
        for (DestGuess.Candidate o : options) {
            if (n++ >= 3) break;
            guessPill(o.label, n == 1, () -> {
                clearGuess();
                RoutePlanner.chooseGuess(o);
            });
        }
        guessPill(Str.get(R.string.hql_guess_search), false, () -> {
            clearGuess();
            CarHubScreen.selectTab(0);
            open("car");
        });
        guessPill(Str.get(R.string.hql_guess_close), false, this::clearGuess);
        guessPending = true;
        if (!replaying) {
            main.removeCallbacks(guessExpire);
            main.postDelayed(guessExpire, 2 * 60_000L);
        }
        renderAlert();
    }

    /**
     * La ruta de Google Maps ya está planificada: «Ruta a Sevilla», con «Correcto» y «No es» (la quita del planificador).
     * Sin respuesta, se queda. Con paradas, además si se añaden a Google Maps (cambia su ruta: eso sí se pregunta).
     */
    private void showMapsRoute(String name, double km, int stops, String first, double arrivalPct, boolean noCharger) {
        if (guessCard == null) return;
        guessReplay = () -> showMapsRoute(name, km, stops, first, arrivalPct, noCharger);
        guessKind = noCharger ? "ruta de Maps planificada, sin cargador al alcance"
                : stops > 0 ? "ruta de Maps planificada, con paradas" : "ruta de Maps planificada";
        guessBtns.removeAllViews();
        String dist = String.format(java.util.Locale.getDefault(), "%.0f km", km);
        if (noCharger) {
            // Con los filtros no hay cargador al alcance en algún tramo: en ámbar, y a la pestaña Ruta (filtros, paradas).
            guessCard.setBackground(CarStyle.round(CarTheme.alertBg(false), 24));
            guessTitle.setTextColor(CarKit.AMBER);
            guessTitle.setText(Str.get(R.string.hql_guess_title, name));
            // Si yendo más despacio sí se llega (SpeedAdvice «y así se llega»), se dice: no es lo mismo que no llegar (18-10).
            RoutePlanner rp = RoutePlanner.get();
            ChargePlanner.Result cp = rp == null ? null : rp.lastChargePlan();
            SpeedAdvice slow = cp == null ? null : cp.speed;
            guessText.setText(slow != null && slow.rescue
                    ? Str.get(R.string.hql_guess_auto_nocharger_speed, dist, slow.capKmh, Str.get(R.string.hql_tab_route))
                    : Str.get(R.string.hql_guess_auto_nocharger, dist, Str.get(R.string.hql_tab_route)));
            if (slow != null && slow.rescue) {
                int cap = slow.capKmh;
                guessPill(Str.get(R.string.hql_speed_go, cap), true, () -> {
                    clearGuess();
                    RoutePlanner.setSpeedCap(cap);
                });
            }
            guessPill(Str.get(R.string.hql_tab_route), slow == null || !slow.rescue, () -> {
                clearGuess();
                CarHubScreen.selectTab(0);
                open("car");
            });
            guessPill(Str.get(R.string.hql_guess_not), false, () -> {
                clearGuess();
                RoutePlanner.rejectGuess();
            });
            guessPending = true;
            if (!replaying) {
                main.removeCallbacks(guessExpire);
                main.postDelayed(guessExpire, 2 * 60_000L);
            }
            renderAlert();
            return;
        }
        boolean ok = stops <= 0;
        guessCard.setBackground(CarStyle.round(CarTheme.alertBg(ok), 24));
        guessTitle.setTextColor(ok ? CarKit.GREEN : CarKit.AMBER);
        guessTitle.setText(Str.get(R.string.hql_guess_title, name));
        // Yendo más despacio no hace falta parar (SpeedAdvice): se dice primero y se puede elegir (18-10: 5 min de carga a
        // los 31 km de un viaje de 92 que a 100 km/h se hacía sin parar y tardando lo mismo).
        RoutePlanner rp = RoutePlanner.get();
        ChargePlanner.Result cp = rp == null ? null : rp.lastChargePlan();
        SpeedAdvice slow = cp == null ? null : cp.speed;
        boolean noStopSlower = !ok && slow != null && !slow.rescue && slow.stopsAfter == 0;
        if (noStopSlower) {
            guessCard.setBackground(CarStyle.round(CarTheme.alertBg(true), 24));
            guessTitle.setTextColor(CarKit.GREEN);
            guessText.setText(Str.get(R.string.hql_guess_auto_speed, dist, slow.capKmh, DriveTab.duration(Math.round(slow.extraDriveMin * 60)),
                    first == null ? "" : first));
            int cap = slow.capKmh;
            guessPill(Str.get(R.string.hql_guess_speed_btn, cap), true, () -> {
                clearGuess();
                RoutePlanner.setSpeedCap(cap);
            });
            guessPill(Str.get(R.string.hql_guess_stops_add), false, () -> {
                clearGuess();
                RoutePlanner.addStopsToMaps(ctx);
            });
        } else if (!ok) {
            guessText.setText(Str.plural(R.plurals.hql_guess_auto_stops, stops, dist, stops, first == null ? "" : first));
            guessPill(Str.get(R.string.hql_guess_stops_add), true, () -> {
                clearGuess();
                RoutePlanner.addStopsToMaps(ctx);
            });
            guessPill(Str.get(R.string.hql_guess_stops_no), false, () -> {
                L.i("ruta: el conductor no quiere las paradas en Google Maps");
                clearGuess();
            });
        } else {
            guessText.setText(Double.isNaN(arrivalPct) ? Str.get(R.string.hql_guess_text, dist)
                    : Str.get(R.string.hql_guess_auto_text, dist, String.format(java.util.Locale.getDefault(), "%.0f", arrivalPct)));
            guessPill(Str.get(R.string.hql_guess_ok), true, () -> {
                L.i("ruta: el conductor confirma la ruta leída de Google Maps");
                clearGuess();
            });
        }
        guessPill(Str.get(R.string.hql_guess_not), false, () -> {
            clearGuess();
            RoutePlanner.rejectGuess();
        });
        guessPending = true;
        if (!replaying) {
            main.removeCallbacks(guessExpire);
            main.postDelayed(guessExpire, ok ? ALERT_SHOW_MS : 2 * 60_000L);
        }
        renderAlert();
    }

    /** Sin respuesta, la pregunta por la ruta del móvil se quita pasado esto (la ruta sigue guardada para la próxima). */
    static final long PLANNED_ASK_MS = 3 * 60_000L;

    /**
     * Hay una ruta planificada en el móvil (pestaña Ruta, PlannedTrip): «¿Usar la ruta que planificaste? Sevilla · 2
     * paradas de carga», con «Sí» (se recalcula con la batería real y los tiempos de Google y se abre Maps con las
     * paradas) y «No» (se descarta). Sin respuesta, se quita sola y la ruta queda para la próxima sesión.
     */
    private void showPlannedTrip(String name, int stops) {
        if (guessCard == null) return;
        guessReplay = () -> showPlannedTrip(name, stops);
        guessKind = "ruta del móvil";
        guessBtns.removeAllViews();
        guessCard.setBackground(CarStyle.round(CarTheme.alertBg(true), 24));
        guessTitle.setTextColor(CarKit.GREEN);
        guessTitle.setText(Str.get(R.string.hql_planned_ask_title));
        guessText.setText(Str.get(R.string.hql_planned_ask_text, name, PlannedTrip.stopsText(stops)));
        guessPill(Str.get(R.string.hql_planned_yes), true, () -> {
            clearGuess();
            RoutePlanner.answerPlanned(ctx, true);
        });
        guessPill(Str.get(R.string.hql_planned_no), false, () -> {
            clearGuess();
            RoutePlanner.answerPlanned(ctx, false);
        });
        guessPending = true;
        if (!replaying) {
            main.removeCallbacks(guessExpire);
            main.postDelayed(guessExpire, PLANNED_ASK_MS);
        }
        renderAlert();
    }

    /** Lo que se espera a que el conductor toque la tarjeta de «Viaje terminado» antes de quitarla. */
    static final long TRIP_ENDED_MS = 5 * 60_000L;

    /**
     * Viaje terminado, con sus cuentas (lo previsto y lo real, los km y los km por cada punto de batería): tarjeta flotante
     * encima de AA, en verde, hasta que se toque «Vale» (como mucho TRIP_ENDED_MS). En el panel salía 20 s y, recogido, no
     * se veía (17-10).
     */
    private void showTripEnded(String title, String text) {
        if (guessCard == null) return;
        guessReplay = () -> showTripEnded(title, text);
        guessKind = "viaje terminado";
        guessBtns.removeAllViews();
        guessCard.setBackground(CarStyle.round(CarTheme.alertBg(true), 24));
        guessTitle.setTextColor(CarKit.GREEN);
        guessTitle.setText(title);
        guessText.setText(text);
        guessPill(Str.get(R.string.hql_trip_ended_ok), true, this::clearGuess);
        guessPending = true;
        if (!replaying) {
            main.removeCallbacks(guessExpire);
            main.postDelayed(guessExpire, TRIP_ENDED_MS);
        }
        renderAlert();
    }

    /** No se pudo quitar la navegación de Maps para mandarle la del plan: «Reintentar» lo vuelve a hacer. */
    private void showGuessStopsFailed() {
        if (guessCard == null) return;
        guessReplay = this::showGuessStopsFailed;
        guessKind = "paradas: no se pudo";
        guessBtns.removeAllViews();
        guessCard.setBackground(CarStyle.round(CarTheme.alertBg(false), 24));
        guessTitle.setTextColor(CarKit.AMBER);
        guessTitle.setText(Str.get(R.string.hql_guess_stops_fail_title));
        guessText.setText(Str.get(R.string.hql_guess_stops_fail_text));
        guessPill(Str.get(R.string.hql_guess_stops_retry), true, () -> {
            clearGuess();
            RoutePlanner.addStopsToMaps(ctx);
        });
        guessPill(Str.get(R.string.hql_guess_close), false, this::clearGuess);
        guessPending = true;
        if (!replaying) {
            main.removeCallbacks(guessExpire);
            main.postDelayed(guessExpire, 2 * 60_000L);
        }
        renderAlert();
    }

    /**
     * «¿Se ve bien la imagen 2K?» (TwoK): con «Sí» se queda; con «No» o sin tocar nada en TwoK.CONFIRM_MS, vuelve la
     * normal. Con la cuenta atrás en el botón: si la imagen no se ve, no hay que hacer nada.
     */
    void askTwoK() {
        main.post(() -> {
            if (guessCard == null) return;
            guessKind = "imagen 2K";
            twoKLeft = (int) (TwoK.CONFIRM_MS / 1000);
            guessReplay = this::drawTwoK;
            drawTwoK();
            main.removeCallbacks(guessExpire);
            main.removeCallbacks(twoKTick);
            main.postDelayed(twoKTick, 1000);
        });
    }

    private int twoKLeft;
    private TextView twoKNo;

    private void drawTwoK() {
        guessBtns.removeAllViews();
        guessCard.setBackground(CarStyle.round(CarTheme.alertBg(true), 24));
        guessTitle.setTextColor(CarKit.GREEN);
        guessTitle.setText(Str.get(R.string.hql_twok_ask_title));
        guessText.setText(Str.get(R.string.hql_twok_ask_text));
        guessPill(Str.get(R.string.hql_twok_yes), true, () -> {
            main.removeCallbacks(twoKTick);
            TwoK.confirm(ctx);
            clearGuess();
        });
        twoKNo = guessPill(Str.get(R.string.hql_twok_no, twoKLeft), false, this::twoKBack);
        guessPending = true;
        renderAlert();
    }

    private void twoKBack() {
        main.removeCallbacks(twoKTick);
        clearGuess();
        TwoK.revert(ctx, twoKLeft > 0 ? "no se ve bien" : "sin respuesta en el coche");
    }

    private final Runnable twoKTick = new Runnable() {
        @Override
        public void run() {
            if (--twoKLeft <= 0) {
                twoKBack();
                return;
            }
            if (twoKNo != null) twoKNo.setText(Str.get(R.string.hql_twok_no, twoKLeft));
            main.postDelayed(this, 1000);
        }
    };

    private void clearGuess() {
        guessPending = false;
        guessReplay = null;
        main.removeCallbacks(guessExpire);
        renderAlert();
    }

    /** Rayo en un círculo (icono del aviso): ámbar, o verde si ya puedes seguir. */
    private static final class AlertIcon extends View {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private int color = CarKit.AMBER;

        AlertIcon(Context c) {
            super(c);
        }

        void setColor(int c) {
            color = c;
            invalidate();
        }

        @Override
        protected void onDraw(android.graphics.Canvas cv) {
            float r = Math.min(getWidth(), getHeight()) / 2f;
            p.setStyle(android.graphics.Paint.Style.FILL);
            p.setColor(CarKit.alpha(color, 0.25f));
            cv.drawCircle(getWidth() / 2f, getHeight() / 2f, r, p);
            CarIcons.bolt(cv, getWidth() / 2f, getHeight() / 2f, r * 1.2f, color, p);
        }
    }

    private View buildPanel(Context c) {
        LinearLayout p = new LinearLayout(c);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setBackground(panelBackground(panelColor));
        p.setPadding(20, 20, 20, 20);
        navButtons.clear();
        haButtons.clear();
        for (Runnable r : haRestore.values()) main.removeCallbacks(r);
        haRestore.clear();
        // Los botones van en una lista que se desplaza arriba y abajo si no caben (muchos elegidos en Ajustes); «Ajustes»
        // y el pie quedan fijos debajo. Sin barra: lo que no cabe se adivina por el botón cortado.
        LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        list.addView(navButton(c, Str.get(R.string.hql_mode_aa), "aa", R.drawable.hql_ic_aa));
        // Los botones que se eligieron en Ajustes, en su orden («Auto» arriba y «Ajustes» abajo van fijos).
        for (String id : new Config(ctx).panelButtons()) {
            list.addView(navButton(c, navLabel(id), id, navIcon(id)));
            if ("radio".equals(id)) list.addView(buildRadioMini(c));
        }
        list.addView(buildSplitButton(c));
        list.addView(buildSwapButton(c));
        addHaButtons(c, list);
        android.widget.ScrollView scroll = new android.widget.ScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.addView(list, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        // Al cambiar de alto (barra o panel, iconos más grandes), el botón de la pantalla abierta sigue a la vista.
        scroll.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> showActiveNav());
        // Peso 1: ocupa lo que dejan «Ajustes» y el pie; si la lista es más corta, el hueco queda abajo (como el spacer).
        // El hueco de 6 entre el último botón de la lista y «Ajustes» lo daba el margen inferior de ese botón; dentro
        // de la lista ya no separa, así que va en la propia lista.
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        slp.bottomMargin = 6;
        p.addView(scroll, slp);
        panelScroll = scroll;
        // Sin hueco aparte: la lista (peso 1) ya deja «Ajustes» abajo. El hueco de antes, con peso 1 en el panel
        // desplegado, se quedaba la mitad del alto y cortaba la lista (28-10: solo 5 de 8 botones a la vista).
        p.addView(navButton(c, Str.get(R.string.hql_settings), "settings", R.drawable.hql_ic_settings));
        // Desplegar el panel minimizado.
        ImageView ex = new ImageView(c);
        PanelIcons.Tile exTile = PanelIcons.forNav("expand");
        exTile.setDarkSurface(CarTheme.isDark(panelColor));
        ex.setImageDrawable(exTile);
        ex.setScaleType(ImageView.ScaleType.FIT_CENTER);
        // La flecha apunta hacia el contenido: con el panel a la derecha, hacia la izquierda.
        ex.setScaleX(panelRight ? -1f : 1f);
        ex.setPadding(11, 11, 11, 11);
        ex.setVisibility(View.GONE);
        ex.setOnClickListener(v -> {
            setHidden(false);
            scheduleHide();
        });
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, CarStyle.touch(72));
        p.addView(ex, elp);
        expand = ex;
        battery = CarStyle.text(c, "", 22, CarTheme.navTextDim());
        battery.setPadding(8, 0, 0, 6);
        p.addView(battery);
        p.addView(buildRailInfo(c));
        return p;
    }

    // ------------------------------------------------------------------ el marcador de la imagen

    /** Ancho fijo del marcador (px del lienzo): el trozo que pinta el relay no cambia cada vez que cambia el texto. */
    private static final int HUD_W = 660;
    private TextView hudView;
    private int[] hudRect;
    /**
     * El marcador de arriba, a la derecha, en el centro o a la izquierda (VideoHud, y en la variante de pruebas lo que Claude tenga
     * forzado: LabControl.hudText), cada 2 s mientras esté encendido (Ajustes › Imagen; de serie, sí). Encima de AA lo
     * pinta el relay (hudRect); sus toques siguen yendo a AA.
     */
    private final Runnable hudTick = new Runnable() {
        @Override
        public void run() {
            main.removeCallbacks(this);
            // Solo sobre AA (sola o a la izquierda de la pantalla partida): en nuestra pantalla tapaba las pestañas de arriba
            // (21-10, la sección Coche en Auto extendido).
            String text = root == null || !aaVisible() || !new Config(ctx).videoHud() ? "" : LabControl.hudText(ctx);
            if (text.isEmpty()) {
                if (hudView != null) hudView.setVisibility(View.GONE);
                if (hudRect != null) {
                    hudRect = null;
                    pushRects();
                }
                // Aún sin cifras (la sesión empieza): se vuelve a mirar; apagado, no.
                if (root != null && new Config(ctx).videoHud()) main.postDelayed(this, 2000);
                return;
            }
            if (hudView == null) {
                TextView t = CarStyle.text(root.getContext(), "", 17, 0xFFFFFFFF);
                t.setPadding(14, 6, 14, 6);
                t.setSingleLine(true);
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                t.setGravity(Gravity.CENTER);
                t.setBackground(CarStyle.round(0xCC000000, 14));
                root.addView(t, new FrameLayout.LayoutParams(HUD_W, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.LEFT));
                hudView = t;
            }
            hudView.setText(text);
            // El borde derecho de AA: el de la pantalla, o con la pantalla partida, el de su mitad (a un lado o al otro).
            int railW = layoutPanelW();
            boolean sp = splitActive();
            int right = sp ? aaRegX + aaRegW : width;
            int hw = Math.max(200, Math.min(HUD_W, (sp ? aaRegW : right - railW) - 24));
            hudView.measure(View.MeasureSpec.makeMeasureSpec(hw, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int x = hudX(new Config(ctx).videoHudPos(), aaRegX, aaRegW, right, hw);
            int y = 8;
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) hudView.getLayoutParams();
            if (lp.leftMargin != x || lp.topMargin != y || lp.width != hw) {
                lp.leftMargin = x;
                lp.topMargin = y;
                lp.width = hw;
                hudView.setLayoutParams(lp);
            }
            hudView.setVisibility(View.VISIBLE);
            hudView.bringToFront();
            int[] r = {x, y, hw, hudView.getMeasuredHeight()};
            if (!java.util.Arrays.equals(r, hudRect)) {
                hudRect = r;
                pushRects();
            }
            main.postDelayed(this, 2000);
        }
    };

    /**
     * Puro: dónde empieza el marcador, de w de ancho: a la izquierda o en el centro de la zona de AA (areaX, areaW), o
     * pegado al borde derecho (right), donde ha estado siempre. Pedido en el foro LPMFF (27-12).
     */
    static int hudX(int pos, int areaX, int areaW, int right, int w) {
        if (pos == Config.HUD_LEFT) return Math.max(0, areaX + 12);
        if (pos == Config.HUD_MIDDLE) return Math.max(0, areaX + (areaW - w) / 2);
        return Math.max(0, right - w - 12);
    }

    /** El marcador se enciende o se apaga (Ajustes › Imagen, o la orden «hud» de la variante de pruebas). */
    static void refreshHud() {
        CarUi ui = current;
        if (ui != null) ui.main.post(ui.hudTick);
    }

    // ------------------------------------------------------------------ aviso del cable (juegos, TV y vídeos por Wi-Fi)

    /**
     * Por Wi-Fi (zona Wi-Fi o Wi-Fi Direct) el enlace va bien con Android Auto, la música y lo que se mueve poco; con
     * juegos, TV y vídeos (imagen que cambia en cada fotograma) puede ir a saltos. Al abrirlos, un aviso arriba unos
     * segundos: con el cable USB, más fluido (16-10, lo pidió el conductor). Se quita solo o tocándolo.
     */
    private TextView cableHint;
    static final long CABLE_HINT_MS = 7000;
    private final Runnable hideCableHint = () -> {
        if (cableHint != null) cableHint.setVisibility(View.GONE);
    };

    /** Puro: ¿la pantalla mueve mucha imagen (juegos, TV, vídeos)? */
    static boolean cableHintFor(String screen) {
        return "games".equals(screen) || "tv".equals(screen) || "videos".equals(screen);
    }

    /** ¿La sesión con el coche va por Wi-Fi? Por cable (también el cable por delante del Wi-Fi) o en el coche virtual, no. */
    static boolean onWifi() {
        if (RoutePlanner.testMode() || LinkState.usbOverride) return false;
        String m = LinkState.activeLinkMode;
        return Config.LINK_P2P.equals(m) || Config.LINK_HOTSPOT.equals(m);
    }

    private void showCableHint(String screen) {
        if (root == null) return;
        if (cableHint == null) {
            TextView t = CarStyle.text(root.getContext(), Str.get(R.string.hql_cable_hint), 22, CarStyle.TEXT);
            t.setGravity(Gravity.CENTER);
            t.setPadding(28, 14, 28, 14);
            t.setMaxLines(2);
            t.setBackground(CarStyle.round(CarTheme.alertBg(false), 24));
            t.setOnClickListener(v -> hideCableHint.run());
            root.addView(t, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.LEFT));
            cableHint = t;
        }
        // Arriba en el centro de nuestra pantalla.
        int areaX = ((FrameLayout.LayoutParams) content.getLayoutParams()).leftMargin;
        int areaW = contentWidth();
        cableHint.setMaxWidth(Math.max(200, areaW - 64));
        cableHint.measure(View.MeasureSpec.makeMeasureSpec(Math.max(200, areaW - 64), View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) cableHint.getLayoutParams();
        lp.leftMargin = areaX + Math.max(0, (areaW - cableHint.getMeasuredWidth()) / 2);
        lp.topMargin = 16;
        cableHint.setLayoutParams(lp);
        cableHint.setVisibility(View.VISIBLE);
        cableHint.bringToFront();
        main.removeCallbacks(hideCableHint);
        main.postDelayed(hideCableHint, CABLE_HINT_MS);
        L.i("CarUi: aviso: " + screen + " por Wi-Fi, mejor con el cable USB");
    }

    // ------------------------------------------------------------------ cartel de la imagen

    /** Cartel de la imagen (resolución, fps y temperatura del móvil), arriba en el centro, encima de Android Auto. */
    private TextView videoInfo;
    /** Cuánto se ve el cartel de la imagen. */
    static final long VIDEO_INFO_MS = 8000;
    private final Runnable hideVideoInfo = () -> {
        if (videoInfo != null) videoInfo.setVisibility(View.GONE);
        infoRect = null;
        pushRects();
    };

    /** Log: los trozos de nuestra capa que el relay pinta encima de AA (null: ninguno). */
    private static void logFloatRects(int[][] rs) {
        if (rs == null) {
            L.i("CarUi: nada nuestro encima de AA");
            return;
        }
        StringBuilder b = new StringBuilder("CarUi: encima de AA, ");
        b.append(rs.length == 1 ? "el trozo " : rs.length + " trozos: ");
        for (int i = 0; i < rs.length; i++) {
            if (i > 0) b.append(" · ");
            b.append(rs[i][0]).append(',').append(rs[i][1]).append(' ').append(rs[i][2]).append('x').append(rs[i][3]);
        }
        L.i(b.toString());
    }

    /** Puro: «720p · 30 fps · 38 °C» (la resolución por el ancho del vídeo: más de 1280, 1080p; más de 1920, 2K). */
    static String videoInfoLine(int videoW, int fps, double tempC) {
        String res = TwoK.is(videoW) ? "2K" : videoW > 1280 ? "1080p" : "720p";
        String line = res + " · " + fps + " fps";
        if (!Double.isNaN(tempC)) line += " · " + Math.round(tempC) + " °C";
        return line;
    }

    /** El cartel con la imagen de ahora (cualquier hilo). */
    static void showVideoInfo(int videoW, int fps, double tempC) {
        videoInfoText(videoInfoLine(videoW, fps, tempC));
    }

    /** El cartel con ese texto (cualquier hilo); sin interfaz propia en marcha, nada (false). */
    static boolean videoInfoText(String text) {
        CarUi u = current;
        if (u == null || text == null) return false;
        L.i("CarUi: cartel de la imagen: " + text);
        u.main.post(() -> u.showVideoInfoNow(text));
        return true;
    }

    /** Lo que dice el cartel y hasta cuándo (reloj uptimeMillis): para volver a enseñarlo si se rehace la interfaz. */
    private String infoText;
    private long infoUntil;

    private void showVideoInfoNow(String text) {
        if (root == null) return;
        if (!text.equals(infoText) || android.os.SystemClock.uptimeMillis() >= infoUntil) {
            infoText = text;
            infoUntil = android.os.SystemClock.uptimeMillis() + VIDEO_INFO_MS;
        }
        if (videoInfo == null) {
            TextView t = CarStyle.text(ctx, "", 26, CarStyle.ON_ACCENT);
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            t.setGravity(Gravity.CENTER);
            t.setPadding(26, 12, 26, 12);
            t.setBackground(CarStyle.accent(24));
            root.addView(t, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.LEFT));
            videoInfo = t;
        }
        main.removeCallbacks(hideVideoInfo);
        videoInfo.setText(text);
        videoInfo.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int w = videoInfo.getMeasuredWidth();
        int h = videoInfo.getMeasuredHeight();
        // Arriba en el centro de la zona de AA (con AA oculto, de la pantalla).
        int areaX = aaShown ? aaRegX : 0;
        int areaW = aaShown ? aaRegW : width;
        int x = Math.max(0, areaX + (areaW - w) / 2);
        // Con el marcador de la variante de pruebas arriba a la derecha, el cartel justo debajo (no se pisan).
        int[] hud = hudRect;
        int y = hud != null ? hud[1] + hud[3] + 8 : 16;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) videoInfo.getLayoutParams();
        lp.leftMargin = x;
        lp.topMargin = y;
        videoInfo.setLayoutParams(lp);
        videoInfo.setVisibility(View.VISIBLE);
        videoInfo.bringToFront();
        // Encima de AA: el relay pinta también ese trozo de nuestra capa, sin quitarle el suyo a las tarjetas.
        if (aaShown) {
            infoRect = new int[]{x, y, w, h};
            pushRects();
        }
        main.postDelayed(hideVideoInfo, Math.max(500, infoUntil - android.os.SystemClock.uptimeMillis()));
    }

    /** Texto de un botón del panel por su id (Config.PANEL_BUTTONS_ALL). */
    static String navLabel(String id) {
        switch (id) {
            case "car": return Str.get(R.string.hql_car);
            case "photos": return Str.get(R.string.hql_photos);
            case "videos": return Str.get(R.string.hql_videos);
            case "web": return "Web";
            case "tv": return "TV";
            case "radio": return Str.get(R.string.hql_radio);
            case "games": return Str.get(R.string.hql_games);
            case "home": return Str.get(R.string.hql_ha_title);
            case "guide": return Str.get(R.string.hql_guide);
            case "karaoke": return Str.get(R.string.hql_karaoke);
            case "companion": return Str.get(R.string.hql_companion);
            default: return id;
        }
    }

    static int navIcon(String id) {
        switch (id) {
            case "car": return R.drawable.hql_ic_gauges;
            case "photos": return R.drawable.hql_ic_photos;
            case "videos": return R.drawable.hql_ic_videos;
            case "web": return R.drawable.hql_ic_web;
            case "tv": return R.drawable.hql_ic_tv;
            case "radio": return R.drawable.hql_ic_radio;
            case "games": return R.drawable.hql_ic_games;
            case "home": return R.drawable.hql_ic_home_assistant;
            case "guide": return R.drawable.hql_ic_guide;
            case "karaoke": return R.drawable.hql_ic_karaoke;
            case "companion": return R.drawable.ic_mic;
            default: return R.drawable.hql_ic_settings;
        }
    }

    /**
     * Datos en la barra de iconos (cuando el panel está reducido): el tiempo como emoticono con la temperatura exterior
     * (si los sensores la tienen), la batería del COCHE (de la nube o de Mate; pedida en el foro, #208, para no tener que
     * ir a la sección Coche) y la del MÓVIL, cada una con su icono. Sin hora: ya la dan LeapOS arriba y Android Auto (24-10). Se refresca cada
     * 30 s y al cambiar la batería.
     */
    private View buildRailInfo(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(0, 4, 0, 4);
        // El tiempo dibujado y animado (WeatherGlyph) a la izquierda de la temperatura.
        LinearLayout tempRow = new LinearLayout(c);
        tempRow.setOrientation(LinearLayout.HORIZONTAL);
        tempRow.setGravity(Gravity.CENTER);
        railSky = new WeatherGlyph(c);
        railSky.setVisibility(View.GONE);
        tempRow.addView(railSky, new LinearLayout.LayoutParams(30, 30));
        railTemp = CarStyle.text(c, "", 18, CarTheme.navTextDim());
        railTemp.setGravity(Gravity.CENTER);
        railTemp.setPadding(4, 0, 0, 0);
        tempRow.addView(railTemp);
        railTempRow = tempRow;
        railSoc = CarStyle.text(c, "", 18, CarTheme.navTextDim());
        railSoc.setGravity(Gravity.CENTER);
        // Un móvil pequeño delante: que se vea que es la batería del móvil, no la del coche.
        android.graphics.drawable.Drawable phone = c.getDrawable(R.drawable.hql_ic_phone_small);
        if (phone != null) {
            phone = phone.mutate();
            phone.setTint(CarTheme.navTextDim());
            phone.setBounds(0, 0, 16, 22);
            railSoc.setCompoundDrawables(phone, null, null, null);
            railSoc.setCompoundDrawablePadding(4);
        }
        railSoc.setContentDescription(Str.get(R.string.hql_phone_battery, 0));
        // La batería del COCHE (#208), con un cochecito delante, encima de la del móvil.
        railCarSoc = CarStyle.text(c, "", 18, CarTheme.navTextDim());
        railCarSoc.setGravity(Gravity.CENTER);
        android.graphics.drawable.Drawable car = c.getDrawable(R.drawable.ic_directions_car);
        if (car != null) {
            car = car.mutate();
            car.setTint(CarTheme.navTextDim());
            car.setBounds(0, 0, 20, 20);
            railCarSoc.setCompoundDrawables(car, null, null, null);
            railCarSoc.setCompoundDrawablePadding(4);
        }
        railCarSoc.setVisibility(View.GONE);
        l.addView(tempRow);
        l.addView(railCarSoc);
        l.addView(railSoc);
        l.setVisibility(View.GONE);
        railInfo = l;
        return l;
    }

    /** La lista de botones del panel (se desplaza cuando no caben). */
    private android.widget.ScrollView panelScroll;
    private WeatherGlyph railSky;
    private LinearLayout railTempRow;

    private boolean renderRailInfo() {
        main.removeCallbacks(railTick);
        if (railInfo == null || railInfo.getVisibility() != View.VISIBLE) return false;
        int oldTempVisibility = railTemp.getVisibility();
        int oldSocVisibility = railSoc.getVisibility();
        int oldCarSocVisibility = railCarSoc.getVisibility();
        CarCloud.Snapshot carSnap = CarCloud.car();
        long now = DemoMode.wallClockMs();
        int carPct = RailCarBattery.percent(carSnap, now);
        railCarSoc.setText(carPct < 0 ? "" : RailCarBattery.text(carPct, carSnap, now));
        railCarSoc.setVisibility(carPct < 0 ? View.GONE : View.VISIBLE);
        if (carPct >= 0) railCarSoc.setContentDescription(Str.get(R.string.hql_car_battery, carPct));
        double t = CarSensors.outsideTempC();
        railTemp.setText(Double.isNaN(t) ? "" : Math.round(t) + "\u00b0");
        railTemp.setVisibility(Double.isNaN(t) ? View.GONE : View.VISIBLE);
        // El dibujo del tiempo: con el móvil caliente o el perfil «Coche» sin animar (solo quieto).
        int[] wx = CarSensors.weather();
        boolean calm = ThermalGuard.level() >= 2 || VideoProfile.CAR.equals(new Config(ctx).videoProfile().id);
        if (railSky != null) railSky.set(Double.isNaN(t) ? -1 : wx[0], wx[1] == 1, CarTheme.navTextDim(), !calm);
        railSoc.setText(phoneLevel < 0 ? "" : phoneLevel + " %" + (phoneCharging ? " \u26A1" : ""));
        railSoc.setVisibility(phoneLevel < 0 ? View.GONE : View.VISIBLE);
        main.postDelayed(railTick, 30_000);
        return oldTempVisibility != railTemp.getVisibility() || oldSocVisibility != railSoc.getVisibility()
                || oldCarSocVisibility != railCarSoc.getVisibility();
    }

    /**
     * Panel desplegado: la batería del coche (#220) encima de la del móvil. Con la barra escondida («Barra lateral siempre
     * visible» apagado) la pestaña abre este panel, no la barra de iconos, y ahí solo salía la del móvil.
     * Devuelve true si cambia el número de líneas (hay que volver a repartir el alto de los botones).
     */
    private boolean renderPanelBattery() {
        if (battery == null || battery.getVisibility() != View.VISIBLE) return false;
        main.removeCallbacks(railTick);
        main.postDelayed(railTick, 30_000);
        CarCloud.Snapshot s = CarCloud.car();
        long now = DemoMode.wallClockMs();
        int pct = RailCarBattery.percent(s, now);
        String car = pct < 0 ? "" : RailCarBattery.line(Str.get(R.string.hql_car_battery, pct), pct, s, now);
        String phone = phoneLevel < 0 ? "" : Str.get(R.string.hql_phone_battery, phoneLevel)
                + (phoneCharging ? " · " + Str.get(R.string.hql_charging) : "");
        String text = car.isEmpty() || phone.isEmpty() ? car + phone : car + "\n" + phone;
        String old = battery.getText().toString();
        if (text.equals(old)) return false;
        battery.setText(text);
        return text.contains("\n") != old.contains("\n") || text.isEmpty() != old.isEmpty();
    }

    /** Elemento del panel al estilo de AA: icono + texto; el activo, en una píldora de cristal tintado. */
    /** «Partir pantalla» (Web, Vídeos y TV): como un botón de la barra, pero no abre una pantalla. */
    private View buildSplitButton(Context c) {
        LinearLayout b = actionButton(c, "split", Str.get(R.string.hql_split_on));
        b.setOnClickListener(v -> toggleSplit());
        splitButton = b;
        return b;
    }

    /** «Cambiar de lado» (⇄), solo con la pantalla partida: AA a la otra mitad. */
    private View buildSwapButton(Context c) {
        LinearLayout b = actionButton(c, "swap", Str.get(R.string.hql_split_swap));
        b.setContentDescription(Str.get(R.string.hql_split_swap));
        b.setOnClickListener(v -> swapSides());
        swapButton = b;
        return b;
    }

    /** Un botón de la barra que hace algo sin abrir una pantalla: ficha de icono + texto, oculto hasta que toque. */
    private LinearLayout actionButton(Context c, String iconId, String label) {
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(18, 0, 14, 0);
        ImageView iv = new ImageView(c);
        PanelIcons.Tile tile = PanelIcons.forNav(iconId);
        tile.setDarkSurface(CarTheme.isDark(panelColor));
        iv.setImageDrawable(tile);
        b.addView(iv, new LinearLayout.LayoutParams(48, 48));
        TextView t = CarStyle.text(c, label, 25, CarStyle.TEXT);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setPadding(16, 0, 0, 0);
        t.setSingleLine(true);
        b.addView(t);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 72);
        lp.bottomMargin = 6;
        b.setLayoutParams(lp);
        b.setVisibility(View.GONE);
        return b;
    }

    /**
     * Fondo del panel (28-10): el color elegido arriba y un 18 % más oscuro abajo. Da profundidad sin cambiar el color
     * que puso el usuario (vale para los 16 colores y el oscuro de serie).
     */
    static android.graphics.drawable.GradientDrawable panelBackground(int color) {
        return new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{color, CarTheme.dim(color, 18)});
    }

    /** Píldora del botón activo con un halo suave del acento por fuera: se ve que «brilla», no solo que está rellena. */
    static android.graphics.drawable.Drawable activeNav(int radius) {
        android.graphics.drawable.GradientDrawable halo = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0x4000E5C7, 0x404CFF9F});
        halo.setCornerRadius(radius + 4);
        android.graphics.drawable.LayerDrawable d = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{halo, CarStyle.accent(radius)});
        d.setLayerInset(0, -4, -4, -4, -4);
        return d;
    }

    /** Al tocar un botón: un latido corto (1 → 1,06 → 1 en 150 ms). Solo al tocar: no cuesta nada el resto del tiempo. */
    private static void pulse(View v) {
        v.animate().cancel();
        v.animate().scaleX(1.06f).scaleY(1.06f).setDuration(75).withEndAction(() ->
                v.animate().scaleX(1f).scaleY(1f).setDuration(75).start()).start();
    }

    private LinearLayout navButton(Context c, String label, String target, int icon) {
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(18, 0, 14, 0);
        b.setTag(target);
        ImageView iv = new ImageView(c);
        PanelIcons.Tile tile = PanelIcons.forNav(target);
        tile.setDarkSurface(CarTheme.isDark(panelColor));
        iv.setImageDrawable(tile);
        b.addView(iv, new LinearLayout.LayoutParams(48, 48));
        TextView t = CarStyle.text(c, label, 25, CarStyle.TEXT);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setPadding(16, 0, 0, 0);
        t.setSingleLine(true);
        b.addView(t);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 72);
        lp.bottomMargin = 6;
        b.setLayoutParams(lp);
        b.setOnClickListener(v -> {
            pulse(v);
            // Con el panel minimizado, el icono de AA (ya abierto) lo despliega.
            if (hidden && "aa".equals(target) && "aa".equals(screenName)) {
                setHidden(false);
                scheduleHide();
                return;
            }
            open(target);
        });
        navButtons.add(b);
        return b;
    }

    /** Los botones del panel con su texto al lado: los de la app y los fijados de Home Assistant. */
    private List<LinearLayout> labelledButtons() {
        List<LinearLayout> all = new ArrayList<>(navButtons);
        all.addAll(haButtons);
        return all;
    }

    // ------------------------------------------------------------------ Home Assistant en la barra

    /*
     * 29-10, LPMFF: el garaje de Home Assistant a mano al salir de casa, sin dejar Android Auto. Los elegidos en el móvil
     * con 📌 (como mucho 3) van en la barra, al final de la lista. Un toque lee su estado (el garaje abierto se cierra) y
     * lo hace; las cerraduras y las puertas, con un segundo toque en 4 s. El resultado se ve en el botón: ✓ en verde
     * (como el widget de Home Assistant en Android) o ✕ en rojo.
     */
    private static final int HA_IDLE = 0;
    private static final int HA_BUSY = 1;
    private static final int HA_ARMED = 2;
    private static final int HA_DONE = 3;
    private static final int HA_FAIL = 4;
    private static final long HA_CONFIRM_MS = 4000;
    private static final long HA_DONE_MS = 1500;
    private static final long HA_FAIL_MS = 3000;
    /** El que espera el segundo toque, hasta cuándo (uptime) y su acción ya decidida. */
    private String haArmedId;
    private long haArmedUntil;
    private String[] haArmedAct;
    private final java.util.Set<String> haBusy = new java.util.HashSet<>();
    private final java.util.Map<LinearLayout, Runnable> haRestore = new java.util.HashMap<>();

    private void addHaButtons(Context c, LinearLayout list) {
        HomeAssistant ha = new HomeAssistant(ctx);
        if (!ha.configured()) return;
        for (HomeAssistant.Entity e : ha.pinned()) list.addView(haButton(c, e));
    }

    private LinearLayout haButton(Context c, HomeAssistant.Entity e) {
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(18, 0, 14, 0);
        TextView icon = CarStyle.text(c, HomeScreen.glyph(e), 26, 0xFFFFFFFF);
        icon.setGravity(Gravity.CENTER);
        icon.setIncludeFontPadding(false);
        icon.setBackground(PanelIcons.haBadge(CarTheme.isDark(panelColor)));
        b.addView(icon, new LinearLayout.LayoutParams(48, 48));
        TextView t = CarStyle.text(c, e.name, 25, CarTheme.navText());
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setPadding(16, 0, 0, 0);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        b.addView(t);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 72);
        lp.bottomMargin = 6;
        b.setLayoutParams(lp);
        b.setOnClickListener(v -> {
            pulse(v);
            haTap(b, e);
        });
        haButtons.add(b);
        return b;
    }

    private void haTap(LinearLayout b, HomeAssistant.Entity e) {
        if (haBusy.contains(e.id)) return;
        String[] armed = e.id.equals(haArmedId) && SystemClock.uptimeMillis() < haArmedUntil ? haArmedAct : null;
        haArmedId = null;
        haBusy.add(e.id);
        haShow(b, e, HA_BUSY);
        new Thread(() -> {
            HomeAssistant ha = new HomeAssistant(ctx);
            try {
                String[] act = armed;
                if (act == null) {
                    HomeAssistant.Entity now = ha.state(e.id);
                    act = HomeAssistant.action(now);
                    if (act == null) throw new IllegalStateException("solo se mira");
                    if (HomeAssistant.needsConfirm(now)) {
                        String[] a = act;
                        main.post(() -> {
                            haBusy.remove(e.id);
                            haArmedId = e.id;
                            haArmedAct = a;
                            haArmedUntil = SystemClock.uptimeMillis() + HA_CONFIRM_MS;
                            L.i("Casa: " + a[0] + "." + a[1] + " desde la barra: espero el segundo toque");
                            haShow(b, e, HA_ARMED);
                        });
                        return;
                    }
                }
                ha.call(act[0], act[1], e.id);
                L.i("Casa: " + act[0] + "." + act[1] + " desde la barra lateral");
                main.post(() -> {
                    haBusy.remove(e.id);
                    haShow(b, e, HA_DONE);
                });
            } catch (Exception ex) {
                L.w("Casa: no se pudo desde la barra lateral (" + HomeAssistant.reason(ex) + ")");
                main.post(() -> {
                    haBusy.remove(e.id);
                    haShow(b, e, HA_FAIL);
                });
            }
        }, "hql-ha-pin").start();
    }

    /** El botón fijado según cómo va: normal, «…», «¿?» esperando el segundo toque, ✓ en verde o ✕ en rojo. */
    private void haShow(LinearLayout b, HomeAssistant.Entity e, int kind) {
        if (!haButtons.contains(b)) return;
        Runnable old = haRestore.remove(b);
        if (old != null) main.removeCallbacks(old);
        TextView icon = (TextView) b.getChildAt(0);
        TextView label = (TextView) b.getChildAt(1);
        int nav = CarTheme.navText();
        switch (kind) {
            case HA_BUSY:
                b.setBackground(null);
                icon.setText("…");
                icon.setTextColor(nav);
                label.setText(e.name);
                label.setTextColor(nav);
                break;
            case HA_ARMED:
                b.setBackground(CarStyle.round(0xFFFFB547, 22));
                icon.setBackground(null);
                icon.setText("?");
                icon.setTextColor(0xFF1A1200);
                label.setText(Str.get(R.string.hql_ha_tap_again));
                label.setTextColor(0xFF1A1200);
                break;
            case HA_DONE:
            case HA_FAIL:
                boolean ok = kind == HA_DONE;
                b.setBackground(CarStyle.round(ok ? 0xFF178A4C : 0xFFC62837, 22));
                icon.setBackground(null);
                icon.setText(ok ? "✓" : "✕");
                icon.setTextColor(0xFFFFFFFF);
                label.setText(Str.get(ok ? R.string.hql_ha_done : R.string.hql_ha_not_done));
                label.setTextColor(0xFFFFFFFF);
                break;
            default:
                b.setBackground(null);
                icon.setBackground(PanelIcons.haBadge(CarTheme.isDark(panelColor)));
                icon.setText(HomeScreen.glyph(e));
                icon.setTextColor(0xFFFFFFFF);
                label.setText(e.name);
                label.setTextColor(nav);
                return;
        }
        if (kind == HA_BUSY) return;
        Runnable back = () -> {
            haRestore.remove(b);
            if (kind == HA_ARMED && e.id.equals(haArmedId)) haArmedId = null;
            haShow(b, e, HA_IDLE);
        };
        haRestore.put(b, back);
        main.postDelayed(back, kind == HA_ARMED ? HA_CONFIRM_MS : kind == HA_DONE ? HA_DONE_MS : HA_FAIL_MS);
    }

    /**
     * Mini reproductor bajo «Radio» mientras suena una emisora: su logo (abre la pantalla Radio),
     * cambiar de emisora y parar. Con la barra de iconos no cabe y se oculta.
     */
    private View buildRadioMini(Context c) {
        LinearLayout m = new LinearLayout(c);
        m.setOrientation(LinearLayout.HORIZONTAL);
        m.setGravity(Gravity.CENTER_VERTICAL);
        m.setPadding(14, 8, 8, 8);
        m.setBackground(CarStyle.round(CarStyle.lighter(panelColor, 14), 36));
        radioLogo = new ImageView(c);
        radioLogo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        radioLogo.setOnClickListener(v -> open("radio"));
        m.addView(radioLogo, new LinearLayout.LayoutParams(0, CarStyle.touch(56), 1f));
        m.addView(miniButton(c, R.drawable.hql_ic_next, () -> RadioPlayer.step(ctx, 1)));
        m.addView(miniButton(c, R.drawable.hql_ic_stop, RadioPlayer::stopByUser));
        // 72: los botones de 56 y el relleno de 8 arriba y abajo (con la interfaz reducida, los botones más grandes).
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, CarStyle.touch(56) + 16);
        lp.bottomMargin = 6;
        m.setLayoutParams(lp);
        m.setVisibility(View.GONE);
        radioMini = m;
        return m;
    }

    private static View miniButton(Context c, int icon, Runnable r) {
        ImageView b = new ImageView(c);
        b.setImageResource(icon);
        b.setImageTintList(ColorStateList.valueOf(CarStyle.TEXT));
        b.setBackground(CarStyle.round(CarStyle.PILL_BG, 28));
        b.setPadding(14, 14, 14, 14);
        b.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(CarStyle.touch(56), CarStyle.touch(56));
        lp.leftMargin = 8;
        b.setLayoutParams(lp);
        return b;
    }

    private void renderRadioMini() {
        if (radioMini == null) return;
        RadioPlayer.Station s = RadioPlayer.current();
        boolean show = s != null && !rail();
        boolean changed = show != (radioMini.getVisibility() == View.VISIBLE);
        radioMini.setVisibility(show ? View.VISIBLE : View.GONE);
        // Con la interfaz reducida, el alto de los botones del panel depende de si está el mini reproductor.
        if (changed && CarStyle.scaled() && splitButton != null) fitPanelButtons(splitActive() || rail(), layoutPanelW());
        if (!show) return;
        if (!s.equals(radioMini.getTag())) {
            radioMini.setTag(s);
            if (s.logo != null && !s.logo.isEmpty()) {
                com.bumptech.glide.Glide.with(ctx).load(s.logo).error(R.drawable.hql_ic_radio).into(radioLogo);
            } else {
                radioLogo.setImageResource(R.drawable.hql_ic_radio);
            }
        }
    }

    private static void updateIconTile(ImageView iv, boolean selected, boolean alert, boolean dark) {
        if (iv == null) return;
        android.graphics.drawable.Drawable d = iv.getDrawable();
        if (d instanceof PanelIcons.Tile) {
            PanelIcons.Tile tile = (PanelIcons.Tile) d;
            tile.setDarkSurface(dark);
            tile.setSelected(selected);
            tile.setAlert(alert);
        }
    }

    private void markNav() {
        boolean dark = CarTheme.isDark(panelColor);
        for (LinearLayout b : navButtons) {
            boolean on = screenName.equals(b.getTag());
            boolean alert = alertPending && "car".equals(b.getTag());
            int fg = on ? (dark ? 0xFFFFFFFF : 0xFF004D40) : alert ? CarKit.AMBER : CarTheme.navText();
            b.setBackground(on ? PanelIcons.activePill(dark, panelRight) : null);
            updateIconTile((ImageView) b.getChildAt(0), on, alert, dark);
            ((TextView) b.getChildAt(1)).setTextColor(fg);
        }
        if (expand instanceof ImageView) updateIconTile((ImageView) expand, false, false, dark);
        if (radioMini != null) radioMini.setBackground(CarStyle.round(CarStyle.lighter(panelColor, 14), 24));
        if (panelScroll != null) panelScroll.post(this::showActiveNav);
    }

    /**
     * Con los iconos grandes (#171) no caben todos los botones y la lista se desliza: el de la pantalla abierta, a la
     * vista. Con el tamaño normal no se toca nada (la lista cabe o se queda donde la dejó el dedo, como siempre).
     */
    private void showActiveNav() {
        android.widget.ScrollView scroll = panelScroll;
        if (scroll == null || railIcons <= 0 || screenName == null || scroll.getHeight() <= 0) return;
        for (LinearLayout b : navButtons) {
            // «Ajustes» va fuera de la lista (fijo abajo): siempre se ve.
            if (!screenName.equals(b.getTag()) || !(b.getParent() instanceof View)
                    || ((View) b.getParent()).getParent() != scroll) continue;
            int y = navScrollFor(b.getTop(), b.getBottom(), scroll.getScrollY(), scroll.getHeight());
            if (y != scroll.getScrollY()) scroll.scrollTo(0, y);
            return;
        }
    }

    /** Puro: adónde desplazar una lista de alto view (ahora en scrollY) para que se vea entero lo que va de top a bottom. */
    static int navScrollFor(int top, int bottom, int scrollY, int view) {
        if (top < scrollY) return Math.max(0, top);
        if (bottom > scrollY + view) return Math.max(0, bottom - view);
        return scrollY;
    }

    /** La última pantalla que se vio junto a AA con la pantalla partida: «Auto» vuelve a ella (AA no cambia de tamaño). */
    private String lastSplitScreen = "car";

    private void open(String name) {
        String before = screenName;
        // Pantalla partida: «Auto» quita la pantalla partida y enseña AA entero, como con su botón (21-10: antes no hacía
        // nada y parecía que la app no respondía). Si la pantalla partida está pedida pero no se ve (se está en AA), AA se
        // queda en su mitad, junto a la última pantalla de al lado.
        if (split && "aa".equals(name)) {
            if (splitActive()) {
                L.i("CarUi: «Auto» con la pantalla partida: la quito y enseño Android Auto entero");
                split = false;
                main.post(this::aaForGame);
            } else {
                name = splitCapable(lastSplitScreen) ? lastSplitScreen : "car";
                L.i("CarUi: pantalla partida: Android Auto en su mitad, junto a " + name);
            }
        }
        // Antes de cerrar la pantalla de antes: el juego, al pararse, ya no tiene que devolver el panel (se coloca abajo); el
        // aviso del plan que esperaba a que volviera sale con la pantalla nueva (alertAfterImmersive, al final).
        boolean fromImmersive = immersive;
        if (immersive) {
            immersive = false;
            L.i("CarUi: juego a pantalla completa no (otra pantalla)");
        }
        if (themePending && pres != null) {
            // El cambio de día o noche que esperaba: la interfaz entera con los colores de ahora, ya en la pantalla nueva.
            themePending = false;
            if (screen != null) screen.destroy();
            screen = null;
            screenName = name;
            rebuild();
            if (fromImmersive) alertAfterImmersive();
            return;
        }
        // WhitelistAppOn: Android Auto y la sección Coche son interfaces de conducción; el resto, ocio.
        // La radio también (solo audio, como la música de AA).
        SspSession.setDrivingUi("aa".equals(name) || "car".equals(name) || "radio".equals(name) || "guide".equals(name)
                || "companion".equals(name));
        stopPanelSlide();
        // Panel y pantalla grande se ajustan junto con la pantalla nueva (applyLayout, abajo), de una vez: antes AA recibía
        // primero los márgenes del panel completo y enseguida los de la pantalla partida, y se recolocaba dos veces.
        if (compact && panel != null) {
            compact = false;
            L.i("CarUi: pantalla grande no");
        }
        if (!"aa".equals(name) && hidden && panel != null) {
            hidden = false;
            L.i("CarUi: panel desplegado");
        }
        // Visto el aviso, abrir la sección Coche lo da por leído (el botón deja el ámbar).
        if ("car".equals(name) && alertSeen) clearAlert();
        // Al abrir una pantalla se ve el panel con la elegida; a los pocos segundos sin tocar, se recoge.
        scheduleHide();
        if (screen != null) screen.destroy();
        screen = null;
        screenName = name;
        content.removeAllViews();
        Supplier<CarScreen> factory = factory(name);
        if (factory != null) {
            screen = factory.get();
            // Con la pantalla partida, la sección Coche se dibuja ancha y se escala (ver narrowScale).
            contentScale = split && splitCapable(name) ? narrowScale(name, width - railPx - splitAaWidth(width, height, railPx, dpi)) : 1f;
            View v;
            try {
                v = screen.create(host);
            } catch (RuntimeException e) {
                L.e("CarUi: no se pudo abrir " + name, e);
                v = CarStyle.message(content.getContext(), Str.get(R.string.hql_screen_open_failed));
            }
            if (contentScale < 1f) {
                float s = contentScale;
                v.setPivotX(0);
                v.setPivotY(0);
                v.setScaleX(s);
                v.setScaleY(s);
                content.addView(v, new FrameLayout.LayoutParams(Math.round(contentWidth() / s), Math.round(height / s)));
                L.i("CarUi: sección Coche a escala " + String.format(java.util.Locale.US, "%.2f", s) + " en la pantalla partida");
            } else {
                content.addView(v, CarStyle.match());
            }
            // Entra con un desvanecido y un deslizamiento de 12 px (28-10): un cambio de golpe parecía un parpadeo.
            v.setAlpha(0f);
            v.setTranslationY(12f);
            v.animate().alpha(1f).translationY(0f).setDuration(120).start();
        } else if (!aaReady) {
            // Zona de AA antes de su primer frame: animación de carga (GlFrameRelay aún no dibuja AA).
            splash = new SplashView(content.getContext(), panelColor);
            content.addView(splash, CarStyle.match());
        }
        aaShown = factory == null;
        if (aaShown) hidden = true;
        refreshFloat();
        markNav();
        // La pantalla partida depende de la pantalla abierta: se recoloca todo y AA se ve si va sola o al lado.
        applyLayout();
        listener.onAaVisible(aaVisible());
        scheduleHide();
        L.i("CarUi: pantalla " + name + (splitActive() ? " (partida, con AA)" : ""));
        if (splitActive()) lastSplitScreen = name;
        saveScreen();
        // Fuera de la TV o los vídeos a pantalla completa, AA vuelve a tener su vídeo.
        aaForGame();
        // Con el cable caído en este viaje (CableFallback), no se sugiere el cable.
        if (!name.equals(before) && cableHintFor(name) && onWifi() && !LinkState.cableFallback) showCableHint(name);
        if (fromImmersive) alertAfterImmersive();
    }

    private static Supplier<CarScreen> factory(String name) {
        switch (name) {
            case "photos":
                return () -> new GalleryScreen(false);
            case "videos":
                return () -> new GalleryScreen(true);
            case "web":
                return WebScreen::new;
            case "tv":
                return IptvScreen::new;
            case "games":
                return GamesScreen::new;
            case "radio":
                return RadioScreen::new;
            case "home":
                return HomeScreen::new;
            case "settings":
                return SettingsScreen::new;
            case "car":
                return CarHubScreen::new;
            case "gauges":
                return InstrumentsScreen::new;
            case "efficiency":
                return EfficiencyScreen::new;
            case "guide":
                return GuideScreen::new;
            case "karaoke":
                return KaraokeScreen::new;
            case "companion":
                return CompanionScreen::new;
            default:
                return null;
        }
    }

    private final CarScreen.Host host = new CarScreen.Host() {
        @Override
        public Context context() {
            return content.getContext();
        }

        @Override
        public void setContent(View v) {
            content.removeAllViews();
            content.addView(v, CarStyle.match());
        }

        @Override
        public int width() {
            return Math.round(contentWidth() / contentScale);
        }

        @Override
        public int height() {
            return Math.round(height / contentScale);
        }

        @Override
        public void post(Runnable r) {
            main.post(r);
        }

        @Override
        public void setFullscreen(boolean on) {
            setCompact(on);
        }

        @Override
        public void setImmersive(boolean on) {
            applyImmersive(on);
        }
    };

    private void showBattery(Intent i) {
        if (battery == null || i == null) return;
        int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL;
        if (level >= 0) {
            int pct = level * 100 / Math.max(1, scale);
            if (pct != phoneLevel || charging != phoneCharging) {
                phoneLevel = pct;
                phoneCharging = charging;
                if (railSoc != null) railSoc.setContentDescription(Str.get(R.string.hql_phone_battery, pct));
                if (railInfo != null && railInfo.getVisibility() == View.VISIBLE) renderRailInfo();
                if (renderPanelBattery()) fitPanelButtons(false, layoutPanelW());
            }
        }
    }
}
