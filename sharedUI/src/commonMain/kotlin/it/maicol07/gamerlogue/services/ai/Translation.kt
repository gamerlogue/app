@file:Suppress("MatchingDeclarationName")

package it.maicol07.gamerlogue.services.ai

/** The languages offered as a target, by ISO 639-1 [code]; [englishName] is how the prompt asks for them. */
enum class TranslationLanguage(val code: String, val englishName: String) {
    ENGLISH("en", "English"),
    ITALIAN("it", "Italian"),
    FRENCH("fr", "French"),
    GERMAN("de", "German"),
    SPANISH("es", "Spanish"),
    PORTUGUESE("pt", "Portuguese"),
    DUTCH("nl", "Dutch"),
    POLISH("pl", "Polish"),
    CZECH("cs", "Czech"),
    SWEDISH("sv", "Swedish"),
    TURKISH("tr", "Turkish"),
    UKRAINIAN("uk", "Ukrainian"),
    RUSSIAN("ru", "Russian"),
    JAPANESE("ja", "Japanese"),
    KOREAN("ko", "Korean"),
    CHINESE("zh", "Chinese"),
    ;

    companion object {
        fun of(code: String?): TranslationLanguage? = entries.find { it.code == code }
    }
}

/** What a text to translate is written in, as the prompt calls it. */
enum class TextMarkup(val englishName: String) {
    MARKDOWN("Markdown"),
    HTML("HTML tags"),
}

/**
 * [text] in pieces of at most [maxLength] characters, for engines with a small context: whole paragraphs together
 * while they fit, and a paragraph too long on its own cut after a sentence, or else at a space.
 */
internal fun splitForModel(text: String, maxLength: Int): List<String> {
    val pieces = mutableListOf<String>()
    for (paragraph in text.split(PARAGRAPH_BREAK).filter { it.isNotBlank() }.flatMap { cutParagraph(it, maxLength) }) {
        val last = pieces.lastOrNull()
        if (last != null && last.length + PARAGRAPH_SEPARATOR.length + paragraph.length <= maxLength) {
            pieces[pieces.lastIndex] = last + PARAGRAPH_SEPARATOR + paragraph
        } else {
            pieces += paragraph
        }
    }
    return pieces
}

private fun cutParagraph(paragraph: String, maxLength: Int): List<String> = buildList {
    var rest = paragraph
    while (rest.length > maxLength) {
        val head = rest.take(maxLength)
        val cut = SENTENCE_END.findAll(head).lastOrNull()?.range?.last
            ?: head.lastIndexOf(' ').takeIf { it > 0 }
            ?: head.lastIndex
        add(rest.take(cut + 1).trim())
        rest = rest.drop(cut + 1).trim()
    }
    if (rest.isNotEmpty()) add(rest)
}

/** Between the paragraphs of a Markdown text, and so between the translated pieces. */
internal const val PARAGRAPH_SEPARATOR = "\n\n"

private val PARAGRAPH_BREAK = Regex("""\n\s*\n""")
private val SENTENCE_END = Regex("""[.!?…。！？](?=\s)|[。！？]""")

/** Like [splitForModel] for HTML, cut only between lines: GitHub writes a block, or a list's item, on each. */
internal fun splitHtml(html: String, maxLength: Int): List<String> = html.lines().filter { it.isNotBlank() }
    .fold(mutableListOf()) { pieces, line ->
        val last = pieces.lastOrNull()
        if (last != null && last.length + 1 + line.length <= maxLength) pieces[pieces.lastIndex] = "$last\n$line" else pieces += line
        pieces
    }
