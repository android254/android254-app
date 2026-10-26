package ke.kotlinke.android254.core.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.modules.PolymorphicModuleBuilder
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/** One module's contribution to the saved-state serializers for [NavKey]. */
class NavKeyRegistration(
    val register: PolymorphicModuleBuilder<NavKey>.() -> Unit,
)

/** Combines every [registration] under one `polymorphic(NavKey::class)` block. */
fun savedStateConfigurationOf(registrations: List<NavKeyRegistration>): SavedStateConfiguration =
    SavedStateConfiguration {
        serializersModule =
            SerializersModule {
                polymorphic(NavKey::class) {
                    registrations.forEach { it.register(this) }
                }
            }
    }
