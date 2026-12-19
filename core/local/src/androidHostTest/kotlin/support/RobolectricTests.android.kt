package ke.kotlinke.android254.core.local.support

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Runs each subclass under [RobolectricTestRunner] so Android context is available to tests. */
@RunWith(RobolectricTestRunner::class)
actual abstract class RobolectricTests actual constructor()
