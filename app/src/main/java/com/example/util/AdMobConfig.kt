package com.example.util

import android.content.Context
import android.os.Build
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Centralized Google AdMob configuration for Hisab Khata-AI.
 *
 * All placements use Google's official TEST Banner Ad Unit ID by default for safe
 * development and Play Store policy compliance.
 *
 * When you are ready to switch to real production ads:
 * 1. Replace the `com.google.android.gms.ads.APPLICATION_ID` value in
 *    `app/src/main/AndroidManifest.xml` with your real AdMob App ID.
 * 2. Replace the four Banner Ad Unit ID constants below with your real AdMob
 *    Banner Ad Unit IDs from your AdMob Console.
 */
object AdMobConfig {
    /** Official Google AdMob Test App ID (also declared in AndroidManifest.xml). */
    const val TEST_APP_ID: String = "ca-app-pub-3940256099942544~3347511713"

    /** Official Google AdMob Test Banner Ad Unit ID. */
    const val TEST_BANNER_AD_UNIT_ID: String = "ca-app-pub-3940256099942544/6300978111"

    /** Home Dashboard bottom fixed responsive banner. */
    const val HOME_DASHBOARD_BANNER_ID: String = TEST_BANNER_AD_UNIT_ID

    /** AI Receipt Scan screen bottom fixed responsive banner. */
    const val AI_SCAN_BANNER_ID: String = TEST_BANNER_AD_UNIT_ID

    /** Scan Result & Reports Result screen bottom fixed responsive banner. */
    const val RESULT_SCREEN_BANNER_ID: String = TEST_BANNER_AD_UNIT_ID

    /** Reminder Details (Repeats / Recurring) screen bottom fixed responsive banner. */
    const val REMINDER_DETAILS_BANNER_ID: String = TEST_BANNER_AD_UNIT_ID

    private val initStarted = AtomicBoolean(false)
    private val _isSdkInitialized = MutableStateFlow(false)
    val isSdkInitialized: StateFlow<Boolean> = _isSdkInitialized.asStateFlow()

    /**
     * Initializes the Google Mobile Ads SDK once on a background thread and notifies
     * banner placements via [isSdkInitialized] so `AdView.loadAd` never races against
     * GMS service binding during app cold start.
     */
    fun initialize(context: Context) {
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            return
        }
        if (!initStarted.compareAndSet(false, true)) {
            return
        }
        runCatching {
            val requestConfiguration = RequestConfiguration.Builder()
                .setTestDeviceIds(listOf(AdRequest.DEVICE_ID_EMULATOR))
                .build()
            MobileAds.setRequestConfiguration(requestConfiguration)
            MobileAds.initialize(context.applicationContext) {
                _isSdkInitialized.value = true
            }
        }.onFailure {
            initStarted.set(false)
        }
    }
}
