package com.weartools.phonebattcomp.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.weartools.phonebattcomp.R
import com.weartools.phonebattcomp.data.WatchFrameRepository
import com.weartools.phonebattcomp.data.WatchFrameSpec
import com.weartools.phonebattcomp.data.resolveWatchFrame
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun ImageSwitchBox(
    watchDisplayName: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val images = remember {
        listOf(
            "https://amoledwatchfaces.com/assets/appIcons/phonebattcomp_1.webp",
            "https://amoledwatchfaces.com/assets/appIcons/phonebattcomp_2.webp",
            "https://amoledwatchfaces.com/assets/appIcons/phonebattcomp_3.webp",
            "https://amoledwatchfaces.com/assets/appIcons/phonebattcomp_4.webp",
            "https://amoledwatchfaces.com/assets/appIcons/phonebattcomp_5.webp"
        )
    }

    var watchFrames by remember { mutableStateOf<List<WatchFrameSpec>>(emptyList()) }
    LaunchedEffect(Unit) {
        val repo = WatchFrameRepository(context.applicationContext)
        val cached = repo.loadCachedFrames()
        if (cached.isNotEmpty()) watchFrames = cached
        val latest = repo.getFrames()
        if (latest.isNotEmpty()) watchFrames = latest
    }

    val activeFrame = remember(watchFrames, watchDisplayName) {
        if (watchDisplayName.isNullOrBlank()) {
            WatchFrameSpec.DEFAULT_LUNA
        } else {
            resolveWatchFrame(frames = watchFrames, displayName = watchDisplayName)
        }
    }
    val frameVisual = rememberWatchFrameVisual(activeFrame)

    var currentImageIndex by remember { mutableIntStateOf(0) }
    var cycleResetKey by remember { mutableIntStateOf(0) }
    var manualTransition by remember { mutableStateOf(false) }

    fun advanceImage(delta: Int) {
        val nextIndex = (currentImageIndex + delta + images.size) % images.size
        manualTransition = true
        currentImageIndex = nextIndex
        cycleResetKey++
    }

    fun selectImage(index: Int) {
        val safe = index.coerceIn(0, images.lastIndex)
        if (safe != currentImageIndex) {
            manualTransition = true
            currentImageIndex = safe
            cycleResetKey++
        }
    }

    LaunchedEffect(images) {
        images.forEach { url ->
            val request = ImageRequest.Builder(context.applicationContext)
                .data(url)
                .diskCachePolicy(CachePolicy.ENABLED)
                .build()
            context.imageLoader.enqueue(request)
        }
    }

    LaunchedEffect(cycleResetKey) {
        while (true) {
            delay(3000L.milliseconds)
            manualTransition = false
            currentImageIndex = (currentImageIndex + 1) % images.size
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(0.86f)
                .aspectRatio(1f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    advanceImage(1)
                }
                .pointerInput(Unit) {
                    val threshold = 24.dp.toPx()
                    var totalDragX = 0f
                    var handledSwipe = false
                    detectHorizontalDragGestures(
                        onDragStart = {
                            totalDragX = 0f
                            handledSwipe = false
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            totalDragX += dragAmount
                            if (!handledSwipe && abs(totalDragX) > threshold) {
                                handledSwipe = true
                                change.consume()
                                if (totalDragX < 0f) {
                                    advanceImage(1)
                                } else {
                                    advanceImage(-1)
                                }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val offsetXPx = frameVisual.offsetX * constraints.maxWidth
            val offsetYPx = frameVisual.offsetY * constraints.maxHeight
            WatchFrameOuterStroke(
                visual = frameVisual,
                offsetXPx = offsetXPx,
                offsetYPx = offsetYPx
            )

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = offsetXPx
                        translationY = offsetYPx
                    }
                    .fillMaxSize(frameVisual.screenFraction)
                    .clip(CircleShape)
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = currentImageIndex.coerceIn(0, images.lastIndex),
                    animationSpec = tween(if (manualTransition) 320 else 1000),
                    label = "watch_preview_crossfade"
                ) { index ->
                    AsyncImage(
                        model = ImageRequest.Builder(context.applicationContext)
                            .data(images[index])
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.watch_frame),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            WatchFrameOverlay(
                visual = frameVisual,
                contentDescription = stringResource(R.string.watch_frame),
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val safeIndex = currentImageIndex.coerceIn(0, images.lastIndex)
            repeat(images.size) { index ->
                val isSelected = index == safeIndex
                val dotWidth by animateDpAsState(
                    targetValue = if (isSelected) 18.dp else 6.dp,
                    animationSpec = tween(durationMillis = 250),
                    label = "preview_dot_width"
                )
                val dotColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    },
                    animationSpec = tween(durationMillis = 250),
                    label = "preview_dot_color"
                )
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(dotColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            selectImage(index)
                        }
                )
            }
        }
    }
}
