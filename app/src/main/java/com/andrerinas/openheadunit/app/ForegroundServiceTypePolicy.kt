package com.andrerinas.openheadunit.app

import android.content.pm.ServiceInfo
import android.os.Build

/**
 * Which foreground-service types this service claims, and when.
 *
 * The microphone type cannot be claimed at service start. Since Android 14 it is a while-in-use
 * type, so holding the permission is necessary and not sufficient: a service started from the
 * background is refused with "the app must be in the eligible state/exemptions" even with
 * RECORD_AUDIO granted, and this service starts from boot, USB and Bluetooth receivers. Measured on
 * a background Bluetooth auto-start, five times out of five.
 *
 * So the start claims [baseTypeMask], which holds no while-in-use type and cannot be refused, and
 * the microphone is added by [withMicrophone] at the moment capture actually opens.
 *
 * headqlink (#9): in Qonecta the projection is on the car's screen, not the phone's, so at capture
 * time the app is usually not eligible and the assistant stopped after half a second unless the
 * app was open on the phone. AapService now tries [withMicrophone] first at every start (widget,
 * notification or app on screen are eligible moments) and when an app screen comes into view,
 * falls back to [baseTypeMask] if refused, and keeps the type once held instead of dropping it
 * after each capture. Holding the type records nothing and shows no indicator.
 */
object ForegroundServiceTypePolicy {

    /**
     * What to claim when the service starts, from any caller and any process state.
     *
     * @param sdkInt the running platform level.
     * @return the mask for startForeground, or 0 before Android Q, where the call takes no types.
     */
    fun baseTypeMask(sdkInt: Int): Int {
        if (sdkInt < Build.VERSION_CODES.Q) return 0

        return ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE or
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
    }

    /**
     * What to claim while the microphone is open.
     *
     * @param sdkInt the running platform level.
     * @param recordAudioGranted whether RECORD_AUDIO is held right now.
     * @param headUnitMicEnabled the user's microphone setting.
     * @return [baseTypeMask] plus the microphone type when both hold, and [baseTypeMask] otherwise.
     */
    fun withMicrophone(sdkInt: Int, recordAudioGranted: Boolean, headUnitMicEnabled: Boolean): Int {
        val base = baseTypeMask(sdkInt)
        if (base == 0) return 0
        if (!recordAudioGranted || !headUnitMicEnabled) return base

        return base or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
    }
}
