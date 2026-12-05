package io.github.openwarpkit.warpscout.ui.integration

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.PersistableBundle
import androidx.core.net.toUri

private const val AMNEZIA_VPN_PACKAGE = "org.amnezia.vpn"

internal fun openInAmneziaVpn(context: Context, key: String): Boolean {
    if (!key.startsWith("vpn://") || key.length == "vpn://".length) return false
    val intent = Intent(Intent.ACTION_SEND)
        .setPackage(AMNEZIA_VPN_PACKAGE)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, key)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            val link = Intent(Intent.ACTION_VIEW, key.toUri())
                .setPackage(AMNEZIA_VPN_PACKAGE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(link)
        }
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

internal fun copyAmneziaKey(context: Context, key: String) {
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(amneziaKeyClip(key))
}

internal fun amneziaKeyClip(key: String): ClipData = ClipData.newPlainText("", key).apply {
    description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
}
