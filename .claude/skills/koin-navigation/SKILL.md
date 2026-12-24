---
name: koin-navigation
description: How screens, Navigation 3 keys and Koin fit together in this repo, and how to add to them. Use when adding or changing a screen, a NavKey, a navigation<K> entry, a NavKeyRegistration, a Community tab, or anything in core/navigation's KoinNavigation.kt, NavKeyRegistration.kt or SceneKeys.kt. Also use when someone asks whether to switch to Koin's own koin-compose-navigation3, or wants to build this setup in another project.
---

# Koin and Navigation 3

Read this from the top: it starts with one screen and builds up to how Koin wires every feature in. Profile is the example throughout (`feature/profile`).

- To rebuild these helpers in another project, read `references/build-from-scratch.md`.
- To weigh Koin's own `koin-compose-navigation3` instead, read `references/koin-library.md`. It records why we don't use it yet, with versions and dates.

## 1. Content

`ProfileContent` (`feature/profile/profile-impl/src/profile/ProfileContent.kt`) draws the screen from a state object.

- It takes `state` and callbacks: either one `onEvent: (ProfileEvent) -> Unit` or one lambda per action.
- It has no ViewModel, no Koin and no navigator.
- Previews render it with sample state and empty lambdas.

## 2. ViewModel

`ProfileViewModel` extends `Android254ViewModel<ProfileUiState, ProfileEvent, ProfileEffect>` (`core/ui/src/mvi/`).

- State, the sealed `Event` interface and the sealed `Effect` interface all live in `viewmodel/ProfileUiState.kt`.
- It never holds a navigator. To change screens it sends an effect, for example `ProfileEffect.Navigate(EditProfileKey)`.

## 3. Route

`ProfileRoute` connects the ViewModel to the Content.

- It gets the ViewModel as a local: `val viewModel: ProfileViewModel = koinViewModel()`. Never as a parameter.
- It collects `state` and passes it to the Content.
- It handles every effect: `LocalNavigator.current.push(key)`, toasts, opening URLs.
- A Route doesn't need a key. `EditTopicsRoute` is a sheet that `ProfileRoute` shows when `state.editingTopics` is true.

Folder layout (see `.claude/rules/code-structure.md`):

```
profile/
├── ProfileRoute.kt
├── ProfileContent.kt
└── viewmodel/
    ├── ProfileUiState.kt
    └── ProfileViewModel.kt
```

## 4. Key

A key is a small serializable value meaning "show this screen, with these arguments". A feature owns several related keys. Profile owns four, in `feature/profile/profile-api/src/ProfileKeys.kt`:

```kotlin
@Serializable data object ProfileKey : NavKey
@Serializable data object EditProfileKey : NavKey
@Serializable data object MentorshipsKey : NavKey
@Serializable data object SettingsKey : NavKey

val profileKeyRegistration =
    NavKeyRegistration {
        subclass(ProfileKey::class, ProfileKey.serializer())
        subclass(EditProfileKey::class, EditProfileKey.serializer())
        subclass(MentorshipsKey::class, MentorshipsKey.serializer())
        subclass(SettingsKey::class, SettingsKey.serializer())
    }
```

Every key must:

- **Implement `NavKey`.** Back stacks only hold `NavKey`s.
- **Be `@Serializable`.** Stacks are saved and restored after process death.
- **Be listed in its feature's `NavKeyRegistration`.** A missing `subclass` line still compiles, then crashes when the app saves state with that key on a stack.
- **Hold plain values only.** Use a `String` ID, not a domain object. Use a `data object` when there are no arguments and a `data class` when there are.
- **Live in the feature's `:api` module.** Routes and ViewModels live in `:impl`, so any feature can push the key without depending on the UI.

A key can also implement one layout marker from `core/navigation/src/SceneKeys.kt`. With no marker, it's a full screen.

| Marker | Layout |
|---|---|
| `ListPaneKey` | left pane of a list-detail layout |
| `DetailPaneKey` | right pane; a tab keeps only one open |
| `MainPaneKey` + `SupportingPaneKey` | main content with a narrow side pane |
| `SheetKey` | bottom sheet |

## 5. Navigation 3

- "Destination" in this repo means a bottom tab: `TopLevelDestination` (Home, Events, Community, Profile).
- `NavigationState` keeps one back stack per tab, each starting at its root in `appRootKeys` (`shared/src/navigation/AppKeys.kt`). Home's stack is always drawn underneath the current tab's.
- For each visible key, `NavDisplay` in `shared/src/navigation/AppNavigation.kt` asks the entry provider for a `NavEntry`: the Route to run, plus layout metadata.
- Each entry gets its own saved state and its own `ViewModelStore`. So `koinViewModel()` in a Route returns a ViewModel that lives exactly as long as that key is on the stack.
- `AppNavigator` (`core/navigation/src/Navigator.kt`) is the only thing that edits the stacks:
  - `push` adds a key. A detail key first replaces any open detail.
  - `selectTab` switches tabs. Selecting the current tab pops it to its root.
  - `goBack` pops, or goes to Home from another tab's root.
  - `open` applies a deep link.
- Routes get the navigator from `LocalNavigator`. It isn't in Koin, because it wraps state that `AppNavigation` creates while composing.

## 6. Koin

Each feature declares its part of navigation in its own Koin module. The shell only includes that module, and never names a feature's keys or Routes.

```kotlin
val profileModule =
    module {
        navigation<ProfileKey> { ProfileRoute() }
        navigation<EditProfileKey> { EditProfileRoute() }
        navigation<MentorshipsKey> { ComingSoonRoute(…) }
        navigation<SettingsKey> { ComingSoonRoute(…) }
        viewModelOf(::ProfileViewModel)
        viewModelOf(::EditProfileViewModel)
        navKeys("profile", profileKeyRegistration)
    }
```

- **`navigation<K> { Route() }`** means "key K is drawn by this Route". It stores an `EntryInstaller` named after K's full class name. A list-pane key can pass `detailPlaceholder = { … }` for the empty right pane.
- **`viewModelOf(::X)`** lets `koinViewModel()` in the Route build the ViewModel.
- **`navKeys(name, registration)`** stores the feature's `NavKeyRegistration` under `"navKeys:$name"`. Use the feature's name, and make it unique.
- **`AppNavigation`** reads them all back with `getAll`:
  - `koin.navigationEntryProvider()` runs every installer inside one `entryProvider { }`.
  - `koin.navigationSavedStateConfiguration()` merges every registration into one `polymorphic(NavKey::class)` block. That configuration goes to `rememberNavigationState(appRootKeys, configuration)`.

How `profileKeyRegistration` gets used:

1. `ProfileKeys.kt` defines it.
2. `ProfileModule.kt` stores it in Koin with `navKeys("profile", …)`.
3. `appModule` includes `profileModule`.
4. `AppNavigation` calls `navigationSavedStateConfiguration()`. This is when its `subclass` calls actually run.
5. `rememberNavigationState` uses the resulting configuration to save and restore every tab's stack.

## Recipes

### Add a screen to an existing feature

1. Write `XContent`, then `viewmodel/XUiState.kt` and `XViewModel`, then `XRoute`.
2. Add `XKey` to the feature's `:api` keys file. Add its `subclass(...)` line to the feature's `NavKeyRegistration`.
3. In the feature's module, add `navigation<XKey> { XRoute(…) }` and `viewModelOf(::XViewModel)`.
4. Add the key to `screenName()` in `shared/src/navigation/AppKeys.kt`. Otherwise analytics reports it as "Unknown".
5. Push it from a ViewModel effect, handled in a Route with `navigator.push(XKey)`.

### Add a new feature

1. Create `feature/x/x-api`, depending only on `core/navigation`, for the keys and their registration.
2. Create `feature/x/x-impl` for the screens and `xModule`. Call `navKeys("x", xKeyRegistration)` in `xModule`.
3. Add `includes(xModule)` to `appModule` in `shared/src/di/AppModule.kt`.

### Add a Community tab

Community is one key, `CommunityRoot` (a `ListPaneKey`). Its tabs are not keys.

1. Implement `CommunityTab` from `community-api`: `order`, `label()`, `Content()` and `DetailPlaceholder()`.
2. Add an order constant to `CommunityTabOrder`. Leave gaps between values (Jobs 10, People 20).
3. Bind it in your feature's module: `singleOf(::XCommunityTab) { bind<CommunityTab>() }`.
4. Detail screens opened from the tab use keys that implement `DetailPaneKey`, declared with `navigation<K>`.

#### How the Community pieces fit

`CommunityRoute` (the list pane) and `CommunityDetailPlaceholder` (the empty right pane) both read the tabs with `getAll<CommunityTab>()`. They're separate entries with no shared ViewModel, so the selected index lives in `CommunitySelection`, a Koin `single`. It survives rotation because it lives with the process, and `CommunityRoute` also saves the index for process death.

```kotlin
// community-impl/src/CommunitySelection.kt
internal class CommunitySelection {
    var index: Int by mutableIntStateOf(0)
        private set

    fun select(index: Int) {
        this.index = index
    }

    var requestedOrder: Int? by mutableStateOf(null)
        private set

    fun request(order: Int) {
        requestedOrder = order
    }

    fun clearRequest() {
        requestedOrder = null
    }

    fun indexIn(count: Int): Int = index.coerceIn(0, (count - 1).coerceAtLeast(0))
}
```

Other features open a tab by its order number through `OpenCommunityTab`. The interface and `CommunityTabOrder` live in `community-api`; the implementation lives in `community-impl`.

```kotlin
// community-api
fun interface OpenCommunityTab {
    operator fun invoke(order: Int)
}

object CommunityTabOrder {
    const val JOBS = 10
    const val PEOPLE = 20
}

// community-impl
internal class OpenCommunityTabImpl(
    private val selection: CommunitySelection,
) : OpenCommunityTab {
    override fun invoke(order: Int) {
        selection.request(order)
    }
}

val communityModule =
    module {
        singleOf(::CommunitySelection)
        singleOf(::OpenCommunityTabImpl) { bind<OpenCommunityTab>() }
    }
```

Opening the Jobs tab from Home takes three steps. Neither side calls the other directly:

1. `HomeViewModel` calls `openCommunityTab(CommunityTabOrder.JOBS)`, then sends `HomeEffect.OpenTab(TopLevelDestination.Community)`.
2. `HomeRoute` handles the effect with `navigator.selectTab(effect.tab)`.
3. `CommunityRoute` sees `selection.requestedOrder` in a `LaunchedEffect`, finds the tab with `tabIndexForOrder`, selects it and calls `clearRequest()`.

Switching tabs doesn't close an open detail. `CommunityRoute` only changes the index, and nothing pops the stack.

## Mistakes and what they do

| Mistake | Result |
|---|---|
| A key with no `subclass` line | Compiles. Crashes when the app saves state with that key on a stack. |
| A bare `single<EntryInstaller>` | It has no name, so another one replaces it, and a key loses its screen. Always use `navigation<K>`. |
| `navigation<SameKey>` in two modules | Both get the same name, so with Koin's default override setting the module loaded last wins. Nav 3's own duplicate check never sees both. |
| Two modules using the same `navKeys` name | The last one wins, and the other module's keys can't be saved. |
| A function-type binding such as `single<(String) -> Unit>` | `EntryInstaller` is a bare function type, so `getAll<EntryInstaller>()` may pick this binding up and crash when it runs it. Wrap such values in a class. |
| Passing the navigator to a ViewModel | Not allowed. Send an effect and let the Route navigate. |

## Tests

- `core/navigation/test/KoinNavigationTest.kt` checks that entries and key registrations from two modules both make it in, and that each marker gets its scene metadata.
- `shared/test/AppModuleTest.kt` checks that the real modules give one installer per key.
- `shared/test@android/navigation/AppKeysSavedStateTest.kt` round-trips keys through saved state. It only covers the app, events and profile registrations. Add your feature's registration there when you add keys.
