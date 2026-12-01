# Code structure

These rules come from review feedback on Track 1. Follow them in all new and rewritten code.

## Results all the way up
- Every network call, repository function and ViewModel action returns a result wrapper. Never return a bare value (`String`) or `Unit`.
  - Network: `NetworkResult<T>`. Domain and repository: `DomainResult<T>` (`core/domain/src/result/DomainResult.kt`).
- An action with no payload (sign out, save, delete) returns `Boolean` inside the wrapper: `Success(true)` when it worked, `Failure(error)` when it didn't. The Boolean carries through data source → repository → ViewModel.
- Even a local computation that can fail (like building a URL from config) returns a wrapper instead of throwing.
- In ViewModels, handle results with `onSuccess` / `onFailure` / `map` / `getOrNull` from `DomainResult.kt`, not hand-written `is DomainResult.Failure` checks.

## ViewModels
- Every ViewModel extends `Android254ViewModel<XUiState, XEvent, XEffect>` (`core/ui/src/mvi/`), shaped like `WelcomeViewModel`:
  - `setState { copy(...) }`, `sendEffect(...)`, `override fun onEvent(event)`.
  - No plain `ViewModel()` with ad-hoc `StateFlow`s.
- `XUiState.kt` holds the state data class, `sealed interface XEvent` and `sealed interface XEffect`. Keep the sealed interfaces even when empty.
- Composables never touch repositories (no `koinInject<XRepository>()`). Only ViewModels do.
- A Route gets its ViewModel as a local variable: `val viewModel: XViewModel = koinViewModel()`. Never as a function parameter with a default.

## Folders
- Each screen gets its own folder, with a `viewmodel/` subfolder for the ViewModel and its `XUiState.kt`:
  ```
  welcome/
  ├── WelcomeRoute.kt
  ├── WelcomeContent.kt
  └── viewmodel/
      ├── WelcomeUiState.kt
      └── WelcomeViewModel.kt
  ```
- The package follows the folder (`…welcome.viewmodel`), and tests mirror it (`test/welcome/viewmodel/WelcomeViewModelTest.kt`).
- The app-level gate follows the same shape: `shared/src/navigation/root/` with `root/viewmodel/`.

## Naming
- Domain models take a `Domain` suffix, the way DTOs take `Dto` (`AuthDomain`). "State" is reserved for UI (`XUiState`).
- Write "Github", not "GitHub", in identifiers.
- Network call interfaces have no `NetworkDataSource` suffix (`GetGithubSignInUrl`, `ExchangeCode`).
- Name a type for what it does, in full words, with no abbreviations (`Sha256Hasher`, not `Crypto`).
- One job per interface. If an interface does two unrelated things, split it (`SecureRandomGenerator` + `Sha256Hasher`, not one interface with both).

## Layers
- The repository interface lives in `core/domain/src/<feature>/`, with its domain models in `<feature>/models/`. The `internal …Impl` lives in `core/data`.
- DTO ↔ domain mapping uses extension functions in a `<Feature>Mappers.kt`.
- Interfaces are implemented by classes (`interface X` + `internal class XImpl`), not top-level factory functions.

## Comments
- Don't add comments or KDoc to files you create. Existing files keep theirs.
- Code added to an existing file gets no comments or KDoc either, even when the code around it has some.
- The exceptions:
  - `@param` lines, for a parameter added to an existing KDoc block.
  - Editing an existing comment so it stays true after a change.
  - A comment that is truly necessary, where the code can't say it (e.g. why a Koin binding needs a lambda).
