package ke.kotlinke.android254.feature.checkin.impl.scanner

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun OfflineNote(modifier: Modifier = Modifier) {
    InlineNote(
        text = stringResource(Android254Strings.CheckInOfflineNote),
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        tone = InlineNoteTone.Warning,
    )
}
