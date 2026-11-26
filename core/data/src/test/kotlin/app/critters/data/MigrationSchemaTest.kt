package app.critters.data

import org.json.JSONObject
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * JVM-only guard for the migrations: it checks the migration SQL against the exported schemas.
 * It does not run the SQL on a real database (that needs an emulator); it catches drift between
 * the hand-written migration and the committed schema, and a missing schema export.
 */
class MigrationSchemaTest {
    private val dir = File("schemas/app.critters.data.AppDatabase")

    private fun entities(version: Int): Map<String, String> {
        val json = JSONObject(File(dir, "$version.json").readText()).getJSONObject("database")
        val list = json.getJSONArray("entities")
        return (0 until list.length()).associate {
            val e = list.getJSONObject(it)
            e.getString("tableName") to e.getString("createSql").replace("\${TABLE_NAME}", e.getString("tableName"))
        }
    }

    @Test fun `schema 2 adds exactly the inventory table created by MIGRATION_1_2`() {
        val v1 = entities(1)
        val v2 = entities(2)
        assertEquals(setOf("inventory"), v2.keys - v1.keys)
        assertEquals(v2.getValue("inventory"), CREATE_INVENTORY_V2)
        // Everything that existed in version 1 is untouched.
        v1.forEach { (table, sql) -> assertEquals(sql, v2[table], "table $table changed without a migration") }
    }

    @Test fun `schema 3 adds exactly the routine tables created by MIGRATION_2_3`() {
        val v2 = entities(2)
        val v3 = entities(3)
        assertEquals(setOf("routine", "routine_log"), v3.keys - v2.keys)
        assertEquals(v3.getValue("routine"), CREATE_ROUTINE_V3)
        assertEquals(v3.getValue("routine_log"), CREATE_ROUTINE_LOG_V3)
        v2.forEach { (table, sql) -> assertEquals(sql, v3[table], "table $table changed without a migration") }
    }

    @Test fun `schema 3 indexes the routine log the same way the migration does`() {
        val json = JSONObject(File(dir, "3.json").readText()).getJSONObject("database")
        val log = (0 until json.getJSONArray("entities").length()).map { json.getJSONArray("entities").getJSONObject(it) }
            .first { it.getString("tableName") == "routine_log" }
        val indices = log.getJSONArray("indices")
        assertEquals(1, indices.length())
        val sql = indices.getJSONObject(0).getString("createSql").replace("\${TABLE_NAME}", "routine_log")
        assertEquals(CREATE_ROUTINE_LOG_INDEX_V3, sql)
    }

    @Test fun `schema 4 adds the two cooldown columns that MIGRATION_3_4 adds`() {
        val v3 = entities(3)
        val v4 = entities(4)
        assertEquals(v3.keys, v4.keys)
        val pet = v4.getValue("pet")
        assertTrue(pet.contains("`lastWaterMillis` INTEGER NOT NULL DEFAULT 0"))
        assertTrue(pet.contains("`lastMoodMillis` INTEGER NOT NULL DEFAULT 0"))
        assertTrue(ADD_LAST_WATER_V4.contains("`lastWaterMillis` INTEGER NOT NULL DEFAULT 0"))
        assertTrue(ADD_LAST_MOOD_V4.contains("`lastMoodMillis` INTEGER NOT NULL DEFAULT 0"))
        (v3 - "pet").forEach { (table, sql) -> assertEquals(sql, v4[table], "table $table changed without a migration") }
    }

    @Test fun `the migration is registered`() {
        val module = File("src/main/kotlin/app/critters/data/DataModule.kt").readText()
        assertTrue(module.contains("MIGRATION_2_3"))
        assertTrue(module.contains("MIGRATION_3_4"))
    }

    @Test fun `every schema version up to the current one is exported`() {
        val src = File("src/main/kotlin/app/critters/data/AppDatabase.kt").readText()
        val current = Regex("version = (\\d+)").find(src)!!.groupValues[1].toInt()
        for (v in 1..current) assertTrue(File(dir, "$v.json").exists(), "schemas/$v.json is missing")
    }

    @Test fun `the database is never built with destructive migration`() {
        val module = File("src/main/kotlin/app/critters/data/DataModule.kt").readText()
        assertFalse(module.contains("fallbackToDestructiveMigration"))
    }
}
