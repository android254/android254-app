# Community tabs: Koin and Navigation 3

How the Jobs · People tab row on the Community root works. Features add tabs through Koin without Community knowing about them, and Navigation 3 lays out the list and detail panes around them. This page explains the pieces, how a tap or a swipe moves through them, and the trade-offs we accepted. Read it before adding a Community tab or changing how the root behaves.

## In short

- The tab row is **not** made of Navigation 3 destinations. The whole tab row and every tab's body live inside **one** back stack entry, `CommunityRoot`.
- A tab is a class that implements `CommunityTab` (in `community-api`) and is bound in Koin with `bind<CommunityTab>()`. Community collects every bound tab with `getAll()` and sorts them by `order`.
- Nav 3 handles two things around the tabs. `CommunityRoot` is a list pane, so from 600dp up a detail pane sits beside it. When a tab opens something, such as a job, that screen is pushed onto the Community back stack as a detail.
- Each tab supplies its own detail placeholder for the empty right pane. A Koin single, `CommunitySelection`, tells the placeholder which tab is selected.
- You switch tabs by tapping the tab row or by swiping the pager, and the two stay in sync. Switching tabs does not touch the back stack, so Back doesn't undo a tab switch.

## The pieces

| Piece | Where | What it does |
|---|---|---|
| `CommunityTab` | `feature/community/community-api/src/CommunityTab.kt` | The contract a tab implements: order, label, body and detail placeholder. |
| `communityModule` | `feature/community/community-impl/src/CommunityModule.kt` | Binds `CommunitySelection` and Community's own People tab. |
| `JobsCommunityTab` | `feature/jobs/jobs-impl/src/JobsCommunityTab.kt` | The Jobs tab. Its body is `JobBoardRoute()`. |
| `orderedTabs` | `feature/community/community-impl/src/CommunityTabs.kt` | Sorts tabs by `order`, keeping Koin's order for ties. |
| `CommunityRoute` | `feature/community/community-impl/src/CommunityRoute.kt` | Gets the tabs from Koin, owns the selected index and hands everything to the Content. |
| `CommunityContent` | `feature/community/community-impl/src/CommunityContent.kt` | Stateless: top bar, `TabRow` and a `HorizontalPager` of tab bodies. |
| `CommunitySelection` | `feature/community/community-impl/src/CommunitySelection.kt` | A Koin single holding the selected index, for the detail placeholder. |
| `CommunityDetailPlaceholder` | `feature/community/community-impl/src/CommunityDetailPlaceholder.kt` | The empty right pane: the selected tab's own placeholder. |
| `CommunityRoot` | `shared/src/navigation/AppKeys.kt` | The Community tab's root key, marked `ListPaneKey`. |
| `navigation<CommunityRoot>` | `shared/src/navigation/PlaceholderNavigation.kt` | Registers the entry and its detail placeholder with Nav 3. |
| `navigation<K>` | `core/navigation/src/KoinNavigation.kt` | The helper every feature uses to register an entry, with scene metadata taken from the key's marker. |

## 1. The contract: `CommunityTab`

```kotlin
interface CommunityTab {
    /** Where the tab sits: lower comes first. */
    val order: Int

    /** The tab's label in the tab row. */
    @Composable fun label(): String

    /** The tab's body, shown under the tab row while the tab is selected. */
    @Composable fun Content()

    /** The detail pane's content while this tab is selected and no detail is open at two-pane width. */
    @Composable fun DetailPlaceholder()
}
```

The interface lives in `community-api`, not `community-impl`. A feature that adds a tab depends only on the small api module, so `jobs-impl` never sees Community's internals and Community never depends on Jobs. The dependency points one way: features → `community-api`.

`label()` is a composable rather than a plain `String` so a tab can read a string resource (`stringResource(...)`) and follow the device language.

`order` is a plain integer with gaps between values. Jobs uses `10` and People uses `20`, so a new tab can slot in between at `15` without renumbering the others.

## 2. Adding a tab through Koin

Each feature binds its tab in its own Koin module with the constructor-reference style from `docs/preferences.md`:

```kotlin
// feature/jobs/jobs-impl/src/JobsModule.kt
singleOf(::JobsCommunityTab) { bind<CommunityTab>() }

// feature/community/community-impl/src/CommunityModule.kt
singleOf(::CommunitySelection)
singleOf(::PeoplePlaceholderTab) { bind<CommunityTab>() }
```

`shared/src/di/AppModule.kt` includes both modules (`includes(communityModule)`, `includes(jobsModule)`). Koin doesn't care which module a binding came from. `koin.getAll<CommunityTab>()` returns every instance bound to the interface, whatever module declared it.

Jobs' tab is a thin adapter:

```kotlin
internal class JobsCommunityTab : CommunityTab {
    override val order: Int = 10

    @Composable override fun label(): String = stringResource(Android254Strings.JobsLabel)

    @Composable override fun Content() { JobBoardRoute() }

    @Composable override fun DetailPlaceholder() {
        DetailPlaceholder(
            title = stringResource(Android254Strings.JobsDetailPlaceholderTitle),
            body = stringResource(Android254Strings.JobsDetailPlaceholderBody),
        )
    }
}
```

It's `internal`, so nothing outside `jobs-impl` can reference it directly. Koin is the only way in.

### Ordering

`getAll()` doesn't promise any particular order, so `orderedTabs` sorts by `order`:

```kotlin
internal fun orderedTabs(tabs: List<CommunityTab>): List<CommunityTab> = tabs.sortedBy { it.order }
```

`sortedBy` is stable: tabs with the same `order` keep the order Koin returned them in. Two tests in `CommunityTabsTest` (`sortsByOrder` and `keepsInputOrderForTies`) cover this. Don't rely on ties, though. Give every tab its own `order`.

### Why Koin instead of a hard-coded list

A hard-coded `listOf(JobsTab, PeopleTab)` in Community would make `community-impl` depend on every feature that adds a tab, and every new tab would mean editing Community. With `bind<CommunityTab>()`, adding Mentorship (post-MVP) is a change inside the mentorship module only. It's the same pattern `core/navigation` already uses for entries (`EntryInstaller`) and saved-state keys (`NavKeyRegistration`): each module contributes, and the app collects with `getAll()`.

## 3. The root screen: Route and Content

The screen follows the Route + Content naming in `docs/preferences.md`.

**`CommunityRoute`** does the wiring:

```kotlin
@Composable
fun CommunityRoute() {
    val koin = getKoin()
    val selection = koinInject<CommunitySelection>()
    val tabs = remember { orderedTabs(koin.getAll<CommunityTab>()) }
    var savedIndex by rememberSaveable { mutableIntStateOf(selection.index) }
    LaunchedEffect(savedIndex) { selection.select(savedIndex) }
    val index = savedIndex.coerceIn(0, tabs.lastIndex)
    CommunityContent(
        tabLabels = tabs.map { it.label() },
        selectedIndex = index,
        onSelect = {
            savedIndex = it
            selection.select(it)
        },
        pageContent = { tabs[it].Content() },
    )
}
```

- The tab list is read once and `remember`ed. Koin bindings don't change while the app runs, so there's nothing to observe.
- `coerceIn` protects against a stale index, for example a saved index of 2 after a build that ships one fewer tab.

**`CommunityContent`** is stateless and is what the previews render. It takes labels, the selected index, a select callback and a `pageContent(index)` slot. It knows nothing about Koin or `CommunityTab`, which is why the preview can pass fake tabs:

```kotlin
CommunityContent(
    tabLabels = listOf("Jobs", "People"),
    selectedIndex = 0,
    onSelect = {},
    pageContent = { /* a StateMessage standing in for a tab */ },
)
```

It draws the top bar (app logo and "Community"), the core/ui `TabRow`, and under it a `HorizontalPager` with one page per tab. The tab row only appears with two or more tabs, because a lone tab has nothing to switch to. With one tab, the pager has a single page and nothing to swipe to.

## 4. Tap and swipe: keeping the tab row and the pager in sync

Two things can change the tab: a tap on the `TabRow`, or a swipe on the pager. Both have to end with the same index in three places: the `TabRow`'s selection, the pager's page, and `CommunitySelection`. Two effects in `CommunityContent` do this.

**A tap, or an index change from outside → move the pager**

```kotlin
LaunchedEffect(selectedIndex) {
    if (pagerState.settledPage != selectedIndex) {
        if (reduceMotion) pagerState.scrollToPage(selectedIndex)
        else pagerState.animateScrollToPage(selectedIndex)
    }
}
```

A tap calls `onSelect`, the Route updates `savedIndex`, and `selectedIndex` comes back changed, which runs this effect. Under reduce motion the pager snaps instead of animating, as every other transition in the app does.

**A swipe → report the page**

```kotlin
LaunchedEffect(pagerState) {
    snapshotFlow { pagerState.settledPage }.collect { page ->
        if (page != currentSelectedIndex) currentOnSelect(page)
    }
}
```

Two details matter here:

- **`settledPage`, not `currentPage`.** `currentPage` changes as soon as the pager is more than halfway to the next page, including while it's animating to a tapped tab. Tap a tab two pages away and `currentPage` reports the page in between, which would select it and send the pager back. `settledPage` changes only once a scroll lands.
- **The guards on both sides stop a loop.** When a swipe lands on page 1, the second effect reports 1, the Route updates, and `selectedIndex` becomes 1. The first effect then runs, sees the pager has already settled on 1, and does nothing. Without that check, a swipe would trigger a second scroll to the page it's already on.

`rememberUpdatedState` gives the long-running collector the latest `selectedIndex` and `onSelect` without restarting it.

### Swipes inside a tab

Jobs has horizontal rows of filter chips. Compose's nested scrolling handles these: the inner row scrolls first, and the pager only moves once the row hits its end. We didn't disable anything to get this. It's the default.

### What happens to a tab's state when you swipe away

The pager keeps only the visible page composed (default `beyondViewportPageCount`). A page that scrolls off screen leaves composition, but what it holds survives:

- **ViewModels** live in the `CommunityRoot` entry's ViewModel store (the `rememberViewModelStoreNavEntryDecorator` in `AppNavigation`), not in the page. The Job board's ViewModel, with its search and filters, stays alive while you're on People.
- **`rememberSaveable` state** in a page is kept by the pager's saveable state holder, keyed by page (`key = { it }`), so a scroll position held that way comes back too.
- **Plain `remember` state** is lost. Anything a tab needs to keep across a swipe belongs in its ViewModel or in `rememberSaveable`.

## 5. Where Navigation 3 comes in

### The root is a list pane

```kotlin
// shared/src/navigation/AppKeys.kt
@Serializable data object CommunityRoot : AppKey, ListPaneKey

// shared/src/navigation/PlaceholderNavigation.kt
navigation<CommunityRoot>(detailPlaceholder = { CommunityDetailPlaceholder() }) { CommunityRoute() }
```

`navigation<K>` (`core/navigation/src/KoinNavigation.kt`) is how every feature registers an entry. It does three things:

1. **Registers an `EntryInstaller` in Koin under a qualifier named after `K`.** Koin keeps only one binding per type and qualifier, so a bare `single<EntryInstaller>` in two modules would make one silently replace the other. Qualifying by the key's class name keeps every module's entries.
2. **Reads the scene marker the key implements and turns it into scene metadata.** `CommunityRoot` is a `ListPaneKey`, so its entry gets list-pane metadata, and Material's list-detail scene strategy places it as the list.
3. **Attaches `detailPlaceholder`** as list-pane metadata. It fills the right pane while the list is shown with no detail beside it, and it never shows at single-pane widths.

At startup, `AppNavigation` builds the entry provider with `koin.navigationEntryProvider()`, which runs every `EntryInstaller` in the graph. The scene strategies are tried in order: bottom sheet, then list-detail, then supporting pane, then a single pane. The pane directive allows two horizontal panes from 600dp up (`NavigationLayout.Rail`) and one below.

### A tab opens a detail

The tabs don't own a back stack. When the Job board opens a role, it pushes a key onto the **Community** tab's back stack through the `Navigator`:

```kotlin
// feature/jobs/jobs-api/src/JobsKeys.kt
@Serializable data class JobDetailKey(val jobId: String) : NavKey, DetailPaneKey

// feature/jobs/jobs-impl/src/JobsModule.kt
navigation<JobDetailKey> { key -> JobDetailRoute(JobId(key.jobId)) }
```

`JobDetailKey` is a `DetailPaneKey`, so:

- **From 600dp up**, list-detail shows `CommunityRoot` on the left and Job detail on the right, in place of the placeholder. The rail stays visible because `NavigationState.showsNavigation(multiPane = true)` counts detail panes as part of the root screen.
- **Below 600dp**, Job detail takes the full screen, and the bottom bar hides because the stack is above its root.
- **One open detail per tab.** `AppNavigator.push` removes an open `DetailPaneKey` (and any sheets above it) before pushing a new one. Opening a second role replaces the first instead of stacking.

### The placeholder follows the selected tab

The right pane is a separate entry from the list, and the two share no ViewModel. So `CommunityDetailPlaceholder` gets the selected tab from `CommunitySelection`:

```kotlin
@Composable
fun CommunityDetailPlaceholder() {
    val koin = getKoin()
    val selection = koinInject<CommunitySelection>()
    val tabs = remember { orderedTabs(koin.getAll<CommunityTab>()) }
    tabs.getOrNull(selection.indexIn(tabs.size))?.DetailPlaceholder()
}
```

`CommunitySelection.index` is a `mutableIntStateOf`, so when the Route calls `select(i)`, the placeholder recomposes and shows the new tab's placeholder. On Jobs it says to pick a role. On People it says People is coming soon.

## 6. The selected index lives in two places

The index is stored twice, for two different reasons:

| Where | Why | Survives |
|---|---|---|
| `rememberSaveable` in `CommunityRoute` | Restoring the tab after process death | Rotation, process death |
| `CommunitySelection` (Koin single) | Letting the detail placeholder read it | Rotation, but not process death (it's a plain object in the process) |

The Route keeps them aligned in both directions:

- On first composition, `rememberSaveable { mutableIntStateOf(selection.index) }` starts from whatever the single holds, which is 0 after a cold start.
- After process death, the saved value comes back and `LaunchedEffect(savedIndex) { selection.select(savedIndex) }` writes it into the new single, so the placeholder matches the restored tab.
- On every tap or swipe, `onSelect` updates both.

## 7. A tap and a swipe, step by step

**Tapping "People" on the Fold, unfolded:**

1. `TabRow` calls `onSelect(1)`.
2. `CommunityRoute` sets `savedIndex = 1` and calls `selection.select(1)`.
3. `CommunityContent` recomposes with `selectedIndex = 1`. The tab row highlights People, and the first effect animates the pager to page 1.
4. `CommunityDetailPlaceholder` recomposes, since it reads `selection.index`, and shows People's placeholder in the right pane.
5. The pager settles on 1. The second effect sees `1 == selectedIndex` and doesn't report it again.

**Swiping from Jobs to People:**

1. The pager follows the finger and settles on page 1.
2. `snapshotFlow { settledPage }` emits 1, which differs from `selectedIndex` (0), so it calls `onSelect(1)`.
3. Steps 2 to 4 above run. The first effect sees the pager already settled on 1 and leaves it alone.

**Opening a role from Jobs, then switching to People:**

1. The board calls `navigator.push(JobDetailKey(...))`, and Job detail fills the right pane.
2. Swipe to People. The left pane shows People, but the right pane **still shows the job**, because `JobDetailKey` is on the Community back stack and the placeholder only shows when nothing is pushed.
3. Back pops Job detail, and People's placeholder appears.

## 8. Trade-offs and known gaps

- **Back doesn't undo a tab switch.** Switching tabs is UI state inside one entry, not back stack navigation. Back pops an open detail first, then follows the app's tab rules (Community's root goes back to Home). This is deliberate. Putting each tab on the stack would make Back cycle through tabs the member has already seen.
- **An open detail outlives a tab switch,** as in the last walkthrough above. If that's confusing in practice, the fix is for the Route to pop an open `DetailPaneKey` when the tab changes, or for each `CommunityTab` to declare which detail keys belong to it.
- **`CommunitySelection` is process-wide.** It's a single, not scoped to the back stack entry. Community only appears once, as a tab root, so this is fine today. If `CommunityRoot` could ever appear twice on a stack, both copies would share one selected tab.
- **The index is stored twice** (section 6). Keeping them aligned is the Route's job. A ViewModel scoped to the Community tab, shared by the list and placeholder entries, would remove the single, but Nav 3 doesn't give two entries a common ViewModel owner out of the box.
- **The tab list is fixed at composition.** Tabs can't be added or removed while the app runs, for example to hide a tab behind a feature flag that changes mid-session. A tab that should sometimes be hidden needs a visibility property on `CommunityTab` and a filter in `orderedTabs`.
- **No deep link to a tab.** `community/jobs` can't select Jobs on its own, because the selection isn't part of the key. Making it one would mean a `CommunityRoot(tab: String?)` key, or a deep-link handler that calls `CommunitySelection.select`.

## Adding a new Community tab

1. In your feature's `-impl` module, depend on `community-api`.
2. Implement `CommunityTab` in an `internal` class. Pick an `order` that places it among the others (Jobs is 10, People is 20). Make `label()` read a string resource, make `Content()` call your Route, and make `DetailPlaceholder()` use core/ui's `DetailPlaceholder(title, body)`.
3. Bind it in your feature's Koin module: `singleOf(::MyCommunityTab) { bind<CommunityTab>() }`.
4. If the tab opens screens, give their keys a `DetailPaneKey` marker (or `SheetKey` for a sheet) and register them with `navigation<MyKey> { ... }`. They'll open beside the list from 600dp up.
5. Keep anything the tab must remember across a swipe in its ViewModel or in `rememberSaveable`, not in `remember`.
6. Add a preview for the placeholder (see `JobsDetailPlaceholderPreview`), and check the root with two and three tabs on a phone and an unfolded foldable.

You don't need to change anything in `community-impl`.
