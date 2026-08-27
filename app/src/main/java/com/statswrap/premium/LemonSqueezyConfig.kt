package com.statswrap.premium

/**
 * LemonSqueezy checkout configuration.
 *
 * Two checkout links per tier. LemonSqueezy handles tax, invoicing, webhooks,
 * and the customer portal — we just deep-link users into the right checkout.
 *
 * Store-front URL example: https://statswrap.lemonsqueezy.com/billing/...
 */
object LemonSqueezyConfig {
    /** LemonSqueezy store slug, e.g. "statswrap" → https://statswrap.lemonsqueezy.com */
    const val STORE_SLUG = "statswrap"

    // === Checkout URLs (paste from LemonSqueezy Dashboard → Products → Share links) ===
    const val CHECKOUT_PREMIUM_MONTHLY = "https://statswrap.lemonsqueezy.com/checkout/buy/PREMIUM_MONTHLY_VARIANT_ID"
    const val CHECKOUT_PREMIUM_YEARLY  = "https://statswrap.lemonsqueezy.com/checkout/buy/PREMIUM_YEARLY_VARIANT_ID"
    const val CHECKOUT_TEAM_MONTHLY    = "https://statswrap.lemonsqueezy.com/checkout/buy/TEAM_MONTHLY_VARIANT_ID"

    /** Customer portal — LemonSqueezy hosts this; user can cancel / change card. */
    const val CUSTOMER_PORTAL_URL = "https://statswrap.lemonsqueezy.com/billing?expires=1"

    /** Where users learn about Premium on the marketing site. */
    const val MARKETING_PREMIUM_URL = "https://statswrap.app/premium"

    /**
     * Deep-link the app uses to verify a purchase. We open a custom scheme
     * like statswrap://premium/verify?session_id=...&email=...
     * The MainActivity reads it and calls SubscriptionRepository.verifyPurchase().
     */
    const val VERIFY_DEEPLINK_SCHEME = "statswrap"
    const val VERIFY_DEEPLINK_HOST   = "premium"

    /**
     * Webhook endpoint hosted on the marketing site / serverless function.
     * LemonSqueezy POSTs subscription_created / subscription_updated / subscription_cancelled events.
     * That endpoint validates the signature, then writes to Firestore
     * `users/{uid}/subscription`. The app reads from Firestore on launch and on resume.
     *
     * Example: https://statswrap.app/api/lemonsqueezy-webhook
     */
    const val WEBHOOK_URL = "https://statswrap.app/api/lemonsqueezy-webhook"

    /** Variant names to match when reading webhook payloads / customer portal. */
    object Variants {
        const val PREMIUM_MONTHLY = "Premium Monthly"
        const val PREMIUM_YEARLY  = "Premium Yearly"
        const val TEAM_MONTHLY    = "Team Monthly"
    }
}
