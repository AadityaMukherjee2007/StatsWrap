package com.statswrap.premium

/**
 * Subscription tier the user is currently on.
 * Persisted in Firestore under `users/{uid}/subscription` by the LemonSqueezy webhook.
 */
enum class SubscriptionTier {
    FREE,
    PREMIUM,    // $2.99/mo or $19.99/yr
    TEAM        // $4.99/mo (future — group challenges)
}

data class SubscriptionStatus(
    val tier: SubscriptionTier = SubscriptionTier.FREE,
    val isActive: Boolean = false,
    val renewsAt: Long? = null,           // epoch millis, null if cancelled/lapsed
    val lemonSqueezySubscriptionId: String? = null,
    val lemonSqueezyCustomerId: String? = null,
    val customerEmail: String? = null,
    val variantName: String? = null,     // e.g., "Premium Monthly"
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isPremium: Boolean get() = isActive && tier == SubscriptionTier.PREMIUM
    val isTeam: Boolean get() = isActive && tier == SubscriptionTier.TEAM
    val isPaid: Boolean get() = isPremium || isTeam
}

/**
 * Feature gates that premium unlocks. Centralised so every screen asks one place
 * and we never sprinkle tier checks across the codebase.
 */
object FeatureGate {
    // FREE-tier limits
    const val FREE_CATEGORY_LIMIT = 5
    const val FREE_CARDS_PER_MONTH = 10
    const val FREE_TREND_DAYS = 30L
    const val FREE_INSIGHTS_PER_WEEK = 3

    // Branding
    const val FREE_CARD_HAS_WATERMARK = true
    const val FREE_PDF_EXPORT = false

    fun canCreateCategory(currentCount: Int, status: SubscriptionStatus): Boolean =
        status.isPaid || currentCount < FREE_CATEGORY_LIMIT

    fun canGenerateCard(cardsThisMonth: Int, status: SubscriptionStatus): Boolean =
        status.isPaid || cardsThisMonth < FREE_CARDS_PER_MONTH

    fun canViewFullTrend(periodDays: Long, status: SubscriptionStatus): Boolean =
        status.isPaid || periodDays <= FREE_TREND_DAYS

    fun canExportPdf(status: SubscriptionStatus): Boolean = status.isPaid || FREE_PDF_EXPORT

    fun shouldShowWatermark(status: SubscriptionStatus): Boolean =
        FREE_CARD_HAS_WATERMARK && !status.isPaid
}
