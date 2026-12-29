package ke.kotlinke.android254.feature.people.impl.connectionrequests

import androidx.compose.runtime.Composable
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun BlockMemberDialog(
    firstName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDialog(
        title = stringResource(Android254Strings.PeopleBlockTitle, firstName),
        body = stringResource(Android254Strings.PeopleBlockBody, firstName),
        confirmLabel = stringResource(Android254Strings.PeopleBlockConfirm),
        dismissLabel = stringResource(Android254Strings.PeopleBlockCancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        destructive = true,
    )
}

@Android254ComponentPreviews
@Composable
private fun BlockMemberDialogPreview() {
    ComponentPreviewWrapper {
        BlockMemberDialog(firstName = "Brian", onConfirm = {}, onDismiss = {})
    }
}
