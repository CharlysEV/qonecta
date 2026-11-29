package com.headqlink.link;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Lo que se lee de la pantalla de Google Maps en Android Auto (MapsReader), por líneas con su recuadro en píxeles.
 * <ul>
 * <li>Navegando, abajo a la izquierda está el recuadro del tiempo y los km («30 min» y debajo «36 km · 21:09»): se
 * toca para abrir la tarjeta del viaje.</li>
 * <li>La tarjeta del viaje lleva arriba el destino en dos o tres líneas («Calle Mayor, 1», «Centro», «28001 Madrid»),
 * luego lo fácil que es aparcar y la línea «30 min · 36 km».</li>
 * </ul>
 * Puro: se prueba en el PC con líneas inventadas.
 */
final class MapsCard {
    private MapsCard() {
    }

    /** Una línea de texto leída, con su recuadro (px de la imagen). */
    static final class Line {
        final String text;
        final int left;
        final int top;
        final int right;
        final int bottom;

        Line(String text, int left, int top, int right, int bottom) {
            this.text = text == null ? "" : text.trim();
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }

        int cx() {
            return (left + right) / 2;
        }

        int cy() {
            return (top + bottom) / 2;
        }

        int w() {
            return right - left;
        }

        int h() {
            return bottom - top;
        }
    }

    /**
     * Un tiempo: «30 min», «1 h 5 min», «2 h», «6 h y 8 min»; también sin espacios («6hy8min»), como a veces lo da el
     * lector de texto. Tras la «h», nada de letras salvo «y» o «e» (las de «6 h y 8 min» y «6 h e 8 min»).
     */
    static final Pattern TIME = Pattern.compile("(?i)\\d\\s*min|\\d\\s*h(?![\\p{L}&&[^ye]])");
    /** Una distancia: «36 km», «1,7 km», «850 m», «12 mi». */
    static final Pattern DIST = Pattern.compile("(?i)(^|[^\\p{L}\\d])\\d{1,4}([.,]\\d+)?\\s*(km|mi|m)\\b");
    /** Lo fácil que es aparcar y otras líneas de la tarjeta que no son el destino (en los idiomas de la app). */
    private static final Pattern NOT_ADDRESS = Pattern.compile("(?i)^(?:\\W{0,3}P\\W{0,3}\\s+)?(f[aá]cil|moderado|dif[ií]cil|easy|medium|moderate|"
            + "hard|difficult|facile|moderato|difficile|mod[eé]r[eé]|einfach|mittel|schwer|makkelijk|gemiddeld|moeilijk|"
            + "aparcamiento.*|parking.*|estacionamento.*|parcheggio.*|parken.*|parkeren.*)$");

    /**
     * Puro: el recuadro del tiempo y los km de la navegación (cerrado): la línea con un tiempo más baja de la mitad de
     * abajo de la imagen que tenga una distancia justo debajo (o en ella). null si no se ve (Maps sin navegar, otra
     * pantalla de AA).
     */
    static Line etaBox(List<Line> lines, int imageH) {
        Line best = null;
        for (Line l : lines) {
            if (!TIME.matcher(l.text).find() || l.cy() < imageH * 0.5) continue;
            boolean dist = DIST.matcher(l.text).find();
            if (!dist) {
                for (Line d : lines) {
                    if (d == l || !DIST.matcher(d.text).find()) continue;
                    int gap = d.top - l.bottom;
                    boolean below = gap >= -l.h() / 2 && gap <= l.h() * 1.5;
                    boolean aligned = Math.abs(d.left - l.left) <= Math.max(40, l.w()) || Math.abs(d.cx() - l.cx()) <= l.w();
                    if (below && aligned) {
                        dist = true;
                        break;
                    }
                }
            }
            if (dist && (best == null || l.cy() > best.cy())) best = l;
        }
        return best;
    }

    /** Una distancia con su unidad: «80 km», «1,7 km», «850 m», «12 mi» (no «51 min»). */
    private static final Pattern DIST_ANY = Pattern.compile("(?i)(?<![\\p{L}\\d])(\\d{1,4}(?:[.,]\\d+)?)\\s*(km|mi|m)\\b");

    /** Puro: los km del recuadro de navegación («51 min · 80 km · 1:46» o en dos líneas), o NaN. */
    static double boxKm(List<Line> lines, Line eta) {
        Line km = kmLine(lines, eta);
        if (km == null) return Double.NaN;
        java.util.regex.Matcher m = DIST_ANY.matcher(km.text);
        if (!m.find()) return Double.NaN;
        double v = Double.parseDouble(m.group(1).replace(',', '.'));
        String u = m.group(2).toLowerCase(java.util.Locale.ROOT);
        return u.equals("km") ? v : u.equals("mi") ? v * 1.609344 : v / 1000;
    }

    /** Puro: la línea de los km del recuadro (la misma que eta si van juntos, o la de justo debajo). */
    static Line kmLine(List<Line> lines, Line eta) {
        if (eta == null) return null;
        if (DIST.matcher(eta.text).find()) return eta;
        Line best = null;
        for (Line d : lines) {
            if (d == eta || !DIST.matcher(d.text).find()) continue;
            int gap = d.top - eta.bottom;
            if (gap < -eta.h() / 2 || gap > eta.h() * 1.5) continue;
            if (best == null || d.top < best.top) best = d;
        }
        return best;
    }

    /**
     * Puro: dónde tocar el icono de la ruta (el último de la fila de botones del recuadro de navegación: abre la tarjeta
     * con el destino). En argb (w × h, de arriba abajo) se mira la franja de debajo de la línea de los km: el fondo del
     * recuadro es el color que más se repite justo ahí; los iconos, lo que contrasta con él (de día, negro sobre blanco;
     * de noche, claro sobre oscuro); el recuadro acaba donde deja de verse su fondo (empieza el mapa). Del último grupo
     * de columnas con icono, su centro. null si no se ve. Solo con los cuatro botones (X, alternativas, añadir parada y
     * ruta): con menos, el recuadro aún se está montando (Maps recién cambiada de ruta) y el último que se ve puede ser
     * «alternativas», que deja la navegación a medias (16-10, coche virtual).
     */
    static int[] routeIcon(int[] argb, int w, int h, Line eta, Line km) {
        List<int[]> icons = rowIcons(argb, w, h, eta, km);
        return icons.size() == ROW_MAX ? icons.get(ROW_MAX - 1) : null;
    }

    /** Puro: dónde tocar la X del recuadro de navegación (el primer icono de la fila: termina la navegación), o null. */
    static int[] cancelIcon(int[] argb, int w, int h, Line eta, Line km) {
        List<int[]> icons = rowIcons(argb, w, h, eta, km);
        return icons.size() < 2 ? null : icons.get(0);
    }

    /** Puro: los centros de los iconos de la fila de botones del recuadro, de izquierda a derecha (ver routeIcon). */
    static List<int[]> rowIcons(int[] argb, int w, int h, Line eta, Line km) {
        RowScan r = scanRow(argb, w, h, eta, km);
        List<int[]> out = new ArrayList<>();
        if (r == null) return out;
        for (int[] g : r.groups) out.add(new int[]{g[2], g[3]});
        return rowRhythm(out, r.lh);
    }

    /** Lo visto en la fila de botones: cada grupo de columnas con icono {desde, hasta, centro x, centro y} y el fondo. */
    private static final class RowScan {
        final List<int[]> groups = new ArrayList<>();
        int lh;
        int y0;
        int y1;
        int bg;
        int bgL;
    }

    private static RowScan scanRow(int[] argb, int w, int h, Line eta, Line km) {
        RowScan out = new RowScan();
        if (argb == null || eta == null || km == null || argb.length < w * h) return null;
        int lh = Math.max(8, Math.max(eta.h(), km.h()));
        // La franja de los botones, sin llegar al borde de abajo del recuadro (debajo ya es mapa, con sus calles).
        int y0 = Math.min(h - 1, km.bottom + lh * 4 / 10);
        int y1 = Math.min(h - 1, km.bottom + lh * 19 / 10);
        int x0 = Math.max(0, eta.left - lh);
        int x1 = Math.min(w - 1, eta.left + lh * 18);
        if (y1 - y0 < lh || x1 - x0 < lh * 4) return null;
        out.lh = lh;
        out.y0 = y0;
        out.y1 = y1;
        // Fondo: el color (cuantizado) más repetido en la franja, en buena parte del recuadro. Solo al principio no: de
        // noche la X lleva su propio fondo gris, que se tomaba por el del recuadro; el recuadro «acababa» tras la X y solo
        // se veía ese botón (16-10: se pulsaba la X, o con los cuatro botones exigidos no se pulsaba nada).
        java.util.Map<Integer, Integer> hist = new java.util.HashMap<>();
        for (int y = y0; y <= y1; y += 2) {
            for (int x = Math.max(0, eta.left); x <= Math.min(x1, eta.left + lh * 10); x += 2) {
                int q = argb[y * w + x] & 0xF0F0F0;
                hist.merge(q, 1, Integer::sum);
            }
        }
        int bg = 0;
        int bgN = -1;
        for (java.util.Map.Entry<Integer, Integer> e : hist.entrySet()) {
            if (e.getValue() > bgN) {
                bgN = e.getValue();
                bg = e.getKey() | 0x080808;
            }
        }
        int bgL = luma(bg);
        out.bg = bg;
        out.bgL = bgL;
        // Por columnas: cuántos píxeles de icono y cuántos del fondo.
        int bands = y1 - y0 + 1;
        int panelEnd = x1;
        int notBgRun = 0;
        boolean[] icon = new boolean[x1 + 1];
        for (int x = x0; x <= x1; x++) {
            int ic = 0;
            int bgc = 0;
            for (int y = y0; y <= y1; y++) {
                int c = argb[y * w + x];
                // El fondo, con poca tolerancia: de día el recuadro es blanco y el mapa beis claro (con 28 se confundían y
                // se tomaban por iconos la ruta y el coche del mapa: 16/10, tema claro).
                if (near(c, bg, 12)) bgc++;
                else if (Math.abs(luma(c) - bgL) > 90) ic++;
            }
            icon[x] = ic >= 2;
            // El recuadro acaba donde el fondo deja de ser mayoría durante un buen trecho (ya es mapa).
            if (x > eta.left + lh * 3 && bgc < bands * 0.45) {
                if (++notBgRun >= lh) {
                    panelEnd = x - notBgRun;
                    break;
                }
            } else {
                notBgRun = 0;
            }
        }
        // Grupos de columnas con icono hasta el borde del recuadro (los huecos de menos de lh/3 son del mismo icono).
        int start = -1;
        int last = -1;
        for (int x = x0; x <= panelEnd + 1; x++) {
            boolean on = x <= panelEnd && icon[x];
            if (on) {
                if (start < 0) start = x;
                last = x;
            } else if (start >= 0 && (x > panelEnd || x - last > lh / 3)) {
                int[] c = iconCenter(argb, w, y0, y1, start, last, bg, bgL);
                if (last - start >= lh / 3 && c != null) out.groups.add(new int[]{start, last, c[0], c[1]});
                start = -1;
            }
        }
        return out;
    }

    /**
     * Puro: los botones del recuadro van en fila, a la misma altura y con la misma separación (X, alternativas, añadir
     * parada y ruta): se quedan los que siguen ese ritmo, como mucho ROW_MAX. Así no cuenta lo del mapa de al lado cuando
     * su color se parece al del recuadro (de día, el mapa casi blanco y un globo con el nombre de una calle: 16/10).
     */
    static List<int[]> rowRhythm(List<int[]> icons, int lh) {
        List<int[]> out = new ArrayList<>();
        for (int[] c : icons) {
            if (out.size() >= ROW_MAX) break;
            if (!out.isEmpty() && Math.abs(c[1] - out.get(0)[1]) > lh) break;
            if (out.size() >= 2) {
                int gap = out.get(1)[0] - out.get(0)[0];
                int gi = c[0] - out.get(out.size() - 1)[0];
                if (Math.abs(gi - gap) > gap * 0.35) break;
            }
            out.add(c);
        }
        return out;
    }

    /** Botones de la fila del recuadro de navegación de Maps. */
    static final int ROW_MAX = 4;

    // ------------------------------------------------------------------ el icono de la ruta por su forma

    /** Lado de la rejilla en la que se compara la forma de un icono. */
    static final int GRID = 16;

    /** Un icono de la fila: dónde tocarlo y su forma (GRID × GRID, cuánto de cada celda es icono, de 0 a 1). */
    static final class Icon {
        final int cx;
        final int cy;
        final float[] shape;

        Icon(int cx, int cy, float[] shape) {
            this.cx = cx;
            this.cy = cy;
            this.shape = shape;
        }
    }

    /**
     * Puro: los iconos de la fila de botones con su forma, de izquierda a derecha: todos los del recuadro, sin el tope de
     * ROW_MAX ni el ritmo (Maps ya ha sacado un quinto, «…», y puede mover o cambiar los demás).
     */
    static List<Icon> rowShapes(int[] argb, int w, int h, Line eta, Line km) {
        List<Icon> out = new ArrayList<>();
        RowScan r = scanRow(argb, w, h, eta, km);
        if (r == null) return out;
        for (int[] g : r.groups) {
            float[] sh = shapeOf(argb, w, h, g[0], g[1], g[3], r.lh, r.bg, r.bgL);
            if (sh != null) out.add(new Icon(g[2], g[3], sh));
        }
        return out;
    }

    /**
     * Puro: la forma de un icono (columnas xs–xe, centro vertical cy): sus píxeles (los que contrastan con el fondo del
     * recuadro) recortados a su caja, en un cuadrado centrado y llevados a GRID × GRID. Igual de día (oscuro sobre claro)
     * que de noche, y a cualquier tamaño (pantalla del coche, partida, otra resolución). null si no hay icono.
     */
    static float[] shapeOf(int[] argb, int w, int h, int xs, int xe, int cy, int lh, int bg, int bgL) {
        xs = Math.max(0, xs);
        xe = Math.min(w - 1, xe);
        int yLo = Math.max(0, cy - lh * 6 / 5);
        int yHi = Math.min(h - 1, cy + lh * 6 / 5);
        if (xe < xs || cy < yLo || cy > yHi) return null;
        int[] rows = new int[yHi - yLo + 1];
        for (int y = yLo; y <= yHi; y++) {
            for (int x = xs; x <= xe; x++) if (iconPixel(argb[y * w + x], bg, bgL)) rows[y - yLo]++;
        }
        // Las filas del icono: desde el centro hacia arriba y hacia abajo, con huecos de hasta lh/4 (el punto del icono de
        // la ruta va suelto).
        int maxGap = Math.max(1, lh / 4);
        int c = cy - yLo;
        int top = -1;
        int bot = -1;
        for (int d = 0; d <= maxGap && top < 0; d++) {
            if (c - d >= 0 && rows[c - d] > 0) top = bot = c - d;
            else if (c + d < rows.length && rows[c + d] > 0) top = bot = c + d;
        }
        if (top < 0) return null;
        for (int y = top - 1, gap = 0; y >= 0 && gap <= maxGap; y--) {
            if (rows[y] > 0) {
                top = y;
                gap = 0;
            } else {
                gap++;
            }
        }
        for (int y = bot + 1, gap = 0; y < rows.length && gap <= maxGap; y++) {
            if (rows[y] > 0) {
                bot = y;
                gap = 0;
            } else {
                gap++;
            }
        }
        top += yLo;
        bot += yLo;
        int left = Integer.MAX_VALUE;
        int right = -1;
        int n = 0;
        for (int y = top; y <= bot; y++) {
            for (int x = xs; x <= xe; x++) {
                if (iconPixel(argb[y * w + x], bg, bgL)) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    n++;
                }
            }
        }
        if (n < 4 || right < left) return null;
        int bw = right - left + 1;
        int bh = bot - top + 1;
        int side = Math.max(bw, bh);
        int sx = left - (side - bw) / 2;
        int sy = top - (side - bh) / 2;
        float[] out = new float[GRID * GRID];
        for (int gy = 0; gy < GRID; gy++) {
            int py0 = sy + gy * side / GRID;
            int py1 = Math.max(py0 + 1, sy + (gy + 1) * side / GRID);
            for (int gx = 0; gx < GRID; gx++) {
                int px0 = sx + gx * side / GRID;
                int px1 = Math.max(px0 + 1, sx + (gx + 1) * side / GRID);
                int on = 0;
                int all = 0;
                for (int y = py0; y < py1; y++) {
                    for (int x = px0; x < px1; x++) {
                        all++;
                        if (y >= top && y <= bot && x >= left && x <= right && iconPixel(argb[y * w + x], bg, bgL)) on++;
                    }
                }
                out[gy * GRID + gx] = all == 0 ? 0 : on / (float) all;
            }
        }
        return out;
    }

    private static boolean iconPixel(int c, int bg, int bgL) {
        return !near(c, bg, 28) && Math.abs(luma(c) - bgL) > 90;
    }

    /** Puro: cuánto se parecen dos formas (0 a 1): coseno de las dos, suavizadas una celda (tolera que se muevan un poco). */
    static double similarity(float[] a, float[] b) {
        float[] sa = blur(a);
        float[] sb = blur(b);
        double ab = 0;
        double aa = 0;
        double bb = 0;
        for (int i = 0; i < sa.length; i++) {
            ab += sa[i] * sb[i];
            aa += sa[i] * sa[i];
            bb += sb[i] * sb[i];
        }
        return aa == 0 || bb == 0 ? 0 : ab / Math.sqrt(aa * bb);
    }

    private static float[] blur(float[] a) {
        float[] o = new float[a.length];
        for (int y = 0; y < GRID; y++) {
            for (int x = 0; x < GRID; x++) {
                float s = 0;
                int k = 0;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int yy = y + dy;
                        int xx = x + dx;
                        if (yy < 0 || xx < 0 || yy >= GRID || xx >= GRID) continue;
                        s += a[yy * GRID + xx] * (dx == 0 && dy == 0 ? 2 : 1);
                        k += dx == 0 && dy == 0 ? 2 : 1;
                    }
                }
                o[y * GRID + x] = s / k;
            }
        }
        return o;
    }

    /**
     * Las formas de los botones del recuadro de navegación, sacadas de capturas de Maps en Android Auto (18-10): de noche
     * en el coche virtual, la de un C10 con pantalla partida y cinco botones (con «…») y la de un vídeo de esa pantalla
     * (borrosa y pequeña). De día salen iguales (se mira el contraste, no el color). Solo la forma (16 × 16), sin nada del
     * mapa.
     */
    private static final String[][] SHAPES = {
            {"route", "0055000000000000/05ff703500000000/0affa3fffa000000/05ff7055af700000/003300000fa00000/000000005f800000/"
                    + "003afffffd200000/03ffa75552035500/0dd2000000afffd2/8f50000005fffff8/df0000000afc07ff/8f20000008fc27ff/"
                    + "5f70000003fffff8/0af7000000affff2/00affcaaa22dff50/0005aaaaa5028300"},
            {"route", "008f000000000000/08ff804884000000/08ff80bfff400000/00b800000bb00000/000000000bf00000/00048888ff800000/"
                    + "008ffffff8000000/08fb40000008ff80/0ff00000008ffff8/8f80000000bfffff/ff80000000ffb8ff/ff80000000fffbff/"
                    + "0fb0000000bfffff/08fb4000004ffff4/008ffffff804ff40/0000888880000400"},
            {"route", "00f0000000000000/00f0000000000000/ffff00ff00000000/ffff00ffff000000/00f00000ff000000/00000000ff000000/"
                    + "000fffffff000000/ffff00000000f000/fff0000000fffff0/fff0000000fffff0/ff000000fffffff0/ff000000ffff0ff0/"
                    + "ff00000000fffff0/fff0000000fffff0/00ffffff000fff00/0000ffff00000000"},
            {"x", "4b000000000004b0/ffb0000000004ff8/bffb00000008ffb0/0bffb000004ffb00/00bffb0008fff400/000bffb4bfff0000/"
                    + "0000bffffff00000/00000bffff400000/000008ffff000000/00004fffffb00000/0004fff4bffb0000/008fff400bffb000/"
                    + "04fff40000bffb00/4fff4000000bffb0/fff400000000bff8/4f40000000000bb0"},
            {"fork", "000b80000003f300/00aff500002dfd20/0affff8003dfffd2/8fdffff50ffdfffa/0a0fa580085af582/00000000000df000/"
                    + "0000d500003fb000/0000dd0000af5000/000058032df80000/000000bfdfd00000/0000008ffd200000/0000000df0000000/"
                    + "0000000af0000000/0000000af0000000/0000000af0000000/00000008d0000000"},
            {"plus", "000005ffff500000/0003cfdaadfd3000/005fc300003cf500/05f7000000007f50/0da0000750000ad0/8f20000a800002f5/"
                    + "fa00000a800000aa/fa00aaaffaaa00aa/fa00ffffffff00aa/fa00000cd00000aa/ad00000a800000d7/3f50000a800005f2/"
                    + "08d2000330002d80/00ad50000005da00/000afc7557cfa000/00003adffda30000"},
            {"dots", "0000000000000000/0000000000000000/0000000000000000/0000000000000000/0000000000000000/0000000000000000/"
                    + "0880000884000484/ffff008fff000fff/ffff008fff000fff/8fff004ffb000ffb/0000000000000000/0000000000000000/"
                    + "0000000000000000/0000000000000000/0000000000000000/0000000000000000"},
    };
    private static float[][] shapes;

    /** Lo que se exige para tomar un icono por el de la ruta: parecido mínimo y ventaja sobre el botón más parecido que no lo es. */
    static final double ROUTE_MIN = 0.82;
    static final double ROUTE_MARGIN = 0.12;

    private static synchronized float[][] knownShapes() {
        if (shapes == null) {
            float[][] s = new float[SHAPES.length][];
            for (int i = 0; i < SHAPES.length; i++) s[i] = shapeFrom(SHAPES[i][1]);
            shapes = s;
        }
        return shapes;
    }

    /** Puro: {parecido con la ruta, parecido con el botón más parecido que no es la ruta}. */
    static double[] routeScore(float[] shape) {
        float[][] k = knownShapes();
        double route = 0;
        double other = 0;
        for (int i = 0; i < k.length; i++) {
            double s = similarity(shape, k[i]);
            if ("route".equals(SHAPES[i][0])) route = Math.max(route, s);
            else other = Math.max(other, s);
        }
        return new double[]{route, other};
    }

    /** Puro: ¿es el icono de la ruta? (por su forma: ROUTE_MIN y ROUTE_MARGIN). */
    static boolean isRoute(float[] shape) {
        double[] s = routeScore(shape);
        return s[0] >= ROUTE_MIN && s[0] - s[1] >= ROUTE_MARGIN;
    }

    /**
     * Puro: dónde tocar el icono de la ruta, por su forma (el camino con el globo del destino), esté donde esté en la fila
     * y haya los botones que haya; si ninguno se parece lo bastante, null.
     */
    static int[] routeIconByShape(int[] argb, int w, int h, Line eta, Line km) {
        Icon best = null;
        double bestScore = 0;
        for (Icon ic : rowShapes(argb, w, h, eta, km)) {
            double[] s = routeScore(ic.shape);
            if (s[0] >= ROUTE_MIN && s[0] - s[1] >= ROUTE_MARGIN && s[0] > bestScore) {
                best = ic;
                bestScore = s[0];
            }
        }
        return best == null ? null : new int[]{best.cx, best.cy};
    }

    /**
     * Puro: dónde tocar para abrir la tarjeta del destino, de la más fiable a la menos: por la forma del icono y, si no se
     * reconoce, el cuarto de la fila (si es otro sitio). Vacía si no hay nada que tocar.
     */
    static List<int[]> routeCandidates(int[] argb, int w, int h, Line eta, Line km) {
        List<int[]> out = new ArrayList<>();
        int[] byShape = routeIconByShape(argb, w, h, eta, km);
        if (byShape != null) out.add(byShape);
        int[] byPlace = routeIcon(argb, w, h, eta, km);
        if (byPlace != null && (byShape == null || Math.abs(byPlace[0] - byShape[0]) > Math.max(6, eta.h() / 2))) out.add(byPlace);
        return out;
    }

    /** Puro: una forma en texto (GRID filas de GRID cifras hexadecimales, 0 vacío y f lleno), para guardarla. */
    static String shapeText(float[] shape) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < shape.length; i++) {
            b.append(Character.forDigit(Math.round(shape[i] * 15), 16));
            if (i % GRID == GRID - 1 && i < shape.length - 1) b.append('/');
        }
        return b.toString();
    }

    static float[] shapeFrom(String text) {
        String t = text.replace("/", "");
        float[] out = new float[GRID * GRID];
        for (int i = 0; i < out.length && i < t.length(); i++) out[i] = Character.digit(t.charAt(i), 16) / 15f;
        return out;
    }

    /** El centro de un icono: en horizontal, el de sus columnas; en vertical, la media de sus filas con píxeles de icono. */
    private static int[] iconCenter(int[] argb, int w, int y0, int y1, int start, int end, int bg, int bgL) {
        long sy = 0;
        int n = 0;
        for (int y = y0; y <= y1; y++) {
            for (int x = start; x <= end; x++) {
                int c = argb[y * w + x];
                if (!near(c, bg, 28) && Math.abs(luma(c) - bgL) > 90) {
                    sy += y;
                    n++;
                }
            }
        }
        if (n < 4) return null;
        return new int[]{(start + end) / 2, (int) (sy / n)};
    }

    static int luma(int c) {
        return (((c >> 16) & 0xFF) * 299 + ((c >> 8) & 0xFF) * 587 + (c & 0xFF) * 114) / 1000;
    }

    private static boolean near(int a, int b, int tol) {
        return Math.abs(((a >> 16) & 0xFF) - ((b >> 16) & 0xFF)) <= tol && Math.abs(((a >> 8) & 0xFF) - ((b >> 8) & 0xFF)) <= tol
                && Math.abs((a & 0xFF) - (b & 0xFF)) <= tol;
    }

    /**
     * Puro: la línea «30 min · 36 km» de la tarjeta abierta (tiempo y distancia juntos), la más alta si hay varias.
     * null si la tarjeta no está abierta.
     */
    static Line cardEta(List<Line> lines) {
        Line best = null;
        for (Line l : lines) {
            if (!TIME.matcher(l.text).find() || !DIST.matcher(l.text).find()) continue;
            if (best == null || l.top < best.top) best = l;
        }
        return best;
    }

    /**
     * Puro: ¿es una línea de la tarjeta abierta (y no un nombre del mapa de al lado)? Su centro, dentro de la franja de la
     * línea «min · km» (1,3 veces su ancho a cada lado, más una altura de línea). Antes la línea entera tenía que caber en
     * la franja sin margen: con un trayecto corto («3 min · 1,0 km», estrecha) el texto de la tarjeta, alineado a la
     * izquierda, empezaba justo en su borde y se quedaba fuera entero (20-10: «destino no leído» con la tarjeta abierta).
     * Los nombres del mapa empiezan a la derecha de la tarjeta: su centro queda fuera.
     */
    static boolean inCard(Line l, Line eta) {
        int half = Math.round(eta.w() * 1.3f) + eta.h();
        return Math.abs(l.cx() - eta.cx()) <= half;
    }

    /**
     * Puro: el destino escrito en la tarjeta abierta, en una línea («Calle Mayor, 1, Centro, 28001 Madrid»), o null. Las
     * líneas por encima de «min · km», dentro del ancho de la tarjeta (los nombres del mapa a su lado, fuera), de arriba
     * abajo, hasta la de aparcar; como mucho tres.
     */
    static String address(List<Line> lines) {
        Line eta = cardEta(lines);
        if (eta == null) return null;
        List<Line> above = new ArrayList<>();
        for (Line l : lines) {
            if (l == eta || l.bottom > eta.top + 2) continue;
            if (!inCard(l, eta)) continue;
            if (l.text.isEmpty() || TIME.matcher(l.text).find()) continue;
            above.add(l);
        }
        Collections.sort(above, (a, b) -> Integer.compare(a.top, b.top));
        List<String> parts = new ArrayList<>();
        for (Line l : above) {
            // Hasta lo de aparcar o la valoración, el horario o el precio (18-10: «Aeropuerto de Málaga…, 4,1 *(34k+)»).
            if (NOT_ADDRESS.matcher(l.text).matches() || NOT_PLACE.matcher(l.text).find()) break;
            if (l.text.length() < 2) continue;
            parts.add(l.text);
            if (parts.size() == 3) break;
        }
        if (parts.isEmpty()) return null;
        // Un nombre partido en dos líneas tras un guion («Aeropuerto de Málaga -» / «Costa del Sol») va seguido.
        StringBuilder b = new StringBuilder();
        for (String t : parts) {
            if (b.length() > 0) b.append(b.toString().matches("(?s).*[-–]\\s*$") ? " " : ", ");
            b.append(t.trim());
        }
        String a = b.toString();
        // Un destino de verdad tiene letras (no solo «P» o un número suelto).
        return a.matches("(?s).*\\p{L}{3}.*") ? a : null;
    }

    /**
     * Un código postal seguido de la ciudad: «28001 Madrid», «08011 Barcelona», «1000-001 Lisboa», «1012 AB Amsterdam».
     */
    static final Pattern POSTCODE = Pattern.compile("(?<![\\d-])(\\d{5}|\\d{4}-\\d{3}|\\d{4}(\\s?[A-Z]{2})?)\\s+(\\p{L}[\\p{L} .'-]*)");
    /** Una línea que no es el nombre ni la calle: valoración, precio, horario, teléfono, características. */
    private static final Pattern NOT_PLACE = Pattern.compile("(?i)(★|\\(\\d|^\\d+[.,]\\d\\b|€|\\babiert|\\babre\\b|\\bcierra|\\bhoras?\\b|"
            + "\\bopen|\\bclosed?\\b|\\baperto|\\bchiuso|\\bouvert|\\bferm[eé]|\\bgeöffnet|\\bgeschlossen|\\bgeopend|"
            + "\\bgesloten|\\baberto|\\bfechado|^[+\\d][\\d ]{6,}$|caracter[ií]sticas|features)");

    /**
     * Puro: lo que se busca para situar el destino de la tarjeta abierta, del más fiable al menos: la calle con su
     * código postal («Calle Ancha, 148, 28001 Madrid»), el nombre del sitio con la ciudad («Punto de carga Iberdrola,
     * Madrid») y, si no hay código postal, las primeras líneas (address). Sin repetir; vacía si la tarjeta no está abierta.
     */
    static List<String> addressQueries(List<Line> lines) {
        List<String> out = new ArrayList<>();
        Line eta = cardEta(lines);
        if (eta == null) return out;
        List<Line> above = new ArrayList<>();
        for (Line l : lines) {
            if (l == eta || l.bottom > eta.top + 2) continue;
            if (!inCard(l, eta)) continue;
            if (l.text.length() < 2 || TIME.matcher(l.text).find()) continue;
            above.add(l);
        }
        Collections.sort(above, (a, b) -> Integer.compare(a.top, b.top));
        int pc = -1;
        for (int i = 0; i < above.size() && pc < 0; i++) if (POSTCODE.matcher(above.get(i).text).find()) pc = i;
        if (pc >= 0) {
            String postcode = above.get(pc).text;
            java.util.regex.Matcher m = POSTCODE.matcher(postcode);
            String city = m.find() ? m.group(3).trim() : "";
            // La calle: la línea más cercana por encima del código postal con un número (el portal) y que no sea la
            // valoración ni el horario; lo de en medio («Centro», «Eixample») es el barrio.
            int street = -1;
            for (int i = pc - 1; i >= Math.max(0, pc - 3) && street < 0; i--) {
                String t = above.get(i).text;
                if (t.matches(".*\\d.*") && !NOT_PLACE.matcher(t).find()) street = i;
            }
            if (street >= 0) out.add(above.get(street).text + ", " + postcode);
            // El nombre: las líneas de arriba hasta la valoración, el horario o la calle (como mucho dos).
            String name = nameLines(above, street >= 0 ? street : pc, false);
            if (name != null && !city.isEmpty()) out.add(name + ", " + city);
            if (street < 0) out.add(postcode);
        }
        String first = address(lines);
        if (first != null && !out.contains(first)) out.add(first);
        return out;
    }

    /**
     * Las líneas del nombre del sitio, de arriba abajo hasta la valoración, el horario o la línea last (la calle o el
     * código postal), como mucho dos, o null. forLabel: para enseñarlo, sin la segunda línea si viene cortada («Bar en …»,
     * su tipo) y sin el «|» que a veces lee el OCR.
     */
    private static String nameLines(List<Line> above, int last, boolean forLabel) {
        StringBuilder name = new StringBuilder();
        for (int i = 0, n = 0; i < last && n < 2; i++) {
            String raw = above.get(i).text;
            if (NOT_PLACE.matcher(raw).find()) break;
            if (forLabel && n == 1 && raw.matches(".*(…|\\.{3})\\s*$")) break;
            String t = raw.replaceAll("[|…]+|\\.{3}", " ").trim();
            if (t.isEmpty()) continue;
            if (name.length() > 0) name.append(' ');
            name.append(t);
            n++;
        }
        String out = name.toString().replaceAll("\\s+", " ").trim();
        return out.length() > 2 ? out : null;
    }

    /**
     * Puro: cómo llamar al destino de la tarjeta abierta: el nombre del sitio («Almacenes Sol Gran Vía», «Punto de
     * carga Iberdrola») o, si es una dirección sin más, la calle con su código postal; null si no se lee. El buscador
     * de direcciones solo sitúa el punto: su nombre puede ser el número del portal («7-9»).
     */
    static String placeLabel(List<Line> lines) {
        Line eta = cardEta(lines);
        if (eta == null) return null;
        List<Line> above = new ArrayList<>();
        for (Line l : lines) {
            if (l == eta || l.bottom > eta.top + 2) continue;
            if (!inCard(l, eta)) continue;
            if (l.text.length() < 2 || TIME.matcher(l.text).find()) continue;
            above.add(l);
        }
        Collections.sort(above, (a, b) -> Integer.compare(a.top, b.top));
        int pc = -1;
        for (int i = 0; i < above.size() && pc < 0; i++) if (POSTCODE.matcher(above.get(i).text).find()) pc = i;
        if (pc < 0) return address(lines);
        int street = -1;
        for (int i = pc - 1; i >= Math.max(0, pc - 3) && street < 0; i--) {
            String t = above.get(i).text;
            if (t.matches(".*\\d.*") && !NOT_PLACE.matcher(t).find()) street = i;
        }
        String name = nameLines(above, street >= 0 ? street : pc, true);
        if (name != null) return name;
        return street >= 0 ? above.get(street).text + ", " + above.get(pc).text : above.get(pc).text;
    }

    /**
     * Puro: ¿AA tiene la pantalla partida (Maps y otra app al lado)? Entre las dos hay una franja vertical del fondo de
     * AA (negro de noche, claro de día), de arriba abajo, entre el 40 % y el 95 % del ancho; con una app a pantalla
     * completa no la hay.
     */
    static boolean splitScreen(int[] argb, int w, int h) {
        return splitGapX(argb, w, h) >= 0;
    }

    /**
     * Puro: el centro x de la franja de la pantalla partida (splitScreen), o -1. La franja tiene que acabar antes del 95 %
     * del ancho, con la otra app a su derecha: una banda del fondo que llega al final (la imagen de AA más estrecha que su
     * zona, como en el coche virtual) no es la pantalla partida (16-10: se pulsaba el icono de Maps con Maps ya a
     * pantalla completa, y así se partía). Y tiene que empezar después del 40 %, con contenido a su izquierda: la que ya
     * viene de antes es un panel de Maps. Y es del color de la barra de apps de AA (su fondo): el mapa de día, beis y
     * liso, también hacía columnas «del fondo» (16-10: «franja al 41 %» con Maps a pantalla completa). Sin barra lisa a
     * la izquierda no se sabe: se da por completa (-1).
     */
    static int splitGapX(int[] argb, int w, int h) {
        int y0 = Math.round(h * 0.04f);
        int y1 = Math.round(h * 0.96f);
        int rows = 0;
        for (int y = y0; y < y1; y += 3) rows++;
        int minRun = Math.max(4, w / 400);
        int maxRun = Math.max(minRun, w / 20);
        // El fondo de AA: el de su barra de apps, en su borde izquierdo (los iconos van más adentro).
        int rx = Math.max(1, Math.round(w * 0.008f));
        int rail = luma(argb[y0 * w + rx]);
        int railOk = 0;
        for (int y = y0; y < y1; y += 3) if (Math.abs(luma(argb[y * w + rx]) - rail) <= 12) railOk++;
        if (railOk < rows * 0.9) return -1;
        int run = 0;
        int x0 = Math.round(w * 0.40f);
        for (int x = x0; x < Math.round(w * 0.95f); x++) {
            int ok = 0;
            for (int y = y0; y < y1; y += 3) {
                if (Math.abs(luma(argb[y * w + x]) - rail) <= 12) ok++;
            }
            if (ok >= rows * 0.95) {
                run++;
            } else {
                if (run >= minRun && run <= maxRun && x - run > x0) return x - (run + 1) / 2;
                run = 0;
            }
        }
        return -1;
    }

    /** Los cuatro colores del icono de Google Maps (rojo, amarillo, verde, azul de Google). */
    private static final int[][] GOOGLE = {{234, 67, 53}, {251, 188, 4}, {52, 168, 83}, {66, 133, 244}};

    private static int googleColor(int c) {
        int r = (c >> 16) & 0xFF;
        int g = (c >> 8) & 0xFF;
        int b = c & 0xFF;
        for (int i = 0; i < GOOGLE.length; i++) {
            int[] t = GOOGLE[i];
            if (Math.abs(r - t[0]) < 60 && Math.abs(g - t[1]) < 60 && Math.abs(b - t[2]) < 60) return i;
        }
        return -1;
    }

    /**
     * Puro: el centro {x, y} del icono de Google Maps en la barra de apps de AA (a la izquierda), o null: el hueco del
     * tamaño de un icono, en el primer cuarto de la imagen, con los cuatro colores de Google juntos (la brújula de Maps
     * es roja y su botón de avisos amarillo, pero solos; Spotify y Teléfono, verdes).
     */
    static int[] mapsIcon(int[] argb, int w, int h) {
        int lim = Math.round(w * 0.25f);
        int gw = (lim + 1) / 2;
        int gh = (h + 1) / 2;
        // Rejilla de 2 px: por cada color, la suma acumulada (imagen integral).
        int[][] sum = new int[4][(gw + 1) * (gh + 1)];
        for (int gy = 0; gy < gh; gy++) {
            for (int gx = 0; gx < gw; gx++) {
                int k = googleColor(argb[(gy * 2) * w + gx * 2]);
                for (int c = 0; c < 4; c++) {
                    int i = (gy + 1) * (gw + 1) + gx + 1;
                    sum[c][i] = (k == c ? 1 : 0) + sum[c][i - 1] + sum[c][i - (gw + 1)] - sum[c][i - (gw + 1) - 1];
                }
            }
        }
        int s = Math.max(4, Math.round(h * 0.07f) / 2);
        int step = Math.max(1, s / 4);
        int best = 0;
        int bx = -1;
        int by = -1;
        for (int gy = 0; gy + s <= gh; gy += step) {
            for (int gx = 0; gx + s <= gw; gx += step) {
                int m = Integer.MAX_VALUE;
                for (int c = 0; c < 4; c++) {
                    int a = gy * (gw + 1) + gx;
                    int b = (gy + s) * (gw + 1) + gx + s;
                    m = Math.min(m, sum[c][b] - sum[c][a + s] - sum[c][b - s] + sum[c][a]);
                }
                if (m > best) {
                    best = m;
                    bx = gx;
                    by = gy;
                }
            }
        }
        if (best < 3) return null;
        // El centro: la media de los píxeles de color de Google alrededor del hueco elegido.
        long sx = 0;
        long sy = 0;
        int n = 0;
        int x0 = Math.max(0, (bx - s / 2) * 2);
        int x1 = Math.min(lim, (bx + s + s / 2) * 2);
        int yA = Math.max(0, (by - s / 2) * 2);
        int yB = Math.min(h, (by + s + s / 2) * 2);
        for (int y = yA; y < yB; y += 2) {
            for (int x = x0; x < x1; x += 2) {
                if (googleColor(argb[y * w + x]) >= 0) {
                    sx += x;
                    sy += y;
                    n++;
                }
            }
        }
        return n == 0 ? null : new int[]{(int) (sx / n), (int) (sy / n)};
    }

    /** «Iniciar» de Maps en cada idioma de la app (en minúsculas). */
    private static final java.util.Set<String> START = new java.util.HashSet<>(java.util.Arrays.asList(
            "iniciar", "start", "avvia", "démarrer", "demarrer", "starten", "开始", "開始"));

    /**
     * Puro: el botón «Iniciar» de la ruta que Maps enseña antes de navegar (una línea de una o dos palabras, la última
     * «Iniciar»: el OCR a veces lee la flecha del icono como una letra), o null.
     */
    static Line startButton(List<Line> lines) {
        for (Line l : lines) {
            String t = l.text.trim().toLowerCase(java.util.Locale.ROOT);
            String[] w = t.split("\\s+");
            if (w.length <= 2 && START.contains(w[w.length - 1])) return l;
        }
        return null;
    }

    /**
     * Puro: el botón redondo de «Iniciar» de «Detalles de la ruta» cuando AA es estrecho (media pantalla): sin texto, un
     * círculo verde azulado con la flecha, a la izquierda del tiempo y los km de la ruta (16-10, pantalla partida: no se
     * veía «Iniciar» y Maps se quedaba esperando). Su centro {x, y}, o null. Verde azulado: g y b muy por encima de r (el
     * verde del mapa tiene poco azul; el azul del agua, el verde y el rojo parecidos).
     */
    static int[] startRound(int[] argb, int w, int h, List<Line> lines) {
        Line eta = etaBox(lines, h);
        Line km = kmLine(lines, eta);
        if (eta == null || km == null) return null;
        int lh = Math.max(8, eta.h());
        int x0 = Math.max(0, eta.left - 4 * lh);
        int x1 = Math.max(0, eta.left - 2);
        int y0 = Math.max(0, eta.top - lh);
        int y1 = Math.min(h, km.bottom + lh);
        long sx = 0;
        long sy = 0;
        int n = 0;
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int c = argb[y * w + x];
                int r = (c >> 16) & 0xFF;
                int g = (c >> 8) & 0xFF;
                int b = c & 0xFF;
                if (g > r + 50 && b > r + 50) {
                    sx += x;
                    sy += y;
                    n++;
                }
            }
        }
        if (n < lh * lh * 0.3) return null;
        int cx = (int) (sx / n);
        int cy = (int) (sy / n);
        if (cy < eta.top - lh / 2 || cy > km.bottom + lh / 2) return null;
        return new int[]{cx, cy};
    }

    /** «Salir de la navegación» de Maps en cada idioma de la app (en minúsculas). */
    private static final String[] EXIT_NAV = {
            "salir de la navegación", "salir de la navegacion", "exit navigation", "sair da navegação", "sair da navegacao",
            "esci dalla navigazione", "quitter la navigation", "navigation beenden", "navigatie afsluiten", "navigatie stoppen",
            "退出导航", "結束導航", "退出導航"};

    /**
     * Puro: el botón «Salir de la navegación» del menú que abre la X de Maps cuando su ruta lleva paradas (junto a
     * «Quitar parada»), o null.
     */
    static Line exitNavButton(List<Line> lines) {
        for (Line l : lines) {
            String t = l.text.trim().toLowerCase(java.util.Locale.ROOT);
            for (String e : EXIT_NAV) if (t.contains(e)) return l;
        }
        return null;
    }

    /** Lo leído de la tarjeta: las búsquedas (de la más fiable a la menos), cómo llamar al destino y los km si se vieron. */
    static final class Read {
        final List<String> queries;
        final String label;
        final double km;

        Read(List<String> queries, String label) {
            this(queries, label, Double.NaN);
        }

        Read(List<String> queries, String label, double km) {
            this.queries = queries;
            this.label = label;
            this.km = km;
        }
    }

    /** Puro: ¿sigue abierta la tarjeta? (para comprobar que se ha cerrado). */
    static boolean cardOpen(List<Line> lines) {
        return cardEta(lines) != null && address(lines) != null;
    }

    /** Para el log: cuántas líneas y si se ha visto cada cosa, sin el texto (lleva direcciones). */
    static String summary(List<Line> lines, Line eta) {
        return String.format(Locale.US, "%d líneas, recuadro %s", lines.size(), eta != null ? "sí" : "no");
    }
}
