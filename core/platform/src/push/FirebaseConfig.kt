package ke.kotlinke.android254.core.platform.push

/**
 * The Firebase project values the FCM token source needs, copied from the Firebase console's app settings. The app supplies
 * one through [FirebaseConfigSource], and push stays off without it.
 */
data class FirebaseConfig(
    val applicationId: String,
    val apiKey: String,
    val projectId: String,
    val senderId: String,
)
