package ke.kotlinke.android254.core.platform.qr

import android.util.Log
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.awaitCancellation
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException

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
    torchOn: Boolean,
    onReady: (hasTorch: Boolean) -> Unit,
    onError: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnScanned by rememberUpdatedState(onScanned)
    val currentTorchOn by rememberUpdatedState(torchOn)
    val currentOnReady by rememberUpdatedState(onReady)
    val currentOnError by rememberUpdatedState(onError)
    var camera by remember { mutableStateOf<Camera?>(null) }
    val deduplicator = remember { ScanDeduplicator() }
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }

    LaunchedEffect(lifecycleOwner) {
        try {
            val cameraProvider = ProcessCameraProvider.awaitInstance(context)
            val preview =
                Preview.Builder().build().also { preview ->
                    preview.setSurfaceProvider { request -> surfaceRequest = request }
                }
            val analysis =
                ImageAnalysis
                    .Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
            val scanner =
                BarcodeScanning.getClient(
                    BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build(),
                )
            val analysisExecutor = Executors.newSingleThreadExecutor()
            val mainExecutor = ContextCompat.getMainExecutor(context)
            val isDelivering = AtomicBoolean(false)
            var removeStateObserver: (() -> Unit)? = null
            try {
                analysis.setAnalyzer(analysisExecutor) { frame ->
                    if (isDelivering.compareAndSet(false, true)) {
                        mainExecutor.execute { camera?.let { currentOnReady(it.cameraInfo.hasFlashUnit()) } }
                    }
                    scanFrame(scanner, frame) { payload ->
                        if (deduplicator.accept(payload)) {
                            currentOnScanned(payload)
                        }
                    }
                }
                val bound = cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                camera = bound
                val stateObserver =
                    Observer<CameraState> { cameraState ->
                        if (cameraState.error != null) {
                            isDelivering.set(false)
                            currentOnError()
                        } else if (cameraState.type == CameraState.Type.OPEN && camera === bound && currentTorchOn) {
                            bound.cameraControl.enableTorch(true)
                        }
                    }
                bound.cameraInfo.cameraState.observe(lifecycleOwner, stateObserver)
                removeStateObserver = { bound.cameraInfo.cameraState.removeObserver(stateObserver) }
                awaitCancellation()
            } finally {
                removeStateObserver?.invoke()
                camera?.cameraControl?.enableTorch(false)
                camera = null
                cameraProvider.unbind(preview, analysis)
                scanner.close()
                analysisExecutor.shutdown()
                surfaceRequest = null
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (exception: Exception) {
            Log.w(LOG_TAG, "The camera couldn't start", exception)
            currentOnError()
        }
    }

    LaunchedEffect(camera, torchOn) {
        camera?.takeIf { it.cameraInfo.hasFlashUnit() }?.cameraControl?.enableTorch(torchOn)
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

private const val LOG_TAG = "QrScanner"
