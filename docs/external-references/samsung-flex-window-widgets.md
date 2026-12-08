> **Created:** 2026-12-08
> **Last Updated:** 2026-12-08

# Samsung Galaxy Z Flip FlexWindow (`sub_screen`) Official Documentation & Sizing Constraints

## 1. Official Samsung Developer Documentation
Sources:
- [Samsung Developer — Galaxy Z Flex Window Guide](https://developer.samsung.com/galaxy-z/flex_window.html)
- [Samsung Developer Code Lab — Develop a widget for Flex Window](https://developer.samsung.com/codelab/galaxy-z/widget-flex-window.html)
- [Samsung Developer Blog — Best Practices of App Development for Various Screen Sizes](https://developer.samsung.com/sdp/blog/en/2024/01/09/best-practices-of-app-development-for-various-screen-sizespowered-by-good-lock)
- [Samsung Developer Forum — Third-party widget to get a smaller-than-4x4 slot in the Z Flip cover-screen widget picker](https://forum.developer.samsung.com/t/detail?id=18169-Third-party-widget-to-get-a-smaller-than-4x4-slot-in-the-Z-Flip-cover-screen-widget-picker)

### Official Manifest & Provider Requirements
Samsung's official Flex Window documentation specifies two XML resources per `<receiver>`:

1. **`AndroidManifest.xml` Metadata:**
   ```xml
   <receiver android:name=".MyWidgetProvider" android:exported="true">
       <intent-filter>
           <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
       </intent-filter>
       <meta-data
           android:name="android.appwidget.provider"
           android:resource="@xml/widget_info" />
       <meta-data
           android:name="com.samsung.android.appwidget.provider"
           android:resource="@xml/samsung_sub_screen_provider" />
   </receiver>
   ```

2. **Samsung Secondary Provider XML (`@xml/samsung_sub_screen_provider`):**
   ```xml
   <samsung-appwidget-provider display="sub_screen" />
   ```
   *(Optional undocumented/community attribute seen on Z Flip5+: `privacyWidget="true"` for lock-screen privacy gating).*

3. **Standard `appwidget-provider` XML (`@xml/widget_info`):**
   Samsung's official documentation explicitly defines the Flex Window widget container dimensions as full-page:
   ```xml
   <appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
       android:minWidth="352dp"
       android:minHeight="339dp"
       android:resizeMode="horizontal|vertical"
       android:widgetCategory="keyguard" />
   ```
   *(Combining `home_screen|keyguard` allows the same widget receiver to appear on both the main inner launcher and the Flex Window cover screen).*

---

## 2. Platform Limitation: Mandatory `4×4` Slot for All Third-Party Widgets (One UI 6.1 – 9)

### Why `2×2` and `4×2` Slots Are Unavailable to Third-Party Apps
- On One UI 8 / 8.5 / 9, the Flex Window widget grid is backed by AOSP's **Communal Hub (Glanceable Hub)** inside `SystemUI.apk`.
- While Samsung's own first-party apps (Samsung Notes, Weather, Reminder, Recent Calls, SmartThings) can offer `2×2` and `4×2` tiles that share a single cover-screen page, **`SystemUI` enforces a package/signature allowlist for sub-4×4 grid spans**.
- **Every non-Samsung third-party app (including Spotify, Outlook, Google apps, and sideloaded/Play Store apps) is strictly allocated a single full-screen `4×4` cover-screen page (`~352 × 339 dp`)** regardless of `minWidth`, `minHeight`, `targetCellWidth`, `targetCellHeight`, `maxResizeWidth`, `maxResizeHeight`, or `widgetCategory="keyguard"`.
- Verified via `adb shell dumpsys appwidget`: Android registers the exact `2×2` or `4×2` `dp` dimensions from XML, yet Samsung's cover-screen widget host ignores `targetCellWidth`/`targetCellHeight` for third-party packages and always binds the widget `RemoteViews` at full `~352 × 339 dp` (`4×4`).

---

## 3. Architectural Implications & Design Solutions for `One UI Extra Widgets`

1. **Revert Main-Screen Default Sizes (`targetCellWidth` / `targetCellHeight`):**
   - Changing `targetCellWidth`/`targetCellHeight` in `widget_*_info.xml` has **zero effect** on Flex Window's `4×4` allocation, and only alters the default drop size on the **main inner screen**. Each widget should keep its natural main-screen default (`2×1`, `3×1`, `4×1`, `2×2`, or `4×2`).
2. **How Third-Party Widgets Must Handle the `~352 × 339 dp` (`4×4`) Flex Window Canvas:**
   Because `SystemUI` always passes `LocalSize.current ≈ 352.dp × 339.dp` on the cover screen, there are two ways to make widgets look intentional rather than awkwardly stretched on `4×4`:
   - **Approach A — Dedicated `4×4` Full-Canvas / Proportional Layout (`safeW >= 300 && safeH >= 280`):**
     Design an explicit square `4×4` layout mode in each widget's `SizeMode.Exact` layout calculator so widgets like **Retro MP3 Stick**, **Battery Thermal**, **Sun Arc**, **Stargazing**, **Moon Phase**, and **Network** utilize the vertical height cleanly (or center a proportioned card/device silhouette at its natural aspect ratio inside the `352 × 339 dp` canvas instead of stretching a `4×1` bar vertically to 339dp).
   - **Approach B — Multi-Widget Composite Dashboard ("Cover Bento Grid"):**
     Just like `OneUiWeatherOverviewWidget` combines 4 widgets into one `4×4` cover page, a composite `4×4` widget (e.g., combining a `4×2` top card + two `2×2` bottom cards in one `GlanceAppWidget`) is the only way a third-party app can place multiple `2×2` and `4×2` cards together on a single Samsung Flex Window page.
