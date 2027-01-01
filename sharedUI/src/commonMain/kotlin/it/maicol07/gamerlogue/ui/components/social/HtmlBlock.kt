package it.maicol07.gamerlogue.ui.components.social

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.mohamedrejeb.ksoup.html.parser.KsoupHtmlHandler
import com.mohamedrejeb.ksoup.html.parser.KsoupHtmlParser
import it.maicol07.gamerlogue.ui.components.layout.ExpandArrow
import it.maicol07.gamerlogue.ui.theme.Dimens

/** A run of text of an HTML document, with the inline marks that apply to it. */
internal data class InlineRun(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val code: Boolean = false,
    val strikethrough: Boolean = false,
    val href: String? = null,
)

/** A block of an HTML document, as [HtmlContent] lays it out. */
internal sealed interface HtmlBlock {
    /** A heading (of [headingLevel] 1 to 6), a paragraph, or an item of a list ([bullet]). */
    data class Leaf(val runs: List<InlineRun>, val headingLevel: Int?, val bullet: Boolean) : HtmlBlock

    /** A `<blockquote>`, drawn with the bar down its side. */
    data class Quote(val children: List<HtmlBlock>) : HtmlBlock

    /** A `<details>`, whose `<summary>` opens and closes [children]. */
    data class Expandable(val summary: List<InlineRun>, val children: List<HtmlBlock>) : HtmlBlock
}

/**
 * [html] laid out block by block: headings, lists, quotes and the collapsible sections GitHub writes the commit
 * bodies of a release into, which start closed as they do there.
 */
@Composable
fun HtmlContent(html: String, modifier: Modifier = Modifier) {
    val blocks = remember(html) { parseHtmlBlocks(html) }
    SelectionContainer(modifier) { HtmlBlocks(blocks) }
}

@Composable
private fun HtmlBlocks(blocks: List<HtmlBlock>, modifier: Modifier = Modifier): Unit =
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
        blocks.forEach { block ->
            when (block) {
                is HtmlBlock.Leaf -> LeafBlock(block)
                is HtmlBlock.Quote -> QuoteBlock(block)
                is HtmlBlock.Expandable -> ExpandableBlock(block)
            }
        }
    }

@Composable
private fun LeafBlock(block: HtmlBlock.Leaf) {
    val text = inlineText(block.runs)
    if (block.headingLevel != null) return HeadingBlock(text, block.headingLevel)
    val style = MaterialTheme.typography.bodyMedium
    if (!block.bullet) return Text(text, Modifier.fillMaxWidth(), style = style)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
        Text("•", style = style)
        Text(text, Modifier.weight(1f), style = style)
    }
}

/** A heading, set apart from the body by its size and by the space above it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeadingBlock(text: AnnotatedString, level: Int): Unit = Text(
    text,
    Modifier.fillMaxWidth().padding(top = Dimens.ItemGap).semantics { heading() },
    style = when (level) {
        1, 2 -> MaterialTheme.typography.titleLargeEmphasized
        3 -> MaterialTheme.typography.titleMediumEmphasized
        else -> MaterialTheme.typography.titleSmallEmphasized
    },
)

@Composable
private fun QuoteBlock(block: HtmlBlock.Quote): Unit = Row(
    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
    horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap),
) {
    Box(
        Modifier
            .width(QuoteBarWidth)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraSmall)
    )
    HtmlBlocks(block.children, Modifier.weight(1f))
}

@Composable
private fun ExpandableBlock(block: HtmlBlock.Expandable) {
    var expanded by rememberSaveable(block.summary.hashCode()) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
        Row(
            Modifier.fillMaxWidth().clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Selecting would take the mouse clicks that open the section.
            DisableSelection {
                Text(inlineText(block.summary), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            }
            ExpandArrow(expanded, Modifier)
        }
        AnimatedVisibility(expanded) {
            HtmlBlocks(block.children, Modifier.padding(start = Dimens.ScreenPadding))
        }
    }
}

/** The runs with their marks: code in a monospace chip, links in the primary color and clickable. */
@Composable
@ReadOnlyComposable
private fun inlineText(runs: List<InlineRun>): AnnotatedString {
    val colors = MaterialTheme.colorScheme
    return buildAnnotatedString {
        runs.forEach { run ->
            val style = SpanStyle(
                color = if (run.href != null) colors.primary else Color.Unspecified,
                fontWeight = if (run.bold) FontWeight.Bold else null,
                fontStyle = if (run.italic) FontStyle.Italic else null,
                fontFamily = if (run.code) FontFamily.Monospace else null,
                background = if (run.code) colors.surfaceContainerHighest else Color.Unspecified,
                textDecoration = if (run.strikethrough) TextDecoration.LineThrough else null,
            )
            if (run.href == null) {
                withStyle(style) { append(run.text) }
            } else {
                withLink(LinkAnnotation.Url(run.href, TextLinkStyles(style))) { append(run.text) }
            }
        }
    }
}

private val QuoteBarWidth = 3.dp

/** Every stretch of spacing in a document, which lays out as one space. */
private val WhitespaceRuns = Regex("\\s+")

/** The tags that end the inline run before them and start one of their own. */
private val LeafTags = setOf("p", "li", "summary", "pre", "h1", "h2", "h3", "h4", "h5", "h6")

private val BoldTags = setOf("b", "strong")
private val ItalicTags = setOf("i", "em")
private val CodeTags = setOf("code", "kbd", "samp", "tt")
private val StrikethroughTags = setOf("del", "s", "strike")

/**
 * Reads the block structure of [html] and the marks of the text inside it. Anything it does not know is inline
 * and unmarked, so an unexpected document still shows all of its text.
 */
internal fun parseHtmlBlocks(html: String): List<HtmlBlock> {
    val builder = HtmlBlocksBuilder()
    val handler = KsoupHtmlHandler.Builder()
        .onOpenTag { name, attributes, _ -> builder.open(name, attributes) }
        .onText(builder::text)
        .onCloseTag { name, _ -> builder.close(name) }
        .build()
    KsoupHtmlParser(handler).apply {
        write(html)
        end()
    }
    return builder.build()
}

private class HtmlBlocksBuilder {
    /** One open container: the document, a quote or a collapsible section gathering its own blocks. */
    private class Frame(val tag: String) {
        val children = mutableListOf<HtmlBlock>()
        var summary = emptyList<InlineRun>()
    }

    private val frames = ArrayDeque(listOf(Frame("root")))
    private val openInline = mutableListOf<Pair<String, String?>>()
    private val leaf = mutableListOf<InlineRun>()
    private var leafHeadingLevel: Int? = null
    private var leafIsBullet = false
    private var inSummary = false
    private var inPre = false
    private var items = 0

    fun open(name: String, attributes: Map<String, String>) {
        when {
            name in LeafTags -> {
                flush()
                if (name == "li") items++
                inSummary = name == "summary"
                inPre = name == "pre"
                leafHeadingLevel = name.takeIf { it.length == 2 && it[0] == 'h' }?.get(1)?.digitToInt()
                leafIsBullet = items > 0 && !inSummary && leafHeadingLevel == null
            }

            name == "blockquote" || name == "details" -> {
                flush()
                frames.addLast(Frame(name))
            }

            name == "ul" || name == "ol" -> flush()
            name == "br" -> add("\n")
            else -> openInline.add(name to attributes["href"])
        }
    }

    fun text(text: String) {
        // HTML writes its blocks over several indented lines; the spacing between words is the single space left.
        add(if (inPre) text else text.replace(WhitespaceRuns, " "))
    }

    private fun add(text: String) {
        val marks = openInline.map { it.first }
        leaf.add(
            InlineRun(
                text = text,
                bold = marks.any { it in BoldTags },
                italic = marks.any { it in ItalicTags },
                code = marks.any { it in CodeTags },
                strikethrough = marks.any { it in StrikethroughTags },
                href = openInline.lastOrNull { it.second != null }?.second,
            )
        )
    }

    fun close(name: String) {
        when {
            name in LeafTags -> {
                if (name == "li") items--
                inPre = false
                flush()
                leafHeadingLevel = null
            }

            name == "blockquote" || name == "details" -> {
                flush()
                closeFrame(name)
            }

            name == "br" -> Unit
            // Ksoup closes what an invalid nesting left open, so the matching open tag is not always the last one.
            else -> openInline.indexOfLast { it.first == name }.takeIf { it >= 0 }?.let(openInline::removeAt)
        }
    }

    fun build(): List<HtmlBlock> {
        flush()
        while (frames.size > 1) closeFrame(frames.last().tag)
        return frames.first().children
    }

    /** Ends the inline run: the summary of a collapsible section, or a block of the open container. */
    private fun flush() {
        // Markup with no text of its own, such as the anchor before a version heading, is nothing to lay out.
        val runs = leaf.trimEnds().takeIf { runs -> runs.any { it.text.isNotBlank() } }.orEmpty()
        val wasSummary = inSummary
        leaf.clear()
        inSummary = false
        if (runs.isEmpty()) return
        if (wasSummary) {
            frames.last().summary = runs
        } else {
            frames.last().children.add(HtmlBlock.Leaf(runs, leafHeadingLevel, leafIsBullet))
        }
    }

    private fun closeFrame(name: String) {
        // A stray close tag of a container never opened would otherwise drop the whole document.
        if (frames.size == 1 || frames.last().tag != name) return
        val frame = frames.removeLast()
        val block = if (name == "details") {
            HtmlBlock.Expandable(frame.summary, frame.children)
        } else {
            HtmlBlock.Quote(frame.children)
        }
        frames.last().children.add(block)
    }
}

/** Drops the indentation the document is written with, which is text of the block like any other. */
private fun List<InlineRun>.trimEnds(): List<InlineRun> {
    val runs = dropWhile { it.text.isBlank() }.dropLastWhile { it.text.isBlank() }
    if (runs.isEmpty()) return runs
    return runs.mapIndexed { index, run ->
        val text = when {
            runs.size == 1 -> run.text.trim()
            index == 0 -> run.text.trimStart()
            index == runs.lastIndex -> run.text.trimEnd()
            else -> run.text
        }
        run.copy(text = text)
    }
}
