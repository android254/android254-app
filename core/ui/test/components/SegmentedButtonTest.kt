package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.ZeroCornerSize
import kotlin.test.Test
import kotlin.test.assertEquals

class SegmentedButtonTest {

    @Test
    fun `first segment of three rounds only its start corners`() {
        assertEquals(SegmentCorners(roundedStart = true, roundedEnd = false), segmentCorners(0, 3))
    }

    @Test
    fun `middle segment of three rounds neither corner`() {
        assertEquals(SegmentCorners(roundedStart = false, roundedEnd = false), segmentCorners(1, 3))
    }

    @Test
    fun `last segment of three rounds only its end corners`() {
        assertEquals(SegmentCorners(roundedStart = false, roundedEnd = true), segmentCorners(2, 3))
    }

    @Test
    fun `single segment rounds both sides`() {
        assertEquals(SegmentCorners(roundedStart = true, roundedEnd = true), segmentCorners(0, 1))
    }

    @Test
    fun `first segment shape rounds the start pill and keeps the end square`() {
        val pill = CornerSize(percent = 50)
        assertEquals(
            RoundedCornerShape(topStart = pill, bottomStart = pill, topEnd = ZeroCornerSize, bottomEnd = ZeroCornerSize),
            segmentShape(0, 2),
        )
    }

    @Test
    fun `last segment shape rounds the end pill and keeps the start square`() {
        val pill = CornerSize(percent = 50)
        assertEquals(
            RoundedCornerShape(topStart = ZeroCornerSize, bottomStart = ZeroCornerSize, topEnd = pill, bottomEnd = pill),
            segmentShape(1, 2),
        )
    }

    @Test
    fun `middle segment shape has square corners`() {
        assertEquals(
            RoundedCornerShape(
                topStart = ZeroCornerSize,
                bottomStart = ZeroCornerSize,
                topEnd = ZeroCornerSize,
                bottomEnd = ZeroCornerSize,
            ),
            segmentShape(1, 3),
        )
    }

    @Test
    fun `single segment shape rounds all four corners`() {
        val pill = CornerSize(percent = 50)
        assertEquals(
            RoundedCornerShape(topStart = pill, bottomStart = pill, topEnd = pill, bottomEnd = pill),
            segmentShape(0, 1),
        )
    }
}
