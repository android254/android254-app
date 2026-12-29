package ke.kotlinke.android254.core.platform.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import ke.kotlinke.android254.core.domain.result.getOrNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SquarePhotoTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun aWidePictureBecomesASmallSquare() {
        val file = File(context.cacheDir, "wide.png")
        val wide = Bitmap.createBitmap(1600, 900, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
        file.outputStream().use { wide.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val jpeg = assertNotNull(squarePhoto(context.contentResolver, Uri.fromFile(file)).getOrNull())
        val square = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)

        assertEquals(PHOTO_PIXELS to PHOTO_PIXELS, square.width to square.height)
        assertTrue(jpeg.size < 1_000_000)
    }

    @Test
    fun aSidewaysPictureIsTurnedUpright() {
        val file = File(context.cacheDir, "sideways.jpg")
        val sideways = Bitmap.createBitmap(1200, 1200, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        Canvas(sideways).drawRect(0f, 0f, 600f, 1200f, Paint().apply { color = Color.RED })
        file.outputStream().use { sideways.compress(Bitmap.CompressFormat.JPEG, 100, it) }
        ExifInterface(file.path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }

        val jpeg = assertNotNull(squarePhoto(context.contentResolver, Uri.fromFile(file)).getOrNull())
        val upright = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)

        assertTrue(Color.red(upright.getPixel(PHOTO_PIXELS / 2, PHOTO_PIXELS / 4)) > 200)
        assertTrue(Color.blue(upright.getPixel(PHOTO_PIXELS / 2, PHOTO_PIXELS * 3 / 4)) > 200)
    }

    @Test
    fun aFileThatIsntAPictureCantBeOpened() {
        val file = File(context.cacheDir, "notes.txt").apply { writeText("not a picture") }

        assertNull(squarePhoto(context.contentResolver, Uri.fromFile(file)).getOrNull())
    }
}
