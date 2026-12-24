package ke.kotlinke.android254.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.savedstate.serialization.SavedStateConfiguration
import org.koin.core.Koin
import org.koin.core.module.Module
import org.koin.core.qualifier.named

/** Adds one key's entry to an [androidx.navigation3.runtime.EntryProviderScope] of [NavKey]. */
typealias EntryInstaller = androidx.navigation3.runtime.EntryProviderScope<NavKey>.() -> Unit

/**
 * Declares the entry for key type [K] in this module. Always use this function to register an
 * entry. Never declare a bare `single<EntryInstaller>`: Koin keeps only one binding per type and
 * qualifier, so an unqualified installer silently overrides another module's installer.
 *
 * The declaration is qualified by [K]'s class name, so entries for different keys in different
 * modules never override each other.
 *
 * The entry gets the scene metadata of the marker [K] implements (see [ListPaneKey]); a key with no
 * marker gets none.
 *
 * [detailPlaceholder] applies when [K] is a [ListPaneKey]: it fills the detail pane while the list is shown beside
 * no detail. It never shows at single-pane widths.
 */
inline fun <reified K : NavKey> Module.navigation(
    noinline detailPlaceholder: (@Composable () -> Unit)? = null,
    noinline content: @Composable (K) -> Unit,
) {
    val installer: EntryInstaller = {
        val placeholderMetadata = detailPlaceholder?.let(::listPaneMetadataWith)
        addEntryProvider(
            K::class,
            { key: K -> key },
            { key: K -> sceneMetadataOf(key, placeholderMetadata) },
            { key: K -> content(key) },
        )
    }
    single<EntryInstaller>(named(K::class.qualifiedName!!)) { installer }
}

/**
 * Contributes [registration]'s saved-state serializers. [name] keeps this module's registration
 * distinct from other modules' registrations in Koin.
 */
fun Module.navKeys(
    name: String,
    registration: NavKeyRegistration,
) {
    single<NavKeyRegistration>(named("navKeys:$name")) { registration }
}

/** An entry provider that installs every [navigation] declaration in this Koin graph. */
fun Koin.navigationEntryProvider(): (NavKey) -> NavEntry<NavKey> =
    entryProvider {
        getAll<EntryInstaller>().forEach { it() }
    }

/** The saved-state configuration combining every [navKeys] registration in this Koin graph. */
fun Koin.navigationSavedStateConfiguration(): SavedStateConfiguration = savedStateConfigurationOf(getAll<NavKeyRegistration>())
