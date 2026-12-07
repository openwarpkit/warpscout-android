package io.github.openwarpkit.warpscout.data

import android.content.ContextWrapper
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.openwarpkit.warpscout.core.CoreBridge
import java.io.File
import java.util.Base64
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConfigExportSelectionDeviceTest {
    @Test
    fun rendersSelectedAddressWithTheHistoricalProfileAndRejectsAnUnavailableSelection() = runBlocking {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(target.cacheDir, "config-export-${UUID.randomUUID()}").apply { mkdirs() }
        val context = object : ContextWrapper(target) {
            override fun getFilesDir(): File = directory
        }
        try {
            val store = AccountStore(context)
            fun key(seed: Int) = Base64.getEncoder().encodeToString(ByteArray(32) { (it + seed).toByte() })
            fun account(id: String) = JSONObject()
                .put("id", id)
                .put("token", "test-token")
                .put("private_key", key(if (id == "original") 1 else 2))
                .put("peer_public_key", key(3))
                .put("ipv4", "192.0.2.9")
                .put("ipv6", "2001:db8::9")
                .toString()
            store.write(account("original"))
            store.write(account("second"))
            val exports = ExportManager(context, CoreBridge(), store)
            val item = HistoryEntity(
                id = 21, operation = "scan", protocol = "wg", preset = "standard", status = "Completed",
                startedAt = 1, finishedAt = 2, progressCompleted = 3, progressTotal = 3, workingCount = 2,
                tornDownCount = 0, bestEndpoint = "192.0.2.1:2408",
                optionsJson = """{"protocol":"wg","profileNumber":1}""",
                resultJson = """{"results":[
                    {"endpoint":"192.0.2.1:2408","node":"FRA","working":true,"durable":true},
                    {"endpoint":"192.0.2.2:443","node":"AMS","working":true,"durable":true},
                    {"endpoint":"192.0.2.3:2408","working":false,"durable":false}
                ]}"""
            )
            val selected = exports.renderConfig(item, "wireguard", "192.0.2.2:443")
            assertTrue(selected.content.contains("Endpoint = 192.0.2.2:443"))
            assertTrue(selected.content.contains("PrivateKey = ${key(1)}"))
            assertFalse(selected.content.contains(key(2)))
            val file = File(directory, selected.fileName)
            exports.saveConfig(selected, Uri.fromFile(file))
            assertEquals(selected.content, file.readText())
            assertTrue(exports.renderConfig(item, "wireguard").content.contains("Endpoint = 192.0.2.1:2408"))
            for ((format, code) in listOf("xray" to "xr", "sing-box" to "sb")) {
                val config = exports.renderConfig(item.copy(optionsJson = """{"profileNumber":1}"""), format, "192.0.2.2:443")
                assertTrue(config.fileName.matches(Regex("""WARP${code}[0-9]{3}\.json""")))
                val outbound = JSONArray(config.content).getJSONObject(0)
                assertEquals("wireguard", outbound.getString(if (format == "xray") "protocol" else "type"))
            }
            assertTrue(runCatching { exports.renderConfig(item, "wireguard", "192.0.2.3:2408") }.isFailure)
            assertTrue(runCatching { exports.renderConfig(item, "wireguard", "192.0.2.4:2408") }.isFailure)
            val access = exports.renderConfig(item, AMNEZIA_VPN_FORMAT, "192.0.2.2:443")
            assertTrue(access.fileName.matches(Regex("""WARPav[0-9]{3}\.vpn""")))
            val output = File(directory, access.fileName)
            exports.saveConfig(access, Uri.fromFile(output))
            assertEquals(access.content, output.readText())
            val server = decodeAmneziaFixture(output.readText())
            assertEquals("amnezia-wireguard", server.getString("defaultContainer"))
            val protocol = server.getJSONArray("containers").getJSONObject(0).getJSONObject("wireguard")
            val client = JSONObject(protocol.getString("last_config"))
            assertEquals("192.0.2.2", client.getString("hostName"))
            assertEquals(443, client.getInt("port"))
            assertEquals(key(1), client.getString("client_priv_key"))
            assertEquals(key(3), client.getString("server_pub_key"))
            assertEquals(selected.content, client.getString("config"))
            assertFalse(client.has("Jc"))
            assertTrue(runCatching { exports.renderConfig(item, AMNEZIA_VPN_FORMAT, "192.0.2.3:2408") }.isFailure)
        } finally {
            directory.deleteRecursively()
        }
    }
}
