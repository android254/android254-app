---
name: run-on-device
description: Build, install and launch the Android app on the user's phone with ./gradlew :androidApp:installStagingDebug, against the right Supabase backend. Use when asked to run, install or launch the app on a device, or when the app hits the wrong backend (staging, production or example.supabase.co).
---

# Run the app on a device

## Rules

- **Ask before touching the device.** `./gradlew :androidApp:installStagingDebug`, `adb` and emulators all need the user's OK. Subagents never touch the device.
- Never print the credentials. Show key names only (`cut -d= -f1`).

## Steps

1. **Find the device:** `adb devices -l`, then set `ANDROID_SERIAL=<serial>` so Gradle installs on that device.
2. **Backend:** check that `androidApp/src/<flavour>/assets/supabase.properties` exists and its `supabase.url` is the backend the user wants. The flavour is normally `staging`; `prod` is the alternative. For push, `androidApp/src/<flavour>/assets/firebase.properties` must hold the same backend's Firebase project. If either is missing, load it (see below).
3. **Run:** `ANDROID_SERIAL=<serial> ./gradlew :androidApp:installStagingDebug > <scratchpad>/run.log 2>&1`, then `adb -s <serial> shell am start -n ke.kotlinke.android254.staging/ke.kotlinke.android254.MainActivity`. For the prod flavour use `installProdDebug`, the package `ke.kotlinke.android254` and `ke.kotlinke.android254/.MainActivity`. Grep the log for `error:`, `FAILED` and `e: `. Don't read the full log.
4. **Verify:** `adb -s <serial> shell pidof ke.kotlinke.android254.staging` returns a pid, and `adb -s <serial> logcat -d -t 2000 | grep FATAL` is empty.

## Which backend the app uses

- No URL or key is in the code. With no `supabase.properties`, every build uses the placeholder `https://example.supabase.co`, which can't sign in (`shared/src/commonMain/kotlin/di/BackendConfig.kt`). So `example.supabase.co` means there was no usable file.
- To use staging, load its values and run both scripts from the repo root. Never print the values:
  `( set -a; . ~/.config/android254/staging-app.env; set +a; scripts/supabase-key.sh staging; scripts/firebase-key.sh staging )`
- Either script deletes its files when run with no values. Without `firebase.properties`, push is off.
- After switching backend, the app's data must be cleared, because the saved session and cache belong to the other project. Clearing it signs the user out, so ask first.
- When the file exists, the app reads it in every build type (`shared/src/commonMain/kotlin/config/SupabaseProperties.kt`). The keys must be `supabase.url` and `supabase.publishableKey`. Any other key names fail to parse, and the app silently uses the placeholder above.
- Write the file with the script, never by hand: `SUPABASE_URL=<url> SUPABASE_PUBLISHABLE_KEY=<key> scripts/supabase-key.sh staging`. It writes the Android and iOS copies in the right format. `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` are the script's env var names, not the file's keys; a file using them as keys is the usual cause of an unexpected fallback (2026-12-01).
- To fix a file written with the env var names, feed its values back through the script:
  `F=androidApp/src/staging/assets/supabase.properties; SUPABASE_URL="$(grep '^SUPABASE_URL=' $F | cut -d= -f2-)" SUPABASE_PUBLISHABLE_KEY="$(grep '^SUPABASE_PUBLISHABLE_KEY=' $F | cut -d= -f2-)" scripts/supabase-key.sh staging`
- The file is gitignored, so a git worktree doesn't have it and can't sign in. Run the scripts in the worktree too.

## The APK must match the file

- After a build, check the APK, not the source folder: `unzip -p androidApp/build/outputs/apk/staging/debug/androidApp-staging-debug.apk assets/supabase.properties | grep '^supabase.url'` must print the URL you want.
- **Stale asset merge:** if the APK keeps an old value after a file in `androidApp/src/<flavour>/assets` changed, run `./gradlew clean` and build again.
