package com.example.miniguard

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor

/** Only blocked apps are routed into this VPN, and nothing is forwarded, so they get no internet. */
class BlockerService : VpnService() {
    private var tun: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prefs = getSharedPreferences("rules", MODE_PRIVATE)
        val blocked = prefs.getStringSet("blocked", emptySet()).orEmpty()
        if (!prefs.getBoolean("on", false) || blocked.isEmpty()) {
            shutdown()
            return START_NOT_STICKY
        }
        val builder = Builder()
            .setSession("HajibNet")
            .addAddress("10.1.10.1", 32)
            .addAddress("fd00:1:fd00::1", 128)
            .addRoute("0.0.0.0", 0)
            .addRoute("::", 0)
        var added = 0
        for (pkg in blocked) {
            // Skips apps that were uninstalled
            runCatching { builder.addAllowedApplication(pkg); added++ }
        }
        // With no allowed app, the VPN would capture the whole phone
        if (added == 0) {
            shutdown()
            return START_NOT_STICKY
        }
        val old = tun
        tun = builder.establish()
        old?.close()
        return START_STICKY
    }

    private fun shutdown() {
        tun?.close()
        tun = null
        stopSelf()
    }

    override fun onRevoke() {
        getSharedPreferences("rules", MODE_PRIVATE).edit().putBoolean("on", false).apply()
        shutdown()
    }

    override fun onDestroy() {
        tun?.close()
        super.onDestroy()
    }
}
