package com.example.falcontv.data.cast

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.Inet4Address
import java.net.InetAddress
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private const val CAST_TAG = "FalconCast"

internal fun buildLocalCastDeviceName(): String {
    val manufacturer = Build.MANUFACTURER.orEmpty().trim()
    val model = Build.MODEL.orEmpty().trim()
    val label = when {
        model.isBlank() -> "Android TV"
        manufacturer.isNotBlank() && model.startsWith(manufacturer, ignoreCase = true) -> model
        manufacturer.isNotBlank() -> "$manufacturer $model"
        else -> model
    }
    return FalconCastProtocol.sanitizeServiceName("FALCON TV ($label)")
}

private fun acquireMulticastLockSafely(context: Context, tag: String): WifiManager.MulticastLock? {
    return runCatching {
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        wifiManager?.createMulticastLock(tag)?.apply {
            setReferenceCounted(false)
            acquire()
        }
    }.getOrNull()
}

private fun releaseMulticastLockSafely(lock: WifiManager.MulticastLock?) {
    if (lock == null) return
    runCatching {
        if (lock.isHeld) {
            lock.release()
        }
    }
}

/**
 * TV-side controller: starts the lightweight local HTTP server (preferred port 8989)
 * and publishes the "_falcontv._tcp." NSD/mDNS service on the local network.
 */
class FalconCastTvAdvertiser(
    context: Context,
    onCastPlaybackReceived: (CastPlaybackPayload) -> Unit,
    preferredPort: Int = FalconCastProtocol.DEFAULT_PORT
) {
    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val deviceName = buildLocalCastDeviceName()
    private val server = FalconCastServer(
        deviceNameProvider = { registeredServiceName ?: deviceName },
        onCastPlaybackReceived = onCastPlaybackReceived,
        preferredPort = preferredPort
    )

    private val isActive = AtomicBoolean(false)
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    @Volatile
    private var registeredServiceName: String? = null

    @Synchronized
    fun start() {
        if (isActive.get() && server.isRunning) return
        val boundPort = server.start()
        if (boundPort <= 0) {
            Log.w(CAST_TAG, "Failed to start local cast HTTP server")
            return
        }
        isActive.set(true)
        registerNsdService(boundPort)
    }

    @Synchronized
    fun stop() {
        if (!isActive.getAndSet(false)) {
            server.stop()
            return
        }
        unregisterNsdService()
        releaseMulticastLockSafely(multicastLock)
        multicastLock = null
        server.stop()
        registeredServiceName = null
    }

    private fun registerNsdService(port: Int) {
        val manager = nsdManager ?: return
        unregisterNsdService()

        multicastLock = acquireMulticastLockSafely(appContext, "FalconCastTvAdvertiser")

        val serviceInfo = NsdServiceInfo().apply {
            serviceName = deviceName
            serviceType = FalconCastProtocol.SERVICE_TYPE
            setPort(port)
        }

        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) {
                registeredServiceName = info.serviceName
                Log.d(CAST_TAG, "NSD service registered: ${info.serviceName} (${info.serviceType}) on port $port")
            }

            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                Log.w(CAST_TAG, "NSD registration failed: code=$errorCode")
                synchronized(this@FalconCastTvAdvertiser) {
                    if (registrationListener === this) {
                        registrationListener = null
                    }
                }
            }

            override fun onServiceUnregistered(info: NsdServiceInfo) {
                Log.d(CAST_TAG, "NSD service unregistered: ${info.serviceName}")
            }

            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                Log.w(CAST_TAG, "NSD unregistration failed: code=$errorCode")
            }
        }

        registrationListener = listener
        runCatching {
            manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure { err ->
            Log.w(CAST_TAG, "registerService error: ${err.message}")
            registrationListener = null
        }
    }

    private fun unregisterNsdService() {
        val manager = nsdManager
        val listener = registrationListener
        registrationListener = null
        if (manager != null && listener != null) {
            runCatching { manager.unregisterService(listener) }
        }
    }
}

/**
 * Phone/Tablet-side controller: discovers active "_falcontv._tcp." TV receivers
 * via Android NsdManager with safe cross-API resolution (API 24..37).
 */
class FalconCastDeviceDiscoverer(context: Context) {
    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val callbackExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "FalconCast-NsdResolve").apply { isDaemon = true }
    }

    private val _devices = MutableStateFlow<List<CastDeviceInfo>>(emptyList())
    val devices: StateFlow<List<CastDeviceInfo>> = _devices.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    private val _discoveryError = MutableStateFlow<String?>(null)
    val discoveryError: StateFlow<String?> = _discoveryError.asStateFlow()

    private val discoveredByServiceName = ConcurrentHashMap<String, CastDeviceInfo>()
    private val api34Callbacks = ConcurrentHashMap<String, Any>()
    private val legacyResolveLock = Any()
    private val legacyResolveQueue = ArrayDeque<NsdServiceInfo>()
    private var legacyResolveInFlight = false

    private val isActive = AtomicBoolean(false)
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    @Synchronized
    fun startDiscovery(): Boolean {
        if (isActive.get()) return true
        val manager = nsdManager
        if (manager == null) {
            _discoveryError.value = "NSD servisi bu cihazda kullanılamıyor."
            return false
        }

        discoveredByServiceName.clear()
        _devices.value = emptyList()
        _discoveryError.value = null
        _isDiscovering.value = true
        isActive.set(true)

        multicastLock = acquireMulticastLockSafely(appContext, "FalconCastDiscoverer")

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                Log.d(CAST_TAG, "NSD discovery started for $regType")
                _isDiscovering.value = true
            }

            override fun onServiceFound(service: NsdServiceInfo) {
                if (!isActive.get()) return
                if (!FalconCastProtocol.matchesServiceType(service.serviceType)) return
                Log.d(CAST_TAG, "NSD service found: ${service.serviceName} (${service.serviceType})")
                resolveDiscoveredService(service)
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                Log.d(CAST_TAG, "NSD service lost: ${service.serviceName}")
                removeService(service.serviceName)
            }

            override fun onDiscoveryStopped(serviceType: String) {
                Log.d(CAST_TAG, "NSD discovery stopped: $serviceType")
                _isDiscovering.value = false
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(CAST_TAG, "NSD startDiscoveryFailed: code=$errorCode")
                _discoveryError.value = "Yerel ağ taraması başlatılamadı."
                stopDiscovery()
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(CAST_TAG, "NSD stopDiscoveryFailed: code=$errorCode")
                _isDiscovering.value = false
            }
        }

        discoveryListener = listener
        val started = runCatching {
            manager.discoverServices(
                FalconCastProtocol.SERVICE_TYPE,
                NsdManager.PROTOCOL_DNS_SD,
                listener
            )
            true
        }.getOrElse { err ->
            Log.w(CAST_TAG, "discoverServices threw: ${err.message}")
            _discoveryError.value = "Yerel ağ taraması başlatılamadı."
            stopDiscovery()
            false
        }
        return started
    }

    @Synchronized
    fun stopDiscovery() {
        val wasActive = isActive.getAndSet(false)
        _isDiscovering.value = false

        val manager = nsdManager
        val listener = discoveryListener
        discoveryListener = null
        if (wasActive && manager != null && listener != null) {
            runCatching { manager.stopServiceDiscovery(listener) }
        }

        unregisterAllApi34Callbacks()
        synchronized(legacyResolveLock) {
            legacyResolveQueue.clear()
            legacyResolveInFlight = false
        }

        releaseMulticastLockSafely(multicastLock)
        multicastLock = null
    }

    fun release() {
        stopDiscovery()
        runCatching { callbackExecutor.shutdownNow() }
    }

    private fun resolveDiscoveredService(service: NsdServiceInfo) {
        val manager = nsdManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            resolveWithApi34Callback(manager, service)
        } else {
            enqueueLegacyResolve(manager, service)
        }
    }

    private fun resolveWithApi34Callback(manager: NsdManager, service: NsdServiceInfo) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        val key = service.serviceName.orEmpty()
        if (key.isBlank() || api34Callbacks.containsKey(key)) return

        val cb = object : NsdManager.ServiceInfoCallback {
            override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
                api34Callbacks.remove(key)
                Log.w(CAST_TAG, "ServiceInfoCallback registration failed for $key: code=$errorCode")
            }

            override fun onServiceUpdated(serviceInfo: NsdServiceInfo) {
                if (!isActive.get()) return
                val host = pickBestHostAddress(serviceInfo.hostAddresses) ?: return
                val port = serviceInfo.port
                if (port <= 0) return
                upsertDevice(
                    CastDeviceInfo(
                        serviceName = serviceInfo.serviceName,
                        displayName = serviceInfo.serviceName.trim().ifBlank { "FALCON TV" },
                        host = host,
                        port = port
                    )
                )
            }

            override fun onServiceLost() {
                removeService(key)
            }

            override fun onServiceInfoCallbackUnregistered() {
                api34Callbacks.remove(key)
            }
        }

        api34Callbacks[key] = cb
        runCatching {
            manager.registerServiceInfoCallback(service, callbackExecutor, cb)
        }.onFailure { err ->
            api34Callbacks.remove(key)
            Log.w(CAST_TAG, "registerServiceInfoCallback failed: ${err.message}")
        }
    }

    private fun unregisterAllApi34Callbacks() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            api34Callbacks.clear()
            return
        }
        val manager = nsdManager
        val entries = api34Callbacks.values.toList()
        api34Callbacks.clear()
        if (manager != null) {
            for (cb in entries) {
                runCatching {
                    manager.unregisterServiceInfoCallback(cb as NsdManager.ServiceInfoCallback)
                }
            }
        }
    }

    private fun enqueueLegacyResolve(manager: NsdManager, service: NsdServiceInfo) {
        synchronized(legacyResolveLock) {
            if (!isActive.get()) return
            val alreadyQueued = legacyResolveQueue.any { it.serviceName == service.serviceName }
            if (!alreadyQueued) {
                legacyResolveQueue.addLast(service)
            }
            if (!legacyResolveInFlight) {
                drainLegacyResolveQueueLocked(manager)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun drainLegacyResolveQueueLocked(manager: NsdManager) {
        if (!isActive.get()) {
            legacyResolveInFlight = false
            legacyResolveQueue.clear()
            return
        }
        val next = legacyResolveQueue.pollFirst()
        if (next == null) {
            legacyResolveInFlight = false
            return
        }
        legacyResolveInFlight = true
        runCatching {
            manager.resolveService(next, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    Log.w(CAST_TAG, "Legacy resolveService failed for ${serviceInfo.serviceName}: code=$errorCode")
                    synchronized(legacyResolveLock) {
                        drainLegacyResolveQueueLocked(manager)
                    }
                }

                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                    if (isActive.get()) {
                        val host = serviceInfo.host?.hostAddress
                        val port = serviceInfo.port
                        if (!host.isNullOrBlank() && port > 0) {
                            upsertDevice(
                                CastDeviceInfo(
                                    serviceName = serviceInfo.serviceName,
                                    displayName = serviceInfo.serviceName.trim().ifBlank { "FALCON TV" },
                                    host = host,
                                    port = port
                                )
                            )
                        }
                    }
                    synchronized(legacyResolveLock) {
                        drainLegacyResolveQueueLocked(manager)
                    }
                }
            })
        }.onFailure { err ->
            Log.w(CAST_TAG, "Legacy resolveService threw: ${err.message}")
            drainLegacyResolveQueueLocked(manager)
        }
    }

    private fun pickBestHostAddress(addresses: List<InetAddress>): String? {
        val valid = addresses.filter { !it.isLoopbackAddress && !it.isAnyLocalAddress }
        val ipv4 = valid.firstOrNull { it is Inet4Address && !it.isLinkLocalAddress }
            ?: valid.firstOrNull { it is Inet4Address }
        val chosen = ipv4 ?: valid.firstOrNull { !it.isLinkLocalAddress } ?: valid.firstOrNull()
        return chosen?.hostAddress?.substringBefore('%')
    }

    private fun upsertDevice(device: CastDeviceInfo) {
        discoveredByServiceName[device.serviceName] = device
        publishDeviceList()
    }

    private fun removeService(serviceName: String?) {
        if (serviceName.isNullOrBlank()) return
        discoveredByServiceName.remove(serviceName)
        publishDeviceList()
    }

    private fun publishDeviceList() {
        _devices.value = discoveredByServiceName.values
            .distinctBy { it.endpointKey }
            .sortedBy { it.displayName.lowercase() }
    }
}

/**
 * Opens Android's built-in Cast / Wireless Display settings when no FALCON TV
 * device is found on the local network or when the user chooses system screen sharing.
 */
object SystemCastFallback {
    private const val ACTION_WIFI_DISPLAY_SETTINGS = "android.settings.WIFI_DISPLAY_SETTINGS"

    val fallbackActions: List<String> = listOf(
        Settings.ACTION_CAST_SETTINGS,
        ACTION_WIFI_DISPLAY_SETTINGS,
        Settings.ACTION_DISPLAY_SETTINGS,
        Settings.ACTION_SETTINGS
    )

    fun openSystemCastSettings(context: Context): Boolean {
        val needsNewTask = context !is Activity
        for (action in fallbackActions) {
            val intent = Intent(action).apply {
                if (needsNewTask) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            val launched = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) {
                Log.d(CAST_TAG, "Opened system cast settings via action=$action")
                return true
            }
        }
        Log.w(CAST_TAG, "Failed to open any system cast/display settings screen")
        return false
    }
}
