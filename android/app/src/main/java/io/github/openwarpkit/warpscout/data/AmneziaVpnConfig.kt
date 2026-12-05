package io.github.openwarpkit.warpscout.data

import io.github.openwarpkit.warpscout.core.StoredScanOptions
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.InetAddress
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream

internal const val AMNEZIA_VPN_FORMAT = "amneziavpn"

private val awgFields = setOf(
    "Jc", "Jmin", "Jmax", "S1", "S2", "S3", "S4", "H1", "H2", "H3", "H4",
    "I1", "I2", "I3", "I4", "I5", "HeaderProtectionKey", "ContentPaddingAddition",
    "RekeyAfterTime", "RekeyTimeout", "RejectAfterTime", "KeepaliveTimeout",
    "MaxHandshakeAttempts", "RandomTrailers", "DisableCookies"
)

private fun isIpv4(value: String): Boolean {
    val octets = value.split('.')
    return octets.size == 4 && octets.all { octet ->
        val number = octet.toIntOrNull()
        number != null && number in 0..255 && octet == number.toString()
    }
}

private fun supportedDns(addresses: List<String>) = addresses.size in 1..2 && addresses.all(::isIpv4)

internal fun supportsAmneziaVpn(reportProtocol: String, options: StoredScanOptions): Boolean {
    if (options.protocol.ifBlank { reportProtocol }.lowercase() !in setOf("wg", "awg", "awg31") ||
        options.throughEndpoint.isNotBlank()) return false
    if (options.dns.isNotEmpty()) return supportedDns(options.dns)
    val target = options.customTarget.split(',').firstOrNull { it.isNotBlank() }
    return if (target == null) !options.ipv6 else ':' !in target
}

internal fun encodeAmneziaVpn(nativeConfig: String, isAwg: Boolean): String {
    val sections = readTunnelSections(nativeConfig)
    val local = sections.getValue("Interface")
    val peer = sections.getValue("Peer")
    val interfaceFields = setOf("PrivateKey", "Address", "DNS", "MTU")
    require(local.keys.all { it in interfaceFields || (isAwg && it in awgFields) })
    require(peer.keys.all { it in setOf("PublicKey", "PresharedKey", "Endpoint", "AllowedIPs", "PersistentKeepalive") })
    val endpoint = peer.getValue("Endpoint")
    val host = endpoint.substringBeforeLast(':').removeSurrounding("[", "]")
    val port = endpoint.substringAfterLast(':').toInt()
    require(port in 1..65535)
    if (':' in host) {
        require(endpoint.startsWith("[") && endpoint.contains("]:") && host.matches(Regex("[0-9A-Fa-f:.]+")))
        InetAddress.getByName(host)
    } else {
        require(isIpv4(host))
    }
    val dns = local.getValue("DNS").split(',').map(String::trim)
    require(supportedDns(dns))
    val protocol = if (isAwg) "awg" else "wireguard"
    val container = "amnezia-$protocol"
    val client = JSONObject()
        .put("config", nativeConfig)
        .put("hostName", host)
        .put("port", port)
        .put("client_ip", local.getValue("Address"))
        .put("client_priv_key", key32(local.getValue("PrivateKey")))
        .put("server_pub_key", key32(peer.getValue("PublicKey")))
        .put("allowed_ips", JSONArray(peer.getValue("AllowedIPs").split(',').map(String::trim)))
        .put("mtu", local["MTU"] ?: "1280")
    peer["PersistentKeepalive"]?.let { client.put("persistent_keep_alive", it) }
    peer["PresharedKey"]?.let { client.put("psk_key", key32(it)) }
    if (isAwg) {
        require(listOf("Jc", "Jmin", "Jmax").all(local::containsKey))
        // Android validates S1/S2 and H1-H4 even when the native config relies on WireGuard defaults.
        client.put("S1", "0").put("S2", "0")
        for (i in 1..4) client.put("H$i", i.toString())
        local.filterKeys(awgFields::contains).forEach { (key, value) -> client.put(key, value) }
    }
    val protocolConfig = JSONObject()
        .put("last_config", client.toString())
        .put("isThirdPartyConfig", true).put("port", port.toString()).put("transport_proto", "udp")
    val server = JSONObject()
        .put("description", "WarpScout").put("hostName", host)
        .put("dns1", dns.first()).put("dns2", dns.last())
        .put("defaultContainer", container)
        .put("containers", JSONArray().put(JSONObject().put("container", container).put(protocol, protocolConfig)))

    val json = server.toString().toByteArray(Charsets.UTF_8)
    val output = ByteArrayOutputStream()
    DataOutputStream(output).writeInt(json.size)
    val deflater = Deflater(8)
    try {
        DeflaterOutputStream(output, deflater).use { it.write(json) }
    } finally {
        deflater.end()
    }
    return "vpn://" + Base64.getUrlEncoder().withoutPadding().encodeToString(output.toByteArray())
}

private fun key32(value: String): String {
    require(Base64.getDecoder().decode(value).size == 32)
    return value
}

private fun readTunnelSections(text: String): Map<String, Map<String, String>> {
    val sections = mutableMapOf<String, MutableMap<String, String>>()
    var current: MutableMap<String, String>? = null
    for (line in text.lineSequence().map(String::trim)) {
        if (line.isEmpty() || line.startsWith('#')) continue
        if (line.startsWith('[') && line.endsWith(']')) {
            val name = line.substring(1, line.lastIndex)
            require(name in setOf("Interface", "Peer") && name !in sections)
            current = mutableMapOf()
            sections[name] = current
        } else {
            val separator = line.indexOf('=')
            require(separator > 0)
            val key = line.substring(0, separator).trim()
            val value = line.substring(separator + 1).trim()
            require(current != null && value.isNotEmpty() && key !in current)
            current[key] = value
        }
    }
    require(sections.keys == setOf("Interface", "Peer"))
    return sections
}
