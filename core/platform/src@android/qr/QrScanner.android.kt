package ke.kotlinke.android254.core.platform.qr

import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.awaitCancellation
import java.util.concurrent.Executors

/**
 * CameraX shows the back camera, and ML Kit's bundled barcode model (restricted to QR) reads each frame, so scanning
 * works offline. Each payload goes through a remembered [ScanDeduplicator] before [onScanned] is called.
 *
 * It isn't previewed: the camera can't render in a Compose preview, so there is no preview annotation.
 */
@Composable
actual fun QrScanner(
    onScanned: (String) -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnScanned by rememberUpdatedState(onScanned)
    val deduplicator = remember { ScanDeduplicator() }
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }

    LaunchedEffect(lifecycleOwner) {
        val cameraProvider = ProcessCameraProvider.awaitInstance(context)
        val preview =
            Preview.Builder().build().also { preview ->
                preview.setSurfaceProvider { request -> surfaceRequest = request }
            }
        val scanner =
            BarcodeScanning.getClient(
                BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build(),
            )
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val analysis =
            ImageAnalysis
                .Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { analysis ->
                    analysis.setAnalyzer(analysisExecutor) { frame ->
                        scanFrame(scanner, frame) { payload ->
                            if (deduplicator.accept(payload)) {
                                currentOnScanned(payload)
                            }
                        }
                    }
                }
        try {
            cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
            awaitCancellation()
        } finally {
            cameraProvider.unbind(preview, analysis)
            scanner.close()
            analysisExecutor.shutdown()
            surfaceRequest = null
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        surfaceRequest?.let { request ->
            CameraXViewfinder(surfaceRequest = request, modifier = Modifier.fillMaxSize())
        }
    }
}

/** Sends one camera frame to [scanner] and closes it once ML Kit has finished with it. */
@OptIn(ExperimentalGetImage::class)
private fun scanFrame(
    scanner: BarcodeScanner,
    frame: ImageProxy,
    onPayload: (String) -> Unit,
) {
    val image = frame.image
    if (image == null) {
        frame.close()
        return
    }
    val input = InputImage.fromMediaImage(image, frame.imageInfo.rotationDegrees)
    scanner
        .process(input)
        .addOnSuccessListener { barcodes -> barcodes.forEach { barcode -> barcode.rawValue?.let(onPayload) } }
        .addOnCompleteListener { frame.close() }
}
