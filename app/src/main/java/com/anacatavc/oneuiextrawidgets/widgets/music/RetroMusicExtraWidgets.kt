package com.anacatavc.oneuiextrawidgets.widgets.music

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.anacatavc.oneuiextrawidgets.R
import com.anacatavc.oneuiextrawidgets.data.media.ActiveMediaState
import com.anacatavc.oneuiextrawidgets.data.media.MediaNotificationListener
import com.anacatavc.oneuiextrawidgets.data.media.formatMediaTime
import com.anacatavc.oneuiextrawidgets.data.preferences.AppPreferences
import com.anacatavc.oneuiextrawidgets.utils.LocaleHelper
import com.anacatavc.oneuiextrawidgets.utils.WidgetCanvasRenderer
import com.anacatavc.oneuiextrawidgets.widgets.OneUiGlanceWidgetReceiver
import com.anacatavc.oneuiextrawidgets.widgets.WidgetInstanceHelper
import com.anacatavc.oneuiextrawidgets.widgets.theme.OneUiGlanceTokens
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

private const val CASSETTE_ASPECT_RATIO = 7f / 12f
private const val CASSETTE_DOOR_INSET_DP = 4f
private const val CASSETTE_BITMAP_MIN_PX = 240
private const val CASSETTE_BITMAP_MAX_PX = 560

// One primary key, three 26dp side keys and three 6dp gaps, the smallest usable transport row.
private const val CASSETTE_MIN_CONTROLS_WIDTH_DP = 30f + 26f * 3f + 18f

/**
 * Largest primary key whose row (primary + three side keys at max(0.82x, 26dp) + 18dp of gaps)
 * fits in [rowWidthDp].
 */
private fun maxCassettePrimaryKeyFor(rowWidthDp: Float): Float {
    val withMinSideKeys = rowWidthDp - 26f * 3f - 18f
    return if (withMinSideKeys * 0.82f <= 26f) withMinSideKeys else (rowWidthDp - 18f) / (1f + 0.82f * 3f)
}
private const val PROGRESS_CANVAS_QUANTIZE_STEPS = 40

internal fun quantizeProgressForCanvas(
    progressFraction: Float,
    steps: Int = PROGRESS_CANVAS_QUANTIZE_STEPS
): Float {
    val safeSteps = steps.coerceAtLeast(1)
    val clamped = progressFraction.coerceIn(0f, 1f)
    return (clamped * safeSteps).roundToInt() / safeSteps.toFloat()
}

/**
 * Computes a deterministic rotation angle in degrees `[0..360)` from [positionMs]
 * so the Walkman tape hubs rotate continuously on every
 * playback tick even on long tracks or streams without a fixed duration.
 */
internal fun computePlaybackRotationPhaseDeg(
    positionMs: Long,
    isPlaying: Boolean,
    stepMs: Long = 1_500L,
    degPerStep: Float = 38f
): Float {
    val safeStep = stepMs.coerceAtLeast(100L)
    val safePos = positionMs.coerceAtLeast(0L)
    val bucket = safePos / safeStep
    val rawAngle = (bucket * degPerStep) % 360f
    val normalized = if (rawAngle < 0f) rawAngle + 360f else rawAngle
    return if (!isPlaying && safePos == 0L) 0f else normalized
}

internal enum class CassetteLayoutMode {
    COMPACT,
    TALL,
    WIDE
}

internal data class CassetteLayoutSpec(
    val mode: CassetteLayoutMode,
    val shellPaddingDp: Float,
    val deckWidthDp: Float,
    val deckHeightDp: Float,
    val buttonSizeDp: Float,
    val sideButtonSizeDp: Float
)

internal fun calculateCassetteLayout(widthDp: Float, heightDp: Float): CassetteLayoutSpec {
    val safeW = widthDp.coerceAtLeast(140f)
    val safeH = heightDp.coerceAtLeast(140f)
    // Below 280dp the deck and four keys cannot sit side by side at usable sizes.
    val isWide = safeW > safeH * 1.25f && safeW >= 280f
    // A default 2x2 cell (~200dp tall) cannot fit caption, deck, J-card and keys; TALL starts at ~3 rows.
    val isTall = !isWide && safeH >= 260f
    val mode = when {
        isWide -> CassetteLayoutMode.WIDE
        isTall -> CassetteLayoutMode.TALL
        else -> CassetteLayoutMode.COMPACT
    }
    val padding = if (mode == CassetteLayoutMode.COMPACT) 10f else 14f
    val innerW = (safeW - padding * 2f).coerceAtLeast(100f)
    val innerH = (safeH - padding * 2f).coerceAtLeast(100f)

    // Deck sizes are for the image inside the dark door frame, so they subtract the frame inset.
    val frame = CASSETTE_DOOR_INSET_DP * 2f
    return when (mode) {
        CassetteLayoutMode.WIDE -> {
            val maxDeckH = innerH * 0.92f - frame
            val maxDeckForControls = innerW - frame - 10f - CASSETTE_MIN_CONTROLS_WIDTH_DP
            val deckW = minOf(innerW * 0.50f - frame, maxDeckH / CASSETTE_ASPECT_RATIO, maxDeckForControls)
                .coerceIn(80f, 206f)
            val rightColW = innerW - deckW - frame - 10f
            val btnSize = minOf((innerH * 0.28f).coerceIn(32f, 40f), maxCassettePrimaryKeyFor(rightColW))
            CassetteLayoutSpec(
                mode = mode,
                shellPaddingDp = padding,
                deckWidthDp = deckW,
                deckHeightDp = deckW * CASSETTE_ASPECT_RATIO,
                buttonSizeDp = btnSize,
                sideButtonSizeDp = (btnSize * 0.82f).coerceAtLeast(26f)
            )
        }
        CassetteLayoutMode.TALL -> {
            val btnSize = (innerW * 0.22f).coerceIn(32f, 44f)
            val maxDeckH = (innerH * 0.42f - frame).coerceAtLeast(60f)
            val deckW = minOf(innerW - frame, maxDeckH / CASSETTE_ASPECT_RATIO).coerceIn(104f, 214f)
            CassetteLayoutSpec(
                mode = mode,
                shellPaddingDp = padding,
                deckWidthDp = deckW,
                deckHeightDp = deckW * CASSETTE_ASPECT_RATIO,
                buttonSizeDp = btnSize,
                sideButtonSizeDp = (btnSize * 0.80f).coerceAtLeast(26f)
            )
        }
        CassetteLayoutMode.COMPACT -> {
            // Keys shrink together (never past the row width) on the smallest launcher cells.
            val fitPrimary = (innerW - 18f) / (1f + 0.86f * 3f)
            val btnSize = minOf((minOf(innerW, innerH) * 0.22f).coerceIn(30f, 36f), fitPrimary)
            // 66dp is the compact J-card's rendered height (two text lines, bar, status row).
            val maxDeckH = (innerH - btnSize - 66f - frame - 6f).coerceAtLeast(40f)
            val deckW = minOf(innerW - frame, maxDeckH / CASSETTE_ASPECT_RATIO).coerceIn(70f, 160f)
            CassetteLayoutSpec(
                mode = mode,
                shellPaddingDp = padding,
                deckWidthDp = deckW,
                deckHeightDp = deckW * CASSETTE_ASPECT_RATIO,
                buttonSizeDp = btnSize,
                sideButtonSizeDp = (btnSize * 0.86f).coerceAtMost(30f)
            )
        }
    }
}

/**
 * 4. Retro Music Widget: 80s/90s Cassette Walkman. The tape deck sits behind a dark player door;
 * below it a paper J-card shows album art, track, playback state and progress, then the transport keys.
 */
class CassetteWalkmanWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        MediaNotificationListener.refreshActiveMediaSession(context)
        val opacityFlow = WidgetInstanceHelper.observeWidgetOpacity(context, id)
        val initialOpacity = opacityFlow.first()
        val fontScaleFlow = WidgetInstanceHelper.observeWidgetFontScale(context, id)
        val initialFontScale = fontScaleFlow.first()
        val isDark = OneUiGlanceTokens.isNightModeActive(context)
        val isSpanish = LocaleHelper.isSpanishActive()
        val density = context.resources.displayMetrics.density
        val menuIntent = buildMenuIntent(context)
        val preferredAppFlow = AppPreferences.observePreferredMusicApp(context)
        val initialPreferredApp = preferredAppFlow.first()
        val notifSettingsIntent = buildNotificationAccessIntent()

        provideContent {
            val media by MediaNotificationListener.mediaState.collectAsState()
            val preferredApp by preferredAppFlow.collectAsState(initial = initialPreferredApp)
            val playAction = rememberPlayAction(context, media, preferredApp)
            val opacityPct by opacityFlow.collectAsState(initial = initialOpacity)
            val fontScaleMode by fontScaleFlow.collectAsState(initial = initialFontScale)
            val progressFraction = quantizeProgressForCanvas(mediaProgressFraction(media))
            val rotationPhaseDeg = computePlaybackRotationPhaseDeg(media.positionMs, media.isPlaying)
            val size = LocalSize.current
            val layout = calculateCassetteLayout(size.width.value, size.height.value)
            // Render at the deck's real pixel width so the tape art is not upscaled and blurry.
            val deckPx = (layout.deckWidthDp * density).roundToInt()
                .coerceIn(CASSETTE_BITMAP_MIN_PX, CASSETTE_BITMAP_MAX_PX)
            val deckBitmap = remember(
                isDark,
                media.isPlaying,
                opacityPct,
                progressFraction,
                rotationPhaseDeg,
                deckPx
            ) {
                WidgetCanvasRenderer.renderCassetteDeckBitmap(
                    progressFraction = progressFraction,
                    sizePx = deckPx,
                    isDarkTheme = isDark,
                    isPlaying = media.isPlaying,
                    opacityPct = opacityPct,
                    rotationPhaseDeg = rotationPhaseDeg
                )
            }
            val shellBg = OneUiGlanceTokens.cassetteShellSurface(opacityPct)
            val systemScale = OneUiGlanceTokens.systemFontScale(context)
            val sp: (Float) -> TextUnit = { base ->
                OneUiGlanceTokens.scaledSp(
                    baseSp = base,
                    systemFontScale = systemScale,
                    mode = fontScaleMode,
                    isCompactLayout = layout.mode == CassetteLayoutMode.COMPACT
                )
            }
            val infoClickIntent = rememberInfoClickIntent(
                context = context,
                media = media,
                preferredPackage = preferredApp,
                menuIntent = menuIntent,
                notifSettingsIntent = notifSettingsIntent
            )
            val barMaxWidthDp = resolveCassetteBarMaxWidth(size.width.value, layout)
            val isCompact = layout.mode == CassetteLayoutMode.COMPACT
            val deck = @Composable {
                CassetteDoor(
                    deckBitmap = deckBitmap,
                    widthDp = layout.deckWidthDp,
                    heightDp = layout.deckHeightDp,
                    isSpanish = isSpanish,
                    clickIntent = infoClickIntent
                )
            }
            val label = @Composable {
                CassetteJCard(
                    media = media,
                    progressFraction = progressFraction,
                    barMaxWidthDp = barMaxWidthDp,
                    isCompact = isCompact,
                    isSpanish = isSpanish,
                    sp = sp,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(actionStartActivity(infoClickIntent))
                )
            }
            val transport = @Composable {
                RetroFourButtonRow(
                    isPlaying = media.isPlaying,
                    isSpanish = isSpanish,
                    menuIntent = menuIntent,
                    playAction = playAction,
                    buttonSizeDp = layout.buttonSizeDp,
                    sideButtonSizeDp = layout.sideButtonSizeDp,
                    surfaceColor = OneUiGlanceTokens.CassetteButtonSurface,
                    iconTint = OneUiGlanceTokens.CassetteButtonText,
                    activePrimarySurfaceColor = OneUiGlanceTokens.CassetteAmberAccent,
                    activePrimaryIconTint = OneUiGlanceTokens.CassettePrimaryActiveText,
                    primaryCornerRadiusDp = (layout.buttonSizeDp * 0.30f),
                    sideCornerRadiusDp = (layout.sideButtonSizeDp * 0.30f)
                )
            }

            if (layout.mode == CassetteLayoutMode.WIDE) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(OneUiGlanceTokens.CornerRadius)
                        .background(shellBg)
                        .padding(layout.shellPaddingDp.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    deck()
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Column(
                        modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        label()
                        Spacer(modifier = GlanceModifier.height(8.dp))
                        transport()
                    }
                }
            } else {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(OneUiGlanceTokens.CornerRadius)
                        .background(shellBg)
                        .padding(layout.shellPaddingDp.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (layout.mode == CassetteLayoutMode.TALL) {
                        CassetteBrandStrip(sp = sp)
                        Spacer(modifier = GlanceModifier.height(6.dp))
                    }
                    deck()
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    label()
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    transport()
                }
            }
        }
    }
}

private fun resolveCassetteBarMaxWidth(widthDp: Float, layout: CassetteLayoutSpec): Float {
    val safeW = widthDp.coerceAtLeast(140f)
    val innerW = (safeW - layout.shellPaddingDp * 2f).coerceAtLeast(100f)
    val deckFootprint = layout.deckWidthDp + CASSETTE_DOOR_INSET_DP * 2f
    return when (layout.mode) {
        CassetteLayoutMode.WIDE -> (innerW - deckFootprint - 30f).coerceIn(64f, 160f)
        CassetteLayoutMode.TALL -> (innerW - 20f).coerceIn(80f, 200f)
        CassetteLayoutMode.COMPACT -> (innerW - 16f).coerceIn(72f, 140f)
    }
}

/** Small printed caption on the player body, shown only when the tall layout has room for it. */
@Composable
private fun CassetteBrandStrip(sp: (Float) -> TextUnit) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "STEREO CASSETTE",
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(
                color = OneUiGlanceTokens.CassetteLabelSubtext,
                fontSize = sp(8f),
                fontWeight = FontWeight.Bold
            )
        )
        Text(
            text = "AUTO REVERSE",
            maxLines = 1,
            style = TextStyle(
                color = OneUiGlanceTokens.CassetteAmberAccent,
                fontSize = sp(8f),
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun CassetteDoor(
    deckBitmap: Bitmap,
    widthDp: Float,
    heightDp: Float,
    isSpanish: Boolean,
    clickIntent: Intent
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier
            .cornerRadius(14.dp)
            .background(OneUiGlanceTokens.CassetteWindowSurface)
            .padding(CASSETTE_DOOR_INSET_DP.dp)
            .clickable(actionStartActivity(clickIntent))
    ) {
        Image(
            provider = ImageProvider(deckBitmap),
            contentDescription = if (isSpanish) "Casete en reproductor Walkman" else "Cassette in Walkman player",
            modifier = GlanceModifier
                .width(widthDp.dp)
                .height(heightDp.dp)
        )
    }
}

@Composable
private fun CassetteJCard(
    media: ActiveMediaState,
    progressFraction: Float,
    barMaxWidthDp: Float,
    isCompact: Boolean,
    isSpanish: Boolean,
    sp: (Float) -> TextUnit,
    modifier: GlanceModifier
) {
    val timeSummary = "${formatMediaTime(media.positionMs)} / ${formatMediaTime(media.durationMs)}"
    val albumArt = media.albumArt?.takeIf { !isCompact && !it.isRecycled }
    Column(
        modifier = modifier
            .cornerRadius(if (isCompact) 10.dp else 14.dp)
            .background(OneUiGlanceTokens.CassetteLabelSurface)
            .padding(
                horizontal = if (isCompact) 8.dp else 10.dp,
                vertical = if (isCompact) 5.dp else 8.dp
            )
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (albumArt != null) {
                Image(
                    provider = ImageProvider(albumArt),
                    contentDescription = media.album.ifBlank { media.title },
                    modifier = GlanceModifier.size(38.dp).cornerRadius(8.dp)
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
            }
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = media.title,
                    maxLines = 1,
                    style = TextStyle(
                        color = OneUiGlanceTokens.CassetteLabelText,
                        fontSize = sp(if (isCompact) 11.5f else 13.5f),
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = media.artist,
                    maxLines = 1,
                    style = TextStyle(
                        color = OneUiGlanceTokens.CassetteLabelSubtext,
                        fontSize = sp(if (isCompact) 9.5f else 11f)
                    )
                )
            }
        }
        Spacer(modifier = GlanceModifier.height(if (isCompact) 4.dp else 6.dp))
        RetroProgressBar(
            progressFraction = progressFraction,
            maxWidthDp = barMaxWidthDp,
            trackColor = OneUiGlanceTokens.CassetteVuInactive,
            fillColor = OneUiGlanceTokens.CassetteAmberAccent
        )
        Spacer(modifier = GlanceModifier.height(3.dp))
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = cassetteStatusLabel(media.isPlaying, isSpanish),
                maxLines = 1,
                style = TextStyle(
                    color = OneUiGlanceTokens.CassetteAmberAccent,
                    fontSize = sp(if (isCompact) 8.5f else 9.5f),
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = timeSummary,
                maxLines = 1,
                style = TextStyle(
                    color = OneUiGlanceTokens.CassetteLabelSubtext,
                    fontSize = sp(if (isCompact) 8.5f else 9.5f)
                )
            )
        }
    }
}

private fun cassetteStatusLabel(isPlaying: Boolean, isSpanish: Boolean): String =
    when {
        isPlaying && isSpanish -> "▶ LADO A"
        isPlaying -> "▶ SIDE A"
        isSpanish -> "❚❚ PAUSA"
        else -> "❚❚ PAUSED"
    }

@Composable
private fun RetroFourButtonRow(
    isPlaying: Boolean,
    isSpanish: Boolean,
    menuIntent: Intent,
    playAction: Action,
    buttonSizeDp: Float,
    sideButtonSizeDp: Float,
    surfaceColor: ColorProvider,
    iconTint: ColorProvider,
    activePrimarySurfaceColor: ColorProvider = surfaceColor,
    activePrimaryIconTint: ColorProvider = iconTint,
    primaryCornerRadiusDp: Float,
    sideCornerRadiusDp: Float
) {
    val playIcon = if (isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play
    val primaryBg = if (isPlaying) activePrimarySurfaceColor else surfaceColor
    val primaryTint = if (isPlaying) activePrimaryIconTint else iconTint
    Row(verticalAlignment = Alignment.CenterVertically) {
        RetroTransportButton(
            iconRes = R.drawable.ic_media_prev,
            a11yLabel = prevTrackA11yLabel(isSpanish),
            action = actionRunCallback<PrevTrackAction>(),
            sizeDp = sideButtonSizeDp,
            surfaceColor = surfaceColor,
            iconTint = iconTint,
            cornerRadiusDp = sideCornerRadiusDp
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        RetroTransportButton(
            iconRes = playIcon,
            a11yLabel = playPauseA11yLabel(isPlaying, isSpanish),
            action = playAction,
            sizeDp = buttonSizeDp,
            surfaceColor = primaryBg,
            iconTint = primaryTint,
            cornerRadiusDp = primaryCornerRadiusDp,
            isPrimary = true
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        RetroTransportButton(
            iconRes = R.drawable.ic_media_next,
            a11yLabel = nextTrackA11yLabel(isSpanish),
            action = actionRunCallback<NextTrackAction>(),
            sizeDp = sideButtonSizeDp,
            surfaceColor = surfaceColor,
            iconTint = iconTint,
            cornerRadiusDp = sideCornerRadiusDp
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        RetroTransportButton(
            iconRes = R.drawable.ic_media_menu,
            a11yLabel = menuA11yLabel(isSpanish),
            action = actionStartActivity(menuIntent),
            sizeDp = sideButtonSizeDp,
            surfaceColor = surfaceColor,
            iconTint = iconTint,
            cornerRadiusDp = sideCornerRadiusDp
        )
    }
}

@Composable
private fun RetroTransportButton(
    @DrawableRes iconRes: Int,
    a11yLabel: String,
    action: Action,
    sizeDp: Float,
    surfaceColor: ColorProvider,
    iconTint: ColorProvider,
    cornerRadiusDp: Float = sizeDp / 2f,
    isPrimary: Boolean = false
) {
    val iconSize = if (isPrimary) (sizeDp * 0.52f).dp else (sizeDp * 0.48f).dp
    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier
            .size(sizeDp.dp)
            .cornerRadius(cornerRadiusDp.dp)
            .background(surfaceColor)
            .semantics { contentDescription = a11yLabel }
            .clickable(action)
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = a11yLabel,
            colorFilter = ColorFilter.tint(iconTint),
            modifier = GlanceModifier.size(iconSize)
        )
    }
}

@Composable
private fun RetroProgressBar(
    progressFraction: Float,
    maxWidthDp: Float,
    trackColor: ColorProvider,
    fillColor: ColorProvider
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(3.dp)
            .cornerRadius(2.dp)
            .background(trackColor)
    ) {
        Box(
            modifier = GlanceModifier
                .width((maxWidthDp * progressFraction.coerceIn(0.05f, 1f)).dp)
                .fillMaxHeight()
                .cornerRadius(2.dp)
                .background(fillColor)
        ) {
            Spacer(modifier = GlanceModifier.fillMaxSize())
        }
    }
}

private fun mediaProgressFraction(media: ActiveMediaState, fallback: Float = 0.22f): Float =
    if (media.durationMs > 0L) {
        (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0.05f, 1f)
    } else {
        fallback
    }

private fun playPauseA11yLabel(isPlaying: Boolean, isSpanish: Boolean): String =
    if (isPlaying) {
        if (isSpanish) "Pausar" else "Pause"
    } else {
        if (isSpanish) "Reproducir" else "Play"
    }

private fun prevTrackA11yLabel(isSpanish: Boolean): String =
    if (isSpanish) "Pista anterior" else "Previous track"

private fun nextTrackA11yLabel(isSpanish: Boolean): String =
    if (isSpanish) "Siguiente pista" else "Next track"

private fun menuA11yLabel(isSpanish: Boolean): String =
    if (isSpanish) "Menú" else "Menu"

class CassetteWalkmanWidgetReceiver : OneUiGlanceWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CassetteWalkmanWidget()
}
