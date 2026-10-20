package ke.kotlinke.android254.core.ui.theme

/** State-layer and disabled opacities from Figma Actions (node 72:241). */
internal object Android254StateLayer {
    /** Pressed overlay drawn over a control's content colour. */
    const val pressedOpacity = 0.10f
    /** Disabled container for Filled, Tonal and Inverse, drawn in onSurface. */
    const val disabledContainerOpacity = 0.12f
    /** Disabled content for every style, drawn in onSurface. */
    const val disabledContentOpacity = 0.38f
    /** Disabled TextField field, drawn as a whole at 60% (Figma: TextField / Disabled, opacity 60). */
    const val disabledFieldOpacity = 0.60f
}
