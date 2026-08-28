package com.statswrap.premium

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.subscriptionDataStore: DataStore<Preferences>
    by preferencesDataStore(name = "subscription")

/**
 * Persists subscription status locally via DataStore and exposes it as a Flow.
 * The actual verification happens server-side via LemonSqueezy webhooks writing
 * to Firestore; here we just cache the last-known state for offline use.
 */
@Singleton
class SubscriptionRepository @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context
) {
    companion object {
        private val KEY_TIER        = stringPreferencesKey("tier")
        private val KEY_ACTIVE      = booleanPreferencesKey("is_active")
        private val KEY_RENEWS_AT   = longPreferencesKey("renews_at")
        private val KEY_SUB_ID      = stringPreferencesKey("ls_subscription_id")
        private val KEY_CUSTOMER_ID = stringPreferencesKey("ls_customer_id")
        private val KEY_EMAIL       = stringPreferencesKey("customer_email")
        private val KEY_VARIANT     = stringPreferencesKey("variant_name")
        private val KEY_UPDATED_AT  = longPreferencesKey("updated_at")
    }

    /** Live subscription status derived from the local DataStore cache. */
    val status: Flow<SubscriptionStatus> = context.subscriptionDataStore.data.map { prefs ->
        SubscriptionStatus(
            tier        = prefs[KEY_TIER]?.let { runCatching { SubscriptionTier.valueOf(it) }.getOrNull() }
                              ?: SubscriptionTier.FREE,
            isActive    = prefs[KEY_ACTIVE] ?: false,
            renewsAt    = prefs[KEY_RENEWS_AT],
            lemonSqueezySubscriptionId = prefs[KEY_SUB_ID],
            lemonSqueezyCustomerId     = prefs[KEY_CUSTOMER_ID],
            customerEmail              = prefs[KEY_EMAIL],
            variantName                = prefs[KEY_VARIANT],
            updatedAt   = prefs[KEY_UPDATED_AT] ?: 0L
        )
    }

    /** Persist a status update (called after webhook / restore confirms a purchase). */
    suspend fun save(status: SubscriptionStatus) {
        context.subscriptionDataStore.edit { prefs ->
            prefs[KEY_TIER]        = status.tier.name
            prefs[KEY_ACTIVE]      = status.isActive
            prefs[KEY_RENEWS_AT]   = status.renewsAt ?: 0L
            prefs[KEY_SUB_ID]      = status.lemonSqueezySubscriptionId.orEmpty()
            prefs[KEY_CUSTOMER_ID] = status.lemonSqueezyCustomerId.orEmpty()
            prefs[KEY_EMAIL]       = status.customerEmail.orEmpty()
            prefs[KEY_VARIANT]     = status.variantName.orEmpty()
            prefs[KEY_UPDATED_AT]  = status.updatedAt
        }
    }

    /**
     * Called when the user returns from the LemonSqueezy checkout via deep-link
     * (statswrap://premium/verify?...). In a real build you'd validate the
     * session server-side; here we optimistically mark as active and let the
     * next Firestore sync correct it if needed.
     */
    suspend fun onReturnFromCheckout(uri: Uri) {
        val email   = uri.getQueryParameter("email")
        val variant = uri.getQueryParameter("variant") ?: LemonSqueezyConfig.Variants.PREMIUM_MONTHLY
        val tier = when {
            variant.contains("team", ignoreCase = true)    -> SubscriptionTier.TEAM
            variant.contains("premium", ignoreCase = true) -> SubscriptionTier.PREMIUM
            else                                           -> SubscriptionTier.PREMIUM
        }
        save(
            SubscriptionStatus(
                tier          = tier,
                isActive      = true,
                customerEmail = email,
                variantName   = variant,
                updatedAt     = System.currentTimeMillis()
            )
        )
    }

    /**
     * Attempt to restore a previous purchase. In production this would hit
     * the LemonSqueezy API via your backend; here it's a no-op stub that
     * returns false so callers can show "no active subscription found".
     */
    suspend fun restore(): Boolean = false
}
