package ke.kotlinke.android254.core.network

import ke.kotlinke.android254.core.network.community.ConnectionStateDto
import ke.kotlinke.android254.core.network.notifications.NotificationTargetDto
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule

/**
 * The one `Json` instance every DTO in this module is decoded with. It follows the contract's conventions:
 * unknown fields are ignored, sealed types use a `type` discriminator, and a missing or `null` optional field
 * decodes to `null`.
 *
 * Instants are `kotlin.time.Instant` and dates are `kotlinx.datetime.LocalDate`, both ISO-8601 by their own serializers.
 */
internal val NetworkJson: Json =
    Json {
        ignoreUnknownKeys = true
        classDiscriminator = "type"
        explicitNulls = false
        serializersModule =
            SerializersModule {
                polymorphicDefaultDeserializer(NotificationTargetDto::class) { NotificationTargetDto.None.serializer() }
                polymorphicDefaultDeserializer(ConnectionStateDto::class) { ConnectionStateDto.NotConnected.serializer() }
            }
    }
