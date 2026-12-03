package io.github.openwarpkit.warpscout.ui.screen

import io.github.openwarpkit.warpscout.core.tunnelProtocols
import org.junit.Assert.assertEquals
import org.junit.Test

class ToolsScreenTest {
    @Test
    fun `SOCKS offers every protocol supported by the core`() {
        assertEquals(
            listOf("wg", "awg", "awg31", "masque", "masque-h2"),
            tunnelProtocols.map { it.id }
        )
    }

    @Test
    fun `SOCKS request passes the selected protocol to the tunnel`() {
        val parameters = socksOperationParameters("192.0.2.1:2408", 1080, "awg")

        assertEquals("awg", parameters.protocol)
        assertEquals("awg", parameters.tunnelProtocol)
        assertEquals("192.0.2.1:2408", parameters.endpoint)
        assertEquals(1080, parameters.port)
        assertEquals(2, parameters.timeoutSec)
    }
}
