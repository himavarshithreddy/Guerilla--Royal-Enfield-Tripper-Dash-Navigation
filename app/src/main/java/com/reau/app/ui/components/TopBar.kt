@file:Suppress("LongParameterList")

package com.reau.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reau.app.R
import com.reau.app.ui.theme.TachometerRed

val TopBarHeight = 56.dp

/**
 * Guerilla Top Bar: Precision Instrument Cluster header with 1dp hairline rule.
 */
@Composable
fun REauTopBar(
    title: String? = null,
    onBack: (() -> Unit)? = null,
    titleTag: String = "screen_title",
    backTag: String = "back",
    titleStyle: TextStyle = MaterialTheme.typography.headlineSmall,
    markBesideName: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val background = MaterialTheme.colorScheme.background
    val ink = MaterialTheme.colorScheme.onBackground

    Column(Modifier.fillMaxWidth().background(background).statusBarsPadding().testTag("top_bar")) {
        if (title == null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = TopBarHeight)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    Modifier.align(Alignment.CenterStart),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag(backTag)) {
                            MsIcon(R.drawable.ic_ms_arrow_back, 24.dp, ink, description = stringResource(R.string.action_back))
                        }
                    } else if (markBesideName) {
                        BrandIcon(24.dp, ink = ink)
                    }
                    BrandName(22.sp, re = ink)
                }
                Row(
                    Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompositionLocalProvider(LocalContentColor provides ink) { actions() }
                }
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = TopBarHeight)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag(backTag)) {
                        MsIcon(R.drawable.ic_ms_arrow_back, 24.dp, ink, description = stringResource(R.string.action_back))
                    }
                }
                Text(
                    text = title,
                    style = titleStyle,
                    color = ink,
                    modifier = Modifier.weight(1f).semantics { heading() }.testTag(titleTag),
                )
                CompositionLocalProvider(LocalContentColor provides ink) { actions() }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

internal fun brandTitle(title: String, @Suppress("UNUSED_PARAMETER") accent: Color): AnnotatedString =
    buildAnnotatedString { append(title) }

/** Aggressive chamfered Guerilla "G" emblem matching the launcher, splash, and QS tile icons. */
@Composable
fun BrandIcon(
    height: Dp,
    modifier: Modifier = Modifier,
    tag: String = "brand_icon",
    ink: Color = MaterialTheme.colorScheme.onSurface,
) {
    Canvas(modifier.size(height).testTag(tag)) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val chassis = Path().apply {
            moveTo(6.5f * sx, 3.5f * sy)
            lineTo(18.5f * sx, 3.5f * sy)
            lineTo(20f * sx, 6f * sy)
            lineTo(17.2f * sx, 7.8f * sy)
            lineTo(16f * sx, 6.2f * sy)
            lineTo(8.2f * sx, 6.2f * sy)
            lineTo(6.7f * sx, 8.8f * sy)
            lineTo(6.7f * sx, 15.2f * sy)
            lineTo(8.2f * sx, 17.8f * sy)
            lineTo(16.2f * sx, 17.8f * sy)
            lineTo(17.3f * sx, 15.5f * sy)
            lineTo(17.3f * sx, 13.6f * sy)
            lineTo(20.2f * sx, 13.6f * sy)
            lineTo(20.2f * sx, 16.5f * sy)
            lineTo(17.5f * sx, 20.5f * sy)
            lineTo(6.5f * sx, 20.5f * sy)
            lineTo(3.8f * sx, 16.2f * sy)
            lineTo(3.8f * sx, 7.8f * sy)
            close()
        }
        val fang = Path().apply {
            moveTo(11.2f * sx, 10.6f * sy)
            lineTo(21f * sx, 10.6f * sy)
            lineTo(19.4f * sx, 13.4f * sy)
            lineTo(9.8f * sx, 13.4f * sy)
            close()
        }
        drawPath(chassis, color = ink)
        drawPath(fang, color = TachometerRed)
    }
}

@Composable
fun BrandName(
    size: TextUnit,
    modifier: Modifier = Modifier,
    re: Color = MaterialTheme.colorScheme.onSurface,
    @Suppress("UNUSED_PARAMETER") au: Color = TachometerRed,
    tag: String = "title",
) {
    Text(
        text = "Guerilla",
        style = MaterialTheme.typography.displaySmall.copy(
            fontSize = size,
            lineHeight = size,
            fontWeight = FontWeight.SemiBold,
        ),
        color = re,
        modifier = modifier.testTag(tag),
    )
}
