package com.headqlink.link;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;

import com.andrerinas.openheadunit.R;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * «Proteger el PIN con huella» (#134): con el ajuste encendido, el PIN guardado solo se abre si el usuario desbloqueó el
 * móvil en los últimos 30 s (clave del Keystore atada al usuario). Antes de una orden, {@link #run} lo comprueba y, si
 * hace falta, pide la huella, la cara o el código del móvil. Con el ajuste apagado no pide nada.
 */
final class PinGate {
    interface Done {
        void run(boolean ok);
    }

    private static final Map<Integer, Done> PENDING = new ConcurrentHashMap<>();
    private static final AtomicInteger IDS = new AtomicInteger(1);

    private PinGate() {
    }

    /** Ejecuta {@code block} cuando el PIN se pueda usar; {@code denied} si el usuario cancela. En el hilo principal. */
    static void run(Activity a, Runnable denied, Runnable block) {
        CarCloudStore st = new CarCloudStore(a.getApplicationContext());
        if (!st.pinNeedsUser() || openNow(st)) {
            block.run();
            return;
        }
        confirm(a, ok -> {
            // Abrirlo aquí también pasa a la clave protegida un PIN guardado antes de encender el ajuste.
            if (ok && openNow(new CarCloudStore(a.getApplicationContext()))) block.run();
            else denied.run();
        });
    }

    /** Pide la huella o el código del móvil sin más (para guardar el PIN o cambiar el ajuste). */
    static void confirm(Activity a, Done done) {
        int id = IDS.getAndIncrement();
        PENDING.put(id, done);
        a.startActivity(new Intent(a, ConfirmUserActivity.class)
                .putExtra(ConfirmUserActivity.EXTRA_ID, id)
                .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION));
    }

    private static boolean openNow(CarCloudStore st) {
        try {
            st.pin();
            return true;
        } catch (CarCloudStore.PinLockedException e) {
            return false;
        }
    }

    static void finish(int id, boolean ok) {
        Done d = PENDING.remove(id);
        if (d != null) d.run(ok);
    }

    /** Pantalla transparente con el aviso del sistema (huella o bloqueo de pantalla); responde a {@link PinGate}. */
    public static final class ConfirmUserActivity extends Activity {
        static final String EXTRA_ID = "pin_gate_id";
        private static final int REQ_KEYGUARD = 41;

        private int id;
        private boolean reported;
        private CancellationSignal cancel;

        @Override
        protected void onCreate(Bundle saved) {
            super.onCreate(saved);
            id = getIntent().getIntExtra(EXTRA_ID, 0);
            if (saved != null) return;
            if (Build.VERSION.SDK_INT >= 30) showBiometricPrompt();
            else showKeyguard();
        }

        @android.annotation.TargetApi(30)
        private void showBiometricPrompt() {
            cancel = new CancellationSignal();
            BiometricPrompt p = new BiometricPrompt.Builder(this)
                    .setTitle(Str.get(R.string.hql_pin_confirm_title))
                    .setSubtitle(Str.get(R.string.hql_pin_confirm_subtitle))
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG
                            | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                    .build();
            p.authenticate(cancel, getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                    report(true);
                }

                @Override
                public void onAuthenticationError(int errorCode, CharSequence errString) {
                    report(false);
                }
            });
        }

        @SuppressWarnings("deprecation")
        private void showKeyguard() {
            KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            Intent i = km == null ? null : km.createConfirmDeviceCredentialIntent(
                    Str.get(R.string.hql_pin_confirm_title), Str.get(R.string.hql_pin_confirm_subtitle));
            if (i == null) {
                report(false);
                return;
            }
            startActivityForResult(i, REQ_KEYGUARD);
        }

        @Override
        @SuppressWarnings("deprecation")
        protected void onActivityResult(int requestCode, int resultCode, Intent data) {
            super.onActivityResult(requestCode, resultCode, data);
            if (requestCode == REQ_KEYGUARD) report(resultCode == RESULT_OK);
        }

        private void report(boolean ok) {
            if (reported) return;
            reported = true;
            PinGate.finish(id, ok);
            finish();
            overridePendingTransition(0, 0);
        }

        @Override
        protected void onDestroy() {
            if (cancel != null) cancel.cancel();
            if (!reported && isFinishing()) {
                reported = true;
                PinGate.finish(id, false);
            }
            super.onDestroy();
        }
    }
}
