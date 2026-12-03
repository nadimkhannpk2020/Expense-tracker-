package com.example.ui.components

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.AdMobConfig
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

private const val TAG = "AdMobBanner"

/**
 * Policy-safe, responsive Google AdMob Anchored Adaptive Banner anchored cleanly at the
 * bottom of a screen.
 *
 * Play Store & AdMob compliance safeguards:
 * - Clear visual divider and spacing above the banner so it never touches buttons or content.
 * - Fixed minimum height reserved up front to prevent sudden layout shifts / accidental clicks.
 * - Waits for [AdMobConfig.isSdkInitialized] before loading so ad requests never contend with
 *   GMS service startup on cold launch.
 * - Uses official Google AdMob SDK `AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize`.
 * - Properly pauses, resumes, and destroys the underlying `AdView` with the Compose lifecycle.
 */
@Composable
fun AdMobBannerSection(
    adUnitId: String,
    testTag: String,
    modifier: Modifier = Modifier,
    applyNavigationBarsPadding: Boolean = false
) {
    val tokens = RupeeFlowThemeTokens.colors
    val isInspection = LocalInspectionMode.current
    val isRobolectric = remember { Build.FINGERPRINT.equals("robolectric", ignoreCase = true) }
    val isSdkInitialized by AdMobConfig.isSdkInitialized.collectAsStateWithLifecycle()
    val bannerCd = stringResource(R.string.cd_ad_banner)

    Surface(
        color = tokens.card,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyNavigationBarsPadding) Modifier.navigationBarsPadding() else Modifier)
            .semantics { contentDescription = bannerCd }
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = tokens.border.copy(alpha = 0.65f)
            )
            // Breathing space above the ad so buttons/cards never sit flush against the banner
            Spacer(modifier = Modifier.height(6.dp))

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                val adWidthDp = maxWidth.value.toInt().coerceAtLeast(320)

                if (isInspection || isRobolectric) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .background(tokens.pill),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.ad_banner_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    AdaptiveAdMobBannerView(
                        adUnitId = adUnitId,
                        adWidthDp = adWidthDp,
                        isSdkInitialized = isSdkInitialized
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun AdaptiveAdMobBannerView(
    adUnitId: String,
    adWidthDp: Int,
    isSdkInitialized: Boolean
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val adaptiveSize = remember(context, adWidthDp) {
        resolveAdaptiveBannerSize(context, adWidthDp)
    }

    val reservedHeightDp = adaptiveSize.height.coerceAtLeast(50).dp

    if (!isSdkInitialized) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = reservedHeightDp)
        )
        return
    }

    val adView = remember(context, adUnitId, adaptiveSize) {
        runCatching {
            AdView(context).apply {
                this.adUnitId = adUnitId
                setAdSize(adaptiveSize)
                adListener = object : AdListener() {
                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        Log.d(TAG, "Banner test ad not loaded (code=${adError.code}): ${adError.message}")
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }.getOrNull()
    }

    DisposableEffect(lifecycleOwner, adView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> adView?.resume()
                Lifecycle.Event.ON_PAUSE -> adView?.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            adView?.destroy()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = reservedHeightDp),
        contentAlignment = Alignment.Center
    ) {
        if (adView != null) {
            AndroidView(
                factory = { adView },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun resolveAdaptiveBannerSize(context: Context, adWidthDp: Int): AdSize {
    return runCatching {
        AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidthDp)
    }.getOrElse {
        AdSize.BANNER
    }
}
