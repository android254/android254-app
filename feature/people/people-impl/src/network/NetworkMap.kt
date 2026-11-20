package ke.kotlinke.android254.feature.people.impl.network

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.domain.community.NetworkLink
import ke.kotlinke.android254.core.domain.community.NetworkMember
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private const val MAX_WEIGHT_STEPS = 5f
private val NODE_WIDTH = 64.dp
private const val REVEAL_FROM_SCALE = 0.6f
private const val NODE_STAGGER_MILLIS = 60L

/** The reveal's progress, 0 to 1, for each part of the map. */
private class MapReveal(
    val centre: Animatable<Float, *>,
    val nodes: List<Animatable<Float, *>>,
    val links: Animatable<Float, *>,
    val legend: Animatable<Float, *>,
)

/**
 * Plays the map's reveal when it enters composition: the centre, then each connection one by one, then the links, then
 * the legend. Springs come from the motion tokens, and the stagger delays are zero under reduce motion.
 */
@Composable
private fun rememberMapReveal(nodeCount: Int): MapReveal {
    val reduceMotion = Android254Theme.reduceMotion
    val tokens = Android254Theme.motion
    val spatial: FiniteAnimationSpec<Float> = tokens.spatial()
    val effects: FiniteAnimationSpec<Float> = tokens.effects()
    val reveal = remember(nodeCount) { MapReveal(Animatable(0f), List(nodeCount) { Animatable(0f) }, Animatable(0f), Animatable(0f)) }
    LaunchedEffect(reveal, reduceMotion) {
        val step =
            if (reduceMotion) {
                0L
            } else {
                NODE_STAGGER_MILLIS
            }
        launch { reveal.centre.animateTo(1f, spatial) }
        delay(step)
        reveal.nodes.forEach { node ->
            launch { node.animateTo(1f, spatial) }
            delay(step)
        }
        launch { reveal.links.animateTo(1f, effects) }
        delay(step)
        reveal.legend.animateTo(1f, effects)
    }
    return reveal
}

/**
 * The network map: the viewer ("You", with the brand gradient ring) at the centre and the [map]'s connections around
 * it. A spoke's stroke grows with shared topics, and a dashed line joins connections who know each other. The legend
 * sits below. TalkBack reads one summary, "Network map: <n> connections", and nothing inside.
 */
@Composable
internal fun NetworkMap(
    map: NetworkMapModel,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(Android254Strings.PeopleNetworkMapDescription, map.layout.nodes.size)
    val reveal = rememberMapReveal(map.layout.nodes.size)
    Column(
        modifier.semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12),
    ) {
        NetworkMapCanvas(map, reveal)
        NetworkMapLegend(Modifier.graphicsLayer { alpha = reveal.legend.value })
    }
}

@Composable
private fun NetworkMapCanvas(
    map: NetworkMapModel,
    reveal: MapReveal,
) {
    val sizes = Android254Theme.sizes
    val spokeColor = MaterialTheme.colorScheme.outline
    val linkColor = MaterialTheme.colorScheme.outline
    val layout = map.layout
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f).clearAndSetSemantics { }) {
        val w = maxWidth
        val h = maxHeight
        Canvas(Modifier.fillMaxSize()) {
            fun at(point: MapPoint) = Offset(point.x * size.width, point.y * size.height)
            val dash = sizes.networkLinkDash.toPx()
            val byId = layout.nodes.associateBy { it.member.member.id }
            val linkAlpha = reveal.links.value
            layout.links.forEach { link ->
                val a = byId[link.a]
                val b = byId[link.b]
                if (a != null && b != null) {
                    drawLine(
                        color = linkColor,
                        alpha = linkAlpha,
                        start = at(a.point),
                        end = at(b.point),
                        strokeWidth = sizes.networkLinkStroke.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
                    )
                }
            }
            layout.nodes.forEachIndexed { index, node ->
                val fraction = (node.weight - 1) / MAX_WEIGHT_STEPS
                val stroke = sizes.networkSpokeMin.toPx() + (sizes.networkSpokeMax - sizes.networkSpokeMin).toPx() * fraction
                drawLine(
                    color = spokeColor,
                    alpha = reveal.nodes[index].value,
                    start = at(layout.centre),
                    end = at(node.point),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }
        layout.nodes.forEachIndexed { index, node ->
            val id = node.member.member.id
            MapPerson(
                name = map.firstNames[id].orEmpty(),
                url = map.avatarUrls[id],
                modifier =
                    Modifier
                        .keepInside(w * node.point.x - NODE_WIDTH / 2, h * node.point.y - sizes.avatarSm / 2, h)
                        .graphicsLayer {
                            val progress = reveal.nodes[index].value
                            alpha = progress
                            scaleX = REVEAL_FROM_SCALE + (1f - REVEAL_FROM_SCALE) * progress
                            scaleY = scaleX
                        },
            )
        }
        val ring = Android254Theme.sizes.networkCentreRing
        Column(
            Modifier
                .graphicsLayer {
                    alpha = reveal.centre.value
                    scaleX = REVEAL_FROM_SCALE + (1f - REVEAL_FROM_SCALE) * reveal.centre.value
                    scaleY = scaleX
                }.width(NODE_WIDTH)
                .keepInside(w * layout.centre.x - NODE_WIDTH / 2, h * layout.centre.y - sizes.avatarLg / 2 - ring, h),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.border(ring, Android254Theme.brand.kotlinGradient, CircleShape).padding(ring),
            ) {
                Avatar(name = stringResource(Android254Strings.PeopleNetworkYou), size = AvatarSize.LG, model = map.viewerAvatarUrl)
            }
            Spacer(Modifier.height(Android254Theme.spacing.space4))
            MapLabel(stringResource(Android254Strings.PeopleNetworkYou))
        }
    }
}

/** Places the node at [x], [y] but slides it up if its label would fall below the map's [mapHeight]. */
private fun Modifier.keepInside(
    x: Dp,
    y: Dp,
    mapHeight: Dp,
): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val top = y.roundToPx().coerceAtMost(mapHeight.roundToPx() - placeable.height)
        layout(placeable.width, placeable.height) { placeable.place(x.roundToPx(), top) }
    }

@Composable
private fun MapPerson(
    name: String,
    url: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier.width(NODE_WIDTH), horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(name = name, size = AvatarSize.SM, model = url)
        Spacer(Modifier.height(Android254Theme.spacing.space4))
        MapLabel(name)
    }
}

@Composable
private fun MapLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun NetworkMapLegend(modifier: Modifier = Modifier) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.space16), verticalAlignment = Alignment.CenterVertically) {
            LegendItem(sizes.networkSpokeMin.value, dashed = false, text = stringResource(Android254Strings.PeopleNetworkTopicsOne))
            LegendItem(
                sizes.networkSpokeMax.value,
                dashed = false,
                text = stringResource(Android254Strings.PeopleNetworkTopicsMany, 6),
            )
        }
        LegendItem(sizes.networkLinkStroke.value, dashed = true, text = stringResource(Android254Strings.PeopleNetworkKnowEachOther))
    }
}

@Composable
private fun LegendItem(
    strokeDp: Float,
    dashed: Boolean,
    text: String,
) {
    val sizes = Android254Theme.sizes
    val colour = MaterialTheme.colorScheme.outline
    Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(sizes.networkLegendLine, sizes.networkSpokeMax)) {
            val dash = sizes.networkLinkDash.toPx()
            val pathEffect =
                if (dashed) {
                    PathEffect.dashPathEffect(floatArrayOf(dash, dash))
                } else {
                    null
                }
            drawLine(
                color = colour,
                start = Offset(0f, size.height / 2),
                end = Offset(size.width, size.height / 2),
                strokeWidth = strokeDp.dp.toPx(),
                pathEffect = pathEffect,
            )
        }
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val previewNames = listOf("Amani", "Wanjiku", "Faith", "Brian", "Mercy", "Njeri", "Otieno", "Zawadi")

internal fun previewMap(
    count: Int,
    links: List<Pair<Int, Int>>,
): NetworkMapModel {
    val ids = previewNames.take(count).map { MemberId(it.lowercase()) }
    val members =
        ids.mapIndexed { index, id ->
            NetworkMember(
                member = MemberSummary(id = id, displayName = previewNames[index], githubHandle = previewNames[index], avatarUrl = null, tags = emptyList()),
                sharedTopics = (6 - index).coerceAtLeast(1),
            )
        }
    val layout = layoutNetworkMap(members, links.map { NetworkLink(ids[it.first], ids[it.second]) })
    return NetworkMapModel(layout, ids.zip(previewNames).toMap(), ids.associateWith { null })
}

@Android254ComponentPreviews
@Composable
private fun NetworkMapPreview() {
    ComponentPreviewWrapper {
        NetworkMap(previewMap(6, listOf(0 to 5, 2 to 5)))
    }
}
