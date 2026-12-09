package com.rimtzg.seniorlauncher

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.telecom.Call
import android.telephony.PhoneStateListener
import android.telephony.SignalStrength
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.rimtzg.seniorlauncher.ui.components.AdminPinDialog
import com.rimtzg.seniorlauncher.ui.screens.CallHistoryScreen
import com.rimtzg.seniorlauncher.ui.screens.DialerScreen
import com.rimtzg.seniorlauncher.ui.screens.FavoriteContactsScreen
import com.rimtzg.seniorlauncher.ui.screens.LauncherHomeScreen
import com.rimtzg.seniorlauncher.ui.theme.SeniorColors
import com.rimtzg.seniorlauncher.ui.theme.SeniorLauncherTheme
import java.util.Locale

private enum class LauncherScreen {
    HOME,
    FAVORITES,
    DIALER,
    CALL_HISTORY
}

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private lateinit var prefs: SeniorPreferences
    private lateinit var ringerReceiver: RingerProtectionReceiver
    private lateinit var batteryReceiver: BroadcastReceiver
    private lateinit var unknownCallerReceiver: BroadcastReceiver
    private lateinit var bluetoothReceiver: BroadcastReceiver

    private var batteryPercent by mutableIntStateOf(100)
    private var isCharging by mutableStateOf(false)
    private var signalLevel by mutableIntStateOf(4)
    private var wifiLevel by mutableIntStateOf(0)
    private var use24HourClock by mutableStateOf(false)

    private var telephonyCallback: Any? = null
    @Suppress("DEPRECATION")
    private var legacyPhoneStateListener: PhoneStateListener? = null
    private var wifiCallback: ConnectivityManager.NetworkCallback? = null
    private var strictSpamBlocking by mutableStateOf(false)
    private var unknownCallerAlertNumber by mutableStateOf<String?>(null)
    private var isTorchOn by mutableStateOf(false)
    private var isBluetoothOn by mutableStateOf(false)
    private var ringerMode by mutableIntStateOf(AudioManager.RINGER_MODE_NORMAL)
    private var brightnessPercent by mutableIntStateOf(50)
    private var currentScreen by mutableStateOf(LauncherScreen.HOME)
    private var dialerNumber by mutableStateOf("")
    private var favoriteContacts by mutableStateOf<List<FavoriteContact>>(emptyList())
    private var callHistory by mutableStateOf<List<CallHistoryEntry>>(emptyList())
    private var showAdminDialog by mutableStateOf(false)
    private var statusMessage by mutableStateOf<String?>(null)
    private var lowBatteryVoiceAlerted = false
    private var adminBypassLockTask = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = SeniorPreferences(this)
        use24HourClock = prefs.use24HourClock
        strictSpamBlocking = prefs.strictSpamBlocking
        ringerMode = prefs.desiredRingerMode
        isBluetoothOn = runCatching {
            val bm = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            bm.adapter?.isEnabled == true
        }.getOrDefault(false)

        tts = TextToSpeech(this, this)
        registerSystemReceivers()
        registerSignalListener()
        registerWifiListener()
        handleDialIntent(intent)

        onBackPressedDispatcher.addCallback(this) {
            when (currentScreen) {
                LauncherScreen.CALL_HISTORY -> currentScreen = LauncherScreen.DIALER
                LauncherScreen.DIALER -> {
                    dialerNumber = ""
                    currentScreen = LauncherScreen.HOME
                }
                LauncherScreen.FAVORITES -> currentScreen = LauncherScreen.HOME
                LauncherScreen.HOME -> Unit
            }
            // En la pantalla principal del launcher se ignora el botón Atrás
        }

        // Aplicar políticas MDM si ya somos Device Owner
        if (DeviceAdminReceiver.isDeviceOwner(this)) {
            DeviceAdminReceiver.applyDefaultPolicies(this)
        }

        setContent {
            SeniorLauncherTheme {
                val activeCallState by CallManager.activeCallState.collectAsState()
                var hadActiveCall by remember { mutableStateOf(false) }

                LaunchedEffect(activeCallState) {
                    if (activeCallState != null) {
                        hadActiveCall = true
                        if (activeCallState?.callState == Call.STATE_DISCONNECTED) {
                            unknownCallerAlertNumber = null
                            dialerNumber = ""
                            currentScreen = LauncherScreen.HOME
                        }
                    } else if (hadActiveCall) {
                        hadActiveCall = false
                        unknownCallerAlertNumber = null
                        dialerNumber = ""
                        currentScreen = LauncherScreen.HOME
                    }
                }

                when (currentScreen) {
                    LauncherScreen.FAVORITES -> {
                        FavoriteContactsScreen(
                            contacts = favoriteContacts,
                            onCallContact = { contact ->
                                announceAndVibrate(getString(R.string.tts_calling_contact, contact.name))
                                callPhoneNumber(contact.phoneNumber)
                            },
                            onWhatsAppContact = { contact ->
                                announceAndVibrate(getString(R.string.tts_whatsapp_contact, contact.name))
                                openWhatsAppChat(contact.phoneNumber)
                            },
                            onBack = {
                                announceAndVibrate(getString(R.string.tts_back))
                                currentScreen = LauncherScreen.HOME
                            }
                        )
                    }

                    LauncherScreen.DIALER -> {
                        DialerScreen(
                            phoneNumber = dialerNumber,
                            onPhoneNumberChange = { dialerNumber = it },
                            onDigitPressed = { digit ->
                                announceAndVibrate(digit, durationMs = 40L)
                            },
                            onCallNumber = { number ->
                                announceAndVibrate(getString(R.string.tts_calling))
                                callPhoneNumber(number)
                            },
                            onOpenCallHistory = {
                                announceAndVibrate(getString(R.string.tts_call_history))
                                callHistory = CallHistoryRepository.loadRecentCalls(this)
                                currentScreen = LauncherScreen.CALL_HISTORY
                            },
                            onBack = {
                                announceAndVibrate(getString(R.string.tts_back))
                                dialerNumber = ""
                                currentScreen = LauncherScreen.HOME
                            }
                        )
                    }

                    LauncherScreen.CALL_HISTORY -> {
                        CallHistoryScreen(
                            entries = callHistory,
                            onCallEntry = { entry ->
                                val spokenTarget = entry.cachedName ?: entry.number
                                announceAndVibrate(getString(R.string.tts_calling_contact, spokenTarget))
                                callPhoneNumber(entry.number)
                            },
                            onBack = {
                                announceAndVibrate(getString(R.string.tts_back))
                                currentScreen = LauncherScreen.DIALER
                            }
                        )
                    }

                    LauncherScreen.HOME -> {
                        LauncherHomeScreen(
                            batteryPercent = batteryPercent,
                            isCharging = isCharging,
                            signalLevel = signalLevel,
                            wifiLevel = wifiLevel,
                            use24HourClock = use24HourClock,
                            isTorchOn = isTorchOn,
                            isBluetoothOn = isBluetoothOn,
                            ringerMode = ringerMode,
                            brightnessPercent = brightnessPercent,
                            statusMessage = statusMessage,
                            onCallClick = {
                                announceAndVibrate(getString(R.string.tts_dial_phone))
                                currentScreen = LauncherScreen.DIALER
                            },
                            onFavoritesClick = {
                                announceAndVibrate(getString(R.string.tts_favorites))
                                favoriteContacts = FavoriteContactsRepository.loadFavorites(this)
                                currentScreen = LauncherScreen.FAVORITES
                            },
                            onWhatsAppClick = {
                                announceAndVibrate(getString(R.string.tts_whatsapp))
                                openWhatsApp()
                            },
                            onCameraClick = {
                                announceAndVibrate(getString(R.string.tts_camera))
                                launchSafely(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
                            },
                            onTorchClick = {
                                toggleTorch()
                            },
                            onBluetoothClick = {
                                toggleBluetooth()
                            },
                            onVolumeClick = {
                                cycleVolumeMode()
                            },
                            onBrightnessClick = {
                                cycleBrightness()
                            },
                            onSosHoldTick = { progress ->
                                vibrateMs((30 + (progress * 70)).toLong())
                            },
                            onSosTriggered = {
                                announceAndVibrate(getString(R.string.tts_sos_sending), durationMs = 250L)
                                SosManager.triggerSos(this) { status ->
                                    statusMessage = status
                                }
                            },
                            onClockClick = { spokenTime ->
                                announceAndVibrate(spokenTime)
                            },
                            onDateClick = { date ->
                                announceAndVibrate(getString(R.string.tts_current_date, date))
                            },
                            onAdminTrigger = {
                                vibrateMs(120L)
                                showAdminDialog = true
                            }
                        )
                    }
                }

                if (showAdminDialog) {
                    AdminPinDialog(
                        expectedPin = prefs.adminPin,
                        initialEmergencyContacts = prefs.emergencyContactsRaw,
                        initialUse24hClock = use24HourClock,
                        initialStrictSpamBlocking = strictSpamBlocking,
                        isDeviceOwner = DeviceAdminReceiver.isDeviceOwner(this),
                        onPinValidated = {
                            adminBypassLockTask = true
                            runCatching { stopLockTask() }
                            DeviceAdminReceiver.setStatusBarHidden(this@MainActivity, false)
                            setStatusBarVisibility(false)
                        },
                        onOpenSettings = {
                            launchSafely(Intent(Settings.ACTION_SETTINGS))
                        },
                        onSaveConfig = { contacts, newPin, use24h, strictSpam ->
                            prefs.emergencyContactsRaw = contacts
                            if (!newPin.isNullOrBlank()) {
                                prefs.adminPin = newPin
                            }
                            prefs.use24HourClock = use24h
                            use24HourClock = use24h
                            prefs.strictSpamBlocking = strictSpam
                            strictSpamBlocking = strictSpam
                        },
                        onReenterKiosk = {
                            adminBypassLockTask = false
                            DeviceAdminReceiver.setStatusBarHidden(this@MainActivity, true)
                            setStatusBarVisibility(true)
                            ensureLockTaskIfPermitted()
                        },
                        onDismiss = {
                            showAdminDialog = false
                        }
                    )
                }

                unknownCallerAlertNumber?.let { caller ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SeniorColors.WarningRed)
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = stringResource(R.string.incall_unknown_banner),
                                tint = SeniorColors.HighContrastYellow,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.incall_unknown_banner),
                                color = SeniorColors.HighContrastWhite,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = caller,
                                color = SeniorColors.HighContrastYellow,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(28.dp))
                            Button(
                                onClick = { unknownCallerAlertNumber = null },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SeniorColors.PureBlack
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.unknown_caller_dismiss),
                                    color = SeniorColors.HighContrastWhite,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
        setStatusBarVisibility(true)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDialIntent(intent)
    }

    private fun handleDialIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_DIAL || action == Intent.ACTION_VIEW) {
            val data = intent.data
            if (data != null && data.scheme == "tel") {
                dialerNumber = data.schemeSpecificPart.orEmpty()
                currentScreen = LauncherScreen.DIALER
            } else if (action == Intent.ACTION_DIAL) {
                currentScreen = LauncherScreen.DIALER
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (CallManager.activeCallState.value == null) {
            unknownCallerAlertNumber = null
        }
        if (!adminBypassLockTask) {
            setStatusBarVisibility(true)
            ensureLockTaskIfPermitted()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !adminBypassLockTask) {
            setStatusBarVisibility(true)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(ringerReceiver) }
        runCatching { unregisterReceiver(batteryReceiver) }
        runCatching { unregisterReceiver(unknownCallerReceiver) }
        runCatching { unregisterReceiver(bluetoothReceiver) }
        unregisterSignalListener()
        unregisterWifiListener()
        tts?.stop()
        tts?.shutdown()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.getDefault())
            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                val fallback = tts?.setLanguage(Locale.US)
                ttsReady = fallback != TextToSpeech.LANG_MISSING_DATA &&
                    fallback != TextToSpeech.LANG_NOT_SUPPORTED
            } else {
                ttsReady = true
            }
        }
    }

    private fun registerSystemReceivers() {
        ringerReceiver = RingerProtectionReceiver()
        val ringerFilter = IntentFilter().apply {
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(RingerProtectionReceiver.VOLUME_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(
            this,
            ringerReceiver,
            ringerFilter,
            ContextCompat.RECEIVER_EXPORTED
        )

        batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != Intent.ACTION_BATTERY_CHANGED) return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)

                if (level >= 0 && scale > 0) {
                    batteryPercent = (level * 100) / scale
                }
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL

                if (isCharging) {
                    lowBatteryVoiceAlerted = false
                    prefs.lowBatterySmsSentThisCycle = false
                } else {
                    if (batteryPercent < 20 && !lowBatteryVoiceAlerted) {
                        lowBatteryVoiceAlerted = true
                        speak(getString(R.string.tts_low_battery))
                    }
                    if (batteryPercent < 15 && !prefs.lowBatterySmsSentThisCycle) {
                        prefs.lowBatterySmsSentThisCycle = true
                        SosManager.sendLowBatteryAlertSms(context, batteryPercent)
                    }
                }
            }
        }
        ContextCompat.registerReceiver(
            this,
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_EXPORTED
        )

        unknownCallerReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != SpamCallScreeningService.ACTION_UNKNOWN_CALLER_ALERT) return
                val caller = intent.getStringExtra(SpamCallScreeningService.EXTRA_PHONE_NUMBER)
                    ?: getString(R.string.unknown_caller_default)
                unknownCallerAlertNumber = caller
                announceAndVibrate(getString(R.string.tts_unknown_caller), 200L)
            }
        }
        ContextCompat.registerReceiver(
            this,
            unknownCallerReceiver,
            IntentFilter(SpamCallScreeningService.ACTION_UNKNOWN_CALLER_ALERT),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        bluetoothReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != BluetoothAdapter.ACTION_STATE_CHANGED) return
                val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                if (state == BluetoothAdapter.STATE_ON) {
                    isBluetoothOn = true
                } else if (state == BluetoothAdapter.STATE_OFF) {
                    isBluetoothOn = false
                }
            }
        }
        ContextCompat.registerReceiver(
            this,
            bluetoothReceiver,
            IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    private fun registerSignalListener() {
        runCatching {
            val tm = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            if (tm.simState == TelephonyManager.SIM_STATE_ABSENT) {
                signalLevel = -1
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                signalLevel = tm.signalStrength?.level?.coerceIn(0, 4) ?: 0
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val callback = object : TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
                    override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
                        signalLevel = if (tm.simState == TelephonyManager.SIM_STATE_ABSENT) {
                            -1
                        } else {
                            signalStrength.level.coerceIn(0, 4)
                        }
                    }
                }
                telephonyCallback = callback
                tm.registerTelephonyCallback(mainExecutor, callback)
            } else {
                @Suppress("DEPRECATION")
                val listener = object : PhoneStateListener() {
                    @Deprecated("Deprecated in Java")
                    override fun onSignalStrengthsChanged(signalStrength: SignalStrength?) {
                        signalLevel = if (tm.simState == TelephonyManager.SIM_STATE_ABSENT) {
                            -1
                        } else {
                            signalStrength?.level?.coerceIn(0, 4) ?: 0
                        }
                    }
                }
                legacyPhoneStateListener = listener
                @Suppress("DEPRECATION")
                tm.listen(listener, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS)
            }
        }.onFailure {
            Log.w(TAG, "No se pudo registrar listener de señal celular", it)
        }
    }

    private fun unregisterSignalListener() {
        runCatching {
            val tm = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (telephonyCallback as? TelephonyCallback)?.let { tm.unregisterTelephonyCallback(it) }
            } else {
                @Suppress("DEPRECATION")
                legacyPhoneStateListener?.let { tm.listen(it, PhoneStateListener.LISTEN_NONE) }
            }
        }
    }

    private fun registerWifiListener() {
        runCatching {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            updateInitialWifiLevel(cm)

            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    val caps = cm.getNetworkCapabilities(network)
                    wifiLevel = extractWifiLevel(caps)
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    wifiLevel = extractWifiLevel(networkCapabilities)
                }

                override fun onLost(network: Network) {
                    wifiLevel = 0
                }
            }
            wifiCallback = callback
            cm.registerNetworkCallback(request, callback)
        }.onFailure {
            Log.w(TAG, "No se pudo registrar listener de Wi-Fi", it)
        }
    }

    private fun unregisterWifiListener() {
        runCatching {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            wifiCallback?.let { cm.unregisterNetworkCallback(it) }
        }
    }

    private fun updateInitialWifiLevel(cm: ConnectivityManager) {
        val active = cm.activeNetwork
        val caps = active?.let { cm.getNetworkCapabilities(it) }
        wifiLevel = if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            extractWifiLevel(caps)
        } else {
            0
        }
    }

    private fun extractWifiLevel(caps: NetworkCapabilities?): Int {
        if (caps == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return 0
        val rssi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (caps.transportInfo as? WifiInfo)?.rssi
        } else {
            null
        } ?: run {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            wm.connectionInfo?.rssi
        } ?: -65

        return when {
            rssi >= -60 -> 4
            rssi >= -70 -> 3
            rssi >= -80 -> 2
            else -> 1
        }
    }

    private fun ensureLockTaskIfPermitted() {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        if (dpm.isLockTaskPermitted(packageName)) {
            runCatching { startLockTask() }
        }
    }

    private fun setStatusBarVisibility(hidden: Boolean) {
        WindowCompat.setDecorFitsSystemWindows(window, !hidden)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (hidden) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }

    private fun announceAndVibrate(text: String, durationMs: Long = 60L) {
        vibrateMs(durationMs)
        speak(text)
    }

    private fun speak(text: String) {
        if (ttsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "senior_tts_${System.currentTimeMillis()}")
        }
    }

    private fun vibrateMs(durationMs: Long) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    private fun toggleTorch() {
        val cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = runCatching {
            cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()

        if (cameraId == null) {
            announceAndVibrate(getString(R.string.tts_torch_unavailable))
            statusMessage = getString(R.string.status_torch_unavailable)
            return
        }

        val nextState = !isTorchOn
        runCatching {
            cameraManager.setTorchMode(cameraId, nextState)
            isTorchOn = nextState
            announceAndVibrate(
                getString(if (nextState) R.string.tts_torch_on else R.string.tts_torch_off)
            )
        }.onFailure {
            Log.e(TAG, "Error controlando linterna", it)
            statusMessage = getString(R.string.status_torch_error)
        }
    }

    @Suppress("DEPRECATION")
    private fun toggleBluetooth() {
        val bm = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = bm.adapter
        if (adapter == null) {
            statusMessage = getString(R.string.status_app_unavailable)
            return
        }

        val targetEnable = !adapter.isEnabled
        val toggled = runCatching {
            if (targetEnable) adapter.enable() else adapter.disable()
        }.getOrDefault(false)

        if (toggled) {
            isBluetoothOn = targetEnable
            announceAndVibrate(
                getString(if (targetEnable) R.string.tts_bluetooth_on else R.string.tts_bluetooth_off)
            )
        } else {
            val fallbackIntent = if (targetEnable) {
                Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
            } else {
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            }
            launchSafely(fallbackIntent)
        }
    }

    private fun cycleVolumeMode() {
        val nextMode = when (ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        prefs.desiredRingerMode = nextMode
        ringerMode = nextMode

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        runCatching {
            audioManager.ringerMode = nextMode
        }.onFailure {
            if (nextMode == AudioManager.RINGER_MODE_SILENT) {
                runCatching { audioManager.setStreamVolume(AudioManager.STREAM_RING, 0, 0) }
            }
        }
        if (nextMode == AudioManager.RINGER_MODE_NORMAL) {
            runCatching {
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)
                audioManager.setStreamVolume(AudioManager.STREAM_RING, maxVol, 0)
            }
        }

        val ttsRes = when (nextMode) {
            AudioManager.RINGER_MODE_VIBRATE -> R.string.tts_vol_vibrate
            AudioManager.RINGER_MODE_SILENT -> R.string.tts_vol_silent
            else -> R.string.tts_vol_normal
        }
        announceAndVibrate(getString(ttsRes))
    }

    private fun cycleBrightness() {
        val nextPercent = when (brightnessPercent) {
            25 -> 50
            50 -> 75
            else -> 25
        }
        brightnessPercent = nextPercent
        DeviceAdminReceiver.setScreenBrightness(this, (nextPercent * 255) / 100)
        val lp = window.attributes
        lp.screenBrightness = nextPercent / 100f
        window.attributes = lp
        announceAndVibrate(getString(R.string.tts_brightness, nextPercent))
    }

    private fun openWhatsApp() {
        val launchIntent = packageManager.getLaunchIntentForPackage("com.whatsapp")
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            statusMessage = getString(R.string.status_whatsapp_missing)
        }
    }

    private fun openWhatsAppChat(phoneNumber: String) {
        val cleanDigits = phoneNumber.filter { it.isDigit() }
        val uri = Uri.parse("https://wa.me/$cleanDigits")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.whatsapp")
        }
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            openWhatsApp()
        }
    }

    private fun callPhoneNumber(phoneNumber: String) {
        val hasCallPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        val action = if (hasCallPermission) Intent.ACTION_CALL else Intent.ACTION_DIAL
        launchSafely(Intent(action, Uri.parse("tel:$phoneNumber")))
    }

    private fun launchSafely(intent: Intent) {
        runCatching { startActivity(intent) }
            .onFailure {
                Log.e(TAG, "No se pudo abrir la actividad: ${intent.action}", it)
                statusMessage = getString(R.string.status_app_unavailable)
            }
    }

    companion object {
        private const val TAG = "MainActivity"
    }
}
