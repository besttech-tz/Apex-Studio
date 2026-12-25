package com.example.system

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.domain.ApexBillingPlanOption
import com.example.domain.ApexMonetizationEngine
import com.example.domain.ApexPlanTier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class ResolvedBillingOffer(
    val option: ApexBillingPlanOption,
    val formattedPrice: String,
    val billingNote: String,
    val hasLivePlayDetails: Boolean,
    val hasFreeTrialOffer: Boolean = option == ApexBillingPlanOption.YEARLY
)

data class ApexBillingUiState(
    val isConnected: Boolean = false,
    val isLoading: Boolean = false,
    val offers: Map<ApexBillingPlanOption, ResolvedBillingOffer> = defaultFallbackOffers(),
    val activePlanTier: ApexPlanTier = ApexPlanTier.FREE,
    val statusMessage: String? = null
) {
    companion object {
        fun defaultFallbackOffers(): Map<ApexBillingPlanOption, ResolvedBillingOffer> =
            ApexBillingPlanOption.entries.associateWith { opt ->
                ResolvedBillingOffer(
                    option = opt,
                    formattedPrice = opt.fallbackPriceLabel,
                    billingNote = opt.fallbackBillingNote,
                    hasLivePlayDetails = false,
                    hasFreeTrialOffer = opt == ApexBillingPlanOption.YEARLY
                )
            }
    }
}

/**
 * Production Google Play Billing Library v7 controller supporting:
 * - Subscriptions (Monthly & Annual with 7-day free trial offer token resolution)
 * - One-time In-App Purchase (Founder Lifetime)
 * - Automatic purchase acknowledgement & Restore Purchases across SUBS + INAPP
 * - Safe, crash-free fallback display pricing when Play Store billing is unavailable locally.
 */
class ApexBillingManager(
    context: Context,
    private val onEntitlementUpdated: (ApexPlanTier) -> Unit
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext

    private val _billingState = MutableStateFlow(ApexBillingUiState())
    val billingState: StateFlow<ApexBillingUiState> = _billingState.asStateFlow()

    private val liveProductDetails = ConcurrentHashMap<String, ProductDetails>()
    private val ownedProductsLock = Any()
    private val activeOwnedProducts = mutableSetOf<String>()

    private val billingClient: BillingClient? = runCatching {
        BillingClient.newBuilder(appContext)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .enablePrepaidPlans()
                    .build()
            )
            .build()
    }.getOrNull()

    fun startConnection() {
        val client = billingClient ?: return
        if (client.isReady) {
            queryAllProductsAndPurchases()
            return
        }
        _billingState.update { it.copy(isLoading = true) }
        runCatching {
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _billingState.update { it.copy(isConnected = true, isLoading = false) }
                        queryAllProductsAndPurchases()
                    } else {
                        _billingState.update {
                            it.copy(
                                isConnected = false,
                                isLoading = false
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _billingState.update { it.copy(isConnected = false) }
                }
            })
        }.onFailure {
            _billingState.update { it.copy(isConnected = false, isLoading = false) }
        }
    }

    fun queryAllProductsAndPurchases() {
        querySubscriptionProducts()
        queryLifetimeProduct()
        refreshOwnedPurchases(showFeedbackIfNone = false)
    }

    private fun querySubscriptionProducts() {
        val client = billingClient ?: return
        if (!client.isReady) return
        val subProducts = listOf(
            ApexBillingPlanOption.YEARLY,
            ApexBillingPlanOption.MONTHLY
        ).map { opt ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(opt.productId)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(subProducts)
            .build()
        client.queryProductDetailsAsync(params) { billingResult, productDetailsList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                productDetailsList.forEach { details ->
                    liveProductDetails[details.productId] = details
                    val opt = ApexBillingPlanOption.fromProductId(details.productId) ?: return@forEach
                    val bestOffer = selectPreferredSubOffer(details)
                    val recurringPhase = bestOffer?.pricingPhases?.pricingPhaseList?.lastOrNull()
                    val hasTrial = bestOffer?.pricingPhases?.pricingPhaseList?.any { it.priceAmountMicros == 0L } == true
                    val formatted = recurringPhase?.formattedPrice ?: opt.fallbackPriceLabel
                    val suffix = if (opt == ApexBillingPlanOption.YEARLY) " / yr" else " / mo"
                    val displayPrice = if (formatted.contains("/")) formatted else "$formatted$suffix"
                    val note = when {
                        hasTrial && opt == ApexBillingPlanOption.YEARLY ->
                            "7-day free trial, then $formatted/year • Cancel anytime"
                        opt == ApexBillingPlanOption.YEARLY ->
                            "Billed annually at $formatted • Cancel anytime"
                        else ->
                            "Billed monthly at $formatted • Cancel anytime"
                    }
                    _billingState.update { state ->
                        val updatedOffers = state.offers.toMutableMap()
                        updatedOffers[opt] = ResolvedBillingOffer(
                            option = opt,
                            formattedPrice = displayPrice,
                            billingNote = note,
                            hasLivePlayDetails = true,
                            hasFreeTrialOffer = hasTrial
                        )
                        state.copy(offers = updatedOffers)
                    }
                }
            }
        }
    }

    private fun queryLifetimeProduct() {
        val client = billingClient ?: return
        if (!client.isReady) return
        val inAppProduct = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(ApexBillingPlanOption.LIFETIME.productId)
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(inAppProduct))
            .build()
        client.queryProductDetailsAsync(params) { billingResult, productDetailsList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                productDetailsList.firstOrNull()?.let { details ->
                    liveProductDetails[details.productId] = details
                    val formatted = details.oneTimePurchaseOfferDetails?.formattedPrice
                        ?: ApexBillingPlanOption.LIFETIME.fallbackPriceLabel
                    _billingState.update { state ->
                        val updatedOffers = state.offers.toMutableMap()
                        updatedOffers[ApexBillingPlanOption.LIFETIME] = ResolvedBillingOffer(
                            option = ApexBillingPlanOption.LIFETIME,
                            formattedPrice = "$formatted once",
                            billingNote = "One-time Google Play purchase — own Apex Pro forever",
                            hasLivePlayDetails = true,
                            hasFreeTrialOffer = false
                        )
                        state.copy(offers = updatedOffers)
                    }
                }
            }
        }
    }

    fun refreshOwnedPurchases(showFeedbackIfNone: Boolean = false) {
        val client = billingClient
        if (client == null || !client.isReady) {
            if (showFeedbackIfNone) {
                _billingState.update {
                    it.copy(statusMessage = "Google Play Billing is currently unavailable on this device.")
                }
            }
            return
        }
        synchronized(ownedProductsLock) {
            activeOwnedProducts.clear()
        }
        val completedQueries = AtomicInteger(0)

        fun finishCheck() {
            if (completedQueries.incrementAndGet() >= 2) {
                val snapshot = synchronized(ownedProductsLock) { activeOwnedProducts.toSet() }
                val resolved = ApexMonetizationEngine.resolveHighestTier(snapshot)
                _billingState.update {
                    it.copy(
                        activePlanTier = resolved,
                        isLoading = false,
                        statusMessage = when {
                            resolved.isPro && showFeedbackIfNone -> "Restored ${resolved.displayTitle}!"
                            showFeedbackIfNone -> "No active Google Play Pro purchases found for this account."
                            else -> it.statusMessage
                        }
                    )
                }
                onEntitlementUpdated(resolved)
            }
        }

        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        client.queryPurchasesAsync(subsParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.forEach { handleVerifiedPurchase(it) }
            }
            finishCheck()
        }

        val inAppParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        client.queryPurchasesAsync(inAppParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.forEach { handleVerifiedPurchase(it) }
            }
            finishCheck()
        }
    }

    fun launchPurchaseFlow(activity: Activity, option: ApexBillingPlanOption) {
        val client = billingClient
        if (client == null || !client.isReady) {
            _billingState.update {
                it.copy(
                    statusMessage = "Google Play Billing is unavailable right now. " +
                        "Please make sure you're signed into Google Play and try again."
                )
            }
            startConnection()
            return
        }

        val details = liveProductDetails[option.productId]
        if (details == null) {
            _billingState.update {
                it.copy(
                    statusMessage = "${option.title} checkout is currently unavailable on this build. " +
                        "Install from Google Play Store to start your Pro upgrade."
                )
            }
            queryAllProductsAndPurchases()
            return
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (option.isSubscription) {
            val offerToken = selectPreferredSubOffer(details)?.offerToken
            if (offerToken.isNullOrBlank()) {
                _billingState.update {
                    it.copy(statusMessage = "No active subscription offer found for ${option.title}.")
                }
                return
            }
            productParamsBuilder.setOfferToken(offerToken)
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        val result = client.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _billingState.update {
                it.copy(statusMessage = result.debugMessage.ifBlank { "Unable to open Google Play checkout." })
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val received = purchases.orEmpty()
                val hasPending = received.any { it.purchaseState == Purchase.PurchaseState.PENDING }
                received.forEach { purchase ->
                    handleVerifiedPurchase(purchase)
                }
                val snapshot = synchronized(ownedProductsLock) { activeOwnedProducts.toSet() }
                val resolved = ApexMonetizationEngine.resolveHighestTier(snapshot)
                _billingState.update {
                    it.copy(
                        activePlanTier = resolved,
                        statusMessage = when {
                            resolved.isPro -> "Welcome to ${resolved.displayTitle}!"
                            hasPending -> "Payment pending in Google Play — Apex Pro unlocks automatically once payment completes."
                            else -> null
                        }
                    )
                }
                onEntitlementUpdated(resolved)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _billingState.update { it.copy(statusMessage = "Checkout canceled — your Free plan stays active.") }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                refreshOwnedPurchases(showFeedbackIfNone = true)
            }
            else -> {
                _billingState.update {
                    it.copy(
                        statusMessage = billingResult.debugMessage.ifBlank {
                            "Google Play returned code ${billingResult.responseCode}."
                        }
                    )
                }
            }
        }
    }

    private fun handleVerifiedPurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        synchronized(ownedProductsLock) {
            activeOwnedProducts.addAll(purchase.products)
        }
        if (!purchase.isAcknowledged) {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient?.acknowledgePurchase(ackParams) { /* acknowledged */ }
        }
    }

    private fun selectPreferredSubOffer(details: ProductDetails): ProductDetails.SubscriptionOfferDetails? {
        val offers = details.subscriptionOfferDetails.orEmpty()
        if (offers.isEmpty()) return null
        // Prefer an eligible free-trial offer when available; otherwise fall back to base offer
        return offers.firstOrNull { offer ->
            offer.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L }
        } ?: offers.first()
    }

    fun clearStatusMessage() {
        _billingState.update { it.copy(statusMessage = null) }
    }

    fun endConnection() {
        runCatching { billingClient?.endConnection() }
    }
}
