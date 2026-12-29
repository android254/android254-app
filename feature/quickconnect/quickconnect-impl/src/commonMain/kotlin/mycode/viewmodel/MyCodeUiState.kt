package ke.kotlinke.android254.feature.quickconnect.impl.mycode.viewmodel

data class MyCodeUiState(
    val code: MyCode = MyCode.Loading,
    val confirmingReset: Boolean = false,
    val resetting: Boolean = false,
)

sealed interface MyCode {
    data object Loading : MyCode

    data object Error : MyCode

    data class Ready(
        val payload: String,
        val name: String,
        val handle: String,
        val location: String?,
    ) : MyCode
}

sealed interface MyCodeEvent {
    data object Retry : MyCodeEvent

    data object ShareTapped : MyCodeEvent

    data object ResetTapped : MyCodeEvent

    data object ConfirmReset : MyCodeEvent

    data object CancelReset : MyCodeEvent
}

enum class MyCodeToast { Reset, ResetFailed }

sealed interface MyCodeEffect {
    data class ShowToast(
        val kind: MyCodeToast,
    ) : MyCodeEffect
}
