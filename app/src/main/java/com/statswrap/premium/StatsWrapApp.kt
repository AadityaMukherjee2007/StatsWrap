package com.statswrap.premium

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * App-level Application. Hilt entry point AND host of the PremiumManager
 * singleton. The MainActivity uses this to resolve the SubscriptionRepository
 * and open LemonSqueezy checkouts.
 */
@HiltAndroidApp
class StatsWrapApp : Application(), PremiumHost {

    override lateinit var premiumManager: PremiumManager
        private set

    override fun onCreate() {
        super.onCreate()
        // PremiumManager is Hilt-injected; the Hilt-generated component
        // will resolve it. We lazily pull from a holder so the host interface
        // works without DI gymnastics in Compose previews.
        premiumManager = PremiumManagerComponent.get(this)
    }
}

/** Manual DI glue — keeps premium/ decoupled from the rest of the codebase. */
object PremiumManagerComponent {
    fun create(context: android.content.Context): PremiumManager {
        val repo = SubscriptionRepository(context.applicationContext)
        return PremiumManager(context.applicationContext, repo)
    }

    private var cached: PremiumManager? = null
    fun get(context: android.content.Context): PremiumManager =
        cached ?: create(context).also { cached = it }
}
