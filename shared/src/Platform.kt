package ke.kotlinke.android254

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
