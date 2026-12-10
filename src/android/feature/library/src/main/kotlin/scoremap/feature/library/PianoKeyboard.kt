package scoremap.feature.library

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import scoremap.library.Hand
import scoremap.music.KeySignature
import scoremap.music.Piano
import kotlin.math.roundToInt

private val WhiteWidth = 64.dp
private val BlackWidth = 48.dp
private val WhiteHeight = 170.dp
private val BlackHeight = 105.dp
private const val HEX_RADIX = 16
private const val MIDDLE_C = 60
private const val CONSULTATION_WHITE_KEYS = 35

private data class KeyGeometry(
    val x: Dp,
    val width: Dp,
    val height: Dp,
)

private data class PianoGeometry(
    val white: Dp,
    val black: Dp,
    val height: Dp,
    val blackHeight: Dp,
    val showMiddleC: Boolean,
)

internal data class PianoPresentation(
    val keySignature: KeySignature?,
    val compact: Boolean = false,
    val centerMidi: Int? = null,
    val markMiddleC: Boolean = false,
    val followMidi: Int? = null,
)

internal fun paletteColor(hex: String): Color = Color(("ff" + hex.removePrefix("#")).toLong(HEX_RADIX).toInt())

@Composable
internal fun PianoKeyboard(
    keys: List<KeyView>,
    modifier: Modifier = Modifier,
    presentation: PianoPresentation? = null,
    onKey: ((Int) -> Unit)?,
) {
    val compact = presentation?.compact == true
    val centerMidi = presentation?.centerMidi
    val whites = keys.filterNot { it.black }
    if (whites.isEmpty()) return
    val density = LocalDensity.current
    val scale = density.fontScale.coerceAtLeast(1f)
    val scroll = rememberScrollState()
    val settings = LocalAppSettings.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val visible = minOf(whites.size, CONSULTATION_WHITE_KEYS, settings.keyboardLength.whiteKeys)
        val width = if (compact) (maxWidth / visible).coerceAtLeast(24.dp * scale) else WhiteWidth * scale
        val geometry =
            PianoGeometry(
                width,
                width * (BlackWidth / WhiteWidth),
                if (compact) 60.dp * scale else WhiteHeight * scale,
                if (compact) 32.dp * scale else BlackHeight * scale,
                settings.markMiddleC && (compact || presentation?.markMiddleC == true),
            )
        val maximum = (width * whites.size - maxWidth).coerceAtLeast(0.dp)
        val center = centerMidi?.let { midi -> whites.indexOfFirst { it.midi >= midi }.takeIf { it >= 0 } }
        LaunchedEffect(centerMidi, maxWidth, width) {
            val target = center?.let { (width * it - maxWidth / 2).coerceIn(0.dp, maximum) } ?: 0.dp
            scroll.scrollTo(with(density) { target.toPx().roundToInt() })
        }
        val follow = presentation?.followMidi?.let { midi -> whites.indexOfLast { it.midi <= midi }.coerceAtLeast(0) }
        FollowPlayedKey(scroll, follow, width, maxWidth, maximum)
        Box(Modifier.horizontalScroll(scroll)) { PianoKeys(keys, geometry, compact, presentation?.keySignature, onKey) }
    }
}

@Composable
private fun FollowPlayedKey(
    scroll: ScrollState,
    index: Int?,
    keyWidth: Dp,
    width: Dp,
    maximum: Dp,
) {
    val density = LocalDensity.current
    LaunchedEffect(index, width, keyWidth) {
        if (index == null) return@LaunchedEffect
        val start = with(density) { (keyWidth * index).toPx() }
        val key = with(density) { keyWidth.toPx() }
        val right = scroll.value + with(density) { width.toPx() }
        if (start < scroll.value + key || start + key > right) {
            val target = (keyWidth * index - width / 2).coerceIn(0.dp, maximum)
            scroll.scrollTo(with(density) { target.toPx().roundToInt() })
        }
    }
}

@Composable
private fun PianoKeys(
    keys: List<KeyView>,
    geometry: PianoGeometry,
    compact: Boolean,
    keySignature: KeySignature?,
    onKey: ((Int) -> Unit)?,
) {
    val whites = keys.filterNot { it.black }
    Box(Modifier.width(geometry.white * whites.size).height(geometry.height)) {
        whites.forEachIndexed { index, key ->
            KeySurface(
                key,
                KeyGeometry(geometry.white * index, geometry.white, geometry.height),
                onKey,
                compact,
                keySignature,
            )
        }
        keys.forEachIndexed { position, key ->
            if (key.black) {
                val before = keys.take(position).count { !it.black }
                KeySurface(
                    key,
                    KeyGeometry(
                        geometry.white * before - geometry.black / 2,
                        geometry.black,
                        geometry.blackHeight,
                    ),
                    onKey,
                    compact,
                    keySignature,
                )
            }
        }
        val middle = whites.indexOfFirst { it.midi == MIDDLE_C }
        if (geometry.showMiddleC && middle >= 0) {
            Box(
                Modifier
                    .offset(x = geometry.white * middle)
                    .width(2.dp)
                    .height(geometry.height)
                    .background(MaterialTheme.colorScheme.error)
                    .semantics { contentDescription = "Middle C boundary" },
            )
        }
    }
}

@Composable
private fun KeySurface(
    key: KeyView,
    geometry: KeyGeometry,
    onKey: ((Int) -> Unit)?,
    compact: Boolean,
    keySignature: KeySignature?,
) {
    val settings = LocalAppSettings.current
    val hand = key.hand?.let { if (it == Hand.LEFT) "left hand" else "right hand" }
    val spoken = displayNoteLabel(key.midi, settings.notation, keySignature = keySignature)
    Box(
        Modifier
            .offset(x = geometry.x)
            .width(geometry.width)
            .height(geometry.height)
            .background(keyFill(key, settings))
            .border(1.dp, Color.DarkGray)
            .then(if (onKey != null) Modifier.clickable { onKey(key.midi) } else Modifier)
            .semantics {
                selected = key.color != null
                contentDescription = "$spoken key" + (hand?.let { ", $it" } ?: "")
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        val label =
            when {
                !compact -> {
                    spoken
                }

                key.color == null -> {
                    ""
                }

                else -> {
                    displayNoteLabel(
                        key.midi,
                        settings.notation,
                        includeOctave = false,
                        keySignature = keySignature,
                    ).replace(" / ", "\n")
                }
            }
        if (label.isNotEmpty()) {
            Text(
                label,
                color = keyForeground(key, settings),
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun keyForeground(
    key: KeyView,
    settings: AppSettings,
): Color =
    when {
        key.color != null && !settings.octaveColors -> MaterialTheme.colorScheme.onPrimaryContainer
        key.black && key.color == null -> Color.White
        else -> Color.Black
    }

@Composable
private fun keyFill(
    key: KeyView,
    settings: AppSettings,
): Color =
    when {
        key.color != null && settings.octaveColors -> paletteColor(key.color)
        key.color != null -> MaterialTheme.colorScheme.primaryContainer
        key.black -> Color.Black
        else -> Color.White
    }

private const val RANGE_STEP_WHITE_KEYS = 7

@Composable
internal fun PianoRangeControls(
    piano: PianoEditorModel,
    showEnds: Boolean = true,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showEnds) {
            ActionButton("Lowest", "Show the lowest keys") {
                piano.jumpTo(Piano.range.lower)
            }
        }
        ActionButton("Lower", "Move the keyboard down") {
            piano.shift(-RANGE_STEP_WHITE_KEYS)
        }
        ActionButton("Higher", "Move the keyboard up") {
            piano.shift(RANGE_STEP_WHITE_KEYS)
        }
        if (showEnds) {
            ActionButton("Highest", "Show the highest keys") {
                piano.jumpTo(Piano.range.upper)
            }
        }
    }
}
