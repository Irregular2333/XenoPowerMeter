package com.irregular.xenopowermeter.ui.about

import androidx.annotation.ArrayRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irregular.xenopowermeter.R
import com.haooz.nexioui.card.Card as NexioCard
import com.haooz.nexioui.card.CardDefaults as NexioCardDefaults
import com.haooz.nexioui.interaction.InteractiveHighlight
import com.haooz.nexioui.material.NexioMaterial
import com.haooz.nexioui.navstack.LocalContentFrozen
import com.haooz.nexioui.navstack.LocalPageVisible
import com.haooz.nexioui.text.NexioText
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.GlassEffectScope
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
import com.haooz.softglass.glass.BrightTone
import com.haooz.softglass.glass.CustomizeFill
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.softglass.glass.applySoftGlassLive
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import com.irregular.xenopowermeter.ui.glassDragTransform
import com.irregular.xenopowermeter.ui.theme.AppWindowInsets
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.haooz.nexioui.progressiveblurtopbar.ProgressiveBlurTopEdge
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.irregular.xenopowermeter.ui.rememberTopEdgeProgress
import com.irregular.xenopowermeter.ui.scrollEdgeContentFade
import com.irregular.xenopowermeter.ui.theme.XenoTheme
import com.haooz.nexioui.theme.NexioTheme

/**
 * One release. The bullet list is a string array instead of a single block of
 * text so each line can be laid out with a hanging indent, and so the three
 * locales stay aligned entry-for-entry.
 *
 * Version numbers and the order here are the page's only source of truth; when
 * `versionName` in build.gradle.kts changes, add its array and put it first.
 */
private data class ChangelogRelease(
    val version: String,
    /** Release date as shown verbatim on the card ("2026.12.3"). */
    val date: String,
    @ArrayRes val itemsRes: Int,
    val isLatest: Boolean = false
)

/** Newest first — the newest card sits at the top of the page. */
private val changelogReleases = listOf(
    ChangelogRelease("3.0.2", "2026.12.24", R.array.changelog_3_0_2, isLatest = true),
    ChangelogRelease("3.0.1", "2026.12.9", R.array.changelog_3_0_1),
    ChangelogRelease("3.0.0", "2026.12.8", R.array.changelog_3_0_0),
    ChangelogRelease("2.2.4", "2026.12.3", R.array.changelog_2_2_4),
    ChangelogRelease("2.2.3", "2026.11.29", R.array.changelog_2_2_3),
    ChangelogRelease("2.2.2", "2026.11.18", R.array.changelog_2_2_2),
    ChangelogRelease("2.2.1", "2026.11.17", R.array.changelog_2_2_1),
    ChangelogRelease("2.2.0", "2026.11.15", R.array.changelog_2_2_0),
    ChangelogRelease("2.1.0", "2026.11.5", R.array.changelog_2_1_0),
    ChangelogRelease("2.0.3", "2026.11.3", R.array.changelog_2_0_3),
    ChangelogRelease("2.0.2", "2026.9.15", R.array.changelog_2_0_2),
    ChangelogRelease("2.0.1", "2026.9.13", R.array.changelog_2_0_1),
    ChangelogRelease("2.0.0", "2026.9.12", R.array.changelog_2_0_0),
    ChangelogRelease("1.5.0", "2026.9.9", R.array.changelog_1_5_0),
    ChangelogRelease("1.4.0", "2026.9.7", R.array.changelog_1_4_0),
    ChangelogRelease("1.3.0", "2026.9.7", R.array.changelog_1_3_0),
    ChangelogRelease("1.2.0", "2026.9.6", R.array.changelog_1_2_0)
)

/** Widest the column(s) are allowed to get on a very large tablet. */
private val ContentMaxWidth = 1080.dp

/** Tablet rule: two cards side by side from 600dp of window width up. */
private const val TwoColumnWidthDp = 600

/**
 * Full-screen release notes, opened from the About page's changelog row.
 *
 * A page rather than the old AlertDialog: the history is long enough that a
 * dialog would scroll its own text inside a box inside the page. Phones get one
 * column of cards; anything 600dp wide and up gets a staggered two-column grid,
 * which also covers a phone held sideways.
 *
 * The page is hosted by NexioNavStack: the stack owns its slide, scrim,
 * parallax, predictive back gesture and gesture-interruption continuation.
 */
@Composable
fun ChangelogScreen(
    appInsets: AppWindowInsets,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = XenoTheme.colors
    val backgroundColor = NexioTheme.colorScheme.background
    val onBackground = NexioTheme.colorScheme.onBackground
    val cardColor = colors.card
    val accent = colors.accent

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val twoColumns = screenWidthDp >= TwoColumnWidthDp

    val statusBarTop = appInsets.top
    val navigationBarBottom = appInsets.bottom
    // One line of title, so the bar only needs the compact app-bar height.
    val headerHeight = statusBarTop + 48.dp

    // Top blur band: status bar + 55dp, with the content fade running 10dp
    // past the band so the boundary is invisible.
    val topBandHeight = statusBarTop + 55.dp

    // Snapshot of the scrolling grid alone, for the material that softens the
    // seam under the header.
    val pageBackdrop = rememberLayerBackdrop()
    val gridState = rememberLazyStaggeredGridState()
    // The header material only exists once cards actually reach it.
    val topEdgeProgress = rememberTopEdgeProgress(gridState)
    // NavStack supplies both signals for every layer. Freeze the back button's
    // press lighting while the page is covered or being moved by the stack.
    val pageInteractive = rememberUpdatedState(
        LocalPageVisible.current && !LocalContentFrozen.current
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(if (twoColumns) 2 else 1),
                state = gridState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxSize()
                    .layerBackdrop(pageBackdrop, alwaysRecord = true)
                    // Opaque inside the recorded layer, so the material above
                    // covers the page instead of letting sharp cards through.
                    .background(backgroundColor)
                    // Cards fade out as they approach the header, before they
                    // are recorded; the blur then never sits over sharp text.
                    .scrollEdgeContentFade(
                        progress = { topEdgeProgress.value },
                        headerHeight = topBandHeight + 10.dp,
                        headerTop = statusBarTop,
                        maskColor = XenoTheme.colors.scrollFadeMask,
                    ),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = headerHeight + 16.dp,
                    bottom = navigationBarBottom + 24.dp
                ),
                verticalItemSpacing = 12.dp,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    count = changelogReleases.size,
                    key = { changelogReleases[it].version }
                ) { index ->
                    ReleaseCard(
                        release = changelogReleases[index],
                        cardColor = cardColor,
                        accent = accent
                    )
                }
            }

            // Cards scroll all the way to the top of the window, state bar
            // included, and melt on their way there instead of meeting a solid
            // plate that cut them off mid-card. Same recipe as the settings
            // page: 20dp peak blur, the alpha fade only over the last 15% of
            // the band, and the content fade running 10dp past the band so the
            // two boundaries line up invisibly.
            ProgressiveBlurTopEdge(
                backdrop = pageBackdrop,
                progress = { topEdgeProgress.value },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = ContentMaxWidth),
                bandHeight = topBandHeight,
                maxBlur = 20.dp,
                edgeFadeStart = 0.85f
            )

            // Title row, no plate behind it: content runs underneath and the
            // band above is what keeps the two apart.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(headerHeight)
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = ContentMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = statusBarTop)
                        .height(48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SecondaryPageBackButton(
                        onClick = onBack,
                        backdrop = pageBackdrop,
                        pressFrozen = { !pageInteractive.value },
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    NexioText(
                        text = stringResource(R.string.changelog_title),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = onBackground
                    )
                }
            }
    }
}

@Composable
private fun ReleaseCard(
    release: ChangelogRelease,
    cardColor: androidx.compose.ui.graphics.Color,
    accent: androidx.compose.ui.graphics.Color
) {
    val items = stringArrayResource(release.itemsRes)
    val onBackground = NexioTheme.colorScheme.onBackground

    NexioCard(
        modifier = Modifier
            .fillMaxWidth()
            // The current release gets a hairline rim so it reads as the top of
            // the list even when it has already scrolled half out of frame.
            // NexioUI's card has no border parameter, so the rim rides on the
            // modifier chain in front of the card's own clip.
            .then(
                if (release.isLatest) Modifier.border(
                    BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    ContinuousRoundedRectangle(16.dp)
                ) else Modifier
            ),
        cornerRadius = 16.dp,
        colors = NexioCardDefaults.defaultColors(color = cardColor)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NexioText(
                    text = stringResource(R.string.changelog_version_format, release.version),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = onBackground
                )
                Spacer(modifier = Modifier.weight(1f))
                NexioText(
                    text = release.date,
                    fontSize = 14.sp,
                    color = onBackground.copy(alpha = 0.55f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.forEach { item ->
                    ReleaseItem(text = item, accent = accent)
                }
            }
        }
    }
}

@Composable
private fun ReleaseItem(text: String, accent: androidx.compose.ui.graphics.Color) {
    Row(modifier = Modifier.fillMaxWidth()) {
        // 5dp dot, nudged down to the optical centre of the first text line.
        // A real column instead of a "•" prefix keeps wrapped lines indented.
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .size(5.dp)
                .clip(ContinuousCapsule())
                .background(accent.copy(alpha = 0.7f))
        )
        Spacer(modifier = Modifier.width(10.dp))
        NexioText(
            text = text,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = NexioTheme.colorScheme.onBackground.copy(alpha = 0.84f),
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * The header's back disc — the home pills' soft-glass recipe cut into a
 * circle: NexioUI's [InteractiveHighlight] spotlight follows the finger, the
 * press grows the disc 2dp, and a drag stretches it along the pull while it
 * leans after the finger (the shared [glassDragTransform], the same math the
 * control-bar pills use). No haptic on purpose: the app only buzzes on the
 * bottom bar, the rail and the home circles.
 *
 * The surface samples [pageBackdrop] — the scrolling grid's own recorded
 * layer, which the disc is not part of (a glass node must never sample the
 * layer it is part of). Real glass, then: what refracts through the disc is
 * the actual content sliding behind it, not a stand-in colour. A local flat
 * patch was tried first and failed — an opaque 40dp square of page colour
 * painted over the header visibly covered the blurred content sliding under
 * the band (a white block in light mode, a black one in dark).
 *
 * Shared by all About subpages (changelog and developer note).
 */
@Composable
internal fun SecondaryPageBackButton(
    onClick: () -> Unit,
    backdrop: GlassBackdrop,
    pressFrozen: () -> Boolean,
) {
    val animationScope = rememberCoroutineScope()
    val colors = XenoTheme.colors
    val isDark = colors.isDark
    val discColor = colors.bar
    val iconTint = colors.buttonText
    val backLabel = stringResource(R.string.back)

    val isDarkState = rememberUpdatedState(isDark)
    val highlight = remember(animationScope) {
        InteractiveHighlight(
            animationScope = animationScope,
            pressFrozen = pressFrozen,
            isDark = { isDarkState.value },
        )
    }
    // The material recipe is the library's own: chromeGlassStyle applies the
    // tier's refraction / edge light, CustomizeFill carries the app's
    // standard action-button fill.
    val style = remember(isDark, discColor) {
        NexioMaterial.chromeGlassStyle(
            isDark = isDark,
            fill = CustomizeFill(discColor),
            tone = BrightTone,
        )
    }
    val glassBlurDp = NexioMaterial.glassBlurDp()
    val effectsOn = NexioMaterial.glassEffectsEnabled()
    val shapeBlock: () -> Shape = remember { { ContinuousCapsule() } }
    val effects: GlassEffectScope.() -> Unit = remember(glassBlurDp, effectsOn, style) {
        {
            if (effectsOn) {
                blur(glassBlurDp.dp.toPx())
                runtimeShaderEffect(
                    // The key is the program cache id: different sizes must not
                    // share it, or their uniforms overwrite each other.
                    key = "XenoSecondaryPageDisc_${size.width.toInt()}x${size.height.toInt()}",
                    shaderString = SOFT_GLASS_LIVE_SHADER,
                    uniformShaderName = "content",
                ) {
                    applySoftGlassLive(style = style, panelWidth = size.width, panelHeight = size.height, padding = padding)
                }
            }
        }
    }
    // No-material tier only: the glass shader is what normally paints the fill,
    // so without it the container colour has to step in or the disc becomes a
    // hole. The 3% press veil is the library's own (TextButton → buttonOnDrawSurface).
    val onDrawSurface: DrawScope.() -> Unit = remember(discColor, highlight) {
        {
            drawRect(discColor)
            drawRect(colors.glassPressHighlight.copy(alpha = 0.03f * highlight.pressProgress))
        }
    }
    // drawBackdrop is @Composable — call directly, never wrap in remember.
    val surface = Modifier.drawBackdrop(
        backdrop = backdrop,
        shadow = null,
        shape = shapeBlock,
        effects = effects,
        onDrawSurface = if (effectsOn) null else onDrawSurface,
        // Press scale and drag stretch ride the glass layer, so the disc
        // and its arrow deform as one piece — the pills' exact recipe.
        layerBlock = {
            val drag = glassDragTransform(
                width = size.width,
                height = size.height,
                pressProgress = highlight.pressProgress,
                offset = highlight.offset,
                density = this,
            )
            scaleX = drag.scaleX
            scaleY = drag.scaleY
        },
    )

    Box(
        modifier = Modifier
            .size(40.dp)
            // The translate lives one layer above the glass, exactly as in
            // TextButton: the finger drags the whole disc while the
            // stretch stays inside the glass node.
            .graphicsLayer {
                clip = false
                val drag = glassDragTransform(
                    width = size.width,
                    height = size.height,
                    pressProgress = highlight.pressProgress,
                    offset = highlight.offset,
                    density = this,
                )
                translationX = drag.translationX
                translationY = drag.translationY
            }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = backLabel,
                    role = Role.Button,
                    onClick = onClick
                )
                .then(surface)
                // The light sits above the glass but under the arrow, the same
                // order TextButton uses. The full drag tracker — not the
                // press-only one: press-only never reports a position, so the
                // spotlight stayed pinned to its initial point. This tracker
                // never consumes the pointer either, so the clickable above
                // still gets its tap.
                .then(highlight.modifier)
                .then(highlight.gestureModifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = backLabel,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
}
