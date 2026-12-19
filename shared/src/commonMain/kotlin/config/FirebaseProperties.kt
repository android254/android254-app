package ke.kotlinke.android254.config

import ke.kotlinke.android254.core.platform.push.FirebaseConfig

internal object FirebaseProperties {
    const val FILE_NAME = "firebase.properties"
    private const val APPLICATION_ID_KEY = "firebase.applicationId"
    private const val API_KEY_KEY = "firebase.apiKey"
    private const val PROJECT_ID_KEY = "firebase.projectId"
    private const val SENDER_ID_KEY = "firebase.senderId"

    fun parse(text: String?): FirebaseConfig? {
        val values = parseProperties(text)
        return FirebaseConfig(
            applicationId = values[APPLICATION_ID_KEY] ?: return null,
            apiKey = values[API_KEY_KEY] ?: return null,
            projectId = values[PROJECT_ID_KEY] ?: return null,
            senderId = values[SENDER_ID_KEY] ?: return null,
        )
    }
}
