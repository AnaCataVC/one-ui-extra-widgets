package com.anacatavc.oneuiextrawidgets.widgets.music

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.glance.action.Action
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import com.anacatavc.oneuiextrawidgets.data.media.ActiveMediaState

internal enum class PlayTapTarget {
    TOGGLE_SESSION,
    LAUNCH_PREFERRED_APP
}

/**
 * Decides what the retro players' Play button does.
 *
 * The preferred app is opened unless a session is already playing or belongs to that same app:
 * in both cases the button must keep working as a plain play/pause toggle so Pause stays reachable.
 * A paused session from another app (a video, a podcast) does not block the launch, otherwise the
 * configured app would almost never open.
 */
internal fun resolvePlayTapTarget(
    preferredPackage: String?,
    isPreferredLaunchable: Boolean,
    activePackage: String,
    isPlaying: Boolean
): PlayTapTarget {
    val canLaunch = !preferredPackage.isNullOrBlank() && isPreferredLaunchable
    val sessionOwnsPlay = isPlaying || activePackage == preferredPackage
    return if (canLaunch && !sessionOwnsPlay) PlayTapTarget.LAUNCH_PREFERRED_APP else PlayTapTarget.TOGGLE_SESSION
}

internal fun buildPreferredAppLaunchIntent(context: Context, packageName: String?): Intent? {
    if (packageName.isNullOrBlank()) return null
    return context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    }
}

/**
 * Glance action for the Play button. Launching is a direct activity PendingIntent rather than a
 * `startActivity` call inside an [androidx.glance.appwidget.action.ActionCallback], because the
 * callback runs as a background broadcast and Android blocks activity starts from there.
 */
internal fun resolvePlayAction(media: ActiveMediaState, preferredPackage: String?, launchIntent: Intent?): Action =
    when (
        resolvePlayTapTarget(
            preferredPackage = preferredPackage,
            isPreferredLaunchable = launchIntent != null,
            activePackage = media.packageName,
            isPlaying = media.isPlaying
        )
    ) {
        PlayTapTarget.LAUNCH_PREFERRED_APP -> actionStartActivity(requireNotNull(launchIntent))
        PlayTapTarget.TOGGLE_SESSION -> actionRunCallback<PlayPauseAction>()
    }

@Composable
internal fun rememberPlayAction(context: Context, media: ActiveMediaState, preferredPackage: String?): Action {
    val launchIntent = remember(preferredPackage) { buildPreferredAppLaunchIntent(context, preferredPackage) }
    return resolvePlayAction(media, preferredPackage, launchIntent)
}
