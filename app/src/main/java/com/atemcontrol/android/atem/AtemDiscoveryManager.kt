package com.atemcontrol.android.atem

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.net.Inet4Address

/**
 * Discovers Blackmagic ATEM switchers on the same Wi-Fi network using mDNS (_blackmagic._tcp.).
 */
class AtemDiscoveryManager(private val context: Context) {

    private val nsdManager: NsdManager? =
        context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private var multicastLock: WifiManager.MulticastLock? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    private val _discoveredDevices = MutableStateFlow<List<AtemDeviceInfo>>(emptyList())
    val discoveredDevices: StateFlow<List<AtemDeviceInfo>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    fun startDiscovery() {
        stopDiscovery()
        _scanError.value = null
        _discoveredDevices.value = emptyList()

        try {
            multicastLock = wifiManager?.createMulticastLock("atem_mdns_lock")?.apply {
                setReferenceCounted(true)
                acquire()
            }
        } catch (_: Exception) {
            // Multicast lock is best-effort on emulators / restricted devices
        }

        val manager = nsdManager
        if (manager == null) {
            _scanError.value = "Network Service Discovery is unavailable on this device."
            return
        }

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                _isScanning.value = true
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!serviceInfo.serviceType.contains("_blackmagic", ignoreCase = true)) return
                resolveService(manager, serviceInfo)
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                _discoveredDevices.update { list ->
                    list.filterNot { it.name == serviceInfo.serviceName && !it.isSimulated }
                }
            }

            override fun onDiscoveryStopped(serviceType: String) {
                _isScanning.value = false
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                _isScanning.value = false
                _scanError.value = "Wi-Fi discovery failed to start (code $errorCode)."
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                _isScanning.value = false
            }
        }

        discoveryListener = listener
        try {
            manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (e: Exception) {
            _isScanning.value = false
            _scanError.value = e.message ?: "Unable to scan Wi-Fi network."
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveService(manager: NsdManager, serviceInfo: NsdServiceInfo) {
        try {
            manager.resolveService(
                serviceInfo,
                object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                        // Ignore transient mDNS resolve failures
                    }

                    override fun onServiceResolved(info: NsdServiceInfo) {
                        val host = info.host ?: return
                        val ip = if (host is Inet4Address) {
                            host.hostAddress ?: return
                        } else {
                            host.hostAddress ?: return
                        }
                        val port = if (info.port > 0) info.port else AtemPacketCodec.ATEM_PORT
                        val device = AtemDeviceInfo(
                            id = "${info.serviceName}@$ip",
                            name = info.serviceName,
                            hostAddress = ip,
                            port = port,
                            modelName = "Blackmagic ATEM",
                            isSimulated = false
                        )
                        _discoveredDevices.update { current ->
                            (current.filterNot { it.hostAddress == ip } + device)
                                .sortedBy { it.name }
                        }
                    }
                }
            )
        } catch (_: Exception) {
            // Ignore concurrent resolve exceptions
        }
    }

    fun stopDiscovery() {
        discoveryListener?.let { listener ->
            try {
                nsdManager?.stopServiceDiscovery(listener)
            } catch (_: Exception) {
            }
        }
        discoveryListener = null
        _isScanning.value = false

        try {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        } catch (_: Exception) {
        }
        multicastLock = null
    }

    companion object {
        const val SERVICE_TYPE = "_blackmagic._tcp."

        val DEMO_DEVICES = listOf(
            AtemDeviceInfo(
                id = "demo-atem-mini-extreme",
                name = "ATEM Mini Extreme ISO (Demo)",
                hostAddress = "192.168.1.240",
                port = AtemPacketCodec.ATEM_PORT,
                modelName = "ATEM Mini Extreme ISO",
                isSimulated = true
            ),
            AtemDeviceInfo(
                id = "demo-atem-constellation-2me",
                name = "ATEM 2 M/E Constellation (Demo)",
                hostAddress = "192.168.1.241",
                port = AtemPacketCodec.ATEM_PORT,
                modelName = "ATEM 2 M/E Constellation HD",
                isSimulated = true
            )
        )
    }
}
