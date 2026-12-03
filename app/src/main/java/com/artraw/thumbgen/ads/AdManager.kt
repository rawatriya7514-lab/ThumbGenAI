package com.artraw.thumbgen.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.artraw.thumbgen.R
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

object AdManager {
    private const val TAG = "ThumbGenAdManager"
    const val INTERSTITIAL_COOLDOWN_MS = 90_000L

    @Volatile
    private var initialized = false
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var lastInterstitialShownAt = 0L

    fun initialize(context: Context) {
        if (initialized) return
        try {
            MobileAds.initialize(context.applicationContext) {
                initialized = true
                preloadInterstitial(context.applicationContext)
                preloadRewarded(context.applicationContext)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "MobileAds init skipped: ${t.message}")
        }
    }

    fun canShowInterstitial(nowMs: Long = System.currentTimeMillis()): Boolean {
        return (nowMs - lastInterstitialShownAt) >= INTERSTITIAL_COOLDOWN_MS
    }

    fun preloadInterstitial(context: Context) {
        try {
            val unitId = context.getString(R.string.admob_interstitial_ad_unit_id)
            InterstitialAd.load(
                context.applicationContext,
                unitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) { interstitialAd = ad }
                    override fun onAdFailedToLoad(err: LoadAdError) { interstitialAd = null }
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Interstitial preload failed: ${t.message}")
        }
    }

    fun showInterstitialIfReady(activity: Activity, onComplete: () -> Unit = {}) {
        val ad = interstitialAd
        val now = System.currentTimeMillis()
        if (ad == null || !canShowInterstitial(now)) {
            if (ad == null) preloadInterstitial(activity)
            onComplete()
            return
        }
        interstitialAd = null
        lastInterstitialShownAt = now
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadInterstitial(activity)
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(err: AdError) {
                preloadInterstitial(activity)
                onComplete()
            }
        }
        ad.show(activity)
    }

    fun preloadRewarded(context: Context) {
        try {
            val unitId = context.getString(R.string.admob_rewarded_ad_unit_id)
            RewardedAd.load(
                context.applicationContext,
                unitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) { rewardedAd = ad }
                    override fun onAdFailedToLoad(err: LoadAdError) { rewardedAd = null }
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Rewarded preload failed: ${t.message}")
        }
    }
}

@Composable
fun AdMobBanner(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                AdView(ctx).apply {
                    setAdSize(AdSize.BANNER)
                    adUnitId = ctx.getString(R.string.admob_banner_ad_unit_id)
                    loadAd(AdRequest.Builder().build())
                }
            }
        )
    }
}
