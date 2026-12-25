package com.irregular.xenopowermeter.ui.about

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irregular.xenopowermeter.R
import com.irregular.xenopowermeter.ui.bottomBarTopEdge
import com.irregular.xenopowermeter.ui.BottomMeltOverhang
import com.irregular.xenopowermeter.ui.bottomEdgeContentFade
import com.irregular.xenopowermeter.ui.RailPageEnd
import com.irregular.xenopowermeter.ui.RailPageStart
import com.irregular.xenopowermeter.ui.isTabletDevice
import com.irregular.xenopowermeter.ui.isTabletLandscape
import com.irregular.xenopowermeter.ui.theme.AppWindowInsets
import com.irregular.xenopowermeter.ui.theme.XenoTheme
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.card.Card as NexioCard
import com.haooz.nexioui.card.CardDefaults as NexioCardDefaults
import com.haooz.nexioui.progressiveblurtopbar.ProgressiveBlurBottomEdge
import com.haooz.nexioui.progressiveblurtopbar.ProgressiveBlurTopEdge
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.shape.continuousClip
import com.haooz.nexioui.text.NexioText
import com.irregular.xenopowermeter.ui.ScrollPageTitle
import com.irregular.xenopowermeter.ui.TopBarMaterialHeight
import com.irregular.xenopowermeter.ui.TopBarSkirt
import com.irregular.xenopowermeter.ui.rememberTopEdgeProgress
import com.irregular.xenopowermeter.ui.scrollEdgeContentFade

private val dimColorMatrix = ColorMatrix(
    floatArrayOf(
        0.55f, 0f, 0f, 0f, 0f,
        0f, 0.55f, 0f, 0f, 0f,
        0f, 0f, 0.55f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )
)

@Composable
fun AboutScreen(
    onOpenChangelog: () -> Unit,
    onOpenDeveloperNote: () -> Unit,
    appInsets: AppWindowInsets,
) {
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    // Two-column arrangement follows the DEVICE, not the orientation: a tablet
    // gets the two-column About page in portrait too. The blur bands, gutters
    // and bottom-bar clearances inside AboutPage still key off orientation.
    val useTwoColumns = isTabletDevice()
    val context = LocalContext.current

    val scrollState = rememberScrollState()
    val imageHeightDp = (screenHeightDp * 0.27f).dp

    if (useTwoColumns) {
        TwoColumnAboutLayout(
            scrollState = scrollState,
            imageHeightDp = imageHeightDp,
            context = context,
            appInsets = appInsets,
            onOpenChangelog = onOpenChangelog,
            onOpenDeveloperNote = onOpenDeveloperNote,
        )
    } else {
        PortraitAboutLayout(
            scrollState = scrollState,
            imageHeightDp = imageHeightDp,
            context = context,
            appInsets = appInsets,
            onOpenChangelog = onOpenChangelog,
            onOpenDeveloperNote = onOpenDeveloperNote,
        )
    }
}

/**
 * Shared chrome for both orientations: the scrolling column, the two blur
 * bands and the pinned header image.
 *
 * The page's range is not the screen's: the top [imageHeightDp] belongs to the
 * pinned photo, which is drawn *over* the column. So the top band is anchored
 * to the image's bottom edge rather than to y = 0 — anchored at the screen top
 * it would only blur the photo and leave the content underneath it untouched.
 */
@Composable
private fun AboutPage(
    scrollState: androidx.compose.foundation.ScrollState,
    imageHeightDp: androidx.compose.ui.unit.Dp,
    appInsets: AppWindowInsets,
    content: @Composable ColumnScope.() -> Unit
) {
    // Snapshot of the scrolling column alone (the image is not part of it), so
    // the material samples page content and never the photo it sits next to.
    val pageBackdrop = rememberLayerBackdrop()
    // The material only exists while content has actually slid under the photo.
    val topEdgeProgress = rememberTopEdgeProgress(scrollState)
    // Shorter than the shared 56dp: this band only ever blurs a sliver of
    // content sliding under the photo, and the page-title label lives inside
    // it — 44dp is enough to cover the label without smearing extra rows.
    val topMaterialHeight = TopBarMaterialHeight - 12.dp

    // Landscape puts the bar on the start edge, so the cards clear it
    // sideways and the bottom is free again. Same shared start edge as Main
    // and Settings.
    val isLandscape = isTabletLandscape()
    val contentStart = if (isLandscape) RailPageStart else 16.dp

    // Same rest space as Settings: the last card stops right at the band's top
    // edge instead of sinking into it and staying blurred at full scroll.
    val bottomBarTopEdge = bottomBarTopEdge(appInsets)
    val bottomRestSpace = if (isLandscape) 16.dp else bottomBarTopEdge + 8.dp

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(pageBackdrop, alwaysRecord = true)
                // Opaque inside the recorded layer: the material above is a
                // copy of this, and a transparent copy would let the sharp
                // page show through and ghost.
                .background(NexioTheme.colorScheme.background)
                .then(
                    if (!isLandscape) {
                        Modifier.scrollEdgeContentFade(
                            progress = { topEdgeProgress.value },
                            headerHeight = imageHeightDp + topMaterialHeight + TopBarSkirt,
                            headerTop = imageHeightDp,
                            maskColor = XenoTheme.colors.scrollFadeMask,
                        )
                    } else {
                        Modifier
                    }
                )
                // Bottom mirror of the same dissolve: rows melt into the page
                // as they slide under the pill, always on like the band's
                // blur (content rests inside the band even at rest).
                .then(
                    if (!isLandscape) {
                        Modifier.bottomEdgeContentFade(
                            bandHeight = bottomBarTopEdge + BottomMeltOverhang,
                            maskColor = XenoTheme.colors.scrollFadeMask,
                        )
                    } else {
                        Modifier
                    }
                )
                .verticalScroll(scrollState)
        ) {
            // Content starts below the pinned header image and slides under
            // it when scrolling up.
            Spacer(modifier = Modifier.height(imageHeightDp + 16.dp))

            Column(
                modifier = Modifier.padding(start = contentStart, end = RailPageEnd),
                content = content
            )

            Spacer(modifier = Modifier.height(bottomRestSpace))
        }

        // Same material as the Settings page, for the floating bar that hangs
        // over this page too. With the bar on the side there is nothing to
        // melt into down here.
        if (!isLandscape) {
            ProgressiveBlurBottomEdge(
                backdrop = pageBackdrop,
                modifier = Modifier.align(Alignment.BottomCenter),
                bandHeight = bottomBarTopEdge + BottomMeltOverhang,
                maxBlur = 20.dp
            )
        }

        // Hung off the image's bottom edge: content melts into the photo
        // instead of colliding with its hard edge, and only once it actually
        // slides underneath.
        ProgressiveBlurTopEdge(
            backdrop = pageBackdrop,
            progress = { topEdgeProgress.value },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = imageHeightDp),
            bandHeight = topMaterialHeight,
            maxBlur = 18.dp
        )

        // Page name inside the band once content has slid underneath. Composed
        // after the band so it stays sharp; vertically centred in the strip.
        ScrollPageTitle(
            progress = topEdgeProgress,
            icon = Icons.Default.Info,
            label = stringResource(R.string.nav_about),
            color = NexioTheme.colorScheme.onBackground,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(
                    top = imageHeightDp + (topMaterialHeight - 24.dp) / 2,
                    // Same leading edge as the section titles below.
                    start = contentStart
                )
        )

        // In landscape the photo joins the content grid: it starts on the same
        // x as the cards and keeps the same trailing gutter, with the cards'
        // rounded corner, so the header reads as the first card of the column
        // instead of a full-bleed strip pinned to the screen's left edge.
        // Portrait stays edge-to-edge.
        AboutHeaderImage(
            imageHeightDp,
            if (isLandscape) {
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(start = contentStart, end = RailPageEnd)
            } else {
                Modifier.align(Alignment.TopCenter)
            }
        )
    }
}

@Composable
private fun PortraitAboutLayout(
    scrollState: androidx.compose.foundation.ScrollState,
    imageHeightDp: androidx.compose.ui.unit.Dp,
    context: android.content.Context,
    appInsets: AppWindowInsets,
    onOpenChangelog: () -> Unit,
    onOpenDeveloperNote: () -> Unit,
) {
    AboutPage(scrollState, imageHeightDp, appInsets) {
        VersionInfoSection(onOpenChangelog)

        Spacer(modifier = Modifier.height(16.dp))

        AuthorSection(context, onOpenDeveloperNote)

        Spacer(modifier = Modifier.height(16.dp))

        SpecialThanksSection(context)
    }
}

@Composable
private fun TwoColumnAboutLayout(
    scrollState: androidx.compose.foundation.ScrollState,
    imageHeightDp: androidx.compose.ui.unit.Dp,
    context: android.content.Context,
    appInsets: AppWindowInsets,
    onOpenChangelog: () -> Unit,
    onOpenDeveloperNote: () -> Unit,
) {
    AboutPage(scrollState, imageHeightDp, appInsets) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DisplaySectionTitle(stringResource(R.string.version_info), Icons.Default.Info)
                VersionInfoCard(onOpenChangelog)

                DisplaySectionTitle(stringResource(R.string.author_label), Icons.Default.Person)
                AuthorCard(context, onOpenDeveloperNote)
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DisplaySectionTitle(stringResource(R.string.special_thanks), Icons.Default.Favorite)
                SpecialThanksCard(context)
            }
        }
    }
}

@Composable
private fun DisplaySectionTitle(title: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            // A touch softer than the title so the glyph reads as a tag, not
            // a second headline.
            tint = NexioTheme.colorScheme.onBackground.copy(alpha = 0.75f),
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(7.dp))
        NexioText(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = NexioTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun AboutHeaderImage(imageHeightDp: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    // Pinned at the top of the page (not part of the scroll column): the
    // status bar sits over the image, and content slides underneath it.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(imageHeightDp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.about_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.colorMatrix(dimColorMatrix)
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Image(
                painter = painterResource(id = R.drawable.about_app_icon),
                contentDescription = null,
                modifier = Modifier
                    .size(90.dp)
                    .continuousClip(12.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                NexioText(
                    text = "XenoPowerMeter",
                    color = XenoTheme.colors.accent,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                NexioText(
                    text = stringResource(R.string.about_description),
                    color = XenoTheme.colors.aboutOverlayText.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    // No fixed width cap: the blurb stays on one line whenever
                    // the available width allows it, and only wraps to the
                    // second line when it physically doesn't fit. maxLines = 2
                    // plus the Row's 16dp end padding handle narrow screens.
                    maxLines = 2,
                    textAlign = TextAlign.Start,
                    lineHeight = 16.sp,
                    style = androidx.compose.ui.text.TextStyle(
                        shadow = Shadow(
                            color = XenoTheme.colors.aboutOverlayShadow.copy(alpha = 0.7f),
                            blurRadius = 4f
                        )
                    )
                )
            }
        }
    }
}

/**
 * The settings page's press-row highlight, usable outside any theme:
 * PressRowIndication is self-contained (just a tint color + springs), so
 * pass the same labelColor the settings rows use and the
 * rows here highlight exactly like the settings rows. The highlight covers
 * the full row — apply this BEFORE the row's horizontal content padding.
 */
private fun Modifier.pressableRow(
    onClickLabel: String,
    onClick: () -> Unit
): Modifier {
    return clickable(
        role = Role.Button,
        onClickLabel = onClickLabel,
        onClick = onClick
    )
}

@Composable
private fun VersionInfoSection(onOpenChangelog: () -> Unit) {
    DisplaySectionTitle(stringResource(R.string.version_info), Icons.Default.Info)
    Spacer(modifier = Modifier.height(8.dp))
    VersionInfoCard(onOpenChangelog)
}

@Composable
private fun VersionInfoCard(onOpenChangelog: () -> Unit) {
    val colors = XenoTheme.colors
    val labelColor = colors.buttonText
    val valueColor = colors.accent
    val context = LocalContext.current

    // Version comes from the installed manifest; the build date is baked
    // into the APK as a BuildConfig field at compile time (the toolchain
    // normalizes zip entry timestamps, so those can't be trusted). The
    // build-type suffix makes it obvious which APK the user is looking at —
    // "2.1.0-Debug" vs "2.1.0-Release".
    val versionName = remember {
        val base = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "--"
        } catch (e: Exception) {
            "--"
        }
        val suffix = if (com.irregular.xenopowermeter.BuildConfig.DEBUG) "Debug" else "Release"
        if (base == "--") base else "$base-$suffix"
    }
    val buildDate = remember { com.irregular.xenopowermeter.BuildConfig.BUILD_DATE }

    NexioCard(
        modifier = Modifier.fillMaxWidth(),
        colors = NexioCardDefaults.defaultColors(color = colors.card),
    ) {
        // Settings recipe: no card padding — rows span the full card width at
        // 44dp with the press highlight full-bleed (clipped to the card
        // corners), each row insets its own content by 16dp.
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NexioText(stringResource(R.string.version_number), fontSize = 15.sp, color = labelColor)
                NexioText(versionName, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = valueColor)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NexioText(stringResource(R.string.nexio_ui), fontSize = 15.sp, color = labelColor)
                NexioText(stringResource(R.string.nexio_ui_version), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = valueColor)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NexioText(stringResource(R.string.softglass), fontSize = 15.sp, color = labelColor)
                NexioText(stringResource(R.string.softglass_version), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = valueColor)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NexioText(stringResource(R.string.build_date), fontSize = 15.sp, color = labelColor)
                NexioText(buildDate, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = valueColor)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .pressableRow(
                        onClickLabel = stringResource(R.string.a11y_open_changelog),
                        onClick = onOpenChangelog
                    )
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NexioText(stringResource(R.string.changelog), fontSize = 15.sp, color = labelColor)
                Icon(
                    Icons.Default.ArrowForward,
                    contentDescription = null,
                    tint = valueColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AuthorSection(
    context: android.content.Context,
    onOpenDeveloperNote: () -> Unit,
) {
    DisplaySectionTitle(stringResource(R.string.author_label), Icons.Default.Person)
    Spacer(modifier = Modifier.height(8.dp))
    AuthorCard(context, onOpenDeveloperNote)
}

@Composable
private fun AuthorCard(
    context: android.content.Context,
    onOpenDeveloperNote: () -> Unit,
) {
    val colors = XenoTheme.colors
    val labelColor = colors.buttonText
    val valueColor = colors.accent

    NexioCard(
        modifier = Modifier.fillMaxWidth(),
        colors = NexioCardDefaults.defaultColors(color = colors.card),
    ) {
        // Same settings recipe: full-bleed 44dp pressable rows.
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .pressableRow(
                        onClickLabel = stringResource(R.string.a11y_open_developer_note),
                        onClick = onOpenDeveloperNote
                    )
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NexioText(stringResource(R.string.author_label), fontSize = 15.sp, color = labelColor)
                NexioText("Irregular", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = valueColor)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .pressableRow(
                        onClickLabel = stringResource(R.string.a11y_open_link),
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Irregular2333/XenoPowerMeter"))
                            )
                        }
                    )
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NexioText(stringResource(R.string.github), fontSize = 15.sp, color = labelColor)
                Icon(
                    Icons.Default.ArrowForward,
                    contentDescription = null,
                    tint = valueColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SpecialThanksSection(context: android.content.Context) {
    DisplaySectionTitle(stringResource(R.string.special_thanks), Icons.Default.Favorite)
    Spacer(modifier = Modifier.height(8.dp))
    SpecialThanksCard(context)
}

@Composable
private fun SpecialThanksCard(context: android.content.Context) {
    val colors = XenoTheme.colors
    val labelColor = colors.buttonText
    val valueColor = colors.accent

    NexioCard(
        modifier = Modifier.fillMaxWidth(),
        colors = NexioCardDefaults.defaultColors(color = colors.card),
    ) {
        // Same settings recipe: full-bleed 44dp pressable rows.
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .pressableRow(
                        onClickLabel = stringResource(R.string.a11y_open_link),
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.nintendo.com/zh-hans-hk/games/switch2/bas6a/index.html"))
                            )
                        }
                    )
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NexioText(stringResource(R.string.game), fontSize = 15.sp, color = labelColor)
                NexioText(stringResource(R.string.game_xenoblade), fontSize = 15.sp, color = valueColor)
            }
            // Order: game, Nexio UI, Power-Pico, NexioSchedule, then the JRPG thanks.
            ThanksRow(label = stringResource(R.string.github), name = stringResource(R.string.nexio_ui), url = "https://github.com/HaoZai000/NexioUI", labelColor = labelColor, valueColor = valueColor)
            ThanksRow(label = stringResource(R.string.github), name = stringResource(R.string.github_power_pico), url = "https://github.com/No-Chicken/Power-Pico", labelColor = labelColor, valueColor = valueColor)
            ThanksRow(label = stringResource(R.string.github), name = stringResource(R.string.github_nexio_schedule), url = "https://github.com/HaoZai000/NexioSchedule", labelColor = labelColor, valueColor = valueColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NexioText(stringResource(R.string.and_also), fontSize = 15.sp, color = labelColor)
                NexioText(stringResource(R.string.jrpg_thanks), fontSize = 15.sp, color = valueColor)
            }
        }
    }
}

// The old background-coloured ramp that used to sit below the image is gone:
// the top band now blurs the content itself, so a solid wash on top of it
// would only hide what the blur is there to show.
@Composable
private fun ThanksRow(
    label: String,
    name: String,
    url: String,
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .pressableRow(
                onClickLabel = stringResource(R.string.a11y_open_link),
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            )
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NexioText(label, fontSize = 15.sp, color = labelColor)
        NexioText(name, fontSize = 15.sp, color = valueColor)
    }
}
