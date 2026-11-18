# Phase 21: Walkthrough

## Current state

- Task 1 done: `.maestro/` config, launch-home and open-call-for-speakers subflows, and the submit-talk flow (9 screenshots).
- Next: Task 2 (panel talk flow). Tasks 3 and 4 also depend only on Task 1.
- Open: the device run still needs to confirm the "Jetpack Compose" topic chip and the uppercase "STEP 1 OF 4" selector.
- Known issues: system python3 lacks pyyaml, so run the YAML parse check with pyyaml in a scratchpad venv. Agents never run maestro, adb or an emulator (NF1).

## How to verify

- YAML parse: `for f in .maestro/*.yaml .maestro/*/*.yaml; do python3 -c "import yaml,sys; list(yaml.safe_load_all(open(sys.argv[1])))" "$f" || echo "BAD $f"; done` prints no BAD (needs pyyaml).
- On a device (maintainer): `maestro --device <serial> test .maestro/flows/submit-talk.yaml` produces `01-pitch` … `09-talk-details`.

## Changes by task

### Task 1: Maestro config, subflows and the Submit a talk flow
- Added `.maestro/config.yaml`, `subflows/launch-home.yaml`, `subflows/open-call-for-speakers.yaml` and `flows/submit-talk.yaml`.
- Selectors are copied from strings.xml and the talks sources. Maestro text selectors are regexes, so `?` and `()` in copy are escaped. The step overline is matched as `.*STEP 1 OF 4.*` because `StepProgressHeader` uppercases it.
- App id `ke.kotlinke.android254` is confirmed in docs/architecture.md and Sentry.kt.
- NOTE: the topic "Jetpack Compose" (`PeopleFixtures.compose`) isn't confirmed to render in the content step's topic picker; check it on the device run.
- NOTE: the open-call-for-speakers selector depends on `.uppercase()` in `core/ui/src/components/StepProgressHeader.kt:66`.

## Deviations from spec

None.
