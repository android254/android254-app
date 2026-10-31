# Phase 6: Design

### The spike is a throwaway module
**Decision:** The spike lives in a new `spike` module listed in `project.yaml`, and is deleted in this phase after its findings are written into `docs/architecture.md`.
**Why:** It keeps experimental Room and KSP settings away from `shared` and `core/domain`, and the roadmap calls the spike throwaway.
**Tradeoff:** The real `core/local` module repeats some setup. The recorded working settings keep that cheap.

### Failure stops the phase
**Decision:** If Room fails on either target, or Koin fails even without its compiler plugin, tasks 4 and later are not run; the failure goes to the main session. A failure of the plugin alone does not stop the phase.
**Why:** The roadmap lists fallbacks (Gradle, DataStore with JSON, wait for a fix, Metro or manual DI) that are decisions, not implementer work.
**Tradeoff:** A Koin failure also blocks the DI work even though manual DI is cheap; that call is made by the user, not assumed here.

### Koin replaces Metro (2026-10-25)
**Decision:** Dependency injection uses Koin with the compiler plugin and DSL modules (no annotations), not Metro. R1, R3 and R4 changed accordingly.
**Why:** The team prefers Koin, and a plain-DSL fallback means a compiler-plugin failure doesn't block the phase, unlike Metro, whose graph is the compiler plugin.
**Tradeoff:** The plugin is newer; resolution errors may only surface at runtime if the plugin can't be used. Mitigated by a test that resolves every binding in `appModule`.
