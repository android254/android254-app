# Phase 14: Walkthrough

## Current state

- Task 1 done: `core/local` module, catalog entries (Room 2.8.5, sqlite 2.6.2, DataStore 1.3.0, okio 3.17.0), `InstantConverter` and its test.
- Next: Task 2 (database, builders, test harness, venues).
- Known environment: the build tool resolves modules by short name, so run `./kotlin test -m local -p android` (the tasks' `-m core/local` fails with "Unable to resolve module by name").
- iOS builds and tests are deferred (Xcode uninstalled).

## How to verify

- Task 1: `./kotlin test -m local -p android` passes (InstantConverterTest).

## Changes by task

### Task 1: Module and Instant converter
- `libs.versions.toml`: Room, sqlite (bundled, framework), DataStore preferences core 1.3.0 (latest stable), okio 3.17.0 (matches what DataStore pulls in).
- `project.yaml` lists `core/local`; `core/local/module.yaml` with the KSP processor list `[ $libs.room.compiler ]`.
- `InstantConverter` (epoch millis) and `InstantConverterTest`; `core/local/README.md` with the dependency rule, an entity stub and the declarations list.
- Task text says `-m core/local`; the tool needs `-m local`. Test and build both pass with it.
- iOS not built (deferred).
- Tokens: ~93k (implementer 74.9k, review 18.1k)

## Deviations from spec

None
