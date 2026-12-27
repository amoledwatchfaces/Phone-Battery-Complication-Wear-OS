package com.weartools.phonebattcomp.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import java.util.function.Consumer

val AppDialogCornerRadius: Dp = 28.dp
val AppDialogShape: Shape = RoundedCornerShape(AppDialogCornerRadius)

@Composable
fun rememberCrossWindowBlurEnabled(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val context = LocalContext.current
    val windowManager = remember(context) {
        context.getSystemService(WindowManager::class.java)
    } ?: return false

    var blurEnabled by remember(windowManager) {
        mutableStateOf(windowManager.isCrossWindowBlurEnabled)
    }

    DisposableEffect(windowManager) {
        val listener = Consumer<Boolean> { enabled ->
            blurEnabled = enabled
        }
        windowManager.addCrossWindowBlurEnabledListener(context.mainExecutor, listener)
        blurEnabled = windowManager.isCrossWindowBlurEnabled
        onDispose {
            windowManager.removeCrossWindowBlurEnabledListener(listener)
        }
    }

    return blurEnabled
}

@Composable
fun appDialogProperties(
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    usePlatformDefaultWidth: Boolean = true,
    decorFitsSystemWindows: Boolean = true,
    blurBehindRadius: Dp = 24.dp,
    scrimAlpha: Float = 0.35f
): DialogProperties {
    val blurEnabled = rememberCrossWindowBlurEnabled()
    return DialogProperties(
        dismissOnBackPress = dismissOnBackPress,
        dismissOnClickOutside = dismissOnClickOutside,
        usePlatformDefaultWidth = usePlatformDefaultWidth,
        decorFitsSystemWindows = decorFitsSystemWindows,
        blurBehindRadius = if (blurEnabled) blurBehindRadius else 0.dp,
        scrimAlpha = if (blurEnabled) scrimAlpha else 0.55f
    )
}

@Composable
fun appDialogContainerColor(): Color {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    return if (rememberCrossWindowBlurEnabled()) base.copy(alpha = 0.78f) else base
}

@Composable
fun appDialogBorder(): BorderStroke = BorderStroke(
    width = 1.dp,
    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
)

@Composable
fun AppAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    properties: DialogProperties = appDialogProperties()
) {
    val borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val tonalElevation = if (rememberCrossWindowBlurEnabled()) 0.dp else AlertDialogDefaults.TonalElevation

    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier.border(1.dp, borderColor, AppDialogShape),
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = AppDialogShape,
        containerColor = appDialogContainerColor(),
        tonalElevation = tonalElevation,
        properties = properties
    )
}
