# Phase 6: Tasks

```
1. Koin spike
   └─> 2. Room spike
         └─> 3. Record gate result (decision point)
               └─> 4. Koin modules in shared
                     └─> 5. Remove spike, update docs
```

Run order matters: stop after task 3 if Room failed, or Koin failed even without its plugin.

---

### Task 1: Koin spike
**Serves:** R1
**Files:** `libs.versions.toml` (edit), `project.yaml` (edit), `spike/module.yaml` (new), `spike/src/SpikeModule.kt` (new), `spike/test/SpikeModuleTest.kt` (new)
**Pattern:** `core/domain/module.yaml` for a plain KMP lib module; `shared/test/PlatformTest.kt` for test layout

- [x] Look up the current Koin core and Koin compiler plugin coordinates and the Kotlin versions the plugin supports; add them to `libs.versions.toml`.
- [x] Create `spike/module.yaml` as a `kmp/lib` for `android`, `iosArm64`, `iosSimulatorArm64`, with Koin core and the plugin in `settings.kotlin.compilerPlugins`. Add `spike` to `project.yaml` modules. If only the plugin fails, build without it and report why (max 5 lines).
- [x] In `SpikeModule.kt`, declare `val spikeModule = module { single { "hello" } }` using the DSL, no annotations.
- [x] In `SpikeModuleTest.kt`, build `koinApplication { modules(spikeModule) }` and assert `koin.get<String>() == "hello"`.
- [x] Check: `./kotlin test -m spike -p android` and, with `DEVELOPER_DIR` set, `./kotlin test -m spike -p iosSimulatorArm64` pass. Log output to the scratchpad and grep for `error:`, `FAILED`, `e:`. Report failures, not logs.
- [x] Commit: `chore: add Koin build spike`

### Task 2: Room spike
**Serves:** R2
**Files:** `libs.versions.toml` (edit), `spike/module.yaml` (edit), `spike/src/SpikeEntity.kt` (new), `spike/src/SpikeDao.kt` (new), `spike/src/SpikeDatabase.kt` (new), `spike/src@android/` and `spike/src@ios/` database builder files (new), `spike/test@android/` and `spike/test@ios/` tests (new)
**Pattern:** `shared/src@android/AndroidPlatform.kt` and `shared/src@ios/IOSPlatform.kt` for the per-platform split

- [x] Add Room runtime, Room compiler (KSP processor) and bundled SQLite driver entries to `libs.versions.toml`; enable `settings.kotlin.ksp.processors` in `spike/module.yaml`.
- [x] Add `SpikeEntity(id: Long, name: String)`, `SpikeDao` with `insert` and `getAll(): List<SpikeEntity>`, and `SpikeDatabase`. Build the in-memory database separately on each platform, since generated code isn't reachable from `src/`.
- [x] Add a test per platform that inserts one entity and asserts `getAll()` returns a list equal to `listOf(thatEntity)`. If shared test code is possible, keep it in `spike/test/` and only the builder per platform.
- [x] If KSP output can't be seen from a source set, note the workaround you used in your report (max 5 lines).
- [x] Check: same two commands as task 1 pass.
- [x] Commit: `chore: add Room build spike`

### Task 3: Record the gate result
**Serves:** R3
**Files:** `docs/architecture.md` (edit)

- [x] Replace the "Metro and Room are behind a build-spike gate" paragraph with the result: pass or fail per library and target, the versions used, whether the Koin compiler plugin was used, and the `module.yaml` settings that worked, including any KSP workaround from task 2.
- [x] Change the DI row of the Stack table from Metro to Koin (compiler plugin, DSL modules, no annotations), and the `shared/` row of the Modules table from "Metro graph" to "Koin modules".
- [x] If Room failed, or Koin failed even without its plugin: write the failure, tick no further tasks, and stop. Report to the main session.
- [x] Check: the doc states results that match the test runs.
- [x] Commit: `docs: record Koin and Room gate result`

### Task 4: Koin modules in shared
**Serves:** R4
**Files:** `libs.versions.toml` (edit), `shared/module.yaml` (edit), `shared/src/di/AppModule.kt` (new), `shared/src/App.kt` (edit), `androidApp/src/` activity or Application (edit), `iosApp/src/ViewController.kt` (edit), `shared/test/AppModuleTest.kt` (new)
**Pattern:** `spike/src/SpikeModule.kt`

- [x] Add koin-compose to `libs.versions.toml`. Add Koin core, koin-compose and the plugin (if task 1 used it) to `shared/module.yaml`, as in the spike.
- [x] In `ke.kotlinke.android254.di`, define `appModule` providing `"Android254"` as a named `appName` String, and `initKoin()` that calls `startKoin { modules(appModule) }` once.
- [x] Call `initKoin()` from the Android Application or activity first creation and from iOS `ViewController.kt`; locate the existing entry points first and do not add an Application class if the manifest already has one. `App()` reads `appName` with `koinInject`.
- [x] Add `AppModuleTest` asserting that after `initKoin()`, `get<String>(named("appName")) == "Android254"`; stop Koin in teardown.
- [x] Check: `./kotlin test -m shared -p android` and `./kotlin build -m androidApp -p android` pass; build `iosSimulatorArm64` for `shared` with `DEVELOPER_DIR` set.
- [x] Commit: `feat(shared): add Koin appModule`

### Task 5: Remove the spike and update docs
**Serves:** R5, R3
**Files:** `spike/` (delete), `project.yaml` (edit), `libs.versions.toml` (edit), `docs/architecture.md` (edit)

- [ ] Delete the `spike` directory and its `project.yaml` entry. Drop catalog entries only the spike used (Room, SQLite driver); keep the Koin entries.
- [ ] In `docs/architecture.md`, add a short DI section: where `appModule` and `initKoin()` live, how each platform starts Koin, and that features get bindings through Koin modules.
- [ ] Check: `git grep -n spike -- project.yaml` finds nothing; `./kotlin build -m shared -p android` succeeds; `./kotlin test -m shared -p android` passes.
- [ ] Commit: `chore: remove build spike and document DI setup`
