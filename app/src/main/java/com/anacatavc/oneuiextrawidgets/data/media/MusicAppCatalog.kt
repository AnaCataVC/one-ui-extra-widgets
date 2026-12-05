package com.anacatavc.oneuiextrawidgets.data.media

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

data class LaunchableApp(
    val packageName: String,
    val label: String,
    val isMusicApp: Boolean
)

/**
 * Music apps first (they are what the Play button is for), then everything else so an app that
 * does not advertise itself as a music player can still be chosen; alphabetical within each group.
 */
internal fun sortLaunchableApps(apps: List<LaunchableApp>): List<LaunchableApp> =
    apps.distinctBy { it.packageName }
        .sortedWith(compareByDescending<LaunchableApp> { it.isMusicApp }.thenBy { it.label.lowercase() })

/**
 * Lists apps the user can pick for the retro players' Play button. Package visibility for these
 * queries comes from the `<queries>` block in the manifest.
 */
object MusicAppCatalog {

    private const val MEDIA_BROWSER_SERVICE = "android.media.browse.MediaBrowserService"

    fun loadLaunchableApps(context: Context): List<LaunchableApp> {
        val pm = context.packageManager
        val musicPackages = buildSet {
            pm.queryIntentServices(Intent(MEDIA_BROWSER_SERVICE), 0)
                .forEach { add(it.serviceInfo.packageName) }
            pm.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC),
                0
            ).forEach { add(it.activityInfo.packageName) }
        }
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launcherIntent, 0)
            .map { it.activityInfo.packageName }
            .filter { it != context.packageName }
            .map { pkg ->
                LaunchableApp(
                    packageName = pkg,
                    label = appLabel(pm, pkg) ?: pkg,
                    isMusicApp = pkg in musicPackages
                )
            }
        return sortLaunchableApps(apps)
    }

    fun appLabel(pm: PackageManager, packageName: String): String? =
        runCatching {
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        }.getOrNull()

    fun appIcon(pm: PackageManager, packageName: String): Drawable? =
        runCatching { pm.getApplicationIcon(packageName) }.getOrNull()
}
