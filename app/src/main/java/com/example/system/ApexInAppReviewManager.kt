package com.example.system

import android.app.Activity
import android.content.Intent
import android.net.Uri
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Wraps the official Google Play In-App Review API with a safe fallback to the Play Store listing
 * if the Play In-App Review sheet cannot be displayed (e.g., sideloaded or offline).
 */
object ApexInAppReviewManager {

    fun launchInAppReview(
        activity: Activity,
        onFlowFinished: () -> Unit = {}
    ) {
        runCatching {
            val reviewManager = ReviewManagerFactory.create(activity)
            val request = reviewManager.requestReviewFlow()
            request.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val reviewInfo = task.result
                    val flow = reviewManager.launchReviewFlow(activity, reviewInfo)
                    flow.addOnCompleteListener {
                        onFlowFinished()
                    }
                } else {
                    openPlayStoreListingFallback(activity)
                    onFlowFinished()
                }
            }
        }.onFailure {
            openPlayStoreListingFallback(activity)
            onFlowFinished()
        }
    }

    private fun openPlayStoreListingFallback(activity: Activity) {
        val pkg = activity.packageName
        runCatching {
            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activity.startActivity(marketIntent)
        }.onFailure {
            runCatching {
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$pkg")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                activity.startActivity(webIntent)
            }
        }
    }
}
