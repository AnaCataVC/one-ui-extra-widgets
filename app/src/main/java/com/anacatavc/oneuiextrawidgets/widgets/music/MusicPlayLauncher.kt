package com.anacatavc.oneuiextrawidgets.widgets.music

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.glance.action.Action
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import com.anacatavc.oneuiextrawidgets.MainActivity
import com.anacatavc.oneuiextrawidgets.data.media.ActiveMediaState

internal enum class PlayTapTarget {
    TOGGLE_SESSION,
    LAUNCH_PREFERRED_APP,
    OPEN_MUSIC_APP_PICKER
}

/**
 * Decides what the retro players' Play button does.
 *
 * The preferred app is opened unless a session is already playing or belongs to that same app:
 * in both cases the button must keep working as a plain play/pause toggle so Pause stays reachable.
 * A paused session from another app (a video, a podcast) does not block the launch, otherwise the
 * configured app would almost never open.
 *
 * With no launchable app chosen and no session to control, a toggle would do nothing at all, so Play
 * opens the picker instead: that is how the user discovers the setting.
 */
internal fun resolvePlayTapTarget(
    preferredPackage: String?,
    isPreferredLaunchable: Boolean,
    activePackage: String,
    isPlaying: Boolean
): PlayTapTarget {
    val canLaunch = !preferredPackage.isNullOrBlank() && isPreferredLaunchable
    val sessionOwnsPlay = isPlaying || activePackage == preferredPackage
    val hasSession = isPlaying || activePackage.isNotEmpty()
    return when {
        canLaunch && !sessionOwnsPlay -> PlayTapTarget.LAUNCH_PREFERRED_APP
        !canLaunch && !hasSession -> PlayTapTarget.OPEN_MUSIC_APP_PICKER
        else -> PlayTapTarget.TOGGLE_SESSION
    }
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
internal fun resolvePlayAction(
    media: ActiveMediaState,
    preferredPackage: String?,
    launchIntent: Intent?,
    pickerIntent: Intent
): Action =
    when (
        resolvePlayTapTarget(
            preferredPackage = preferredPackage,
            isPreferredLaunchable = launchIntent != null,
            activePackage = media.packageName,
            isPlaying = media.isPlaying
        )
    ) {
        PlayTapTarget.LAUNCH_PREFERRED_APP -> actionStartActivity(requireNotNull(launchIntent))
        PlayTapTarget.OPEN_MUSIC_APP_PICKER -> actionStartActivity(pickerIntent)
        PlayTapTarget.TOGGLE_SESSION -> actionRunCallback<PlayPauseAction>()
    }

// Own action so the PendingIntent is not merged with the Menu button's, which differs only by extras.
internal fun buildMusicAppPickerIntent(context: Context): Intent =
    buildMenuIntent(context)
        .setAction(MainActivity.ACTION_OPEN_MUSIC_APP_PICKER)
        .putExtra(MainActivity.EXTRA_OPEN_MUSIC_APP_PICKER, true)

@Composable
internal fun rememberPlayAction(context: Context, media: ActiveMediaState, preferredPackage: String?): Action {
    val launchIntent = remember(preferredPackage) { buildPreferredAppLaunchIntent(context, preferredPackage) }
    val pickerIntent = remember { buildMusicAppPickerIntent(context) }
    return resolvePlayAction(media, preferredPackage, launchIntent, pickerIntent)
}

internal enum class InfoClickTarget {
    NOTIFICATION_SETTINGS,
    ACTIVE_MUSIC_APP,
    PREFERRED_MUSIC_APP,
    WIDGET_APP_MENU
}

/**
 * Decides what tapping a music widget's display/info surface opens.
 */
internal fun resolveInfoClickTarget(
    hasNotificationAccess: Boolean,
    isActiveLaunchable: Boolean,
    isPreferredLaunchable: Boolean
): InfoClickTarget = when {
    !hasNotificationAccess -> InfoClickTarget.NOTIFICATION_SETTINGS
    isActiveLaunchable -> InfoClickTarget.ACTIVE_MUSIC_APP
    isPreferredLaunchable -> InfoClickTarget.PREFERRED_MUSIC_APP
    else -> InfoClickTarget.WIDGET_APP_MENU
}

@Composable
internal fun rememberInfoClickIntent(
    context: Context,
    media: ActiveMediaState,
    preferredPackage: String?,
    menuIntent: Intent,
    notifSettingsIntent: Intent
): Intent {
    val activeIntent = remember(media.packageName) {
        buildPreferredAppLaunchIntent(context, media.packageName)
    }
    val preferredIntent = remember(preferredPackage) {
        buildPreferredAppLaunchIntent(context, preferredPackage)
    }
    return when (
        resolveInfoClickTarget(
            hasNotificationAccess = media.hasNotificationAccess,
            isActiveLaunchable = activeIntent != null,
            isPreferredLaunchable = preferredIntent != null
        )
    ) {
        InfoClickTarget.NOTIFICATION_SETTINGS -> notifSettingsIntent
        InfoClickTarget.ACTIVE_MUSIC_APP -> requireNotNull(activeIntent)
        InfoClickTarget.PREFERRED_MUSIC_APP -> requireNotNull(preferredIntent)
        InfoClickTarget.WIDGET_APP_MENU -> menuIntent
    }
}
