# Building the Koin + Navigation 3 helpers from scratch

This rebuilds what `core/navigation` has, in any project that uses Koin and Navigation 3. It's about 80 lines across three files. The versions it was written against are at the end.

The goal: each feature declares its screens and keys in its own Koin module, and the app shell collects them with `getAll`. Nothing central lists every screen.

Build it in this order. Each step only uses the ones before it.

## Step 1: key registrations, for saved state

Navigation 3 saves back stacks by serializing their keys, so it has to know every concrete `NavKey` class. Each feature describes its own keys with a registration.

```kotlin
class NavKeyRegistration(
    val register: PolymorphicModuleBuilder<NavKey>.() -> Unit,
)

fun savedStateConfigurationOf(registrations: List<NavKeyRegistration>): SavedStateConfiguration =
    SavedStateConfiguration {
        serializersModule =
            SerializersModule {
                polymorphic(NavKey::class) {
                    registrations.forEach { it.register(this) }
                }
            }
    }
```

- **Why a function instead of a list of classes.** `subclass(K::class, K.serializer())` needs the class and its serializer to agree on `K`. If the feature makes those calls itself, the compiler checks them where the keys are defined.
- **Why a class instead of a typealias.** Koin finds things by class. Every lambda has the same runtime class (`Function1`), so a bare function type would share a slot with every other lambda in the graph.

## Step 2: layout metadata from marker interfaces

Skip this step if every screen is full screen.

```kotlin
interface ListPaneKey : NavKey
interface DetailPaneKey : NavKey
interface MainPaneKey : NavKey
interface SupportingPaneKey : NavKey
interface SheetKey : NavKey

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal object SceneMetadata {
    val listPane = ListDetailSceneStrategy.listPane()
    val detailPane = ListDetailSceneStrategy.detailPane()
    val mainPane = SupportingPaneSceneStrategy.mainPane()
    val supportingPane = SupportingPaneSceneStrategy.supportingPane()
    val sheet = mapOf(SHEET_METADATA_KEY to true)
}

@PublishedApi
internal fun listPaneMetadataWith(placeholder: @Composable () -> Unit) =
    ListDetailSceneStrategy.listPane(detailPlaceholder = { placeholder() })

@PublishedApi
internal fun sceneMetadataOf(key: Any, listPaneMetadata: Map<String, Any>? = null): Map<String, Any> =
    when (key) {
        is ListPaneKey -> listPaneMetadata ?: SceneMetadata.listPane
        is DetailPaneKey -> SceneMetadata.detailPane
        is MainPaneKey -> SceneMetadata.mainPane
        is SupportingPaneKey -> SceneMetadata.supportingPane
        is SheetKey -> SceneMetadata.sheet
        else -> emptyMap()
    }
```

- **Why one shared map per role.** Material's metadata classes don't implement equality, so building new ones for every entry makes entries that should match look different.
- **Why `@PublishedApi internal`.** These helpers are called from the public inline `navigation<K>` in step 3, which gets copied into feature modules. `@PublishedApi` makes them callable from there while keeping them out of the public API.
- `SHEET_METADATA_KEY` belongs to your own bottom-sheet scene strategy. This repo's is `core/navigation/src/BottomSheetSceneStrategy.kt`.

## Step 3: entries, declared per feature

```kotlin
typealias EntryInstaller = EntryProviderScope<NavKey>.() -> Unit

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

fun Module.navKeys(name: String, registration: NavKeyRegistration) {
    single<NavKeyRegistration>(named("navKeys:$name")) { registration }
}
```

- **`EntryInstaller`** is a function that runs inside Navigation 3's `entryProvider { }` and adds one entry. Features create their installers ahead of time, so the shell never has to name their Routes.
- **`inline` with `reified K`** gives access to `K::class` and lets the lambdas take a typed `K`. The two lambda parameters are `noinline` because the installer stores them for later.
- **What `addEntryProvider` gets:**
  - the key class
  - a content key, which is the key itself, so `DetailKey("a")` and `DetailKey("b")` get separate saved state and ViewModels
  - per-key metadata
  - the Route
- **Names.** Every installer and every registration has the same type. Koin keeps one definition per type and name, so each one needs its own name: the key's full class name, or `"navKeys:" + feature`. Without a name, the last module loaded wins and nothing reports an error.
- **Safer option.** Wrap the installer in a class, the way `NavKeyRegistration` is wrapped: `class EntryInstaller(val install: EntryProviderScope<NavKey>.() -> Unit)`. Then `getAll<EntryInstaller>()` can't pick up an unrelated lambda binding. This repo still uses the typealias.

The `addEntryProvider` overload that takes per-key metadata as `(K) -> Map<String, Any>` is in Navigation 3 1.2.0. In 1.0.x, metadata is a fixed map per class, so `sceneMetadataOf` has to run once per class instead of once per key.

## Step 4: collect everything in the shell

```kotlin
fun Koin.navigationEntryProvider(): (NavKey) -> NavEntry<NavKey> =
    entryProvider { getAll<EntryInstaller>().forEach { it() } }

fun Koin.navigationSavedStateConfiguration(): SavedStateConfiguration =
    savedStateConfigurationOf(getAll<NavKeyRegistration>())

@Composable
fun AppNavigation() {
    val koin = getKoin()
    val entryProvider = remember(koin) { koin.navigationEntryProvider() }
    val configuration = remember(koin) { koin.navigationSavedStateConfiguration() }
    val backStack = rememberNavBackStack(configuration, HomeKey)
    NavDisplay(
        entries = rememberDecoratedNavEntries(
            backStack,
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider,
        ),
        onBack = { backStack.removeLastOrNull() },
    )
}
```

The `ViewModelStore` decorator is what scopes `koinViewModel()` to one entry. Leave it out and every Route shares the activity's ViewModels.

For one back stack per bottom tab, see `core/navigation/src/NavigationState.kt` and `RememberNavigationState.kt`.

## Step 5: tests

Copy the shape of `core/navigation/test/KoinNavigationTest.kt`:

- Two modules, each with one `navigation<K>`, give two installers, and the two entries have different content keys.
- Two modules, each with one `navKeys`, both round-trip a key through `navigationSavedStateConfiguration()`.
- Each marker key gets its marker's metadata, and a plain key gets none.

Also round-trip every real key through saved state, as `shared/test@android/navigation/AppKeysSavedStateTest.kt` does. That's the test that catches a missing `subclass` line.

## Versions this was written against (2026-12-16)

- Koin 4.2.2
- `org.jetbrains.androidx.navigation3` 1.2.0
- Material 3 adaptive navigation3 1.3.0
