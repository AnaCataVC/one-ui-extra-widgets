package com.anacatavc.oneuiextrawidgets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Regression tests for Samsung FlexWindow (`sub_screen`) widget eligibility
 * (restricted to the 3 full-4x4-ready widgets due to One UI SystemUI forcing 4x4 on third-party widgets)
 * and `OneUiWeatherOverviewWidget` 4-card Glance layout modifiers.
 */
class CoverScreenConfigTest {

    private val expectedCoverScreenWidgets = mapOf(
        ".widgets.weather.OneUiWeatherOverviewWidgetReceiver" to "widget_weather_overview_info.xml",
        ".widgets.astrology.OneUiAstrologyWidgetReceiver" to "widget_astrology_info.xml",
        ".widgets.music.DiscmanWidgetReceiver" to "widget_music_discman_info.xml"
    )

    private val expectedHomeOnlyWidgets = mapOf(
        ".widgets.weather.OneUiRainWidgetReceiver" to "widget_weather_rain_info.xml",
        ".widgets.weather.OneUiAqiWidgetReceiver" to "widget_weather_aqi_info.xml",
        ".widgets.weather.OneUiUvWidgetReceiver" to "widget_weather_uv_info.xml",
        ".widgets.weather.OneUiMoonPhaseWidgetReceiver" to "widget_weather_moon_info.xml",
        ".widgets.weather.OneUiSunArcWidgetReceiver" to "widget_weather_sun_arc_info.xml",
        ".widgets.weather.OneUiStargazingWidgetReceiver" to "widget_weather_stargazing_info.xml",
        ".widgets.music.IpodClassicWidgetReceiver" to "widget_music_ipod_info.xml",
        ".widgets.music.RetroMp3WidgetReceiver" to "widget_music_mp3_info.xml",
        ".widgets.music.CassetteWalkmanWidgetReceiver" to "widget_music_cassette_info.xml",
        ".widgets.network.OneUiNetworkWidgetReceiver" to "widget_network_info.xml",
        ".widgets.battery.OneUiBatteryThermalWidgetReceiver" to "widget_battery_thermal_info.xml"
    )

    @Test
    fun `only the 3 4x4-ready widgets declare Samsung sub_screen metadata and keyguard category`() {
        val manifestFile = resolveMainFile("AndroidManifest.xml")
        val xmlDir = resolveMainFile("res/xml")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(manifestFile)
        val receivers = doc.getElementsByTagName("receiver")

        val receiverMetaByName = mutableMapOf<String, Set<String>>()
        for (i in 0 until receivers.length) {
            val receiver = receivers.item(i) as Element
            val name = receiver.getAttribute("android:name")
            val metaNodes = receiver.getElementsByTagName("meta-data")
            val resources = mutableSetOf<String>()
            for (j in 0 until metaNodes.length) {
                val meta = metaNodes.item(j) as Element
                if (meta.getAttribute("android:name") == "com.samsung.android.appwidget.provider") {
                    resources += meta.getAttribute("android:resource")
                }
            }
            receiverMetaByName[name] = resources
        }

        for ((receiverName, xmlFileName) in expectedCoverScreenWidgets) {
            val subScreenMeta = receiverMetaByName[receiverName].orEmpty()
            assertTrue(
                "$receiverName must declare @xml/samsung_sub_screen_provider in AndroidManifest.xml",
                "@xml/samsung_sub_screen_provider" in subScreenMeta
            )
            val providerXml = File(xmlDir, xmlFileName).readText()
            assertTrue(
                "$xmlFileName must include keyguard in android:widgetCategory",
                providerXml.contains("android:widgetCategory=\"home_screen|keyguard\"")
            )
        }

        for ((receiverName, xmlFileName) in expectedHomeOnlyWidgets) {
            val subScreenMeta = receiverMetaByName[receiverName].orEmpty()
            assertTrue(
                "$receiverName must stay home_screen only so SystemUI does not force-stretch it to 4x4",
                subScreenMeta.isEmpty()
            )
            val providerXml = File(xmlDir, xmlFileName).readText()
            assertEquals(
                true,
                providerXml.contains("android:widgetCategory=\"home_screen\"")
            )
        }
    }

    @Test
    fun `weather overview tiles do not chain defaultWeight with fillMaxSize`() {
        val weatherWidgetsFile = resolveMainFile(
            "java/com/anacatavc/oneuiextrawidgets/widgets/weather/WeatherWidgets.kt"
        )
        val source = weatherWidgetsFile.readText()
        assertFalse(
            "Glance defaultWeight().fillMaxSize() overwrites WidthModifier(Expand) with Fill, hiding 2 of 4 cards",
            source.contains(".defaultWeight().fillMaxSize()")
        )
        assertTrue(
            "WeatherOverviewContent must use defaultWeight().fillMaxHeight() on OverviewMetricTile",
            source.contains("OverviewMetricTile(") && source.contains(".defaultWeight().fillMaxHeight()")
        )
    }

    private fun resolveMainFile(relativePath: String): File {
        val candidates = listOf(
            File("src/main/$relativePath"),
            File("app/src/main/$relativePath")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate src/main/$relativePath from ${File(".").absolutePath}")
    }
}
