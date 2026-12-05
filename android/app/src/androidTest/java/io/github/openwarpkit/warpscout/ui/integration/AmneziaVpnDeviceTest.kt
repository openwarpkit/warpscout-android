package io.github.openwarpkit.warpscout.ui.integration

import android.content.ActivityNotFoundException
import android.content.ClipDescription
import android.content.ContextWrapper
import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmneziaVpnDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val testKey = "vpn://TEST_ONLY"

    @Test fun importsOnlyThroughTheAmneziaPackage() {
        lateinit var launched: Intent
        val caller = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) { launched = intent }
        }
        assertTrue(openInAmneziaVpn(caller, testKey))
        assertEquals(Intent.ACTION_SEND, launched.action)
        assertEquals("org.amnezia.vpn", launched.`package`)
        assertEquals("text/plain", launched.type)
        assertEquals(testKey, launched.getStringExtra(Intent.EXTRA_TEXT))
        assertNull(launched.data)
    }

    @Test fun missingClientDoesNotRouteTheKeyToAnotherApplication() {
        val attempts = mutableListOf<String?>()
        val unavailable = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                attempts += intent.`package`
                throw ActivityNotFoundException()
            }
        }
        assertFalse(openInAmneziaVpn(unavailable, testKey))
        assertEquals(listOf("org.amnezia.vpn", "org.amnezia.vpn"), attempts)
    }

    @Test fun olderClientReceivesItsOwnVpnDeepLink() {
        val calls = mutableListOf<Intent>()
        val legacy = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                calls += intent
                if (intent.action == Intent.ACTION_SEND) throw ActivityNotFoundException()
            }
        }
        assertTrue(openInAmneziaVpn(legacy, testKey))
        assertEquals(listOf(Intent.ACTION_SEND, Intent.ACTION_VIEW), calls.map { it.action })
        assertEquals("org.amnezia.vpn", calls.last().`package`)
        assertEquals(testKey, calls.last().dataString)
    }

    @Test fun transportSecurityDenialStopsTheHandoff() {
        var attempts = 0
        val blocked = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                attempts++
                throw SecurityException()
            }
        }
        assertFalse(openInAmneziaVpn(blocked, testKey))
        assertEquals(1, attempts)
    }

    @Test fun explicitlyCopiedKeyIsMarkedSensitive() {
        val clip = amneziaKeyClip(testKey)
        assertEquals(testKey, clip.getItemAt(0).text)
        assertTrue(clip.description.extras!!.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE))
    }
}
