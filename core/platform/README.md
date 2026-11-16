# core/platform

`core/platform` holds the platform services that features need but that plain Compose can't provide: image loading, QR
codes and scanning, the camera permission hook, and push token registration. It's a Kotlin Multiplatform library for
android, iosArm64 and iosSimulatorArm64.

It depends on `core/domain`, `core/ui`, Compose, Koin and kotlinx-coroutines. Features may depend on `core/platform`;
`core/ui` never does, because `core/platform` depends on it (see `docs/architecture.md`).

## Koin

`platformModule` (in `ke.kotlinke.android254.core.platform.di`) holds the module's bindings. `appModule` includes it.

## Images

## QR

## Camera permission

## Push tokens
