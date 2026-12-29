package ke.kotlinke.android254.feature.talks.impl

import androidx.compose.runtime.Composable
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.ConfirmDialogContent
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DeleteTalkDialog(
    title: String,
    submitted: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDialog(
        title = stringResource(Android254Strings.TalksDeleteTitle),
        body = deleteTalkBody(title, submitted),
        confirmLabel = stringResource(Android254Strings.TalksDeleteAction),
        dismissLabel = stringResource(Android254Strings.TalksDeleteKeep),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        destructive = true,
    )
}

@Composable
private fun deleteTalkBody(
    title: String,
    submitted: Boolean,
): String {
    val body =
        when (submitted) {
            true -> Android254Strings.TalksDeleteSubmittedBody
            false -> Android254Strings.TalksDeleteBody
        }
    return stringResource(body, title.ifBlank { stringResource(Android254Strings.TalksMineUntitled) })
}

@Android254ComponentPreviews
@Composable
private fun DeleteTalkDialogPreview() {
    ComponentPreviewWrapper {
        ConfirmDialogContent(
            title = stringResource(Android254Strings.TalksDeleteTitle),
            body = deleteTalkBody("Previews that earn their place", submitted = true),
            confirmLabel = stringResource(Android254Strings.TalksDeleteAction),
            dismissLabel = stringResource(Android254Strings.TalksDeleteKeep),
            onConfirm = {},
            onDismiss = {},
            destructive = true,
        )
    }
}
