package ke.kotlinke.android254.core.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.Switch
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val CatalogCircleSize = 24.dp

/** One track in the catalog: its label, the spec it plays with, and whether it also animates colour and alpha. */
private class MotionCatalogRow(
    val label: String,
    val spec: FiniteAnimationSpec<Float>,
    val colourAndAlpha: Boolean,
)

/**
 * Every motion token on one screen. Each track moves a circle from point A to point B and back with its token.
 * Tap a track, or use Play all, to run it. Effects tracks also fade the circle's colour and alpha, so the lack of
 * bounce shows. The reduce-motion switch starts from the platform setting and swaps every spec for a snap.
 */
@Composable
fun MotionCatalog() {
    val platformReduceMotion = Android254Theme.reduceMotion
    var reduceMotion by rememberSaveable { mutableStateOf(platformReduceMotion) }
    val rows = motionCatalogRows(reduceMotion)
    val scope = rememberCoroutineScope()
    val player = remember { MotionCatalogPlayer(scope) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = Android254Theme.spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.stackGap),
    ) {
        item(key = "reduce-motion") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Reduce motion",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Switch(checked = reduceMotion, onCheckedChange = { reduceMotion = it })
            }
        }
        item(key = "play-all") {
            Button(text = "Play all", onClick = { rows.forEach(player::play) })
        }
        items(rows, key = { it.label }) { row ->
            MotionCatalogTrack(
                row = row,
                progress = player.progressOf(row.label),
                onPlay = { player.play(row) },
            )
        }
    }
}

/**
 * Owns every track's progress and running animation above the lazy list. Rows that scroll off screen are disposed,
 * but their progress and jobs live on here, so Play all still reaches them and a scrolled-off track keeps its place.
 */
private class MotionCatalogPlayer(
    private val scope: CoroutineScope,
) {
    private val progress = HashMap<String, Animatable<Float, AnimationVector1D>>()
    private val jobs = HashMap<String, Job>()

    fun progressOf(label: String): Animatable<Float, AnimationVector1D> = progress.getOrPut(label) { Animatable(0f) }

    fun play(row: MotionCatalogRow) {
        val animatable = progressOf(row.label)
        jobs[row.label]?.cancel()
        jobs[row.label] =
            scope.launch {
                animatable.animateTo(1f, row.spec)
                animatable.animateTo(0f, row.spec)
            }
    }
}

private fun motionCatalogRows(reduceMotion: Boolean): List<MotionCatalogRow> {
    val tokens = Android254MotionTokens
    return listOf(
        MotionCatalogRow("Spatial fast · 0.6 / 800", tokens.spatialSpec(MotionSpeed.Fast, reduceMotion), false),
        MotionCatalogRow("Spatial default · 0.8 / 380", tokens.spatialSpec(MotionSpeed.Default, reduceMotion), false),
        MotionCatalogRow("Spatial slow · 0.8 / 200", tokens.spatialSpec(MotionSpeed.Slow, reduceMotion), false),
        MotionCatalogRow(
            "Spatial bouncy · 0.6 / 400",
            tokens.spatialBouncySpec(reduceMotion),
            false,
        ),
        MotionCatalogRow("Effects fast · 1.0 / 3800", tokens.effectsSpec(MotionSpeed.Fast, reduceMotion), true),
        MotionCatalogRow("Effects default · 1.0 / 1600", tokens.effectsSpec(MotionSpeed.Default, reduceMotion), true),
        MotionCatalogRow("Effects slow · 1.0 / 800", tokens.effectsSpec(MotionSpeed.Slow, reduceMotion), true),
        MotionCatalogRow(
            "toastSpring() · 0.6 / 438.6",
            if (reduceMotion) {
                snap<Float>()
            } else {
                tokens.toastSpring<Float>()
            },
            false,
        ),
        MotionCatalogRow(
            "DURATION_SHORT_MILLIS · 150 ms",
            if (reduceMotion) {
                snap<Float>()
            } else {
                tween<Float>(durationMillis = Android254MotionTokens.DURATION_SHORT_MILLIS)
            },
            false,
        ),
        MotionCatalogRow(
            "DURATION_MEDIUM_MILLIS · 300 ms",
            if (reduceMotion) {
                snap<Float>()
            } else {
                tween<Float>(durationMillis = Android254MotionTokens.DURATION_MEDIUM_MILLIS)
            },
            false,
        ),
    )
}

@Composable
private fun MotionCatalogTrack(
    row: MotionCatalogRow,
    progress: Animatable<Float, AnimationVector1D>,
    onPlay: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val density = LocalDensity.current
    val circlePx = with(density) { CatalogCircleSize.roundToPx() }
    var trackWidthPx by remember { mutableIntStateOf(0) }

    val fraction = progress.value
    val track = Android254Theme.shapes.pill
    val colours = MaterialTheme.colorScheme
    val circleColour =
        if (row.colourAndAlpha) {
            lerp(colours.primary, colours.tertiary, fraction)
        } else {
            colours.primary
        }
    val circleAlpha =
        if (row.colourAndAlpha) {
            0.25f + 0.75f * fraction
        } else {
            1f
        }

    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4)) {
        Text(
            text = row.label,
            style = MaterialTheme.typography.labelLarge,
            color = colours.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(Android254Theme.sizes.touchMin)
                .onSizeChanged { trackWidthPx = it.width }
                .background(colours.surfaceVariant, track)
                .focusRing(focused, track)
                .clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    onClickLabel = "Play ${row.label}",
                    onClick = onPlay,
                ),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset(((trackWidthPx - circlePx) * fraction).roundToInt(), 0) }
                    .size(CatalogCircleSize)
                    .alpha(circleAlpha)
                    .background(circleColour, CircleShape),
            )
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun MotionCatalogPreview() {
    ComponentPreviewWrapper {
        MotionCatalog()
    }
}
