package it.maicol07.gamerlogue.core

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import co.touchlab.kermit.Logger
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.google.android.play.core.review.ReviewException
import com.google.android.play.core.review.ReviewManagerFactory

@Composable
actual fun rememberInAppReview(): (suspend () -> Unit)? {
    val activity = LocalActivity.current ?: return null
    return remember(activity) {
        if (activity.installer() != PLAY_STORE_PACKAGE) return@remember null
        val manager = ReviewManagerFactory.create(activity)
        suspend {
            // Nobody asked for the prompt: a Play Store that cannot show it is only logged.
            try {
                manager.launchReview(activity, manager.requestReview())
            } catch (e: ReviewException) {
                Logger.w(e) { "In-app review unavailable" }
            }
        }
    }
}
