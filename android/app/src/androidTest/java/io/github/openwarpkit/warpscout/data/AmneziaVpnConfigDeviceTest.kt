package io.github.openwarpkit.warpscout.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.openwarpkit.warpscout.core.StoredScanOptions
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.DataInputStream
import java.util.Base64
import java.util.zip.InflaterInputStream

internal fun decodeAmneziaFixture(key: String): JSONObject {
    assertTrue(key.startsWith("vpn://"))
    val encoded = key.removePrefix("vpn://")
    assertFalse(encoded.contains('='))
    val input = DataInputStream(Base64.getUrlDecoder().decode(encoded).inputStream())
    val size = input.readInt()
    val raw = InflaterInputStream(input).use { it.readBytes() }
    assertEquals(size, raw.size)
    return JSONObject(raw.toString(Charsets.UTF_8))
}

@RunWith(AndroidJUnit4::class)
class AmneziaVpnConfigDeviceTest {
    private val privateKey = Base64.getEncoder().encodeToString(ByteArray(32) { (it + 1).toByte() })
    private val peerKey = Base64.getEncoder().encodeToString(ByteArray(32) { (it + 50).toByte() })
    private val native = """
        [Interface]
        Address = 2001:db8::4/128
        PrivateKey = $privateKey
        DNS = 192.0.2.53
        MTU = 1320
        Jc = 6
        Jmin = 10
        Jmax = 50
        I1 = <b 0xa123><r 7>
        ContentPaddingAddition = 16-128
        RandomTrailers = on
        [Peer]
        PublicKey = $peerKey
        PresharedKey = $privateKey
        Endpoint = [2001:db8::2]:2408
        AllowedIPs = ::/0
        PersistentKeepalive = 25
    """.trimIndent()

    @Test fun awg31MatchesOfficialAndroidImporterSchemaAndNativeConfig() {
        val server = decodeAmneziaFixture(encodeAmneziaVpn(native, isAwg = true))
        assertEquals("2001:db8::2", server.getString("hostName"))
        assertEquals("amnezia-awg", server.getString("defaultContainer"))
        assertEquals("192.0.2.53", server.getString("dns1"))
        assertEquals(server.getString("dns1"), server.getString("dns2"))
        val container = server.getJSONArray("containers").getJSONObject(0)
        assertEquals("amnezia-awg", container.getString("container"))
        val profile = container.getJSONObject("awg")
        assertTrue(profile.getBoolean("isThirdPartyConfig"))
        assertEquals("udp", profile.getString("transport_proto"))
        val client = JSONObject(profile.getString("last_config"))
        assertEquals(native, client.getString("config"))
        assertEquals("2001:db8::2", client.getString("hostName"))
        assertEquals(2408, client.getInt("port"))
        assertEquals("2001:db8::4/128", client.getString("client_ip"))
        assertEquals(listOf("::/0"), listOf(client.getJSONArray("allowed_ips").getString(0)))
        assertEquals(privateKey, client.getString("client_priv_key"))
        assertEquals(privateKey, client.getString("psk_key"))
        assertEquals(peerKey, client.getString("server_pub_key"))
        for ((key, expected) in mapOf("mtu" to "1320", "persistent_keep_alive" to "25",
            "Jc" to "6", "Jmin" to "10", "Jmax" to "50", "I1" to "<b 0xa123><r 7>",
            "ContentPaddingAddition" to "16-128", "RandomTrailers" to "on",
            "S1" to "0", "S2" to "0", "H1" to "1", "H2" to "2", "H3" to "3", "H4" to "4")) {
            assertEquals(expected, client.getString(key))
        }
    }

    @Test fun unsupportedFieldsDnsAndMultiplePeersCannotBeLostOnConversion() {
        assertThrows(IllegalArgumentException::class.java) { encodeAmneziaVpn("$native\n[Peer]\nPublicKey = $peerKey", true) }
        assertThrows(IllegalArgumentException::class.java) { encodeAmneziaVpn("$native\nFutureOption = 1", true) }
        assertThrows(IllegalArgumentException::class.java) { encodeAmneziaVpn(native.replace("192.0.2.53", "2001:db8::53"), true) }
        assertThrows(IllegalArgumentException::class.java) { encodeAmneziaVpn(native.replace("192.0.2.53", "192.0.2.1, 192.0.2.2, 192.0.2.3"), true) }
        assertThrows(IllegalArgumentException::class.java) { encodeAmneziaVpn(native, false) }
    }

    @Test fun formatAvailabilityUsesSavedTunnelAndEffectiveDnsFamily() {
        val options = StoredScanOptions()
        for (protocol in listOf("wg", "awg", "awg31")) assertTrue(supportsAmneziaVpn(protocol, options))
        assertFalse(supportsAmneziaVpn("wg", options.copy(protocol = "masque-h2")))
        assertFalse(supportsAmneziaVpn("awg", options.copy(throughEndpoint = "192.0.2.2:443")))
        assertFalse(supportsAmneziaVpn("wg", options.copy(ipv6 = true)))
        assertFalse(supportsAmneziaVpn("awg", options.copy(customTarget = "2001:db8::4/128")))
        assertTrue(supportsAmneziaVpn("wg", options.copy(ipv6 = true, customTarget = "192.0.2.2/32")))
        assertTrue(supportsAmneziaVpn("wg", options.copy(ipv6 = true, dns = listOf("192.0.2.53"))))
        assertFalse(supportsAmneziaVpn("awg", options.copy(dns = listOf("2001:db8::53"))))
        assertFalse(supportsAmneziaVpn("awg", options.copy(dns = listOf("dns.example.org"))))
        assertFalse(supportsAmneziaVpn("awg", options.copy(dns = List(3) { "192.0.2.${it + 1}" })))
    }
}
