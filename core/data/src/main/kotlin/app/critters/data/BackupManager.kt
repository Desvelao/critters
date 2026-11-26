package app.critters.data

import app.critters.sim.Gone
import app.critters.sim.Mood
import app.critters.sim.Species
import app.critters.sim.Stage
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/** What an import changed, for the confirmation message. */
data class ImportSummary(val petRestored: Boolean, val dexAdded: Int, val moodsAdded: Int)

/**
 * Export and import of the user's data as JSON.
 *
 * The Classic and Life editions cannot see each other, so a backup is also how they share a Dex:
 * the Dex is always merged, while the pet and mood journal are only restored from a backup written
 * by the same edition ([kind]). The active visitor and settings are not part of a backup.
 */
@Singleton
class BackupManager @Inject constructor(
    private val pets: PetDao,
    private val dex: DexDao,
    private val moods: MoodDao,
    private val inventory: InventoryDao,
    private val routines: RoutineDao,
    private val kind: EditionKind,
    private val clock: Clock,
    private val transactor: Transactor,
) {
    suspend fun export(): String = BackupCodec.encode(
        Backup(BackupCodec.VERSION, kind.id, pets.get(), dex.getAll(), moods.getAll(), inventory.getAll(),
            routines.getAll(), routines.getLog()),
    )

    /** Validates first, then writes everything in one transaction so a failure leaves no partial import. */
    suspend fun import(text: String): ImportSummary {
        val b = BackupCodec.decode(text)
        validate(b)
        return transactor.run { write(b) }
    }

    private suspend fun write(b: Backup): ImportSummary {
        val known = dex.getAll().map { it.species }.toSet()
        var added = 0
        b.dex.forEach { if (it.species !in known) added++; dex.insert(it) }

        val sameEdition = b.kind == kind.id
        var restored = false
        if (sameEdition && b.pet != null) {
            // Time spent between the export and the restore must not be replayed onto the pet.
            pets.upsert(b.pet.copy(lastUpdatedMillis = clock.millis()))
            restored = true
        }
        var moodsAdded = 0
        if (sameEdition) {
            val have = moods.getAll().map { it.atMillis }.toSet()
            b.moods.filter { it.atMillis !in have }.forEach { moods.insert(it); moodsAdded++ }
        }
        if (sameEdition) {
            val owned = inventory.getAll().map { it.itemId }.toSet()
            b.inventory.filter { it.itemId !in owned }.forEach { inventory.insert(it) }
        }
        if (sameEdition) {
            // Configuration comes back as it was; history is merged without repeating what is already there.
            b.routines.forEach { routines.upsert(it) }
            val seen = routines.getLog().map { it.routineId to it.atMillis }.toSet()
            b.routineLog.filter { (it.routineId to it.atMillis) !in seen }.forEach { routines.insertLog(it.copy(id = 0)) }
        }
        return ImportSummary(restored, added, moodsAdded)
    }

    private fun validate(b: Backup) {
        fun <T> parse(what: String, block: () -> T): T =
            try { block() } catch (e: IllegalArgumentException) { throw BackupFormatException("Unknown $what in backup") }
        b.pet?.let { p ->
            parse("species") { Species.valueOf(p.species) }
            parse("stage") { Stage.valueOf(p.stage) }
            p.gone?.let { parse("state") { Gone.valueOf(it) } }
        }
        b.dex.forEach { d -> parse("species") { Species.valueOf(d.species) } }
        b.moods.forEach { m -> parse("mood") { Mood.valueOf(m.mood) } }
        val known = app.critters.sim.Routines.all.map { it.id }.toSet()
        b.routines.forEach { r ->
            val ok = isValidRoutineId(r.id) && r.emoji.isNotBlank() && r.emoji.length <= EMOJI_MAX_LENGTH &&
                (r.name?.length ?: 0) <= ROUTINE_NAME_MAX &&
                if (r.custom) isSingleEmoji(r.emoji) && r.id.startsWith(app.critters.sim.Routines.CUSTOM_PREFIX) && !r.name.isNullOrBlank()
                else r.id in known && r.name == null
            if (!ok) throw BackupFormatException("Unknown routine in backup")
        }
        val routineIds = b.routines.map { it.id }.toSet()
        b.routineLog.forEach { l ->
            if (!isValidRoutineId(l.routineId) || (l.routineId !in routineIds && l.routineId !in known)) {
                throw BackupFormatException("Unknown routine in backup")
            }
        }
        b.inventory.forEach { i -> if (app.critters.sim.Shop.byId(i.itemId) == null) throw BackupFormatException("Unknown item in backup") }
    }
}

/** Runs a block as one database transaction. Tests can use [None]. */
interface Transactor {
    suspend fun <T> run(block: suspend () -> T): T

    object None : Transactor {
        override suspend fun <T> run(block: suspend () -> T): T = block()
    }
}

/** Which edition is running; provided by each flavor. */
data class EditionKind(val id: String)
