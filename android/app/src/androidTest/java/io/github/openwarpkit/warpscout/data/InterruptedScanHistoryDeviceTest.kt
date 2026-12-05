package io.github.openwarpkit.warpscout.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.openwarpkit.warpscout.core.OperationRepository
import io.github.openwarpkit.warpscout.core.OperationState
import io.github.openwarpkit.warpscout.service.withScanReport
import io.github.openwarpkit.warpscout.ui.screen.parseReport
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InterruptedScanHistoryDeviceTest {
    @Test fun interruptedScanSurvivesLateCancellationAndHistoryRecovery() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, WarpScoutDatabase::class.java).build()
        try {
            val dao = db.historyDao()
            val row = HistoryEntity(operation = "scan", protocol = "awg", preset = "standard", status = "Running",
                startedAt = 1, finishedAt = null, progressCompleted = 0, progressTotal = 0, workingCount = 0,
                tornDownCount = 0, bestEndpoint = null, optionsJson = "{}", resultJson = null)
            val staleId = dao.insert(row)
            val repo = OperationRepository(context)
            repo.recoverHistory(dao)
            assertEquals("Interrupted", dao.find(staleId)?.status)
            val currentId = dao.insert(row.copy(startedAt = 10))
            repo.recoverHistory(dao)
            assertEquals("Running", dao.find(currentId)?.status)

            val report = JSONObject("""{"testedCount":4,"totalCount":12,"results":[
                {"endpoint":"192.0.2.1:2408","working":true,"durable":true,"node":"FRA"},
                {"endpoint":"192.0.2.2:2408","working":true,"durable":false},
                {"endpoint":"192.0.2.3","working":false,"durable":false}]}""")
            val state = OperationState(completed = 99, working = 20).withScanReport(report, interrupted = true)
            val empty = JSONObject("""{"results":[]}""")
            assertSame(state, state.withScanReport(empty, interrupted = true))
            val saved = dao.finishScan(currentId, "Interrupted", 25, state.completed, state.total, state.working,
                state.tornDown, state.bestEndpoint, row.optionsJson, state.latestResultJson)
            assertEquals(1, saved)
            assertEquals(0, dao.finishScan(currentId, "Failed", 26, 0, 0, 0, 0, null, "{}", null))
            val found = requireNotNull(dao.find(currentId))
            assertEquals("Interrupted", found.status)
            assertEquals(4, found.progressCompleted)
            assertEquals(12, found.progressTotal)
            assertEquals(1, found.workingCount)
            assertEquals(1, found.tornDownCount)
            assertEquals("192.0.2.1:2408", found.bestEndpoint)
            assertEquals(listOf("192.0.2.1:2408", "192.0.2.2:2408", "192.0.2.3"),
                parseReport(requireNotNull(found.resultJson)).map { it.endpoint })
        } finally {
            db.close()
        }
    }

    @Test fun cancelDuringDiscoveryDoesNotTurnPortProgressIntoTestedAddresses() {
        val state = OperationState(completed = 23, total = 90, working = 5)
        val empty = state.withScanReport(JSONObject("""{"results":[]}"""), interrupted = true)
        assertEquals(0, empty.completed)
        assertEquals(0, empty.total)
        assertEquals(0, empty.working)
        assertEquals(emptyList<String>(), parseReport(requireNotNull(empty.latestResultJson)).map { it.endpoint })
    }
}
