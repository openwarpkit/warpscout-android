package io.github.openwarpkit.warpscout.core

import org.json.JSONObject

internal fun JSONObject.telegramDcCount(): Int? =
    (opt("telegramDcCount") as? Int)?.takeIf { it in 0..5 }
        ?: 5.takeIf { opt("telegram") == true }

internal fun JSONObject.telegramDcReplies(count: Int?): List<Boolean>? {
    val replies = optJSONArray("telegramDcReplies")
    if (replies != null && replies.length() == 5) {
        return List(5) { replies.opt(it) as? Boolean ?: return null }
            .takeIf { count == null || it.count { replied -> replied } == count }
    }
    return when (count) {
        0, 5 -> List(5) { count == 5 }
        else -> null
    }
}
