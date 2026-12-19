package ke.kotlinke.android254.core.platform.push

fun interface FirebaseConfigSource {
    fun load(): FirebaseConfig?
}
