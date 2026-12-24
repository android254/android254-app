# Contributing to Android254

Thanks for helping build the Android254 / Kotlin Kenya community app. This guide covers how we work. For *what* we're building and *how it's built*, read these first:

| Doc | What's in it |
|---|---|
| [README.md](README.md) | Product, features, design system, copy voice, screen rules |
| [docs/roadmap.md](docs/roadmap.md) | Sprints, tracks, module layout, working agreements (**source of truth for the plan**) |
| [docs/architecture.md](docs/architecture.md) | Stack, modules, patterns, build and test commands |
| [docs/preferences.md](docs/preferences.md) | Naming, testing and agent conventions |
| [docs/brand.md](docs/brand.md) | Logo, name, colour and type rules |
| [docs/decisions.md](docs/decisions.md) | Product and brand decisions |
| [Figma](https://www.figma.com/design/DsYW3jrxkn1IyYGIQKwstT/Kotlin-Kenya-app?node-id=50-234) | Designs, the source of truth for UI (opens on the Cover page) |

## Setup

1. Clone the repo. The Gradle wrapper (`./gradlew`, or `gradlew.bat` on Windows) downloads Gradle on first use. A fresh checkout needs a `local.properties` file with `sdk.dir`, or `ANDROID_HOME` set.
2. Install Android Studio or IntelliJ IDEA with the Android SDK. For iOS you also need macOS and Xcode.
3. Build and test:
   ```bash
   ./gradlew :androidApp:assembleStagingDebug
   ./gradlew testAndroidHostTest
   ./gradlew :androidApp:installStagingDebug  # the iOS app is iosApp/iosApp.xcodeproj
   ```
4. If you use Claude Code, install [Donatello](https://github.com/donald-okara/donatello) and read its README:
   ```
   /plugin marketplace add donald-okara/donatello
   /plugin install donatello@donatello
   ```

## Test coverage

Run `scripts/coverage.sh` to run the Android tests under Kover. It writes reports to `build/reports/kover/` (`html/index.html` and `report.xml`), and prints the line coverage as a whole percentage on its last line.

- **The figure covers Android tests only.**
- It leaves out `androidApp`, `iosApp` and `core/ui`, and it skips generated code.
- `core/testing` is counted for now, because the app still runs on its fakes. It leaves the figure when the app moves to real data.

Each push to `main` publishes the figure as the coverage badge in the README, from the `coverage` workflow. The badge lives on the `badges` branch.

## Secrets

Maintainers only. Contributors need neither secret: a build without the PostHog key sends no analytics.

- **`POSTHOG_API_KEY`**: the PostHog project API key. Store it in GitHub under Settings → Secrets and variables → Actions. The release workflow's "Write PostHog key into the bundle" step fails if it's missing, then runs `scripts/posthog-key.sh` to write the key into the app bundle. To rotate: in PostHog, go to Project settings → Project API key, rotate it, then update the secret.
- **`SENTRY_AUTH_TOKEN`**: a Sentry org auth token for uploading R8 mappings. Store it in the same place. The release workflow's "Upload ProGuard mapping to Sentry" step uses it (see [docs/architecture.md](docs/architecture.md), "Crash reporting"). To rotate: create a new org auth token in Sentry, update the secret, then revoke the old token.
- **Local analytics:** to send events from a local build, run `export POSTHOG_API_KEY=…` and then `scripts/posthog-key.sh`. To stop, run `env -u POSTHOG_API_KEY scripts/posthog-key.sh`, which removes the generated file.

Secrets never go in commits, issues, PRs, chat or logs.

## How work is organised

- **Sprints and Donatello phases are different things** (see the roadmap):
  - Sprints are titled "Phase 1: Foundations", "Phase 2: Data layer", and so on.
  - Each developer owns one **track**. Each track item is its own Donatello phase in `.spec/`, for example `phase1-core-ui` or `phase4-feature-events`.
- **Claim your phase number on `main` first:**
  1. Pull `main`.
  2. Run `/donatello:phase-new`.
  3. Open a PR with just the phase plan (`📝 docs: plan phase <N> (<slug>)`) and merge it before writing any code.

  This stops two branches getting the same number.
- **Work starts from a GitHub issue.** Every roadmap item is an issue. Assign yourself before you start. One PR per issue; if an issue is too big for one PR, split it into sub-issues first. Keep PRs small: a few files and one behaviour.
- **Module boundaries** (roadmap → Module layout):
  - Features depend only on `core/domain`, `core/ui` and `core/platform`, never on each other.
  - Only `core/data` sees DTOs and entities.

## Branches and commits

- **Trunk-based development.** Branch off `main`, keep branches short-lived, and rebase on `main` before opening a PR.
- **Branch names** follow `<type>/<short-description>`, e.g. `feat/home-next-meetup`, `fix/ticket-offline-crash`.
- **Commits** use [Conventional Commits](https://www.conventionalcommits.org/): `feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `chore:`, `build:`, `ci:`. Commits inside a branch can be messy, because they're squashed on merge.
- **No AI attribution, anywhere:** no `Co-Authored-By` AI trailers and no "Generated with …" lines in commits, PR titles or descriptions. AI tools are welcome; you own and sign the work.

## Pull requests

PRs use the [pull request template](.github/PULL_REQUEST_TEMPLATE.md). Every PR must follow these rules:

1. **Emoji title**: `<emoji> <type>(<scope>): <summary>`. With squash and merge, the title becomes the commit on `main`.

   | Emoji | Type | Use for |
   |---|---|---|
   | ✨ | `feat` | New feature or behaviour |
   | 🐛 | `fix` | Bug fix |
   | 💄 | `ui` | UI or styling-only changes |
   | ♻️ | `refactor` | Code change with no behaviour change |
   | ✅ | `test` | Adding or fixing tests |
   | 📝 | `docs` | Documentation, specs, phase plans |
   | 🏗️ | `build` | Build config, modules, dependencies |
   | 👷 | `ci` | CI workflows |
   | ⚡ | `perf` | Performance |
   | 🔧 | `chore` | Tooling and housekeeping |

   Examples: `✨ feat(events): RSVP and waitlist on event detail`, `🐛 fix(ticket): show cached ticket when offline`.
2. **Steps to test are always required.** Write numbered steps a reviewer can follow, including the build command, the screen to open, and the expected result.
3. **UI work needs screenshots or a screen recording from a real device.** Previews or emulators don't count. Show light and dark mode, and any states you changed (loading, empty, error, offline). To produce the light, dark and 200% shots, follow [docs/screenshots.md](docs/screenshots.md).
4. **GIFs are welcome** 🎉, as a celebration or as a recording.
5. **Link the issue**: put `Closes #<n>` in the description so merging closes it. Link the Donatello phase and requirement IDs as extra context (e.g. `.spec/ongoing/phase4-feature-events`, R2), but the issue number is what tracks the work.
6. **CI must pass**: `Tests (Android)`, `Build (Android)` and `Lint`. Run `scripts/lint.sh` before pushing (needs Java 17+). Run `scripts/lint.sh --format` to auto-fix ktlint issues.

### Review and merge

- At least **one approval** from another developer. Changes to `core/*` need **two**, because every track depends on them.
- **Code-owner review** is required on `main`. Owners are listed in [.github/CODEOWNERS](.github/CODEOWNERS). Once a PR is approved, you can turn on auto-merge.
- Branch rules live in `scripts/github/branch-rules.sh`. Change them there, not in the GitHub UI.
- Reviewers check the work against the spec, the Figma design, and [docs/preferences.md](docs/preferences.md):
  - previews in every state
  - tests that assert results, not implementation
  - tokens instead of raw values
- **Squash and merge only.** Check that the squashed commit title still follows the emoji convention, then delete the branch.

## Code expectations (summary)

- Screens follow **Route + Content**. Previews render the `Content` and sit at the bottom of the file. Use the `core/ui` preview wrappers and grouped annotations.
- Use **MVI**: one `UiState` per screen. Components take only the fields they need.
- **Use theme roles and spacing tokens only**: no raw hex colours or ad-hoc dp values. Follow README → Screen-building rules and Copy voice.
- **Every Figma state is built where it applies**: Default, Loading, Empty, Error, Offline, Dark, and 200% font.
- **Tests:** kotlin.test with fakes from `core/testing`. Assert results, not interactions.

## Questions

Open a GitHub issue or ask in the Android254 community channels.
