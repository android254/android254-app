# core/network

`core/network` is the Android254 HTTP client. It talks to the backend over Ktor, decodes the contract's JSON
conventions, and maps every outcome to a `NetworkResult`, so the data layer above it never sees a thrown HTTP error.
It's a Kotlin Multiplatform library for android, iosArm64 and iosSimulatorArm64: OkHttp on Android, Darwin on iOS.

It depends on Ktor, kotlinx-serialization, kotlinx-coroutines and kotlinx-datetime only. It has no dependency on other
`core/...` modules and no Koin, so the data layer wires it up.

## Public API

- None yet. `NetworkJson` is internal.
