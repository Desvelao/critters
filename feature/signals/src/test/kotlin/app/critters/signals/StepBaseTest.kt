package app.critters.signals

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StepBaseTest {
    private fun store() = PreferenceDataStoreFactory.create(
        produceFile = { File.createTempFile("steps", ".preferences_pb").also { it.delete(); it.deleteOnExit() } },
    )

    @Test fun `forgetting the base makes the next read start from zero`() = runTest(timeout = kotlin.time.Duration.parse("30s")) {
        val store = store()
        store.edit { it[STEP_BASE] = 1_000L }
        store.forgetStepBase()
        val base = store.data.first()[STEP_BASE]
        assertNull(base)
        // With no base, the first read after re-enabling credits nothing.
        assertEquals(0, stepsDelta(base, 50_000))
    }

    @Test fun `forgetting with no base is harmless`() = runTest(timeout = kotlin.time.Duration.parse("30s")) {
        val store = store()
        store.forgetStepBase()
        assertNull(store.data.first()[STEP_BASE])
    }
}
