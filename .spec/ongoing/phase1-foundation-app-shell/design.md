# Phase 1: Design

### State management
**Decision:** MVI. Each screen has one immutable `UiState` exposed as `StateFlow` from a multiplatform `ViewModel`, plus intents.
**Why:** it gives predictable, testable screens that fit the Route + Content split, and the many per-screen states in Figma (loading, empty, error, offline) map onto one state type.
**Tradeoff:** there's more boilerplate per screen than with loose MVVM. Components still take only the fields they need, to limit recomposition.

### Dependency injection
**Decision:** Metro (compile-time compiler plugin).
**Why:** it gives compile-time safety on Android and iOS without KSP.
**Tradeoff:** it needs compiler-plugin support in the Kotlin Toolchain. If the Toolchain can't apply it, stop and decide in the main session before falling back.

### Navigation
**Decision:** Navigation 3 (JetBrains multiplatform), with app-owned back stacks, one per root tab.
**Why:** scenes cover the planned list-detail (M2) and bottom-sheet flows, and owning the stack makes tab behaviour testable.
**Tradeoff:** it's a newer API than Navigation Compose, so there are fewer KMP examples.

### Design-system module
**Decision:** theme, tokens, shared components and preview tooling live in a new `core/ui` module.
**Why:** this keeps the design system separate from features and follows the preview-wrapper rules.
**Tradeoff:** it adds one more module to configure.
