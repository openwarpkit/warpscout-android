package io.github.openwarpkit.warpscout.data

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HistoryIssueMigrationTest {
    @Test fun migratedReportsKeepTheirDataAndNewFailuresKeepTheirReason() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val schemaName = "io.github.openwarpkit.warpscout.data.WarpScoutDatabase/1.json"
        val schema = instrumentation.context.assets.open(schemaName).bufferedReader().use { JSONObject(it.readText()) }
        val table = schema.getJSONObject("database").getJSONArray("entities").getJSONObject(0)
        val name = "issue-migration-${UUID.randomUUID()}"
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { old ->
                old.execSQL(table.getString("createSql").replace("${'$'}{TABLE_NAME}", table.getString("tableName")))
                old.execSQL("""INSERT INTO scan_history
                    (id, operation, protocol, preset, status, startedAt, progressCompleted, progressTotal,
                     workingCount, tornDownCount, optionsJson) VALUES
                    (1, 'scan', 'masque-h2', 'standard', 'Failed', 1, 70, 70, 0, 0, '{}')""")
                old.version = 1
            }
            val db = Room.databaseBuilder(context, WarpScoutDatabase::class.java, name).build()
            try {
                val dao = db.historyDao()
                val old = requireNotNull(dao.find(1))
                assertEquals(70, old.progressCompleted)
                assertNull(old.issueKey)
                val id = dao.insert(old.copy(id = 0, status = "Running"))
                dao.finishScan(id, "Failed", 2L, 70, 70, 0, 0, null, "{}", null, "masque_no_data")
                assertEquals("masque_no_data", dao.find(id)?.issueKey)
            } finally {
                db.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
