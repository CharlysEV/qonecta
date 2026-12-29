package com.headqlink.link;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.util.function.IntConsumer;

/**
 * Dial redondo para el volumen extra (SoundBoost), en %: anillo de 270° con marcas, el arco lleno hasta el valor, una muesca en el 100 % y el
 * número en el centro. Se gira arrastrando por el anillo; tocar no cambia nada, para que un roce no dé un salto de
 * volumen. El mismo en la pantalla del coche y en el móvil: los colores y la unidad (px por punto) los pone quien lo crea.
 */
@SuppressLint("ViewConstructor")
final class SoundDial extends View {
    /** El mínimo queda abajo a la izquierda y se gira en el sentido del reloj hasta abajo a la derecha. */
    static final float START = 135f;
    static final float SWEEP = 270f;

    private final int accent;
    private final int warn;
    private final int track;
    private final int face;
    private final int text;
    private final int dim;
    private final float unit;
    private final String label;
    private final IntConsumer onChange;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arc = new RectF();
    private int value;
    private boolean dragging;
    private float lastDeg;
    /** Valor sin redondear mientras se arrastra: los pasos cortos del dedo se van sumando. */
    private float raw;

    SoundDial(Context c, String label, int value, float unit, int[] colors, IntConsumer onChange) {
        super(c);
        this.label = label;
        this.unit = unit;
        accent = colors[0];
        warn = colors[1];
        track = colors[2];
        face = colors[3];
        text = colors[4];
        dim = colors[5];
        this.onChange = onChange;
        this.value = SoundBoost.clamp(value);
        setContentDescription(label + " " + this.value + " %");
    }

    int value() {
        return value;
    }

    void setValue(int pct) {
        int v = SoundBoost.clamp(pct);
        if (v == value) return;
        value = v;
        setContentDescription(label + " " + v + " %");
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        onChange.accept(v);
        invalidate();
    }

    /** Puro: grados girados entre dos ángulos, por el camino corto (-180 a 180). */
    static float turned(float fromDeg, float toDeg) {
        float d = (toDeg - fromDeg) % 360f;
        if (d > 180f) d -= 360f;
        if (d < -180f) d += 360f;
        return d;
    }

    /** Puro: el valor al girar deg grados desde pct, sin salirse de los límites. */
    static float turn(float pct, float deg) {
        float v = pct + deg / SWEEP * (SoundBoost.MAX - SoundBoost.MIN);
        return Math.max(SoundBoost.MIN, Math.min(SoundBoost.MAX, v));
    }

    private static float angleOf(int pct) {
        return START + SWEEP * (pct - SoundBoost.MIN) / (float) (SoundBoost.MAX - SoundBoost.MIN);
    }

    private float radius() {
        return Math.min(getWidth(), getHeight()) / 2f - 4 * unit;
    }

    @Override
    protected void onDraw(Canvas cv) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float r = radius();
        float ring = r * 0.74f;
        float stroke = r * 0.11f;
        int lit = value > SoundBoost.WARN ? warn : accent;

        p.setStyle(Paint.Style.FILL);
        p.setColor(face);
        cv.drawCircle(cx, cy, r * 0.58f, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int v = SoundBoost.MIN; v <= SoundBoost.MAX; v += 10) {
            boolean major = v % 50 == 0;
            p.setColor(v <= value ? lit : dim);
            p.setAlpha(v <= value ? 220 : 110);
            p.setStrokeWidth((major ? 2.6f : 1.4f) * unit);
            ray(cv, cx, cy, angleOf(v), r * (major ? 0.87f : 0.92f), r * 0.99f);
        }

        arc.set(cx - ring, cy - ring, cx + ring, cy + ring);
        p.setStrokeWidth(stroke);
        p.setColor(track);
        cv.drawArc(arc, START, SWEEP, false, p);
        p.setColor(lit);
        float sweep = angleOf(value) - START;
        if (sweep > 0.5f) cv.drawArc(arc, START, sweep, false, p);

        p.setColor(text);
        p.setStrokeWidth(2.4f * unit);
        ray(cv, cx, cy, angleOf(SoundBoost.DEFAULT), ring - stroke * 0.85f, ring + stroke * 0.85f);

        double a = Math.toRadians(angleOf(value));
        float kx = cx + (float) Math.cos(a) * ring;
        float ky = cy + (float) Math.sin(a) * ring;
        float kr = stroke * (dragging ? 0.95f : 0.78f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        cv.drawCircle(kx, ky, kr, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(lit);
        p.setStrokeWidth(3 * unit);
        cv.drawCircle(kx, ky, kr, p);

        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        p.setColor(text);
        p.setTextSize(r * 0.34f);
        float base = cy + r * 0.10f;
        cv.drawText(String.valueOf(value), cx, base, p);
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        p.setColor(dim);
        p.setTextSize(r * 0.15f);
        cv.drawText("%", cx, base + r * 0.20f, p);
    }

    private void ray(Canvas cv, float cx, float cy, float deg, float from, float to) {
        double a = Math.toRadians(deg);
        float cos = (float) Math.cos(a);
        float sin = (float) Math.sin(a);
        cv.drawLine(cx + cos * from, cy + sin * from, cx + cos * to, cy + sin * to, p);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float dx = e.getX() - getWidth() / 2f;
        float dy = e.getY() - getHeight() / 2f;
        float deg = (float) Math.toDegrees(Math.atan2(dy, dx));
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                // Solo desde el anillo: en el centro y en las esquinas se puede seguir desplazando la pantalla.
                double d = Math.hypot(dx, dy);
                if (d < radius() * 0.45f || d > radius() * 1.1f) return false;
                getParent().requestDisallowInterceptTouchEvent(true);
                dragging = true;
                lastDeg = deg;
                raw = value;
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging) return false;
                raw = turn(raw, turned(lastDeg, deg));
                lastDeg = deg;
                setValue(Math.round(raw / SoundBoost.STEP) * SoundBoost.STEP);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                invalidate();
                L.i("volumen de Android Auto: " + label + " " + value + " %");
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }
}
