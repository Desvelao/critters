package app.critters.ui

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every translatable string in a module's default resources must exist in its Spanish resources. */
class StringsParityTest {
    private val nameRe = Regex("""<string\s+name="([^"]+)"([^>]*)>""")

    private fun keys(file: File): Set<String> =
        nameRe.findAll(file.readText())
            .filter { !it.groupValues[2].contains("translatable=\"false\"") }
            .map { it.groupValues[1] }
            .toSet()

    private fun repoRoot(): File {
        var dir: File? = File("").absoluteFile
        while (dir != null && !File(dir, "settings.gradle.kts").exists()) dir = dir.parentFile
        return requireNotNull(dir) { "settings.gradle.kts not found above ${File("").absolutePath}" }
    }

    @Test fun `every default string has a Spanish translation`() {
        val defaults = repoRoot().walkTopDown()
            .onEnter { it.name != "build" && it.name != ".gradle" }
            .filter { it.isFile && it.name == "strings.xml" && it.parentFile.name == "values" && it.path.contains("src/")}
            .toList()
        assertTrue("no strings.xml found", defaults.isNotEmpty())
        val missing = defaults.flatMap { f ->
            val es = File(f.parentFile.parentFile, "values-es/strings.xml")
            val have = if (es.exists()) keys(es) else emptySet()
            (keys(f) - have).map { "${f.path.substringAfter("critters/")}: $it" }
        }
        assertTrue("Missing Spanish strings:\n" + missing.joinToString("\n"), missing.isEmpty())
    }
}
