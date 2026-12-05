package com.anacatavc.oneuiextrawidgets

import com.anacatavc.oneuiextrawidgets.data.media.LaunchableApp
import com.anacatavc.oneuiextrawidgets.data.media.sortLaunchableApps
import org.junit.Assert.assertEquals
import org.junit.Test

class MusicAppCatalogTest {

    @Test
    fun `music apps come first, then alphabetical, without duplicates`() {
        val apps = listOf(
            LaunchableApp("com.android.chrome", "Chrome", isMusicApp = false),
            LaunchableApp("com.spotify.music", "Spotify", isMusicApp = true),
            LaunchableApp("com.android.calendar", "calendar", isMusicApp = false),
            LaunchableApp("com.google.android.apps.youtube.music", "YouTube Music", isMusicApp = true),
            LaunchableApp("com.spotify.music", "Spotify", isMusicApp = true),
            LaunchableApp("com.sec.android.app.music", "Samsung Music", isMusicApp = true)
        )

        val sorted = sortLaunchableApps(apps).map { it.label }

        assertEquals(
            listOf("Samsung Music", "Spotify", "YouTube Music", "calendar", "Chrome"),
            sorted
        )
    }
}
