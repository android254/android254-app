package ke.kotlinke.android254

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import ke.kotlinke.android254.di.initKoin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        initKoin()
        setContent {
            setSingletonImageLoaderFactory { context ->
                ImageLoader.Builder(context).components { add(KtorNetworkFetcherFactory()) }.build()
            }
            App()
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    AppPreview()
}
