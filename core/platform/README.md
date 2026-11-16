# core/platform

`core/platform` holds the platform services that features need but that plain Compose can't provide: image loading, QR
codes and scanning, the camera permission hook, and push token registration. It's a Kotlin Multiplatform library for
android, iosArm64 and iosSimulatorArm64.

It depends on `core/domain`, `core/ui`, Compose, Koin and kotlinx-coroutines. Features may depend on `core/platform`;
`core/ui` never does, because `core/platform` depends on it (see `docs/architecture.md`).

## Koin

`platformModule` (in `ke.kotlinke.android254.core.platform.di`) holds the module's bindings. `appModule` includes it.

## Images

`newImageLoader(context: PlatformContext): ImageLoader` builds the app-wide Coil loader. It has a memory cache (Coil's
default size), a 50 MB disk cache (`IMAGE_DISK_CACHE_BYTES`) in `image_cache` under the platform cache directory, and
Ktor 3 for network fetches. `App()` installs it as Coil's singleton with `setSingletonImageLoaderFactory`, so
Avatar, sponsor logos and any other Coil image in the app share one cache.

`RemoteImage(url: String?, contentDescription: String?, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop)`
shows a remote image through `SubcomposeAsyncImage`.

- **Use when** a feature shows a photo or image from a URL that isn't a person's avatar (use `Avatar` in `core/ui`) or a
  sponsor logo (use the logo tile in `core/ui`).
- **Don't use when** the image is a person (`Avatar`) or a logo (`core/ui`), or the image is already on the device.
- **States:** a `Skeleton` from `core/ui` while it loads; the image once loaded, fading in over `DURATION_SHORT_MILLIS`
  with no fade under reduce motion; and a neutral `surfaceVariant` plate when `url` is null or the load fails. The plate
  has no glyph yet, because Figma has no image icon; the glyph is pending a Figma icon, so none is added to `core/ui`.
- **Previews:** `RemoteImagePreview` takes a `RemoteImageState` (`Loading`, `Loaded`, `Error`, `NoUrl`) through
  `RemoteImagePreviewProvider`, using Coil's preview handler. It is wrapped in `ComponentPreviewWrapper` and annotated
  with `@Android254ComponentPreviews`.

## QR

## Camera permission

## Push tokens
