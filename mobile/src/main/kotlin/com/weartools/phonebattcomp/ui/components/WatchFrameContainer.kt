package com.weartools.phonebattcomp.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.weartools.phonebattcomp.R
import com.weartools.phonebattcomp.data.WatchFrameSpec

/**
 * Provides the active [WatchFrameSpec] resolved for the currently selected/connected watch.
 * Defaults to [WatchFrameSpec.DEFAULT_LUNA] when no watch is connected or no frame matches.
 */
val LocalWatchFrame = staticCompositionLocalOf { WatchFrameSpec.DEFAULT_LUNA }

@Immutable
data class ResolvedWatchFrameVisual(
    val painter: Painter,
    val screenFraction: Float,
    val offsetX: Float,
    val offsetY: Float,
    val outerStrokeColor: Color? = null,
    val outerStrokeFraction: Float = 0f,
    val bandFade: Boolean = false,
    val bandFadePercent: Float = 0f,
    val screenOverlay: Boolean = false,
    val screenOverlayColor: Color = Color.White,
    val screenOverlayPercent: Float = 0f,
    val frameScale: Float = 1f,
    val isCustomLoaded: Boolean
)

/**
 * Resolves the active watch frame painter and synchronized screen cutout geometry.
 *
 * While a remote frame image is loading (or if it fails to load offline), both the overlay
 * painter and [ResolvedWatchFrameVisual.screenFraction] stay synced to the bundled Luna frame
 * so there is never a gap or bezel mismatch.
 */
@Composable
fun rememberWatchFrameVisual(
    frame: WatchFrameSpec = LocalWatchFrame.current
): ResolvedWatchFrameVisual {
    val context = LocalContext.current
    val lunaResId = if (isSystemInDarkTheme()) {
        R.drawable.luna_crown_adjusted_dark_2
    } else {
        R.drawable.luna_crown_adjusted_light_2
    }
    val lunaPainter = painterResource(id = lunaResId)
    val remoteUrl = if (frame.isDefaultLuna) "" else frame.url.trim()

    if (remoteUrl.isBlank()) {
        return ResolvedWatchFrameVisual(
            painter = lunaPainter,
            screenFraction = WatchFrameSpec.DEFAULT_SCREEN_FRACTION,
            offsetX = 0f,
            offsetY = 0f,
            isCustomLoaded = false
        )
    }

    val request = remember(remoteUrl) {
        ImageRequest.Builder(context.applicationContext)
            .data(remoteUrl)
            .size(1440)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(false)
            .build()
    }
    val remotePainter = rememberAsyncImagePainter(model = request)
    val isLoaded = remotePainter.state is AsyncImagePainter.State.Success

    val parsedOuterStrokeColor = remember(frame.outerStrokeColor) {
        runCatching {
            if (frame.outerStrokeColor.isNotBlank()) Color(AndroidColor.parseColor(frame.outerStrokeColor)) else null
        }.getOrNull()
    }
    val parsedScreenOverlayColor = remember(frame.screenOverlayColor) {
        runCatching {
            if (frame.screenOverlayColor.isNotBlank()) Color(AndroidColor.parseColor(frame.screenOverlayColor)) else Color.White
        }.getOrDefault(Color.White)
    }

    return if (isLoaded) {
        val rawScreenFraction = frame.screenFraction.coerceIn(0.45f, 0.95f)
        val normalizedScale = if (rawScreenFraction < WatchFrameSpec.DEFAULT_SCREEN_FRACTION) {
            (WatchFrameSpec.DEFAULT_SCREEN_FRACTION / rawScreenFraction).coerceIn(1f, 1.42f)
        } else {
            1f
        }
        val effectiveScreenFraction = (rawScreenFraction * normalizedScale).coerceIn(0.45f, 0.95f)
        val effectiveOuterStroke = (frame.outerStrokeFraction.coerceIn(0f, 0.08f) * normalizedScale).coerceIn(0f, 0.12f)
        ResolvedWatchFrameVisual(
            painter = remotePainter,
            screenFraction = effectiveScreenFraction,
            offsetX = (frame.offsetX.coerceIn(-0.25f, 0.25f) * normalizedScale).coerceIn(-0.25f, 0.25f),
            offsetY = (frame.offsetY.coerceIn(-0.25f, 0.25f) * normalizedScale).coerceIn(-0.25f, 0.25f),
            outerStrokeColor = parsedOuterStrokeColor,
            outerStrokeFraction = effectiveOuterStroke,
            bandFade = frame.bandFade,
            bandFadePercent = frame.bandFadePercent.coerceIn(0f, 45f),
            screenOverlay = frame.screenOverlay,
            screenOverlayColor = parsedScreenOverlayColor,
            screenOverlayPercent = frame.screenOverlayPercent.coerceIn(0f, 100f),
            frameScale = normalizedScale,
            isCustomLoaded = true
        )
    } else {
        ResolvedWatchFrameVisual(
            painter = lunaPainter,
            screenFraction = WatchFrameSpec.DEFAULT_SCREEN_FRACTION,
            offsetX = 0f,
            offsetY = 0f,
            outerStrokeColor = null,
            outerStrokeFraction = 0f,
            isCustomLoaded = false
        )
    }
}

@Composable
fun WatchFrameOuterStroke(
    visual: ResolvedWatchFrameVisual,
    offsetXPx: Float,
    offsetYPx: Float
) {
    val strokeColor = visual.outerStrokeColor ?: return
    if (visual.outerStrokeFraction <= 0f) return
    val outerFraction = (visual.screenFraction + visual.outerStrokeFraction * 2f).coerceAtMost(0.98f)
    Box(
        modifier = Modifier
            .graphicsLayer {
                translationX = offsetXPx
                translationY = offsetYPx
            }
            .fillMaxSize(outerFraction)
            .clip(CircleShape)
            .background(strokeColor)
    )
}

@Composable
fun WatchFrameOverlay(
    visual: ResolvedWatchFrameVisual,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    val fadeFraction = if (visual.bandFade && visual.bandFadePercent > 0f) {
        (visual.bandFadePercent / 100f).coerceIn(0f, 0.45f)
    } else {
        0f
    }
    val fadeModifier = if (fadeFraction > 0f) {
        Modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val fadeBrush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    fadeFraction to Color.Black,
                    (1f - fadeFraction) to Color.Black,
                    1f to Color.Transparent
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(
                        brush = fadeBrush,
                        blendMode = BlendMode.DstIn
                    )
                }
            }
    } else {
        Modifier
    }
    val overlayAlpha = if (visual.screenOverlay && visual.screenOverlayPercent > 0f) {
        (visual.screenOverlayPercent / 100f).coerceIn(0f, 1f)
    } else {
        0f
    }
    val glassFraction = (visual.screenFraction + visual.outerStrokeFraction * 2f).coerceAtMost(0.98f)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (overlayAlpha > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = (minOf(size.width, size.height) * glassFraction) / 2f
                val center = Offset(
                    x = size.width / 2f + visual.offsetX * size.width,
                    y = size.height / 2f + visual.offsetY * size.height
                )
                drawCircle(
                    color = visual.screenOverlayColor.copy(alpha = overlayAlpha),
                    radius = radius,
                    center = center
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .then(fadeModifier),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = visual.painter,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = visual.frameScale
                        scaleY = visual.frameScale
                    }
            )
        }
    }
}
