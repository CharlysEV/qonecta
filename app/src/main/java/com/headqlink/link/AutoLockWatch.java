package com.headqlink.link;

import com.andrerinas.openheadunit.R;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;

import java.util.HashMap;
import java.util.Map;

/**
 * «Solo si me he alejado de verdad» de «Cerrar el coche al alejarme» (AutoLock, #240): desde que el móvil pierde el
 * Bluetooth del coche hasta que consta que se ha movido (AutoLockTrack), o hasta AutoLock.AWAY_MAX_MS, con su aviso a la
 * vista. En primer plano porque en segundo plano Android solo da la ubicación unas pocas veces por hora. Ninguna posición
 * sale de aquí: ni se guarda, ni se manda, ni va al registro.
 *
 * Solo puede retrasar el cierre o dejarlo en un aviso: quien decide si se cierra sigue siendo AutoLock.run, con el estado
 * del coche en la nube. Si Android mata el servicio, el trabajo de AutoLock (AutoLockJob) avisa al acabar el plazo.
 */
public final class AutoLockWatch extends Service {
    private static final String CHANNEL = "auto_lock_watch";
    private static final int NOTIF_ID = 7322;
    private static final String ACTION_NOW = "com.headqlink.link.autolock.NOW";
    private static final String ACTION_SKIP = "com.headqlink.link.autolock.SKIP";
    /** Cada cuánto se piden posiciones. */
    private static final long EVERY_MS = 4_000;
    /** Una posición más vieja que esto es de antes de aparcar: no vale. */
    private static final long MAX_AGE_MS = 15_000;

    /** Lo arranca; false si Android no deja o falta el permiso (entonces no se puede saber si se ha alejado). */
    static boolean start(Context c) {
        if (!LocationAccess.background(c) || !LocationAccess.systemOn(c)) return false;
        try {
            c.startForegroundService(new Intent(c, AutoLockWatch.class));
            return true;
        } catch (RuntimeException e) {
            L.w("cierre al alejarse: Android no deja mirar si te alejas (" + e.getClass().getSimpleName() + ")");
            return false;
        }
    }

    static void stop(Context c) {
        c.stopService(new Intent(c, AutoLockWatch.class));
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<String, AutoLockTrack> tracks = new HashMap<>();
    private LocationManager lm;
    /** Con la pantalla apagada, el minuto y el plazo tienen que llegar a su hora. */
    private PowerManager.WakeLock wake;
    private boolean started;
    private boolean away;
    private boolean finishing;
    private int fixes;

    private final LocationListener listener = new LocationListener() {
        @Override
        public void onLocationChanged(Location l) {
            onFix(l);
        }

        // Antes de Android 11 no traen cuerpo de serie.
        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {
        }

        @Override
        public void onProviderEnabled(String provider) {
        }

        @Override
        public void onProviderDisabled(String provider) {
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (!started) {
            L.init(this);
            Str.init(this);
        }
        // En cada arranque: Android lo exige aunque ya esté en primer plano.
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIF_ID, notice(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            else startForeground(NOTIF_ID, notice());
        } catch (RuntimeException e) {
            // Sin poder mirar: al minuto, el trabajo dice cómo está el coche y no lo cierra.
            L.w("cierre al alejarse: sin servicio de ubicación (" + e.getClass().getSimpleName() + ")");
            AutoLockJob.schedule(this, AutoLock.remainingMs(this, System.currentTimeMillis()), false);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!started) {
            started = true;
            if (action == null) listen();
        }
        if (ACTION_NOW.equals(action)) {
            L.i("cierre al alejarse: «Cerrar ya» desde el aviso");
            finish(true, true);
        } else if (ACTION_SKIP.equals(action)) {
            L.i("cierre al alejarse: «Esta vez no» desde el aviso");
            AutoLock.skip(this);
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    @SuppressLint("MissingPermission")
    private void listen() {
        long now = System.currentTimeMillis();
        long left = AutoLock.remainingMs(this, now);
        if (left <= 0) {
            // El Bluetooth ha vuelto antes de llegar aquí.
            stopSelf();
            return;
        }
        PowerManager pm = getSystemService(PowerManager.class);
        if (pm != null) {
            wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "qonecta:auto-lock");
            wake.acquire(AutoLock.AWAY_MAX_MS + 60_000);
        }
        main.postDelayed(this::minute, left);
        main.postDelayed(() -> finish(false, false), left + AutoLock.AWAY_MAX_MS - AutoLock.WAIT_MS);
        lm = getSystemService(LocationManager.class);
        int on = 0;
        for (String p : new String[]{LocationManager.GPS_PROVIDER, "fused", LocationManager.NETWORK_PROVIDER}) {
            try {
                if (lm == null || !lm.isProviderEnabled(p)) continue;
                lm.requestLocationUpdates(p, EVERY_MS, 0, listener, Looper.getMainLooper());
                on++;
            } catch (IllegalArgumentException | SecurityException e) {
                // Ese proveedor no existe en este móvil, o el permiso se acaba de quitar.
            }
        }
        L.i("cierre al alejarse: miro si el móvil se aleja (" + on + " proveedores de ubicación)");
    }

    private void onFix(Location l) {
        if (away || finishing || l == null || !l.hasAccuracy()) return;
        if ((SystemClock.elapsedRealtimeNanos() - l.getElapsedRealtimeNanos()) / 1_000_000 > MAX_AGE_MS) return;
        String p = l.getProvider() == null ? "" : l.getProvider();
        AutoLockTrack t = tracks.get(p);
        if (t == null) tracks.put(p, t = new AutoLockTrack());
        fixes++;
        if (!t.add(l.getLatitude(), l.getLongitude(), l.getAccuracy())) return;
        away = true;
        long left = AutoLock.WAIT_MS - (System.currentTimeMillis() - AutoLock.goneAt(this));
        L.i("cierre al alejarse: el móvil se ha alejado (" + p + ", " + fixes + " posiciones)");
        if (lm != null) lm.removeUpdates(listener);
        // Antes del minuto, se espera a cumplirlo: puede volver el Bluetooth.
        if (left <= 0) finish(true, false);
    }

    /** El minuto: si ya consta que se ha alejado, a cerrar; si no, por si el coche ya está cerrado y no hay nada que hacer. */
    private void minute() {
        if (finishing) return;
        if (away) {
            finish(true, false);
            return;
        }
        Context app = getApplicationContext();
        new Thread(() -> {
            boolean settled = AutoLock.nothingToDo(app, new AutoLockJob.CloudCar(app));
            main.post(() -> {
                if (!settled || finishing) return;
                AutoLock.skip(app);
                stopSelf();
            });
        }, "hql-auto-lock-peek").start();
    }

    /** Se acabó mirar: canClose, se ha alejado (o lo pide el usuario, asked); si no, solo se avisa si sigue abierto. */
    private void finish(boolean canClose, boolean asked) {
        if (finishing) return;
        finishing = true;
        if (lm != null) lm.removeUpdates(listener);
        if (!canClose) L.i("cierre al alejarse: no consta que el móvil se haya alejado (" + fixes + " posiciones)");
        Context app = getApplicationContext();
        new Thread(() -> {
            try {
                AutoLock.run(app, new AutoLockJob.CloudCar(app), new AutoLockJob.Notices(app), System.currentTimeMillis(),
                        asked, canClose);
            } catch (RuntimeException e) {
                L.w("cierre al alejarse: comprobación fallida (" + e.getClass().getSimpleName() + ")");
            }
            main.post(this::stopSelf);
        }, "hql-auto-lock").start();
    }

    @Override
    public void onDestroy() {
        main.removeCallbacksAndMessages(null);
        if (lm != null) lm.removeUpdates(listener);
        if (wake != null && wake.isHeld()) wake.release();
        super.onDestroy();
    }

    private Notification notice() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, Str.get(R.string.hql_autolock_away_title),
                NotificationManager.IMPORTANCE_LOW));
        String text = Str.get(R.string.hql_autolock_watch_text);
        PendingIntent open = PendingIntent.getActivity(this, NOTIF_ID, new Intent(this, HomeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.hql_ic_notif)
                .setColor(getColor(R.color.hql_accent))
                .setContentTitle(Str.get(R.string.hql_autolock_watch_title))
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, Str.get(R.string.hql_autolock_lock_now), action(ACTION_NOW)).build())
                .addAction(new Notification.Action.Builder(null, Str.get(R.string.hql_autolock_not_now), action(ACTION_SKIP)).build())
                .build();
    }

    private PendingIntent action(String a) {
        return PendingIntent.getService(this, a.hashCode(), new Intent(this, AutoLockWatch.class).setAction(a),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
