package com.gymfreak.app.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AgeRestrictedTreatment
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.gymfreak.app.data.repo.Profile
import fitness.gymfreak.app.BuildConfig
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * AdMob for the Basic tier. Asks for consent first (Google UMP: GDPR/EEA, UK, US states), then initializes the SDK.
 * Premium users never reach [start], so the SDK isn't initialized and no ad requests are made for them.
 */
object Ads {
    private val consentRequested = AtomicBoolean(false)
    private val initialized = AtomicBoolean(false)
    private val _ready = MutableStateFlow(false)

    /** True once the SDK is initialized and ads may be requested. */
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    fun start(activity: Activity, profile: Profile) {
        val age = profile.age
        val under18 = age == null || age < 18
        val ageTreatment = when {
            age == null || age < 13 -> AgeRestrictedTreatment.CHILD
            age < 18 -> AgeRestrictedTreatment.TEEN
            else -> AgeRestrictedTreatment.UNSPECIFIED
        }
        val testDevices = BuildConfig.ADMOB_TEST_DEVICE_IDS.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val requestConfiguration = RequestConfiguration.Builder()
            .setAgeRestrictedTreatment(ageTreatment)
            .apply { if (under18) setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G) }
            .apply { if (testDevices.isNotEmpty()) setTestDeviceIds(testDevices) }
            .build()
        MobileAds.setRequestConfiguration(requestConfiguration)

        if (!consentRequested.compareAndSet(false, true)) return
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(under18)
                .build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    if (consent.canRequestAds()) initialize(activity.applicationContext)
                }
            },
            { if (consent.canRequestAds()) initialize(activity.applicationContext) },
        )
        // Consent from a previous session can be used right away.
        if (consent.canRequestAds()) initialize(activity.applicationContext)
    }

    private fun initialize(context: Context) {
        if (!initialized.compareAndSet(false, true)) return
        MobileAds.initialize(context) { _ready.value = true }
    }

    /** Whether the user must be offered a way to change their ad consent (shown in Settings). */
    fun privacyOptionsRequired(context: Context) =
        UserMessagingPlatform.getConsentInformation(context).privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(activity: Activity) = UserMessagingPlatform.showPrivacyOptionsForm(activity) {}
}
