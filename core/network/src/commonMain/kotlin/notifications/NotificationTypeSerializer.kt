package ke.kotlinke.android254.core.network.notifications

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

internal object NotificationTypeSerializer : KSerializer<NotificationType> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("ke.kotlinke.android254.NotificationType", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: NotificationType,
    ) = encoder.encodeString(value.name)

    override fun deserialize(decoder: Decoder): NotificationType {
        val name = decoder.decodeString()
        return NotificationType.entries.find { it.name == name } ?: NotificationType.GENERAL
    }
}
