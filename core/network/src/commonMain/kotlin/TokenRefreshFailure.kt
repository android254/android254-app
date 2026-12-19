package ke.kotlinke.android254.core.network

import ke.kotlinke.android254.core.network.result.NetworkError

// Thrown from a transient refresh failure; safeRequest turns it into the original call's error.
internal class TokenRefreshFailure(
    val error: NetworkError,
) : Exception()
