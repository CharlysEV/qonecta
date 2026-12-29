package com.headqlink.link;

/**
 * «Solo si me he alejado de verdad» (AutoLock, #240): ¿se ha movido el móvil desde que se perdió el Bluetooth del coche?
 * El T03 apaga el Bluetooth al quitar el contacto, así que perderlo no dice que nadie se haya alejado: el móvil puede
 * seguir dentro del coche, con las llaves. Aquí se comparan las posiciones del propio móvil entre ellas (no se lee la
 * del coche ni se guarda ninguna): lejos de la primera, o de la más precisa, con el margen de error de las dos.
 *
 * Una por proveedor de ubicación: mezclarlos daría saltos que no son del móvil.
 */
final class AutoLockTrack {
    /** Metros de más, aparte del error de las dos posiciones: con buen GPS sale a unos 35-45 m del coche. */
    static final double MOVED_M = 25;
    /** Una posición menos precisa que esto no vale para nada aquí. */
    static final float MAX_ACC_M = 100;
    /** Seguidas y lejos: una sola puede ser un salto del GPS entre edificios. */
    static final int CONFIRM = 2;

    private double firstLat;
    private double firstLon;
    private float firstAcc = Float.NaN;
    private double bestLat;
    private double bestLon;
    private float bestAcc = Float.NaN;
    private int far;

    /** Una posición nueva: true cuando ya consta que el móvil se ha alejado. acc: el error en metros (≤ 0, sin saber). */
    boolean add(double lat, double lon, float acc) {
        if (Double.isNaN(lat) || Double.isNaN(lon) || Float.isNaN(acc) || acc <= 0 || acc > MAX_ACC_M) return false;
        if (Float.isNaN(firstAcc)) {
            firstLat = bestLat = lat;
            firstLon = bestLon = lon;
            firstAcc = bestAcc = acc;
            return false;
        }
        boolean moved = away(firstLat, firstLon, firstAcc, lat, lon, acc) || away(bestLat, bestLon, bestAcc, lat, lon, acc);
        far = moved ? far + 1 : 0;
        if (!moved && acc < bestAcc) {
            bestLat = lat;
            bestLon = lon;
            bestAcc = acc;
        }
        return far >= CONFIRM;
    }

    static boolean away(double lat0, double lon0, float acc0, double lat, double lon, float acc) {
        return RoadInfo.dist(lat0, lon0, lat, lon) >= MOVED_M + acc0 + acc;
    }
}
