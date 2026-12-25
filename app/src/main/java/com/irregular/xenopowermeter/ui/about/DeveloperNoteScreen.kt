package com.irregular.xenopowermeter.ui.about

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.nexioui.card.Card as NexioCard
import com.haooz.nexioui.card.CardDefaults as NexioCardDefaults
import com.haooz.nexioui.navstack.LocalContentFrozen
import com.haooz.nexioui.navstack.LocalPageVisible
import com.haooz.nexioui.progressiveblurtopbar.ProgressiveBlurTopEdge
import com.haooz.nexioui.text.NexioText
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.irregular.xenopowermeter.R
import com.irregular.xenopowermeter.ui.isTabletDevice
import com.irregular.xenopowermeter.ui.rememberTopEdgeProgress
import com.irregular.xenopowermeter.ui.scrollEdgeContentFade
import com.irregular.xenopowermeter.ui.theme.AppWindowInsets
import com.irregular.xenopowermeter.ui.theme.XenoTheme

/** Comfortable measure for the long-form developer note on large screens. */
private val DeveloperNoteMaxWidth = 820.dp

private data class DeveloperNoteSection(
    val title: String?,
    val paragraphs: List<String>,
)

/**
 * The developer's own note, opened from the About page's author card.
 *
 * The bundled essay is localised through `raw` / `raw-en` / `raw-ja`, with the
 * default Chinese copy kept in sync with `ABOUT.md`. The page uses the same
 * official navigation stack, top progressive blur and soft-glass back control
 * as the changelog.
 */
@Composable
fun DeveloperNoteScreen(
    appInsets: AppWindowInsets,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor = NexioTheme.colorScheme.background
    val onBackground = NexioTheme.colorScheme.onBackground
    val cardColor = XenoTheme.colors.card

    val statusBarTop = appInsets.top
    val navigationBarBottom = appInsets.bottom
    val headerHeight = statusBarTop + 48.dp
    val topBandHeight = statusBarTop + 55.dp

    val context = LocalContext.current
    val sections = remember(context) { loadDeveloperNote(context) }
    val introSection = sections.firstOrNull { it.title == null }
    val contentSections = sections.filter { it.title != null }
    val isLargeScreen = isTabletDevice()

    val pageBackdrop = rememberLayerBackdrop()
    val scrollState = rememberScrollState()
    val topEdgeProgress = rememberTopEdgeProgress(scrollState)
    val pageInteractive = rememberUpdatedState(
        LocalPageVisible.current && !LocalContentFrozen.current
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        // The sampling layer spans the whole screen so the large-screen
        // header, which is pinned to the left edge, can still sample the page
        // background. Only the reading column itself stays width-limited.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(pageBackdrop, alwaysRecord = true)
                // Opaque inside the recorded layer, so the blur above samples
                // the page rather than letting sharp content ghost through.
                .background(backgroundColor)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = DeveloperNoteMaxWidth)
                    .fillMaxSize()
                    .scrollEdgeContentFade(
                        progress = { topEdgeProgress.value },
                        headerHeight = topBandHeight + 10.dp,
                        headerTop = statusBarTop,
                        maskColor = XenoTheme.colors.scrollFadeMask,
                    )
                    .verticalScroll(scrollState)
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = headerHeight + 16.dp,
                        bottom = navigationBarBottom + 24.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // The opening paragraph is a lead-in, not a section: keep it on
                // the page background instead of wrapping it in a tinted card.
                introSection?.let { DeveloperNoteIntro(section = it) }

                contentSections.forEach { section ->
                    DeveloperNoteCard(
                        section = section,
                        cardColor = cardColor,
                    )
                }
            }
        }

        // Same top-band recipe as the changelog: content fades 10dp past the
        // blur so there is no visible seam between blurred and sharp text.
        ProgressiveBlurTopEdge(
            backdrop = pageBackdrop,
            progress = { topEdgeProgress.value },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = DeveloperNoteMaxWidth),
            bandHeight = topBandHeight,
            maxBlur = 20.dp,
            edgeFadeStart = 0.85f,
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(headerHeight)
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .then(
                        // Large-screen mode pins the back button and title to
                        // the screen's left edge; the reading column below
                        // keeps its centred measure.
                        if (isLargeScreen) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier
                                .widthIn(max = DeveloperNoteMaxWidth)
                                .fillMaxWidth()
                        }
                    )
                    .padding(horizontal = 16.dp)
                    .padding(top = statusBarTop)
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SecondaryPageBackButton(
                    onClick = onBack,
                    backdrop = pageBackdrop,
                    pressFrozen = { !pageInteractive.value },
                )

                Spacer(modifier = Modifier.width(12.dp))

                NexioText(
                    text = stringResource(R.string.developer_note),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DeveloperNoteIntro(section: DeveloperNoteSection) {
    val onBackground = NexioTheme.colorScheme.onBackground
    val paragraphs = remember(section.paragraphs) {
        section.paragraphs.map(::parseInlineMarkdown)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        paragraphs.forEachIndexed { index, paragraph ->
            if (index > 0) {
                Spacer(modifier = Modifier.height(12.dp))
            }
            NexioText(
                text = paragraph,
                fontSize = 15.sp,
                lineHeight = 25.sp,
                color = onBackground.copy(alpha = 0.84f),
            )
        }
    }
}

@Composable
private fun DeveloperNoteCard(
    section: DeveloperNoteSection,
    cardColor: Color,
) {
    val onBackground = NexioTheme.colorScheme.onBackground
    val paragraphs = remember(section.paragraphs) {
        section.paragraphs.map(::parseInlineMarkdown)
    }

    NexioCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        colors = NexioCardDefaults.defaultColors(color = cardColor),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            section.title?.let { title ->
                NexioText(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 25.sp,
                    color = onBackground,
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            paragraphs.forEachIndexed { index, paragraph ->
                if (index > 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                }
                NexioText(
                    text = paragraph,
                    fontSize = 15.sp,
                    lineHeight = 25.sp,
                    color = onBackground.copy(alpha = 0.84f),
                )
            }
        }
    }
}

private fun loadDeveloperNote(context: Context): List<DeveloperNoteSection> {
    val markdown = context.resources.openRawResource(R.raw.developer_note)
        .bufferedReader(Charsets.UTF_8)
        .use { it.readText() }
    return parseDeveloperNote(markdown)
}

/**
 * Small, deliberately limited Markdown reader for the bundled essay: level-two
 * headings become card titles, blank lines split paragraphs, and `**...**`
 * becomes bold text. The source file itself stays untouched and readable.
 */
private fun parseDeveloperNote(markdown: String): List<DeveloperNoteSection> {
    val sections = mutableListOf<DeveloperNoteSection>()
    val paragraphs = mutableListOf<String>()
    val paragraph = StringBuilder()
    var title: String? = null

    fun flushParagraph() {
        if (paragraph.isNotEmpty()) {
            paragraphs += paragraph.toString().trim()
            paragraph.clear()
        }
    }

    fun flushSection() {
        flushParagraph()
        if (title != null || paragraphs.isNotEmpty()) {
            sections += DeveloperNoteSection(title, paragraphs.toList())
            title = null
            paragraphs.clear()
        }
    }

    markdown.lineSequence().forEach { rawLine ->
        val line = rawLine.trim()
        when {
            line.startsWith("## ") -> {
                flushSection()
                title = line.removePrefix("## ").trim()
            }
            line.isEmpty() -> flushParagraph()
            else -> {
                if (paragraph.isNotEmpty()) {
                    paragraph.append(' ')
                }
                paragraph.append(line)
            }
        }
    }

    flushSection()
    return sections
}

private fun parseInlineMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    while (cursor < text.length) {
        val open = text.indexOf("**", cursor)
        if (open < 0) {
            append(text.substring(cursor))
            break
        }
        val close = text.indexOf("**", open + 2)
        if (close < 0) {
            append(text.substring(cursor))
            break
        }

        append(text.substring(cursor, open))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(text.substring(open + 2, close))
        }
        cursor = close + 2
    }
}
