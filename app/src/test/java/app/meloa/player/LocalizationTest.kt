package app.meloa.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Guards the English/Japanese resources: same keys, same format placeholders, and no dangling R.string references. */
class LocalizationTest {
    private val resDir = File("src/main/res")
    private val srcDir = File("src/main/java")
    private val entry = Regex("""<string name="([^"]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
    private val placeholder = Regex("""%(\d+\$)?[-+#0-9.]*[sdf]""")

    private fun load(folder: String): Map<String, String> {
        val file = File(resDir, "$folder/strings.xml")
        assertTrue("missing ${file.path}", file.exists())
        return entry.findAll(file.readText()).associate { it.groupValues[1] to it.groupValues[2] }
    }

    @Test
    fun japaneseHasExactlyTheSameKeysAsEnglish() {
        val en = load("values")
        val ja = load("values-ja")
        assertEquals("keys missing in Japanese", emptySet<String>(), en.keys - ja.keys)
        assertEquals("keys only in Japanese", emptySet<String>(), ja.keys - en.keys)
    }

    @Test
    fun placeholdersMatchBetweenLanguages() {
        val en = load("values")
        val ja = load("values-ja")
        for ((key, enValue) in en) {
            val jaValue = ja.getValue(key)
            val a = placeholder.findAll(enValue).map { it.value }.sorted().toList()
            val b = placeholder.findAll(jaValue).map { it.value }.sorted().toList()
            assertEquals("placeholder mismatch in '$key'", a, b)
        }
    }

    @Test
    fun noValueIsEmpty() {
        for (folder in listOf("values", "values-ja")) {
            load(folder).forEach { (k, v) -> assertTrue("$folder/$k is empty", v.isNotBlank()) }
        }
    }

    @Test
    fun pluralsExistInBothLanguages() {
        for (folder in listOf("values", "values-ja")) {
            assertTrue("$folder lacks songs_count plurals", File(resDir, "$folder/strings.xml").readText().contains("""<plurals name="songs_count">"""))
        }
    }

    @Test
    fun everyReferencedStringResourceExists() {
        val defined = load("values").keys
        val ref = Regex("""R\.string\.([A-Za-z0-9_]+)""")
        val missing = srcDir.walkTopDown().filter { it.extension == "kt" }
            .flatMap { f -> ref.findAll(f.readText()).map { it.groupValues[1] to f.name } }
            .filter { it.first !in defined }.toList()
        assertTrue("undefined string resources: $missing", missing.isEmpty())
    }

    @Test
    fun defaultLocaleConfigListsBothLanguages() {
        val text = File(resDir, "xml/locales_config.xml").readText()
        assertTrue(text.contains("\"en\"") && text.contains("\"ja\""))
    }
}
