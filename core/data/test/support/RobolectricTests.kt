package ke.kotlinke.android254.core.data.support

/**
 * Base class for tests that need an Android context. On Android it runs the test under Robolectric; on iOS it is empty.
 */
expect abstract class RobolectricTests()
