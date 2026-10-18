package ke.kotlinke.android254.core.ui.preview

import androidx.compose.ui.tooling.preview.Preview

// UI mode values from android.content.res.Configuration, repeated here because common code can't reference them.
private const val UI_MODE_NIGHT_NO = 0x10
private const val UI_MODE_NIGHT_YES = 0x20

/**
 * Component previews: light and dark theme, each at font scale 1.0 and 2.0.
 * Use with a `ComponentPreviewWrapper`.
 */
@Preview(name = "Light", showBackground = true, uiMode = UI_MODE_NIGHT_NO, fontScale = 1f)
@Preview(name = "Dark", showBackground = true, uiMode = UI_MODE_NIGHT_YES, fontScale = 1f)
@Preview(name = "Light 200%", showBackground = true, uiMode = UI_MODE_NIGHT_NO, fontScale = 2f)
@Preview(name = "Dark 200%", showBackground = true, uiMode = UI_MODE_NIGHT_YES, fontScale = 2f)
annotation class Android254ComponentPreviews

/**
 * Screen previews: the component set, plus phone sizes (360x800, 412x915) and a 600dp-wide size.
 * Use with a `ScreenPreviewWrapper`.
 */
@Preview(name = "Light", showBackground = true, uiMode = UI_MODE_NIGHT_NO, fontScale = 1f, widthDp = 360, heightDp = 800)
@Preview(name = "Dark", showBackground = true, uiMode = UI_MODE_NIGHT_YES, fontScale = 1f, widthDp = 360, heightDp = 800)
@Preview(name = "Light 200%", showBackground = true, uiMode = UI_MODE_NIGHT_NO, fontScale = 2f, widthDp = 360, heightDp = 800)
@Preview(name = "Dark 200%", showBackground = true, uiMode = UI_MODE_NIGHT_YES, fontScale = 2f, widthDp = 360, heightDp = 800)
@Preview(name = "Light 412x915", showBackground = true, uiMode = UI_MODE_NIGHT_NO, widthDp = 412, heightDp = 915)
@Preview(name = "Light 600x960", showBackground = true, uiMode = UI_MODE_NIGHT_NO, widthDp = 600, heightDp = 960)
annotation class Android254ScreenPreviews
