package ke.kotlinke.android254.di

import kotlin.experimental.ExperimentalNativeApi

@OptIn(ExperimentalNativeApi::class)
internal actual fun defaultBuildFlags(): BuildFlags = BuildFlags(isDebug = Platform.isDebugBinary)
