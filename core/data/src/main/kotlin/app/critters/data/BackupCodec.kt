package app.critters.data

import org.json.JSONArray
import org.json.JSONObject

/** Everything a backup file holds. [kind] says which edition wrote it ("classic" or "life"). */
data class Backup(
    val version: Int,
    val kind: String,
    val pet: PetEntity?,
    val dex: List<DexEntryEntity>,
    val moods: List<MoodEntryEntity>,
    val inventory: List<InventoryEntity> = emptyList(),
    val routines: List<RoutineEntity> = emptyList(),
    val routineLog: List<RoutineLogEntity> = emptyList(),
)

class BackupFormatException(message: String) : Exception(message)

/** JSON reading and writing, kept free of the database so it is easy to test. */
object BackupCodec {
    const val VERSION = 1
    private const val APP = "critters-backup"

    fun encode(b: Backup): String = JSONObject().apply {
        put("app", APP)
        put("version", b.version)
        put("kind", b.kind)
        put("pet", b.pet?.let(::petJson) ?: JSONObject.NULL)
        put("inventory", JSONArray(b.inventory.map { JSONObject().put("id", it.itemId).put("placed", it.placed) }))
        put(
            "routines",
            JSONArray(
                b.routines.map {
                    JSONObject().put("id", it.id).put("name", it.name ?: JSONObject.NULL).put("emoji", it.emoji)
                        .put("enabled", it.enabled).put("custom", it.custom).put("order", it.sortOrder)
                },
            ),
        )
        put("routineLog", JSONArray(b.routineLog.map { JSONObject().put("id", it.routineId).put("at", it.atMillis) }))
        put("dex", JSONArray(b.dex.map { JSONObject().put("species", it.species).put("at", it.discoveredAtMillis) }))
        put(
            "moods",
            JSONArray(b.moods.map { JSONObject().put("at", it.atMillis).put("mood", it.mood).put("note", it.note ?: JSONObject.NULL) }),
        )
    }.toString(2)

    fun decode(text: String): Backup {
        val o = try {
            JSONObject(text)
        } catch (e: org.json.JSONException) {
            throw BackupFormatException("Not a backup file")
        }
        if (o.optString("app") != APP) throw BackupFormatException("Not a backup file")
        val version = o.optInt("version", -1)
        if (version < 1 || version > VERSION) throw BackupFormatException("Unsupported backup version $version")
        try {
            val pet = o.optJSONObject("pet")?.let(::petFrom)
            val dex = o.getJSONArray("dex").objects().map { DexEntryEntity(it.getString("species"), it.getLong("at")) }
            val moods = o.getJSONArray("moods").objects().map {
                MoodEntryEntity(0, it.getLong("at"), it.getString("mood"), if (it.isNull("note")) null else it.getString("note"))
            }
            val inventory = o.optJSONArray("inventory")?.objects().orEmpty()
                .map { InventoryEntity(it.getString("id"), it.getBoolean("placed")) }
            // Added after version 1 shipped, so files without them stay readable.
            val routines = o.optJSONArray("routines")?.objects().orEmpty().map {
                RoutineEntity(
                    id = it.getString("id"),
                    name = if (it.isNull("name")) null else it.getString("name"),
                    emoji = it.getString("emoji"),
                    enabled = it.getBoolean("enabled"),
                    custom = it.getBoolean("custom"),
                    sortOrder = it.getInt("order"),
                )
            }
            val routineLog = o.optJSONArray("routineLog")?.objects().orEmpty()
                .map { RoutineLogEntity(0, it.getString("id"), it.getLong("at")) }
            return Backup(version, o.optString("kind"), pet, dex, moods, inventory, routines, routineLog)
        } catch (e: org.json.JSONException) {
            throw BackupFormatException("The backup file is damaged")
        }
    }

    private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }

    private fun petJson(p: PetEntity) = JSONObject().apply {
        put("species", p.species); put("stage", p.stage)
        put("hunger", p.hunger.toDouble()); put("happiness", p.happiness.toDouble())
        put("energy", p.energy.toDouble()); put("hygiene", p.hygiene.toDouble()); put("health", p.health.toDouble())
        put("ageMinutes", p.ageMinutes); put("weight", p.weight)
        put("asleep", p.asleep); put("sick", p.sick); put("poop", p.poop)
        put("careMistakes", p.careMistakes); put("neglecting", p.neglecting)
        put("gone", p.gone ?: JSONObject.NULL)
        put("coins", p.coins); put("playCount", p.playCount); put("restMinutes", p.restMinutes)
        put("focusMinutes", p.focusMinutes); put("waterCount", p.waterCount)
        put("steadyNights", p.steadyNights); put("balancedDays", p.balancedDays)
        put("todayWater", p.todayWater); put("todayFocus", p.todayFocus); put("todayMood", p.todayMood)
        put("lastUpdated", p.lastUpdatedMillis)
        put("lastWater", p.lastWaterMillis); put("lastMood", p.lastMoodMillis)
    }

    private fun petFrom(o: JSONObject) = PetEntity(
        species = o.getString("species"), stage = o.getString("stage"),
        hunger = o.getDouble("hunger").toFloat(), happiness = o.getDouble("happiness").toFloat(),
        energy = o.getDouble("energy").toFloat(), hygiene = o.getDouble("hygiene").toFloat(),
        health = o.getDouble("health").toFloat(), ageMinutes = o.getLong("ageMinutes"), weight = o.getInt("weight"),
        asleep = o.getBoolean("asleep"), sick = o.getBoolean("sick"), poop = o.getInt("poop"),
        careMistakes = o.getInt("careMistakes"), neglecting = o.getBoolean("neglecting"),
        gone = if (o.isNull("gone")) null else o.getString("gone"),
        coins = o.getInt("coins"), playCount = o.getInt("playCount"), restMinutes = o.getInt("restMinutes"),
        focusMinutes = o.getInt("focusMinutes"), waterCount = o.getInt("waterCount"),
        steadyNights = o.getInt("steadyNights"), balancedDays = o.getInt("balancedDays"),
        todayWater = o.getInt("todayWater"), todayFocus = o.getInt("todayFocus"), todayMood = o.getInt("todayMood"),
        lastUpdatedMillis = o.getLong("lastUpdated"),
        // Added in schema 4, so older backups lack them.
        lastWaterMillis = o.optLong("lastWater", 0), lastMoodMillis = o.optLong("lastMood", 0),
    )
}
