package com.weartools.phonebattcomp.screens

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.isGranted
import com.google.android.gms.wearable.Node
import com.weartools.phonebattcomp.MainViewModel
import com.weartools.phonebattcomp.R
import com.weartools.phonebattcomp.ui.components.AppDialogShape
import com.weartools.phonebattcomp.ui.components.appDialogBorder
import com.weartools.phonebattcomp.ui.components.appDialogContainerColor
import com.weartools.phonebattcomp.ui.components.appDialogProperties
import com.weartools.phonebattcomp.ui.components.rememberCrossWindowBlurEnabled
import com.weartools.phonebattcomp.data.UserPreferences
import com.weartools.phonebattcomp.ui.components.ConnectedWatchChipRow
import com.weartools.phonebattcomp.utils.askForNotificationAccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun SettingsScreen(
    context: Context,
    preferences: UserPreferences,
    viewModel: MainViewModel,
    scope: CoroutineScope,
    isWatchConnected: Boolean,
    isWearableApiSupported: Boolean,
    activeNode: Node?,
    commonNodesList: List<Node>,
    connectedNodesList: List<Node>,
    permissionStateCalendar: PermissionState,
    topBarPadding: Dp = 0.dp
) {
    val listState = rememberLazyListState()

    val allCalendars by viewModel.calendarsStateFlow.collectAsStateWithLifecycle()
    var openCalendars by remember { mutableStateOf(false) }
    var openAppFilter by remember { mutableStateOf(false) }
    var showCrashlyticsDialog by remember { mutableStateOf(false) }

    val syncEnabled = isWearableApiSupported &&
        preferences.backgroundServiceState &&
        commonNodesList.isNotEmpty() &&
        isWatchConnected

    LaunchedEffect(preferences.crashlyticsNoticeAccepted) {
        if (!preferences.crashlyticsNoticeAccepted && viewModel.isCrashlyticsAvailable) {
            showCrashlyticsDialog = true
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(
            start = 16.dp,
            top = topBarPadding + 8.dp,
            end = 16.dp,
            bottom = 148.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            ConnectedWatchChipRow(
                isWearableApiSupported = isWearableApiSupported,
                isWatchConnected = isWatchConnected,
                activeNode = activeNode,
                compatibleNodes = commonNodesList,
                allConnectedNodes = connectedNodesList,
                context = context,
                viewModel = viewModel,
                onRefreshClick = {
                    scope.launch {
                        viewModel.findAllWearDevices()
                    }
                }
            )
        }

        // Section 1: Background Service & Permissions
        item {
            SettingsSectionHeader(title = stringResource(R.string.settings_section_service))
            Spacer(modifier = Modifier.height(8.dp))
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = colorScheme.surfaceContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (preferences.backgroundServiceState) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_bg_service_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = stringResource(R.string.settings_bg_service_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = if (preferences.backgroundServiceState) {
                                    colorScheme.primary.copy(alpha = 0.14f)
                                } else {
                                    colorScheme.errorContainer.copy(alpha = 0.8f)
                                },
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (preferences.backgroundServiceState) {
                                            Icons.Rounded.CheckCircle
                                        } else {
                                            Icons.Rounded.WarningAmber
                                        },
                                        contentDescription = null,
                                        tint = if (preferences.backgroundServiceState) {
                                            colorScheme.primary
                                        } else {
                                            colorScheme.onErrorContainer
                                        },
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            if (preferences.backgroundServiceState) {
                                                R.string.settings_bg_service_active
                                            } else {
                                                R.string.settings_bg_service_inactive
                                            }
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (preferences.backgroundServiceState) {
                                            colorScheme.primary
                                        } else {
                                            colorScheme.onErrorContainer
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = preferences.backgroundServiceState,
                            onCheckedChange = {
                                viewModel.isMyNotificationsServiceRunning(context)
                                context.askForNotificationAccess()
                            }
                        )
                    }
                }
            }
        }

        // Section 2: Complication Sync
        item {
            SettingsSectionHeader(title = stringResource(R.string.settings_section_sync))
            Spacer(modifier = Modifier.height(8.dp))
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = colorScheme.surfaceContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    // Notifications Sync
                    SettingsToggleRow(
                        icon = Icons.Rounded.NotificationsNone,
                        title = stringResource(R.string.settings_notifications_sync_title),
                        subtitle = stringResource(R.string.settings_notifications_sync_desc),
                        checked = preferences.notificationsSync,
                        enabled = syncEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.setNotificationsSyncState(enabled)
                        }
                    )

                    AnimatedVisibility(visible = preferences.notificationsSync) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, start = 38.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    viewModel.fetchInstalledApps(context)
                                    openAppFilter = true
                                },
                                enabled = isWearableApiSupported && preferences.backgroundServiceState && isWatchConnected,
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterList,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_filter_apps),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            if (preferences.disabledAppPackages.isNotEmpty()) {
                                Text(
                                    text = stringResource(
                                        R.string.settings_filter_apps_count,
                                        preferences.disabledAppPackages.size
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Spacer(modifier = Modifier.height(16.dp))

                    // Media Playback Sync
                    SettingsToggleRow(
                        icon = Icons.Rounded.MusicNote,
                        title = stringResource(R.string.settings_media_sync_title),
                        subtitle = stringResource(R.string.settings_media_sync_desc),
                        checked = preferences.mediaPlaybackSync,
                        enabled = syncEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.setMediaPlaybackSyncState(enabled)
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Spacer(modifier = Modifier.height(16.dp))

                    // Calendar Events Sync
                    SettingsToggleRow(
                        icon = Icons.Rounded.CalendarMonth,
                        title = stringResource(R.string.settings_calendar_sync_title),
                        subtitle = stringResource(R.string.settings_calendar_sync_desc),
                        checked = preferences.calendarSync,
                        enabled = syncEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                if (permissionStateCalendar.status.isGranted) {
                                    viewModel.saveAllCalendarsOnEnabled(context)
                                    viewModel.setCalendarSyncState(true)
                                    viewModel.changeCalendarContentObserver(true, context)
                                } else {
                                    permissionStateCalendar.launchPermissionRequest()
                                }
                            } else {
                                viewModel.setCalendarSyncState(false)
                                viewModel.changeCalendarContentObserver(false, context)
                            }
                        }
                    )

                    AnimatedVisibility(visible = preferences.calendarSync) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, start = 38.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                enabled = isWearableApiSupported && preferences.calendarSync && commonNodesList.isNotEmpty() && isWatchConnected,
                                onClick = {
                                    viewModel.fetchCalendars(context)
                                    openCalendars = true
                                },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditCalendar,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(id = R.string.calendars),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            if (preferences.syncedCalendars.isNotEmpty()) {
                                Text(
                                    text = stringResource(
                                        R.string.settings_calendars_count,
                                        preferences.syncedCalendars.size
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Diagnostics
        if (viewModel.isCrashlyticsAvailable) {
            item {
                SettingsSectionHeader(title = stringResource(R.string.settings_section_diagnostics))
                Spacer(modifier = Modifier.height(8.dp))
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = colorScheme.surfaceContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        SettingsToggleRow(
                            icon = Icons.Rounded.BugReport,
                            title = stringResource(id = R.string.crash_reports),
                            subtitle = stringResource(id = R.string.settings_crash_reports_desc),
                            checked = preferences.crashlytics && viewModel.isCrashlyticsAvailable,
                            enabled = viewModel.isCrashlyticsAvailable,
                            onCheckedChange = { enabled ->
                                viewModel.setCrashlytics(enabled)
                            }
                        )
                    }
                }
            }
        }
    }

    // Calendar selection dialog
    if (openCalendars) {
        val blurEnabled = rememberCrossWindowBlurEnabled()
        BasicAlertDialog(
            onDismissRequest = {
                viewModel.changeCalendarContentObserver(true, context)
                openCalendars = false
            },
            properties = appDialogProperties()
        ) {
            Surface(
                modifier = Modifier
                    .wrapContentWidth()
                    .wrapContentHeight(),
                shape = AppDialogShape,
                color = appDialogContainerColor(),
                border = appDialogBorder(),
                tonalElevation = if (blurEnabled) 0.dp else 6.dp
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = stringResource(R.string.settings_select_calendars_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(max = 320.dp)
                            .padding(vertical = 8.dp)
                    ) {
                        items(allCalendars.size) { index ->
                            val calendar = allCalendars[index]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = calendar.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Checkbox(
                                    checked = calendar in preferences.syncedCalendars,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            viewModel.addSyncedCalendar(calendar)
                                        } else {
                                            viewModel.removeSyncedCalendar(calendar)
                                        }
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = {
                                viewModel.changeCalendarContentObserver(true, context)
                                openCalendars = false
                            }
                        ) {
                            Text(stringResource(R.string.action_confirm))
                        }
                    }
                }
            }
        }
    }

    // Crashlytics consent dialog
    if (showCrashlyticsDialog) {
        val blurEnabled = rememberCrossWindowBlurEnabled()
        BasicAlertDialog(
            onDismissRequest = { showCrashlyticsDialog = false },
            properties = appDialogProperties()
        ) {
            Surface(
                modifier = Modifier
                    .wrapContentWidth()
                    .wrapContentHeight(),
                shape = AppDialogShape,
                color = appDialogContainerColor(),
                border = appDialogBorder(),
                tonalElevation = if (blurEnabled) 0.dp else 6.dp
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = stringResource(id = R.string.crashlytics_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(id = R.string.crashlytics_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = {
                            viewModel.setCrashlytics(false)
                            showCrashlyticsDialog = false
                        }) {
                            Text(stringResource(R.string.action_not_now))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = {
                            viewModel.setCrashlytics(true)
                            showCrashlyticsDialog = false
                        }) {
                            Text(stringResource(R.string.action_enable))
                        }
                    }
                }
            }
        }
    }

    // App Notification Filter dialog
    if (openAppFilter) {
        val installedApps by viewModel.installedAppsStateFlow.collectAsStateWithLifecycle()
        var tempDisabledApps by remember(preferences.disabledAppPackages) {
            mutableStateOf(preferences.disabledAppPackages)
        }
        val allSelected = installedApps.isNotEmpty() && installedApps.none { tempDisabledApps.contains(it.packageName) }

        val blurEnabled = rememberCrossWindowBlurEnabled()
        BasicAlertDialog(
            onDismissRequest = { openAppFilter = false },
            properties = appDialogProperties()
        ) {
            Surface(
                modifier = Modifier
                    .wrapContentWidth()
                    .wrapContentHeight(),
                shape = AppDialogShape,
                color = appDialogContainerColor(),
                border = appDialogBorder(),
                tonalElevation = if (blurEnabled) 0.dp else 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.settings_filter_apps_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                if (allSelected) R.string.settings_unselect_all else R.string.settings_select_all
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface
                        )
                        Checkbox(
                            checked = allSelected,
                            onCheckedChange = { selectAll ->
                                tempDisabledApps = if (selectAll) {
                                    emptySet()
                                } else {
                                    installedApps.map { it.packageName }.toSet()
                                }
                            }
                        )
                    }
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(max = 340.dp)
                            .padding(vertical = 4.dp)
                    ) {
                        items(installedApps.size) { index ->
                            val app = installedApps[index]
                            val isEnabled = !tempDisabledApps.contains(app.packageName)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AppDrawableImage(drawable = app.icon, appName = app.appName)
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Checkbox(
                                    checked = isEnabled,
                                    onCheckedChange = { checked ->
                                        tempDisabledApps = if (checked) {
                                            tempDisabledApps - app.packageName
                                        } else {
                                            tempDisabledApps + app.packageName
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                openAppFilter = false
                            }
                        ) {
                            Text(stringResource(R.string.action_dismiss))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.setDisabledAppPackages(tempDisabledApps)
                                openAppFilter = false
                            }
                        ) {
                            Text(stringResource(R.string.action_confirm))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp)
    )
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled && checked) colorScheme.primary else colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) colorScheme.onSurface else colorScheme.onSurface.copy(alpha = 0.55f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) colorScheme.onSurfaceVariant else colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            enabled = enabled,
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun AppDrawableImage(drawable: Drawable?, appName: String) {
    val imageBitmap = remember(drawable) {
        drawable?.run {
            val bitmap = createBitmap(48, 48)
            val canvas = Canvas(bitmap)
            setBounds(0, 0, 48, 48)
            draw(canvas)
            bitmap.asImageBitmap()
        }
    }
    imageBitmap?.let {
        Image(
            bitmap = it,
            contentDescription = appName,
            modifier = Modifier
                .padding(end = 10.dp)
                .size(26.dp)
        )
    }
}
