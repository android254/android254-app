---
name: run-on-device
description: Build, install and launch the Android app on the user's phone with ./kotlin run, with the Supabase credentials in place. Use when asked to run, install or launch the app on a device, or when the app hits example.supabase.co instead of the real backend.
---

# Run the app on a device

## Rules

- **Ask before touching the device.** `./kotlin run`, `adb` and emulators all need the user's OK. Subagents never touch the device.
- Never print the credentials. Show key names only (`cut -d= -f1`).

## Steps

1. **Find the device:** `adb devices -l`, then pass `-d <serial>`. `ANDROID_SERIAL` is ignored, and without `-d` it targets an emulator.
2. **Credentials:** check `androidApp/assets/supabase.properties` (see below) in the checkout you're building from.
3. **Run:** `./kotlin run -m androidApp -p android -d <serial> > <scratchpad>/run.log 2>&1`, then grep the log for `error:`, `FAILED`, `e: ` and `Starting`. Don't read the full log.
4. **Verify:** `adb -s <serial> shell pidof ke.kotlinke.android254` returns a pid, and `adb -s <serial> logcat -d -t 2000 | grep FATAL` is empty.

## Supabase credentials

- The app reads `androidApp/assets/supabase.properties` (`shared/src/config/SupabaseProperties.kt`). The keys must be `supabase.url` and `supabase.publishableKey`. Any other key names fail to parse, and the app silently falls back to `https://example.supabase.co` (`shared/src/di/BackendConfig.kt`).
- Write the file with the script, never by hand: `SUPABASE_URL=<url> SUPABASE_PUBLISHABLE_KEY=<key> scripts/supabase-key.sh`. It writes the Android and iOS copies in the right format. `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` are the script's env var names, not the file's keys; a file using them as keys is the usual cause of example.supabase.co (2026-12-01).
- To fix a file written with the env var names, feed its values back through the script:
  `F=androidApp/assets/supabase.properties; SUPABASE_URL="$(grep '^SUPABASE_URL=' $F | cut -d= -f2-)" SUPABASE_PUBLISHABLE_KEY="$(grep '^SUPABASE_PUBLISHABLE_KEY=' $F | cut -d= -f2-)" scripts/supabase-key.sh`
- The file is gitignored, so a git worktree doesn't have it. Copy it from the main checkout (`git worktree list` shows it), or run the script in the worktree.

## The APK must contain the file

- After a build, check the APK, not the source folder: `unzip -p build/tasks/_androidApp_buildAndroidDebug/gradle-project-debug.apk assets/supabase.properties | cut -d= -f1` must print the two keys.
- **Stale asset merge:** a file added to or changed in `androidApp/assets` after the checkout's last build can be left out of the APK. Amper's generated Gradle project reuses the old asset merge, and deleting only `.../intermediates/assets/debug/mergeDebugAssets` isn't enough. Delete the whole generated folder, `build/tasks/_androidApp_buildAndroidDebug`, and run again; only the app module rebuilds (2026-12-01).
