package com.example.hardware

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import androidx.core.content.ContextCompat
import com.example.model.ConnectedHardwareInfo
import com.example.model.UsbDeviceSummary
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface HardwareEvent {
    data class ExternalDisplayAttached(val displayId: Int, val name: String) : HardwareEvent
    data object ExternalDisplayDetached : HardwareEvent
    data class UsbDeviceAttached(val deviceName: String) : HardwareEvent
    data object UsbDeviceDetached : HardwareEvent
    data class UsbPermissionResult(val deviceId: Int, val granted: Boolean) : HardwareEvent
}

class UsbDisplayMonitor(private val context: Context) {

    companion object {
        const val ACTION_USB_PERMISSION = "com.aistudio.usbcasttv.mrxkqp.USB_PERMISSION"
        private const val ACTION_USB_STATE = "android.hardware.usb.action.USB_STATE"
    }

    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
    private val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _hardwareInfo = MutableStateFlow(ConnectedHardwareInfo())
    val hardwareInfo: StateFlow<ConnectedHardwareInfo> = _hardwareInfo.asStateFlow()

    private val _events = MutableSharedFlow<HardwareEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<HardwareEvent> = _events.asSharedFlow()

    private var lastExternalDisplayId: Int? = null
    private var isStarted = false

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            refreshHardwareState(emitDisplayEvents = true)
        }

        override fun onDisplayRemoved(displayId: Int) {
            refreshHardwareState(emitDisplayEvents = true)
        }

        override fun onDisplayChanged(displayId: Int) {
            refreshHardwareState(emitDisplayEvents = false)
        }
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshHardwareState(emitDisplayEvents = false)
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshHardwareState(emitDisplayEvents = false)
        }
    }

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    }
                    refreshHardwareState(emitDisplayEvents = false)
                    _events.tryEmit(
                        HardwareEvent.UsbDeviceAttached(
                            device?.productName ?: "Perangkat USB OTG"
                        )
                    )
                }

                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    refreshHardwareState(emitDisplayEvents = false)
                    _events.tryEmit(HardwareEvent.UsbDeviceDetached)
                }

                ACTION_USB_STATE, Intent.ACTION_BATTERY_CHANGED -> {
                    refreshHardwareState(emitDisplayEvents = false)
                }

                ACTION_USB_PERMISSION -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    }
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    refreshHardwareState(emitDisplayEvents = false)
                    device?.let {
                        _events.tryEmit(HardwareEvent.UsbPermissionResult(it.deviceId, granted))
                    }
                }
            }
        }
    }

    fun start() {
        if (isStarted) return
        isStarted = true
        displayManager.registerDisplayListener(displayListener, mainHandler)
        audioManager.registerAudioDeviceCallback(audioDeviceCallback, mainHandler)

        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(ACTION_USB_STATE)
            addAction(ACTION_USB_PERMISSION)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            usbReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        refreshHardwareState(emitDisplayEvents = false)
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        runCatching { displayManager.unregisterDisplayListener(displayListener) }
        runCatching { audioManager.unregisterAudioDeviceCallback(audioDeviceCallback) }
        runCatching { context.unregisterReceiver(usbReceiver) }
    }

    fun findExternalDisplay(): Display? {
        val presentationDisplays = displayManager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
        val activePresentation = presentationDisplays.firstOrNull {
            it.displayId != Display.DEFAULT_DISPLAY && it.state != Display.STATE_OFF
        }
        if (activePresentation != null) return activePresentation

        return displayManager.displays.firstOrNull {
            it.displayId != Display.DEFAULT_DISPLAY &&
                it.state != Display.STATE_OFF &&
                (it.flags and Display.FLAG_PRESENTATION) != 0
        } ?: displayManager.displays.firstOrNull {
            it.displayId != Display.DEFAULT_DISPLAY && it.state != Display.STATE_OFF
        }
    }

    fun requestUsbPermission(deviceId: Int? = null): Boolean {
        val devices = usbManager.deviceList.values.toList()
        val target = if (deviceId != null) {
            devices.firstOrNull { it.deviceId == deviceId }
        } else {
            devices.firstOrNull { !usbManager.hasPermission(it) } ?: devices.firstOrNull()
        } ?: return false

        if (usbManager.hasPermission(target)) {
            refreshHardwareState(emitDisplayEvents = false)
            _events.tryEmit(HardwareEvent.UsbPermissionResult(target.deviceId, true))
            return true
        }

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val permissionIntent = PendingIntent.getBroadcast(
            context,
            target.deviceId,
            Intent(ACTION_USB_PERMISSION).setPackage(context.packageName),
            flags
        )
        usbManager.requestPermission(target, permissionIntent)
        return true
    }

    fun refreshHardwareState(emitDisplayEvents: Boolean = false) {
        val extDisplay = findExternalDisplay()
        val mode = extDisplay?.mode
        val extWidth = mode?.physicalWidth ?: 0
        val extHeight = mode?.physicalHeight ?: 0
        val extHz = mode?.refreshRate ?: 0f

        val usbList = usbManager.deviceList.values.map { dev ->
            UsbDeviceSummary(
                deviceId = dev.deviceId,
                productName = dev.productName?.takeIf { it.isNotBlank() } ?: "Perangkat USB #${dev.deviceId}",
                manufacturerName = dev.manufacturerName?.takeIf { it.isNotBlank() } ?: "Vendor 0x${dev.vendorId.toString(16)}",
                vendorId = dev.vendorId,
                productId = dev.productId,
                deviceClassLabel = mapUsbClassLabel(dev),
                hasPermission = usbManager.hasPermission(dev),
                isOtgCapable = true
            )
        }

        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val wiredTvAudio = outputs.firstOrNull { info ->
            info.type == AudioDeviceInfo.TYPE_HDMI ||
                info.type == AudioDeviceInfo.TYPE_HDMI_ARC ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.type == AudioDeviceInfo.TYPE_HDMI_EARC) ||
                info.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                info.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && info.type == AudioDeviceInfo.TYPE_USB_ACCESSORY)
        }

        val audioLabel = when (wiredTvAudio?.type) {
            AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC -> "HDMI Audio TV"
            AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Audio / DAC"
            else -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    wiredTvAudio?.type == AudioDeviceInfo.TYPE_HDMI_EARC
                ) {
                    "HDMI eARC TV"
                } else {
                    "Speaker HP"
                }
            }
        }

        val batteryPct = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            .takeIf { it in 0..100 } ?: 100
        val isCharging = batteryManager.isCharging

        val previousId = lastExternalDisplayId
        val currentId = extDisplay?.displayId
        lastExternalDisplayId = currentId

        if (emitDisplayEvents) {
            if (previousId == null && currentId != null) {
                _events.tryEmit(
                    HardwareEvent.ExternalDisplayAttached(
                        currentId,
                        extDisplay.name ?: "Layar TV Eksternal"
                    )
                )
            } else if (previousId != null && currentId == null) {
                _events.tryEmit(HardwareEvent.ExternalDisplayDetached)
            }
        }

        _hardwareInfo.value = ConnectedHardwareInfo(
            isExternalDisplayConnected = extDisplay != null,
            externalDisplayId = currentId,
            externalDisplayName = extDisplay?.name?.takeIf { it.isNotBlank() } ?: "Belum ada TV terhubung",
            externalWidth = extWidth,
            externalHeight = extHeight,
            externalRefreshRateHz = extHz,
            isUsbOtgDetected = usbList.isNotEmpty(),
            usbDevices = usbList,
            audioOutputLabel = audioLabel,
            isHdmiOrUsbAudioActive = wiredTvAudio != null,
            batteryPercent = batteryPct,
            isCharging = isCharging,
            supportsDpAltModeHint = when {
                extDisplay != null && usbList.isNotEmpty() -> "USB-C HDMI + OTG Hub"
                extDisplay != null -> "USB-C DP Alt Mode / HDMI"
                usbList.isNotEmpty() -> "USB OTG Terpasang (Belum ada Display)"
                else -> "Menunggu Kabel USB-C / HDMI"
            }
        )
    }

    private fun mapUsbClassLabel(device: UsbDevice): String {
        return when (device.deviceClass) {
            UsbConstants.USB_CLASS_VIDEO -> "Video / Capture"
            UsbConstants.USB_CLASS_AUDIO -> "USB Audio"
            UsbConstants.USB_CLASS_HID -> "HID Mouse/Keyboard"
            UsbConstants.USB_CLASS_HUB -> "USB-C Hub / OTG"
            UsbConstants.USB_CLASS_MASS_STORAGE -> "Penyimpanan USB"
            UsbConstants.USB_CLASS_PER_INTERFACE -> "Multi-Fungsi USB-C"
            else -> "Perangkat USB OTG"
        }
    }
}
