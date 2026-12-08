# Foldable & Dual-Screen Compatibility Architecture (Galaxy Z Flip 8 / One UI 9)

This document summarizes the technical research and architectural implementation for supporting **dual-screen foldable smartphones**—with a primary focus on the **Samsung Galaxy Z Flip 8** (`Android 17` / `One UI 9`) and backward compatibility across **Galaxy Z Flip 5–7** (`One UI 6.1–8.5`) and **Galaxy Z Fold** devices.

---

## 1. Dual-Screen Hardware & OS Profile (Galaxy Z Flip 8)

| Layer | Specification | Architectural Implication |
| :--- | :--- | :--- |
| **OS & Skin** | Android 17 + One UI 9 | Fully compatible with `compileSdk = 36` / `targetSdk = 36` (Android 16) via Jetpack Glance `1.1.1`. |
| **Main Inner Display** | 6.9" FHD+ Dynamic LTPO AMOLED 2X (`1080 × 2520 px`, ~21:9, 1–120 Hz) | Taller home-screen grid cells; `SizeMode.Exact` + `resizeMode="horizontal\|vertical"` adapt cleanly. |
| **Cover Screen (FlexWindow)** | 4.1" Super AMOLED (`948 × 1048 px`, ~342 PPI, ~`444 × 491 dp`, 60/120 Hz) | Dedicated secondary display (`displayId = 1`); requires explicit Samsung `sub_screen` provider metadata. |
| **Connectivity & SoC** | 5G, Wi-Fi 7 (`802.11be`), Bluetooth 5.4; Snapdragon 8 Elite Gen 5 / Exynos 2600 | Standard Android `TelephonyManager` / `WifiManager` / `MediaSessionManager` APIs remain compatible. |

---

## 2. How Samsung FlexWindow (`sub_screen`) Widgets Work

Unlike standard Android home-screen widgets (`android:widgetCategory="home_screen"`), Samsung's clamshell cover screen (**FlexWindow**) filters third-party widgets using two requirements:

1. **Samsung Provider Metadata (`sub_screen`):**
   Each `<receiver>` in `AndroidManifest.xml` must declare Samsung's secondary metadata tag alongside `android.appwidget.provider`:
   ```xml
   <meta-data
       android:name="com.samsung.android.appwidget.provider"
       android:resource="@xml/samsung_sub_screen_provider" />
   ```
   where `app/src/main/res/xml/samsung_sub_screen_provider.xml` contains:
   ```xml
   <samsung-appwidget-provider display="sub_screen" />
   ```
2. **Keyguard Widget Category:**
   The standard `appwidget-provider` XML must include `keyguard` in `android:widgetCategory`:
   ```xml
   android:widgetCategory="home_screen|keyguard"
   ```

### FlexWindow Slot Sizing (`2×2` and `4×2`)
On Samsung FlexWindow, third-party widgets are non-resizable and render at their declared default `targetCellWidth` × `targetCellHeight` (restricted to `2×2` and `4×2` slots; `×1` and `3×1` defaults are filtered out by the cover-screen picker).

Because **One UI Extra Widgets** uses `SizeMode.Exact` and reads `LocalSize.current`, all 11 cover-screen widgets default to either **`2×2`** or **`4×2`** while preserving smaller `minResizeWidth`/`minResizeHeight` bounds for the main inner display:
- **`4×2` cover-screen widgets** (`IpodClassicWidget`, `RetroMp3Widget`, `CassetteWalkmanWidget`, `OneUiMoonPhaseWidget`, `OneUiAstrologyWidget`) render in their `WIDE` / `EXPANDED` layouts with full artwork, progress bars, and details.
- **`2×2` cover-screen widgets** (`DiscmanWidget`, `OneUiWeatherOverviewWidget`, `OneUiNetworkWidget`, `OneUiBatteryThermalWidget`, `OneUiSunArcWidget`, `OneUiStargazingWidget`) render in their balanced `SQUARE` / `COMPACT` 2×2 layouts.
- **1×1 micro-pills** (`OneUiRainWidget`, `OneUiAqiWidget`, `OneUiUvWidget`) remain scoped to `home_screen` only; `OneUiWeatherOverviewWidget` combines Rain, AQI, UV, and Lunar Illumination into a single 2×2 cover-screen card.

### Firmware & Launcher Fallbacks
- On supported Galaxy Z Flip devices, users enable cover-screen widgets under **Settings → Cover screen → Widgets**.
- On devices or firmware builds where the native widget picker restricts third-party entries, users can still run the full companion app or widgets on the cover display via **Good Lock → MultiStar → I ♡ Galaxy Foldable → Launcher Widget** or third-party cover-screen hosts.

---

## 3. Dual-Screen Implementation in This Repository

### Widgets Enabled on FlexWindow (`sub_screen`)
| Widget | Receiver | Provider XML | Cover Slot & Behavior |
| :--- | :--- | :--- | :--- |
| **iPod Classic** | `IpodClassicWidgetReceiver` | `widget_music_ipod_info.xml` | `4×2` (`WIDE` mode: album art LCD + progress bar + Click Wheel). |
| **2000s USB MP3 Stick** | `RetroMp3WidgetReceiver` | `widget_music_mp3_info.xml` | `4×2` (cyan track readout, 5-bar EQ, and ergonomic controls). |
| **Circular CD Discman** | `DiscmanWidgetReceiver` | `widget_music_discman_info.xml` | `2×2` (1:1 circular body with cyan LCD & 4-button transport row). |
| **80s/90s Cassette Walkman** | `CassetteWalkmanWidgetReceiver` | `widget_music_cassette_info.xml` | `4×2` (`WIDE` mode: tape deck, J-card label, and 4 transport keys). |
| **5G & Wi-Fi Network Quality** | `OneUiNetworkWidgetReceiver` | `widget_network_info.xml` | `2×2` (`SQUARE` mode: 5G/Wi-Fi signal bars, carrier, and link speed). |
| **Battery Thermal & Health** | `OneUiBatteryThermalWidgetReceiver` | `widget_battery_thermal_info.xml` | `2×2` (`SQUARE` mode: temperature gauge, voltage/current, and power draw). |
| **Combined Weather Overview** | `OneUiWeatherOverviewWidgetReceiver` | `widget_weather_overview_info.xml` | `2×2` (all 4 tiles: Rain %, AQI, UV, Lunar % using `defaultWeight().fillMaxHeight()`). |
| **Scientific Lunar Phase** | `OneUiMoonPhaseWidgetReceiver` | `widget_weather_moon_info.xml` | `4×2` (`EXPANDED` mode: lunar phase sphere, synodic age, and elongation). |
| **Solar Arc & Golden Hour** | `OneUiSunArcWidgetReceiver` | `widget_weather_sun_arc_info.xml` | `2×2` (`SQUARE` mode: solar elevation curve, light phase, and sunrise/sunset). |
| **Night Sky & Stargazing** | `OneUiStargazingWidgetReceiver` | `widget_weather_stargazing_info.xml` | `2×2` (`SQUARE` mode: sky clarity score, cloud cover, and visible planets). |
| **Astrology: Transits & Retrogrades** | `OneUiAstrologyWidgetReceiver` | `widget_astrology_info.xml` | `4×2` (`EXPANDED` mode: Mercury orbital emblem, Sun/Moon signs, and 5-planet strip). |

### App Continuity, Flex Mode & Multi-Window
To ensure smooth transitions when folding/unfolding, entering **Flex Mode** (hinge opened 75°–115°), or launching in split-screen/pop-up view:
- Both `MainActivity` and `WidgetConfigActivity` in `AndroidManifest.xml` declare:
  - `android:configChanges="screenSize|smallestScreenSize|screenLayout"`
  - `android:resizeableActivity="true"`
- When launching activities programmatically from cover-screen widgets, Android's `ActivityOptions.setLaunchDisplayId(displayId)` distinguishes between the main inner display (`0`) and the cover display (`1`); by default, tapping a widget lets One UI route the companion app to the active or unfolded display cleanly.
