package ke.kotlinke.android254.core.platform.image

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePainter
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import coil3.compose.LocalPlatformContext
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.crossfade
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Theme

/**
 * A remote image loaded by Coil from [url]. It shows a [Skeleton] while it loads, then the image, which fades in over
 * the short duration unless reduce motion is on. A null [url], or a failed load, shows a neutral `surfaceVariant`
 * plate. The plate has no glyph yet: the image glyph is pending a Figma icon, so none is added to `core/ui`.
 *
 * [contentDescription] is the accessible label for the image. Pass null for a decorative image.
 */
@Composable
fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    if (url == null) {
        RemoteImagePlate(modifier.labelledWith(contentDescription))
        return
    }
    val context = LocalPlatformContext.current
    val reduceMotion = Android254Theme.reduceMotion
    val request =
        remember(context, url, reduceMotion) {
            ImageRequest
                .Builder(context)
                .data(url)
                .apply {
                    if (reduceMotion) {
                        crossfade(false)
                    } else {
                        crossfade(Android254Theme.motion.DURATION_SHORT_MILLIS)
                    }
                }.build()
        }
    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        loading = { Skeleton(Modifier.fillMaxSize(), shape = RectangleShape) },
        error = { RemoteImagePlate(Modifier.fillMaxSize()) },
    )
}

/** The neutral plate shown when there is no image to draw. */
@Composable
private fun RemoteImagePlate(modifier: Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
}

/** Labels [modifier] for TalkBack when [label] is set, and leaves it alone otherwise. */
private fun Modifier.labelledWith(label: String?): Modifier =
    if (label == null) {
        this
    } else {
        semantics { contentDescription = label }
    }

/** The states that [RemoteImage] shows, for previews. */
enum class RemoteImageState { Loading, Loaded, Error, NoUrl }

class RemoteImagePreviewProvider : PreviewParameterProvider<RemoteImageState> {
    override val values: Sequence<RemoteImageState> = RemoteImageState.entries.asSequence()
}

private const val PREVIEW_URL = "https://example.invalid/photo.jpg"
private val PREVIEW_PHOTO_COLOUR = Color(0xFF8D6E63)

@OptIn(ExperimentalCoilApi::class)
@Android254ComponentPreviews
@Composable
private fun RemoteImagePreview(
    @PreviewParameter(RemoteImagePreviewProvider::class) state: RemoteImageState,
) {
    ComponentPreviewWrapper {
        CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandlerFor(state)) {
            val url: String? =
                if (state == RemoteImageState.NoUrl) {
                    null
                } else {
                    PREVIEW_URL
                }
            RemoteImage(
                url = url,
                contentDescription = "Preview photo",
                modifier = Modifier.fillMaxWidth().height(Android254Theme.spacing.space64),
            )
        }
    }
}

/**
 * Coil's preview handler for [state], so previews never reach the network. Loading has no painter, Loaded draws a flat
 * colour, and Error (and NoUrl, which never reaches Coil) fails with a preview exception.
 */
@OptIn(ExperimentalCoilApi::class)
private fun previewHandlerFor(state: RemoteImageState): AsyncImagePreviewHandler {
    if (state == RemoteImageState.Loaded) {
        return AsyncImagePreviewHandler { _ -> ColorImage(PREVIEW_PHOTO_COLOUR.toArgb()) }
    }
    return AsyncImagePreviewHandler { _, request ->
        if (state == RemoteImageState.Loading) {
            AsyncImagePainter.State.Loading(painter = null)
        } else {
            AsyncImagePainter.State.Error(
                painter = null,
                result = ErrorResult(null, request, IllegalStateException("Preview: the image failed to load")),
            )
        }
    }
}
