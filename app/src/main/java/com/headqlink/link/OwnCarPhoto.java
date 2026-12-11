package com.headqlink.link;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.andrerinas.openheadunit.R;
import com.andrerinas.openheadunit.utils.ToastUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * «Mía» (11-12, a raíz del #155): la foto del propio coche, tal y como lo tiene cada uno, en «Mi coche» en lugar de la
 * foto oficial del modelo o del 3D. Se hace con la cámara o se elige de la galería, se recorta al centro en apaisado
 * (16:9) y se guarda solo en el móvil; no se sube a ningún sitio.
 */
final class OwnCarPhoto {
    static final int REQ_PICK = 4201;
    static final int REQ_CAPTURE = 4202;
    static final float ASPECT = 16f / 9f;
    static final int MAX_W = 1280;
    private static final int MAX_DECODE_SIDE = 2560;
    private static final String FILE = "own_car_photo.jpg";
    private static final String CAPTURE = "own_car_capture.jpg";

    private static volatile Bitmap cached;
    private static volatile long cachedStamp;

    private OwnCarPhoto() {
    }

    /** Puro: el recorte centrado de una imagen w×h a la proporción [aspect] → {x, y, ancho, alto}. */
    static int[] cropRect(int w, int h, float aspect) {
        if (w <= 0 || h <= 0) return new int[]{0, 0, Math.max(w, 0), Math.max(h, 0)};
        if ((float) w / h > aspect) {
            int cw = Math.max(1, Math.min(w, Math.round(h * aspect)));
            return new int[]{(w - cw) / 2, 0, cw, h};
        }
        int ch = Math.max(1, Math.min(h, Math.round(w / aspect)));
        return new int[]{0, (h - ch) / 2, w, ch};
    }

    /** Puro: el submuestreo (potencia de 2) para que el lado mayor no baje de [maxSide] sin pasarse del doble. */
    static int sampleFor(int w, int h, int maxSide) {
        int s = 1;
        while (Math.max(w, h) / (s * 2) >= maxSide) s *= 2;
        return s;
    }

    static File file(Context ctx) {
        return new File(ctx.getApplicationContext().getFilesDir(), FILE);
    }

    static boolean exists(Context ctx) {
        File f = file(ctx);
        return f.isFile() && f.length() > 0;
    }

    static Bitmap load(Context ctx) {
        File f = file(ctx);
        if (!f.isFile()) return null;
        long stamp = f.lastModified() * 31 + f.length();
        Bitmap c = cached;
        if (c != null && cachedStamp == stamp) return c;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inMutable = true;
        Bitmap b = BitmapFactory.decodeFile(f.getPath(), o);
        if (b != null) {
            // JPEG sin canal alfa: sin esto, las esquinas redondeadas salen negras.
            b.setHasAlpha(true);
            cached = b;
            cachedStamp = stamp;
        }
        return b;
    }

    /** El menú: hacer la foto, elegirla de la galería o quitarla. */
    static void menu(Activity act, Runnable onChange) {
        boolean has = exists(act);
        java.util.List<String> items = new java.util.ArrayList<>();
        items.add(Str.get(R.string.hql_car_own_take));
        items.add(Str.get(R.string.hql_car_own_pick));
        if (has) items.add(Str.get(R.string.hql_car_own_remove));
        new AlertDialog.Builder(act)
                .setTitle(Str.get(R.string.hql_car_own_title))
                .setItems(items.toArray(new String[0]), (d, which) -> {
                    if (which == 0) capture(act);
                    else if (which == 1) pick(act);
                    else remove(act, onChange);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
        ToastUtils.showToast(act, Str.get(R.string.hql_car_own_hint), Toast.LENGTH_LONG, true);
    }

    private static void pick(Activity act) {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
        try {
            act.startActivityForResult(i, REQ_PICK);
        } catch (Exception e) {
            L.w("mi coche: sin galería (" + e.getClass().getSimpleName() + ")");
            ToastUtils.showToast(act, Str.get(R.string.hql_car_own_error), Toast.LENGTH_LONG, true);
        }
    }

    private static void capture(Activity act) {
        try {
            File f = new File(act.getCacheDir(), CAPTURE);
            //noinspection ResultOfMethodCallIgnored
            f.delete();
            Uri uri = FileProvider.getUriForFile(act, act.getPackageName() + ".fileprovider", f);
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                    .putExtra(MediaStore.EXTRA_OUTPUT, uri)
                    .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            act.startActivityForResult(i, REQ_CAPTURE);
        } catch (Exception e) {
            L.w("mi coche: sin cámara (" + e.getClass().getSimpleName() + ")");
            ToastUtils.showToast(act, Str.get(R.string.hql_car_own_error), Toast.LENGTH_LONG, true);
        }
    }

    /** Desde HomeActivity.onActivityResult. true si era nuestro. */
    static boolean onResult(Activity act, int req, int res, Intent data, Runnable onChange) {
        if (req != REQ_PICK && req != REQ_CAPTURE) return false;
        if (res != Activity.RESULT_OK) return true;
        Uri uri;
        if (req == REQ_PICK) {
            uri = data == null ? null : data.getData();
        } else {
            File f = new File(act.getCacheDir(), CAPTURE);
            uri = f.isFile() && f.length() > 0 ? Uri.fromFile(f) : null;
        }
        if (uri == null) return true;
        Context app = act.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        final Uri src = uri;
        new Thread(() -> {
            boolean ok;
            try {
                ok = save(app, src);
            } catch (Throwable t) {
                L.w("mi coche: no se pudo guardar la foto (" + t.getClass().getSimpleName() + ")");
                ok = false;
            }
            if (req == REQ_CAPTURE) //noinspection ResultOfMethodCallIgnored
                new File(app.getCacheDir(), CAPTURE).delete();
            final boolean done = ok;
            main.post(() -> {
                if (done) {
                    new Config(app).setCarView("own");
                    L.i("mi coche: foto propia guardada");
                } else {
                    ToastUtils.showToast(act, Str.get(R.string.hql_car_own_error), Toast.LENGTH_LONG, true);
                }
                if (onChange != null) onChange.run();
            });
        }, "hql-own-car-photo").start();
        return true;
    }

    static void remove(Context ctx, Runnable onChange) {
        //noinspection ResultOfMethodCallIgnored
        file(ctx).delete();
        cached = null;
        Config cfg = new Config(ctx);
        if ("own".equals(cfg.carView())) cfg.setCarView(CarSpec.current().isT03() ? "photo" : "3d");
        L.i("mi coche: foto propia quitada");
        if (onChange != null) onChange.run();
    }

    /** Lee la imagen (girada según la cámara), la recorta en apaisado, la reduce y la guarda en JPEG. */
    private static boolean save(Context ctx, Uri uri) throws Exception {
        Bitmap src = decodeUpright(ctx, uri);
        if (src == null) return false;
        int[] r = cropRect(src.getWidth(), src.getHeight(), ASPECT);
        Bitmap bmp = Bitmap.createBitmap(src, r[0], r[1], r[2], r[3]);
        if (bmp.getWidth() > MAX_W) {
            int h = (int) Math.max(1, (long) bmp.getHeight() * MAX_W / bmp.getWidth());
            bmp = Bitmap.createScaledBitmap(bmp, MAX_W, h, true);
        }
        File target = file(ctx);
        File tmp = new File(target.getParentFile(), FILE + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            if (!bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)) return false;
        }
        if (!tmp.renameTo(target)) {
            //noinspection ResultOfMethodCallIgnored
            target.delete();
            if (!tmp.renameTo(target)) return false;
        }
        cached = null;
        L.i("mi coche: foto propia " + bmp.getWidth() + "x" + bmp.getHeight() + " (" + target.length() / 1024 + " KB)");
        return true;
    }

    private static Bitmap decodeUpright(Context ctx, Uri uri) throws Exception {
        android.content.ContentResolver cr = ctx.getContentResolver();
        if (Build.VERSION.SDK_INT >= 28) {
            // ImageDecoder ya aplica el giro EXIF de la cámara.
            return android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(cr, uri), (d, info, s) -> {
                d.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE);
                d.setTargetSampleSize(sampleFor(info.getSize().getWidth(), info.getSize().getHeight(), MAX_DECODE_SIDE));
            });
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = cr.openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sampleFor(bounds.outWidth, bounds.outHeight, MAX_DECODE_SIDE);
        Bitmap raw;
        try (InputStream in = cr.openInputStream(uri)) {
            raw = BitmapFactory.decodeStream(in, null, opts);
        }
        if (raw == null) return null;
        float deg = 0f;
        if (Build.VERSION.SDK_INT >= 24) {
            try (InputStream in = cr.openInputStream(uri)) {
                if (in != null) {
                    int o = new android.media.ExifInterface(in).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1);
                    if (o == android.media.ExifInterface.ORIENTATION_ROTATE_90) deg = 90f;
                    else if (o == android.media.ExifInterface.ORIENTATION_ROTATE_180) deg = 180f;
                    else if (o == android.media.ExifInterface.ORIENTATION_ROTATE_270) deg = 270f;
                }
            } catch (Exception ignored) {
                // Sin EXIF: tal cual.
            }
        }
        if (deg == 0f) return raw;
        Matrix m = new Matrix();
        m.postRotate(deg);
        return Bitmap.createBitmap(raw, 0, 0, raw.getWidth(), raw.getHeight(), m, true);
    }
}
