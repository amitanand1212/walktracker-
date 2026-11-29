package com.lushapp.walktracker.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Policy-compliant ad setup:
 *  1. Ask for consent with Google's UMP SDK (required for EEA/UK users; a no-op
 *     elsewhere or when no consent message is set up in AdMob).
 *  2. Initialise the Mobile Ads SDK only once ads may be requested.
 *
 * The audience is 18+ (Play Console, Target audience), so no child-directed
 * request flags are set.
 */
object AdsManager {
    private val initStarted = AtomicBoolean(false)

    private val _ready = MutableStateFlow(false)
    /** True once the SDK is initialised and consent allows ad requests. */
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    /** UMP requires a "Privacy choices" entry in Settings for some users. */
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    fun gatherConsent(activity: Activity) {
        val info = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder().build()

        info.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    onConsentResolved(activity, info)
                }
            },
            { onConsentResolved(activity, info) },
        )

        // Consent from a previous session lets ads start without waiting.
        if (info.canRequestAds()) initSdk(activity.applicationContext)
    }

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            onConsentResolved(activity, UserMessagingPlatform.getConsentInformation(activity))
        }
    }

    private fun onConsentResolved(activity: Activity, info: ConsentInformation) {
        _privacyOptionsRequired.value =
            info.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (info.canRequestAds()) initSdk(activity.applicationContext)
    }

    private fun initSdk(appContext: Context) {
        if (!initStarted.compareAndSet(false, true)) return
        // Google recommends initialising off the main thread.
        Thread {
            MobileAds.initialize(appContext) { _ready.value = true }
        }.start()
    }
}
