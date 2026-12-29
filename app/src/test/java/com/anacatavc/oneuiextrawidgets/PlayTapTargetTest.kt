package com.anacatavc.oneuiextrawidgets

import com.anacatavc.oneuiextrawidgets.widgets.music.InfoClickTarget
import com.anacatavc.oneuiextrawidgets.widgets.music.PlayTapTarget
import com.anacatavc.oneuiextrawidgets.widgets.music.resolveInfoClickTarget
import com.anacatavc.oneuiextrawidgets.widgets.music.resolvePlayTapTarget
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayTapTargetTest {

    private val spotify = "com.spotify.music"

    @Test
    fun `without a preferred app and nothing to control Play opens the picker`() {
        assertEquals(
            PlayTapTarget.OPEN_MUSIC_APP_PICKER,
            resolvePlayTapTarget(null, isPreferredLaunchable = false, activePackage = "", isPlaying = false)
        )
    }

    @Test
    fun `without a preferred app Play toggles an existing session`() {
        assertEquals(
            PlayTapTarget.TOGGLE_SESSION,
            resolvePlayTapTarget(null, isPreferredLaunchable = false, activePackage = spotify, isPlaying = false)
        )
    }

    @Test
    fun `an uninstalled preferred app opens the picker when nothing is playing`() {
        assertEquals(
            PlayTapTarget.OPEN_MUSIC_APP_PICKER,
            resolvePlayTapTarget(spotify, isPreferredLaunchable = false, activePackage = "", isPlaying = false)
        )
    }

    @Test
    fun `an uninstalled preferred app falls back to toggling an existing session`() {
        assertEquals(
            PlayTapTarget.TOGGLE_SESSION,
            resolvePlayTapTarget(spotify, isPreferredLaunchable = false, activePackage = "com.other", isPlaying = true)
        )
    }

    @Test
    fun `no active session launches the preferred app`() {
        assertEquals(
            PlayTapTarget.LAUNCH_PREFERRED_APP,
            resolvePlayTapTarget(spotify, isPreferredLaunchable = true, activePackage = "", isPlaying = false)
        )
    }

    @Test
    fun `a paused session from another app still launches the preferred app`() {
        assertEquals(
            PlayTapTarget.LAUNCH_PREFERRED_APP,
            resolvePlayTapTarget(
                spotify,
                isPreferredLaunchable = true,
                activePackage = "com.google.android.youtube",
                isPlaying = false
            )
        )
    }

    @Test
    fun `a paused session of the preferred app resumes instead of relaunching`() {
        assertEquals(
            PlayTapTarget.TOGGLE_SESSION,
            resolvePlayTapTarget(spotify, isPreferredLaunchable = true, activePackage = spotify, isPlaying = false)
        )
    }

    @Test
    fun `anything playing keeps Play as a pause toggle`() {
        assertEquals(
            PlayTapTarget.TOGGLE_SESSION,
            resolvePlayTapTarget(
                spotify,
                isPreferredLaunchable = true,
                activePackage = "com.sec.android.app.music",
                isPlaying = true
            )
        )
    }

    @Test
    fun `info click opens notification settings when access is missing`() {
        assertEquals(
            InfoClickTarget.NOTIFICATION_SETTINGS,
            resolveInfoClickTarget(
                hasNotificationAccess = false,
                isActiveLaunchable = true,
                isPreferredLaunchable = true
            )
        )
    }

    @Test
    fun `info click prefers the active music app over the preferred app`() {
        assertEquals(
            InfoClickTarget.ACTIVE_MUSIC_APP,
            resolveInfoClickTarget(
                hasNotificationAccess = true,
                isActiveLaunchable = true,
                isPreferredLaunchable = true
            )
        )
    }

    @Test
    fun `info click falls back to preferred music app when no active app is launchable`() {
        assertEquals(
            InfoClickTarget.PREFERRED_MUSIC_APP,
            resolveInfoClickTarget(
                hasNotificationAccess = true,
                isActiveLaunchable = false,
                isPreferredLaunchable = true
            )
        )
    }

    @Test
    fun `info click falls back to widget app menu when no music app is launchable`() {
        assertEquals(
            InfoClickTarget.WIDGET_APP_MENU,
            resolveInfoClickTarget(
                hasNotificationAccess = true,
                isActiveLaunchable = false,
                isPreferredLaunchable = false
            )
        )
    }
}
