package ke.kotlinke.android254.core.platform.push

/**
 * The Firebase project values the FCM token source needs, copied from the Firebase console's app settings. Nothing supplies
 * one yet, so push stays off until a caller passes one to `platformModule`.
 */
data class FirebaseConfig(
    val applicationId: String,
    val apiKey: String,
    val projectId: String,
    val senderId: String,
)
