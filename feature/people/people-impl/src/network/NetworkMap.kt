package ke.kotlinke.android254.feature.people.impl.network

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import org.jetbrains.compose.resources.stringResource

private const val MAX_WEIGHT_STEPS = 5f
private val NODE_WIDTH = 64.dp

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
    Column(
        modifier.semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12),
    ) {
        NetworkMapCanvas(map)
        NetworkMapLegend()
    }
}

@Composable
private fun NetworkMapCanvas(map: NetworkMapModel) {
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
            layout.links.forEach { link ->
                val a = byId[link.a]
                val b = byId[link.b]
                if (a != null && b != null) {
                    drawLine(
                        color = linkColor,
                        start = at(a.point),
                        end = at(b.point),
                        strokeWidth = sizes.networkLinkStroke.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
                    )
                }
            }
            layout.nodes.forEach { node ->
                val fraction = (node.weight - 1) / MAX_WEIGHT_STEPS
                val stroke = sizes.networkSpokeMin.toPx() + (sizes.networkSpokeMax - sizes.networkSpokeMin).toPx() * fraction
                drawLine(
                    color = spokeColor,
                    start = at(layout.centre),
                    end = at(node.point),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }
        layout.nodes.forEach { node ->
            val id = node.member.member.id
            MapPerson(
                name = map.firstNames[id].orEmpty(),
                url = map.avatarUrls[id],
                modifier = Modifier.offset(w * node.point.x - NODE_WIDTH / 2, h * node.point.y - sizes.avatarSm / 2),
            )
        }
        val ring = Android254Theme.sizes.networkCentreRing
        Column(
            Modifier.width(NODE_WIDTH).offset(w * layout.centre.x - NODE_WIDTH / 2, h * layout.centre.y - sizes.avatarLg / 2 - ring),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.border(ring, Android254Theme.brand.kotlinGradient, CircleShape).padding(ring),
            ) {
                Avatar(name = stringResource(Android254Strings.PeopleNetworkYou), size = AvatarSize.LG)
            }
            MapLabel(stringResource(Android254Strings.PeopleNetworkYou))
        }
    }
}

@Composable
private fun MapPerson(
    name: String,
    url: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier.width(NODE_WIDTH), horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(name = name, size = AvatarSize.SM, model = url)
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
        modifier = Modifier.padding(top = Android254Theme.spacing.space2),
    )
}

@Composable
private fun NetworkMapLegend() {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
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
