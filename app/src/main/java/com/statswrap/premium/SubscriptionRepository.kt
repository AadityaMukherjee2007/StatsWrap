package com.statswrap.premium

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val Context.subscriptionStore by preferencesDataStore("subscription")

private val KEY_TIER = stringPreferencesKey("tier")
private val KEY_LS_SUB_ID = stringPreferencesKey("lemon_squeezy_subscription_id")
private val KEY_LS_CUST_ID = stringPreferencesKey("lemon_squeezy_customer_id")
private val KEY_VARIANT = stringPreferencesKey("variant")
private val KEY_RENEWS_AT = stringPreferencesKey("renews_at")
private val KEY_CUSTOMER_EMAIL = stringPreferencesKey("customer_email")

/**
 * Source of truth for whether the user is Premium. Reads/writes:
 *  - Firestore `users/{uid}/subscription` (when signed in + cloud sync on)
 *  - Local DataStore (cache, so the gate works offline)
 *
 * The webhook never calls this code directly. It writes to Firestore, and
 * we observe Firestore here. That keeps the API surface auditable.
 */
class SubscriptionRepository(
    private val context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = Firebase.firestore,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {
    private val _status = MutableStateFlow(SubscriptionStatus())
    val status: StateFlow<SubscriptionStatus> = _status.asStateFlow()

    init {
        scope.launch {
            // 1) Hydrate from local cache so the gate works offline
            val cached = readLocal()
            _status.value = cached

            // 2) If signed in, sync from Firestore
            val uid = auth.currentUser?.uid
            if (uid != null) {
                refreshFromFirestore(uid)
            }

            // 3) Observe auth state
            auth.addAuthStateListener { firebaseAuth ->
                val newUid = firebaseAuth.currentUser?.uid
                if (newUid != null) {
                    scope.launch { refreshFromFirestore(newUid) }
                }
            }
        }
    }

    /** Called by MainActivity on resume. Pulls latest from Firestore. */
    suspend fun refresh() {
        val uid = auth.currentUser?.uid ?: return
        refreshFromFirestore(uid)
    }

    /**
     * Called when the user returns from LemonSqueezy checkout via the
     * statswrap://premium/verify?session_id=...&email=... deep link.
     * The server-side webhook is the source of truth, but this also
     * kicks a re-fetch so the UI updates without waiting for a Firestore push.
     */
    suspend fun onReturnFromCheckout(deepLink: Uri) {
        val email = deepLink.getQueryParameter("email")
        val sessionId = deepLink.getQueryParameter("session_id")
        if (email == null || sessionId == null) return

        // Link Firebase anonymous auth to that email if it matches
        // (so when the webhook writes to users/{uid}/subscription, we own that uid)
        try {
            if (auth.currentUser == null) {
                auth.signInAnonymously().await()
            }
            // Store the email on the user doc so webhook can match uid → email
            val uid = auth.currentUser?.uid ?: return
            firestore.collection("users").document(uid)
                .set(mapOf("email" to email), com.google.firebase.firestore.SetOptions.merge())
                .await()
            refreshFromFirestore(uid)
        } catch (t: Throwable) {
            // Silent fail — webhook will catch up on next sync
        }
    }

    /** For the "Restore purchases" button. */
    suspend fun restore(): Boolean {
        refresh()
        return _status.value.isPaid
    }

    private suspend fun refreshFromFirestore(uid: String) {
        try {
            val doc = firestore.collection("users").document(uid)
                .collection("subscription").document("current")
                .get()
                .await()

            if (!doc.exists()) {
                _status.value = SubscriptionStatus()
                writeLocal(_status.value)
                return
            }

            val tier = doc.getString("tier")?.let { runCatching { SubscriptionTier.valueOf(it) }.getOrNull() }
                ?: SubscriptionTier.FREE
            val isActive = doc.getBoolean("isActive") ?: false
            val renewsAt = doc.getLong("renewsAt")
            val lsSub = doc.getString("lemonSqueezySubscriptionId")
            val lsCust = doc.getString("lemonSqueezyCustomerId")
            val variant = doc.getString("variantName")
            val email = doc.getString("customerEmail")

            val newStatus = SubscriptionStatus(
                tier = tier,
                isActive = isActive,
                renewsAt = renewsAt,
                lemonSqueezySubscriptionId = lsSub,
                lemonSqueezyCustomerId = lsCust,
                variantName = variant,
                customerEmail = email,
                updatedAt = System.currentTimeMillis()
            )
            _status.value = newStatus
            writeLocal(newStatus)
        } catch (t: Throwable) {
            // Keep cached status if offline
        }
    }

    private suspend fun readLocal(): SubscriptionStatus {
        val prefs = context.subscriptionStore.data.first()
        val tier = prefs[KEY_TIER]?.let { runCatching { SubscriptionTier.valueOf(it) }.getOrNull() }
            ?: SubscriptionTier.FREE
        val isActive = tier != SubscriptionTier.FREE
        return SubscriptionStatus(
            tier = tier,
            isActive = isActive,
            lemonSqueezySubscriptionId = prefs[KEY_LS_SUB_ID],
            lemonSqueezyCustomerId = prefs[KEY_LS_CUST_ID],
            variantName = prefs[KEY_VARIANT],
            renewsAt = prefs[KEY_RENEWS_AT]?.toLongOrNull(),
            customerEmail = prefs[KEY_CUSTOMER_EMAIL],
            updatedAt = System.currentTimeMillis()
        )
    }

    private suspend fun writeLocal(s: SubscriptionStatus) {
        context.subscriptionStore.edit { p ->
            p[KEY_TIER] = s.tier.name
            p[KEY_LS_SUB_ID] = s.lemonSqueezySubscriptionId ?: ""
            p[KEY_LS_CUST_ID] = s.lemonSqueezyCustomerId ?: ""
            p[KEY_VARIANT] = s.variantName ?: ""
            s.renewsAt?.let { p[KEY_RENEWS_AT] = it.toString() }
            p[KEY_CUSTOMER_EMAIL] = s.customerEmail ?: ""
        }
    }
}
