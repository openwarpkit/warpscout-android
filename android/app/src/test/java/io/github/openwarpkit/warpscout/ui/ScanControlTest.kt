package io.github.openwarpkit.warpscout.ui

import io.github.openwarpkit.warpscout.core.OperationState
import org.junit.Assert.assertEquals
import org.junit.Test

class ScanControlTest {
    @Test fun idleAndCompletedOperationsCanStartAnotherScan() {
        for (operation in listOf("", "scan", "socks", "find-sni")) {
            assertEquals(ScanControlAction.Start, scanControlAction(OperationState(operation = operation)))
        }
    }

    @Test fun scanAndDiscoveryCanBeStoppedFromAnyTab() {
        for (operation in listOf("scan", "find-junk", "find-sni")) {
            assertEquals(ScanControlAction.Stop, scanControlAction(OperationState(running = true, operation = operation)))
        }
    }

    @Test fun proxyCanBeStopped() {
        assertEquals(ScanControlAction.Stop, scanControlAction(OperationState(running = true, operation = "socks", localPort = 1080)))
    }

    @Test fun registrationBlocksAnotherOperation() {
        assertEquals(ScanControlAction.Unavailable, scanControlAction(OperationState(running = true, operation = "register")))
    }
}
