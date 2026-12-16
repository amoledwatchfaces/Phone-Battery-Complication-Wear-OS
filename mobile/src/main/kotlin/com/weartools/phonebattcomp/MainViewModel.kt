package com.weartools.phonebattcomp


import android.annotation.SuppressLint
import android.app.Activity
import android.content.ContentValues.TAG
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.BatteryManager
import android.os.Build
import android.util.Log
import androidx.concurrent.futures.await
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.wear.remote.interactions.RemoteActivityHelper
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.CapabilityInfo
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.Node
import com.google.android.gms.wearable.NodeClient
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.play.core.review.ReviewManagerFactory
import com.weartools.phonebattcomp.data.CalendarInfo
import com.weartools.phonebattcomp.data.UserPreferences
import com.weartools.phonebattcomp.data.UserPreferencesRepository
import com.weartools.phonebattcomp.di.ServiceCommunication
import com.weartools.phonebattcomp.receiver.BatteryStatusBroadcastReceiver
import com.weartools.phonebattcomp.receiver.CalendarContentObserver
import com.weartools.phonebattcomp.receiver.CalendarContentObserver.Companion.getAllCalendars
import com.weartools.phonebattcomp.utils.registerCalendarObserver
import com.weartools.phonebattcomp.utils.unregisterCalendarObserver
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds


@HiltViewModel
class MainViewModel @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val capabilityClient: CapabilityClient,
    private val nodeClient: NodeClient,
    private val remoteActivityHelper: RemoteActivityHelper,
    private val dataClient: DataClient,
    private val batteryManager: BatteryManager,
    private val calendarContentObserver: CalendarContentObserver,
    private val dataStore: DataStore<UserPreferences>,
    preferences: UserPreferencesRepository,
) : ViewModel(){

    val preferences: StateFlow<UserPreferences> = preferences
        .getPreferences()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = UserPreferences()
        )

    val isCrashlyticsAvailable = BuildConfig.CRASHLYTICS_AVAILABLE

    private var wearNodesWithApp: Set<Node>? = null

    // Method to handle capability changes
    fun onCapabilityChanged(capabilityInfo: CapabilityInfo) {
        Log.d("CAPABILITY", "Capability changed: ${capabilityInfo.name}")
        viewModelScope.launch {
            findAllWearDevices(silent = true)
        }
    }

    private val _isMessageShown = MutableSharedFlow<Boolean>()
    private val loaderStateMutableStateFlow = MutableStateFlow(value = false)
    private val watchAvailableStateMutableStateFlow = MutableStateFlow(value = false)
    private val connectedNodesMutableStateFlow = MutableStateFlow(emptyList<Node>())
    private val commonNodesMutableStateFlow = MutableStateFlow(emptyList<Node>())
    private val _selectedWearNodeId = MutableStateFlow<String?>(null)
    private val isWearableApiSupportedMutableStateFlow = MutableStateFlow(value = true)

    // Backing property to hold the mutable state of the calendar list
    private val _calendarsStateFlow = MutableStateFlow<List<CalendarInfo>>(emptyList())
    val calendarsStateFlow: StateFlow<List<CalendarInfo>> = _calendarsStateFlow

    val isMessageShownFlow = _isMessageShown.asSharedFlow()
    val loaderStateStateFlow: StateFlow<Boolean> = loaderStateMutableStateFlow.asStateFlow()
    val watchAvailableStateStateFlow: StateFlow<Boolean> = watchAvailableStateMutableStateFlow.asStateFlow()
    val connectedNodesStateFlow: StateFlow<List<Node>?> = connectedNodesMutableStateFlow.asStateFlow()
    val commonNodesStateFlow: StateFlow<List<Node>?> = commonNodesMutableStateFlow.asStateFlow()
    val selectedWearNode: StateFlow<Node?> = combine(
        commonNodesMutableStateFlow,
        _selectedWearNodeId
    ) { nodes, selectedId ->
        if (nodes.isEmpty()) null
        else nodes.firstOrNull { it.id == selectedId } ?: nodes.first()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val isWearableApiSupportedStateFlow: StateFlow<Boolean> = isWearableApiSupportedMutableStateFlow.asStateFlow()

    var message: String = ""

    private fun setMessageShown() {
        viewModelScope.launch {
            _isMessageShown.emit(true)
        }
    }

    fun selectWearNode(nodeId: String) {
        _selectedWearNodeId.value = nodeId
    }

    fun refreshWatchConnection() {
        viewModelScope.launch {
            findAllWearDevices(silent = true)
        }
    }

    fun openPlayStoreOnWear(context: Context, targetNodeId: String? = null) {
        viewModelScope.launch {
            val intent = Intent(Intent.ACTION_VIEW)
                .addCategory(Intent.CATEGORY_BROWSABLE)
                .setData(BuildConfig.PLAY_STORE_APP_URI.toUri())
            try {
                remoteActivityHelper.startRemoteActivity(targetIntent = intent, targetNodeId = targetNodeId).await()
                message = context.getString(R.string.toast_check_wearable)
                _isMessageShown.emit(true)
            } catch (_: CancellationException) {
                // Request was canceled normally
            } catch (_: Throwable) {
                message = "Play Store Request Failed. Wear device(s) may not support Play Store"
                _isMessageShown.emit(true)
            }
        }
    }

    suspend fun findAllWearDevices(silent: Boolean = false) {
        loaderStateMutableStateFlow.value = true
        try {
            val connectedNodes = nodeClient.connectedNodes.await()

            withContext(Dispatchers.Main) {
                connectedNodesMutableStateFlow.value = connectedNodes
                if (!silent) {
                    delay(600L.milliseconds)
                }
                updateUI(silent = silent)
            }
        } catch (_: CancellationException) {
            loaderStateMutableStateFlow.value = false
        } catch (t: Throwable) {
            loaderStateMutableStateFlow.value = false
            if (t is ApiException && t.statusCode == 17) {
                isWearableApiSupportedMutableStateFlow.value = false
                if (!silent) {
                    message = "Wearable API is not supported on this device."
                    _isMessageShown.emit(true)
                }
            } else if (!silent) {
                message = "Node request failed to return any results."
                _isMessageShown.emit(true)
            }
        }
    }

    private fun findWearDevicesWithApp() {
        Log.d(TAG, "findWearDevicesWithApp()")
        viewModelScope.launch {
            try {
                val capabilityInfo = capabilityClient
                    .getCapability(BuildConfig.CAPABILITY_WEAR_APP, CapabilityClient.FILTER_ALL)
                    .await()

                Log.d(TAG, "Capability request succeeded (${capabilityInfo.nodes.size} nodes).")
                wearNodesWithApp = capabilityInfo.nodes

                val connectedSet = connectedNodesStateFlow.value?.toSet() ?: emptySet()
                val commonNodes = wearNodesWithApp?.filter { it in connectedSet }.orEmpty()
                commonNodesMutableStateFlow.value = commonNodes

                if (commonNodes.isNotEmpty()) {
                    WearListener.sendBatteryInfoToWatch(
                        level = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY),
                        isCharging = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS) == BatteryManager.BATTERY_STATUS_CHARGING,
                        forceUpdate = true,
                        dataClient = dataClient,
                        batteryManager = batteryManager,
                    )
                    if (preferences.value.notificationsSync) {
                        ServiceCommunication.sendToWatchFlow.emit(Unit)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is ApiException && e.statusCode == 17) {
                    isWearableApiSupportedMutableStateFlow.value = false
                }
                Log.e(TAG, "Capability request failed: ${e.message}")
            } finally {
                loaderStateMutableStateFlow.value = false
            }
        }
    }

    @SuppressLint("StringFormatInvalid")
    private fun updateUI(silent: Boolean = false) {
        val allConnectedNodes = connectedNodesStateFlow.value
        when {
            allConnectedNodes.isNullOrEmpty() -> {
                loaderStateMutableStateFlow.value = false
                watchAvailableStateMutableStateFlow.value = false
                commonNodesMutableStateFlow.value = emptyList()
                if (!silent) {
                    message = "No wearable devices found…"
                    setMessageShown()
                }
            }
            else -> {
                watchAvailableStateMutableStateFlow.value = true
                if (!silent) {
                    message = "Wearable connected: ${allConnectedNodes.joinToString(", ") { it.displayName }}"
                    setMessageShown()
                }
                findWearDevicesWithApp()
            }
        }
    }

    fun showRateDialog(context: Context) {
        val activity = context.findActivity()
        viewModelScope.launch {
            try {
                if (activity != null && !activity.isFinishing && !activity.isDestroyed) {
                    val reviewManager = ReviewManagerFactory.create(activity)
                    val reviewInfo = reviewManager.requestReviewFlow().await()
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        reviewManager.launchReviewFlow(activity, reviewInfo).await()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "In-app review flow skipped: ${e.message}")
            }
            runCatching {
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        "market://details?id=${context.packageName}".toUri()
                    )
                )
            }
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    fun activateBatterySync(context: Context) {

        BatteryStatusBroadcastReceiver.subscribeToUpdates(context)

        viewModelScope.launch {
            try {
                val request = PutDataMapRequest.create(BATTERY_PATH).apply{
                    dataMap.putInt(BATTERY_KEY, batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY))
                    dataMap.putBoolean(IS_CHARGING_KEY, batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS) == BatteryManager.BATTERY_STATUS_CHARGING)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        dataMap.putLong(CHARGE_TIME_REMAINING_KEY, batteryManager.computeChargeTimeRemaining())
                    }
                }
                    .asPutDataRequest()
                    .setUrgent()
                dataClient.putDataItem(request)
            } catch (e: Exception) {
                Log.e(TAG, "activateBatterySync failed: ${e.message}")
            }
        }
    }

    /*
    fun setActiveSyncState(state: Boolean) {
        viewModelScope.launch {
            dataStore.updateData { it.copy(activeSync = state) }
        }
        val request = PutDataMapRequest.create(ACTIVE_SYNC_PATH).apply{
            dataMap.putBoolean(ACTIVE_SYNC_KEY, state)
            dataMap.putLong("immediate-update", System.currentTimeMillis()) }
            .asPutDataRequest()
            .setUrgent()

        dataClient.putDataItem(request)
    }
    */

    fun setCalendarSyncState(state: Boolean) {
        viewModelScope.launch {
            dataStore.updateData { it.copy(calendarSync = state) }
        }
    }

    fun setNotificationsSyncState(state: Boolean) {
        viewModelScope.launch {
            dataStore.updateData { it.copy(notificationsSync = state) }
            ServiceCommunication.sendToWatchFlow.emit(Unit)
        }
    }

    fun setMediaPlaybackSyncState(state: Boolean) {
        viewModelScope.launch {
            dataStore.updateData { it.copy(mediaPlaybackSync = state) }
            ServiceCommunication.sendToWatchFlow.emit(Unit)
        }
    }

    fun setBackgroundServiceState(state: Boolean) {
        viewModelScope.launch {
            dataStore.updateData { it.copy(backgroundServiceState = state) }
        }
    }

    fun setCrashlytics(enabled: Boolean) {
        if (!isCrashlyticsAvailable) return
        viewModelScope.launch {
            dataStore.updateData { it.copy(crashlytics = enabled, crashlyticsNoticeAccepted = true) }
            runCatching {
                if (com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) {
                    com.google.firebase.crashlytics.FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled = enabled
                }
            }
        }
    }

    fun isMyNotificationsServiceRunning(context: Context): Boolean {
        val isServiceRunning = NotificationManagerCompat.getEnabledListenerPackages(context).contains(BuildConfig.APPLICATION_ID)
        viewModelScope.launch {
            dataStore.updateData { it.copy(backgroundServiceState = isServiceRunning) }
        }
        return isServiceRunning
    }

    fun changeCalendarContentObserver(register: Boolean, context: Context){
        /** Register Content observer **/
        if (register){
            context.registerCalendarObserver(calendarContentObserver)
            // Send Events immediately
            viewModelScope.launch {
                CalendarContentObserver.queryAllFutureCalendarEventAndSend(
                    context, preferences.value.syncedCalendarsIds
                )
            }
        }
        else {
            context.unregisterCalendarObserver(calendarContentObserver)
        }

    }

    fun fetchCalendars(context: Context) {
        viewModelScope.launch {
            // Fetch the calendars in a background thread
            val calendars = withContext(Dispatchers.IO) {
                getAllCalendars(context)
            }
            // Update the StateFlow with the new list of calendars
            _calendarsStateFlow.value = calendars
        }
    }
    fun saveAllCalendarsOnEnabled(context: Context){
        viewModelScope.launch {
            val allCalendars = withContext(Dispatchers.IO) { getAllCalendars(context) }
            dataStore.updateData { it.copy(
                syncedCalendars = allCalendars,
                syncedCalendarsIds = allCalendars.map { calendar -> calendar.calendarId }.joinToString(",")
            ) }
        }
    }
    fun addSyncedCalendar(calendarInfo: CalendarInfo){
        viewModelScope.launch {
            val updatedCalendars = preferences.value.syncedCalendars.plus(calendarInfo)
            dataStore.updateData {
                it.copy(
                    syncedCalendars = updatedCalendars,
                    syncedCalendarsIds = updatedCalendars.map { calendar -> calendar.calendarId }.joinToString(",")
                )
            }
        }
    }
    fun removeSyncedCalendar(calendarInfo: CalendarInfo){
        viewModelScope.launch {
            val updatedCalendars = preferences.value.syncedCalendars.minus(calendarInfo)
            dataStore.updateData {
                it.copy(
                    syncedCalendars = updatedCalendars,
                    syncedCalendarsIds = updatedCalendars.map { calendar -> calendar.calendarId }.joinToString(",")
                )
            }
        }
    }

    private val _installedAppsStateFlow = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedAppsStateFlow: StateFlow<List<AppInfo>> = _installedAppsStateFlow

    fun fetchInstalledApps(context: Context) {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
                val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
                resolveInfos.mapNotNull { resolveInfo ->
                    try {
                        val pkg = resolveInfo.activityInfo.packageName
                        if (pkg == context.packageName) return@mapNotNull null
                        val appName = resolveInfo.loadLabel(pm).toString()
                        val icon = resolveInfo.loadIcon(pm)
                        AppInfo(packageName = pkg, appName = appName, icon = icon)
                    } catch (_: Exception) {
                        null
                    }
                }.distinctBy { it.packageName }.sortedBy { it.appName.lowercase() }
            }
            _installedAppsStateFlow.value = apps
        }
    }

    fun toggleDisabledAppPackage(packageName: String) {
        viewModelScope.launch {
            val currentSet = preferences.value.disabledAppPackages
            val updatedSet = if (currentSet.contains(packageName)) {
                currentSet - packageName
            } else {
                currentSet + packageName
            }
            dataStore.updateData { it.copy(disabledAppPackages = updatedSet) }
            ServiceCommunication.sendToWatchFlow.emit(Unit)
        }
    }

    fun setDisabledAppPackages(disabledPackages: Set<String>) {
        viewModelScope.launch {
            dataStore.updateData { it.copy(disabledAppPackages = disabledPackages) }
            ServiceCommunication.sendToWatchFlow.emit(Unit)
        }
    }


}

data class AppInfo(
    val packageName: String,
    val appName: String,
    val icon: Drawable?
)