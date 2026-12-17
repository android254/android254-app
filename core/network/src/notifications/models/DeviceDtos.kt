package ke.kotlinke.android254.core.network.notifications.models

import kotlinx.serialization.Serializable

@Serializable
data class DeviceDto(
    val id: String,
)

@Serializable
internal data class RegisterDeviceRequestDto(
    val token: String,
    val platform: DevicePlatformDto,
)

@Serializable
internal enum class DevicePlatformDto {
    ANDROID,
    IOS,
}
