package it.maicol07.gamerlogue.ui.components.social

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

/** The shape of the notes git-cliff writes: headings, bullets, and a commit body behind a collapsible summary. */
private val ReleaseNotes = """
    <p><a name="user-content-0.9.0"></a></p>
    <h2><a href="https://e/compare">0.9.0</a></h2>
    <blockquote><p>Released on December 05, 2026</p></blockquote>
    <h3>Features</h3>
    <ul>
    <li><a href="https://e/1"><code>81e1872</code></a> <b>game:</b> show episodes</li>
    <li>
    <details><summary><a href="https://e/2"><code>64b08f3</code></a> <b>sync:</b> accept updates</summary>
    <blockquote><p>Updates can be played on their own.</p></blockquote>
    </details>
    </li>
    </ul>
""".trimIndent()

private val List<InlineRun>.text get() = joinToString("") { it.text }

class HtmlContentTest : StringSpec({
    "the blocks of a release keep its headings, quotes, bullets and collapsible sections" {
        val blocks = parseHtmlBlocks(ReleaseNotes)

        val heading = blocks[0].shouldBeInstanceOf<HtmlBlock.Leaf>()
        heading.headingLevel shouldBe 2
        heading.runs.single() shouldBe InlineRun("0.9.0", href = "https://e/compare")

        val quote = blocks[1].shouldBeInstanceOf<HtmlBlock.Quote>()
        quote.children.single().shouldBeInstanceOf<HtmlBlock.Leaf>()
            .runs.text shouldBe "Released on December 05, 2026"

        blocks[2].shouldBeInstanceOf<HtmlBlock.Leaf>().headingLevel shouldBe 3

        val bullet = blocks[3].shouldBeInstanceOf<HtmlBlock.Leaf>()
        bullet.bullet shouldBe true
        bullet.runs.text shouldBe "81e1872 game: show episodes"
        bullet.runs.first() shouldBe InlineRun("81e1872", code = true, href = "https://e/1")
        bullet.runs.single { it.bold }.text shouldBe "game:"

        val expandable = blocks[4].shouldBeInstanceOf<HtmlBlock.Expandable>()
        expandable.summary.text shouldBe "64b08f3 sync: accept updates"
        expandable.summary.first().code shouldBe true
        expandable.children.single().shouldBeInstanceOf<HtmlBlock.Quote>()
            .children.single().shouldBeInstanceOf<HtmlBlock.Leaf>()
            .runs.text shouldBe "Updates can be played on their own."
    }

    "text after a heading is not part of it" {
        parseHtmlBlocks("<h3>Fixed</h3>loose").map { (it as HtmlBlock.Leaf).headingLevel } shouldBe listOf(3, null)
    }

    "text outside any block is kept, with its marks" {
        parseHtmlBlocks("loose <b>text</b>").single()
            .shouldBeInstanceOf<HtmlBlock.Leaf>().runs shouldBe listOf(
            InlineRun("loose "),
            InlineRun("text", bold = true),
        )
    }
})
