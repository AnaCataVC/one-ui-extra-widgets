package com.anacatavc.oneuiextrawidgets

import com.anacatavc.oneuiextrawidgets.widgets.music.PlayTapTarget
import com.anacatavc.oneuiextrawidgets.widgets.music.resolvePlayTapTarget
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayTapTargetTest {

    private val spotify = "com.spotify.music"

    @Test
    fun `without a preferred app Play toggles the session`() {
        assertEquals(
            PlayTapTarget.TOGGLE_SESSION,
            resolvePlayTapTarget(null, isPreferredLaunchable = false, activePackage = "", isPlaying = false)
        )
    }

    @Test
    fun `a preferred app that cannot be launched falls back to toggling`() {
        assertEquals(
            PlayTapTarget.TOGGLE_SESSION,
            resolvePlayTapTarget(spotify, isPreferredLaunchable = false, activePackage = "", isPlaying = false)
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
}
