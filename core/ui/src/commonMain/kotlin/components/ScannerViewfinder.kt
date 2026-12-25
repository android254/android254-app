package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Theme

private val viewfinderSquare = 248.dp
private val viewfinderBracketArm = 36.dp
private val viewfinderBracketStroke = 4.dp

@Composable
fun ScannerViewfinder(
    hint: String,
    modifier: Modifier = Modifier,
    camera: @Composable () -> Unit,
) {
    val spacing = Android254Theme.spacing
    val extendedColors = Android254Theme.extendedColors
    Box(modifier.background(extendedColors.cameraSurface)) {
        Box(Modifier.fillMaxSize()) {
            camera()
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = spacing.space24),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.space24, Alignment.CenterVertically),
        ) {
            Box(
                Modifier
                    .size(viewfinderSquare)
                    .drawBehind {
                        drawViewfinderBrackets(extendedColors.onCameraSurface)
                    },
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyLarge,
                color = extendedColors.onCameraSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun DrawScope.drawViewfinderBrackets(color: Color) {
    val stroke = viewfinderBracketStroke.toPx()
    val inset = 0f
    val end = size.width - inset
    val bottom = size.height - inset
    val arm = viewfinderBracketArm.toPx()
    val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val path =
        Path().apply {
            moveTo(inset, arm)
            lineTo(inset, inset)
            lineTo(arm, inset)
            moveTo(size.width - arm, inset)
            lineTo(end, inset)
            lineTo(end, arm)
            moveTo(end, size.height - arm)
            lineTo(end, bottom)
            lineTo(size.width - arm, bottom)
            moveTo(arm, bottom)
            lineTo(inset, bottom)
            lineTo(inset, size.height - arm)
        }
    drawPath(path, color, style = style)
}

@Android254ComponentPreviews
@Composable
private fun ScannerViewfinderEmptyCameraPreview() {
    ComponentPreviewWrapper {
        ScannerViewfinder(
            hint = "Point your camera at a member’s code",
            modifier = Modifier.fillMaxWidth().height(532.dp),
            camera = {},
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun ScannerViewfinderPlaceholderCameraPreview() {
    ComponentPreviewWrapper {
        ScannerViewfinder(
            hint = "Point your camera at a member’s code",
            modifier = Modifier.fillMaxWidth().height(532.dp),
            camera = {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
            },
        )
    }
}
