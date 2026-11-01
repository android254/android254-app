package ke.kotlinke.android254.core.network

import kotlinx.serialization.json.Json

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
    }
