package ke.kotlinke.android254.core.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TextFieldTest {

    @Test
    fun `error replaces the supporting text when both are set`() {
        assertEquals("Title is required", textFieldMessage(supportingText = "Keep it under 60 characters", errorText = "Title is required"))
    }

    @Test
    fun `supporting text shows when there is no error`() {
        assertEquals("Keep it under 60 characters", textFieldMessage(supportingText = "Keep it under 60 characters", errorText = null))
    }

    @Test
    fun `error shows alone when there is no supporting text`() {
        assertEquals("Title is required", textFieldMessage(supportingText = null, errorText = "Title is required"))
    }

    @Test
    fun `no message when neither text is set`() {
        assertNull(textFieldMessage(supportingText = null, errorText = null))
    }

    @Test
    fun `counter shows length over max`() {
        assertEquals("6/60", counterText("Kotlin", 60))
    }

    @Test
    fun `counter shows zero for an empty value`() {
        assertEquals("0/60", counterText("", 60))
    }

    @Test
    fun `counter is null without a max`() {
        assertNull(counterText("Kotlin", null))
    }

    @Test
    fun `limit cuts the value at the max`() {
        assertEquals("Kotl", limitToMaxLength("Kotlin", 4))
    }

    @Test
    fun `limit keeps a value at exactly the max`() {
        assertEquals("Kotlin", limitToMaxLength("Kotlin", 6))
    }

    @Test
    fun `placeholder shows for an empty value with a placeholder`() {
        assertTrue(showPlaceholder(value = "", placeholder = "e.g. Demystifying KSP in Compose"))
    }

    @Test
    fun `placeholder hides once the value has text`() {
        assertFalse(showPlaceholder(value = "Kotlin", placeholder = "e.g. Demystifying KSP in Compose"))
    }

    @Test
    fun `placeholder hides when none is set`() {
        assertFalse(showPlaceholder(value = "", placeholder = null))
    }

    @Test
    fun `placeholder hides when it is empty`() {
        assertFalse(showPlaceholder(value = "", placeholder = ""))
    }

    @Test
    fun `limit leaves the value alone without a max`() {
        assertEquals("Kotlin Symbol Processing", limitToMaxLength("Kotlin Symbol Processing", null))
    }
}
