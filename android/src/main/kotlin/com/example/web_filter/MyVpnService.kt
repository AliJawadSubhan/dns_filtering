package com.example.web_filter

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.util.Log
import java.io.FileInputStream
import java.io.FileOutputStream

class MyVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private var vpnThread: Thread? = null
    private val TAG = "VPN_SERVICE"

    companion object {
        private var instance: MyVpnService? = null

        fun protectSocket(socket: java.net.DatagramSocket): Boolean {
            return instance?.protect(socket) ?: false
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP_VPN") {
            stopVpn()
            return START_NOT_STICKY
        }

        val domains = intent?.getStringArrayExtra("domains")?.toSet() ?: emptySet()
        startVpn(domains)
        return START_STICKY
    }

    private fun startVpn(blockedDomains: Set<String>) {
        stopVpn()
        val builder = Builder()
            .setSession("WebFilter")
            .addAddress("10.0.0.2", 32)
            
            // Set a dummy DNS to trick the system into routing queries to our intercepted routes
            .addDnsServer("8.8.8.8") 

            // --- THE NUCLEAR OPTION: Intercept common DNS Providers ---
            .addRoute("8.8.8.8", 32)   // Google
            .addRoute("8.8.4.4", 32)   // Google 2
            .addRoute("1.1.1.1", 32)   // Cloudflare
            .addRoute("1.0.0.1", 32)   // Cloudflare 2
            .addRoute("9.9.9.9", 32)   // Quad9
            .addRoute("208.67.222.222", 32) // OpenDNS
            .addRoute("208.67.220.220", 32) // OpenDNS 2

        try {
            vpnInterface = builder.establish()
            vpnInterface?.let { vpnFd ->
                val handler = VpnPacketHandler(
                    FileInputStream(vpnFd.fileDescriptor),
                    FileOutputStream(vpnFd.fileDescriptor),
                    blockedDomains
                )
                vpnThread = Thread(handler).apply {
                    name = "VpnPacketThread"
                    start()
                }
                Log.i(TAG, "VPN Nuclear Mode: Intercepting all major DNS providers.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to establish VPN", e)
        }
    }

    private fun stopVpn() {
        vpnThread?.interrupt()
        vpnThread = null
        try {
            vpnInterface?.close()
        } catch (e: Exception) {}
        vpnInterface = null
    }

    override fun onDestroy() {
        instance = null
        stopVpn()
        super.onDestroy()
    }
}