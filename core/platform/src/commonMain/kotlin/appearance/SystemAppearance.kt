package ke.kotlinke.android254.core.platform.appearance

import androidx.compose.runtime.Composable

@Composable
expect fun SystemAppearance(
    darkTheme: Boolean,
    followsSystem: Boolean,
)
