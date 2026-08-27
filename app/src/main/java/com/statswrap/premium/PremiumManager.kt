package com.statswrap.premium

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One-stop shop for opening LemonSqueezy checkouts and the customer portal.
 * Uses Custom Tabs (the app never embeds a webview for checkout — Google
 * Play ToS friendly because the purchase is on the marketing site, not in-app).
 */
@Singleton
class PremiumManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val subscriptionRepo: SubscriptionRepository
) {
    /** Open Premium Monthly checkout. Returns true if a browser was launched. */
    fun openPremiumMonthlyCheckout(): Boolean = openUrl(LemonSqueezyConfig.CHECKOUT_PREMIUM_MONTHLY)
    fun openPremiumYearlyCheckout(): Boolean  = openUrl(LemonSqueezyConfig.CHECKOUT_PREMIUM_YEARLY)
    fun openTeamMonthlyCheckout(): Boolean    = openUrl(LemonSqueezyConfig.CHECKOUT_TEAM_MONTHLY)

    /** Open the customer portal so users can cancel / change card. */
    fun openCustomerPortal(): Boolean = openUrl(LemonSqueezyConfig.CUSTOMER_PORTAL_URL)

    /** Where we send users who tap "Learn more". */
    fun openMarketingPage(): Boolean = openUrl(LemonSqueezyConfig.MARKETING_PREMIUM_URL)

    suspend fun restorePurchases(): Boolean = subscriptionRepo.restore()
    suspend fun onDeepLink(uri: Uri) = subscriptionRepo.onReturnFromCheckout(uri)
    fun status() = subscriptionRepo.status

    private fun openUrl(url: String): Boolean = try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}

/** Compose helper — collect status as state. */
@Composable
fun rememberSubscriptionStatus(): SubscriptionStatus {
    val context = LocalContext.current
    // Hilt would normally inject this; for simplicity use a process-wide singleton
    val repo = (context.applicationContext as? PremiumHost)?.premiumManager
        ?: error("Application must implement PremiumHost")
    val status by repo.status().collectAsStateWithLifecycle(initialValue = SubscriptionStatus())
    return status
}

/** Tiny contract: Application class provides the PremiumManager. */
interface PremiumHost {
    val premiumManager: PremiumManager
}
