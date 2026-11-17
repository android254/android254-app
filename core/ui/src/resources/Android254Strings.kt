package ke.kotlinke.android254.core.ui.resources

import org.jetbrains.compose.resources.StringResource

/**
 * Every string the app shows, from `core/ui/composeResources/values/strings.xml`. Each accessor is the key in PascalCase,
 * such as `TabHome` for `tab_home`. Code reads strings only through this object, never through `Res.string`. The one
 * exception is `app_name` in `androidApp`, because the Android manifest needs it.
 */
object Android254Strings {
    val TabHome: StringResource get() = Res.string.tab_home
    val TabEvents: StringResource get() = Res.string.tab_events
    val TabCommunity: StringResource get() = Res.string.tab_community
    val TabProfile: StringResource get() = Res.string.tab_profile
    val PlaceholderRootBody: StringResource get() = Res.string.placeholder_root_body
    val PlaceholderOpenDetail: StringResource get() = Res.string.placeholder_open_detail
    val PlaceholderDetailTitle: StringResource get() = Res.string.placeholder_detail_title
    val PlaceholderBack: StringResource get() = Res.string.placeholder_back
    val SheetClose: StringResource get() = Res.string.sheet_close
    val PlaceholderItemTitle: StringResource get() = Res.string.placeholder_item_title
    val PlaceholderOpenSupporting: StringResource get() = Res.string.placeholder_open_supporting
    val PlaceholderSupportingTitle: StringResource get() = Res.string.placeholder_supporting_title
    val PlaceholderOpenSheet: StringResource get() = Res.string.placeholder_open_sheet
    val PlaceholderSheetBody: StringResource get() = Res.string.placeholder_sheet_body
    val PlaceholderSheetClose: StringResource get() = Res.string.placeholder_sheet_close
    val PlaceholderSayHello: StringResource get() = Res.string.placeholder_say_hello
    val PlaceholderHello: StringResource get() = Res.string.placeholder_hello
    val Search: StringResource get() = Res.string.search
    val SearchClear: StringResource get() = Res.string.search_clear
    val SearchFilters: StringResource get() = Res.string.search_filters
    val JobSave: StringResource get() = Res.string.job_save
    val ToastDismiss: StringResource get() = Res.string.toast_dismiss
    val SearchFiltersApplied: StringResource get() = Res.string.search_filters_applied
    val SponsorOverflow: StringResource get() = Res.string.sponsor_overflow
    val DebugMenuTitle: StringResource get() = Res.string.debug_menu_title
    val DebugMenuLatency: StringResource get() = Res.string.debug_menu_latency
    val DebugMenuReadFailure: StringResource get() = Res.string.debug_menu_read_failure
    val DebugMenuWriteFailure: StringResource get() = Res.string.debug_menu_write_failure
    val DebugMenuLatencyNone: StringResource get() = Res.string.debug_menu_latency_none
    val DebugMenuLatencyShort: StringResource get() = Res.string.debug_menu_latency_short
    val DebugMenuLatencyLong: StringResource get() = Res.string.debug_menu_latency_long
    val DebugMenuFailureNone: StringResource get() = Res.string.debug_menu_failure_none
    val DebugMenuFailureNetwork: StringResource get() = Res.string.debug_menu_failure_network
    val DebugMenuFailureForbidden: StringResource get() = Res.string.debug_menu_failure_forbidden
    val DebugMenuFailureUnknown: StringResource get() = Res.string.debug_menu_failure_unknown
    val DebugMenuOffline: StringResource get() = Res.string.debug_menu_offline
    val DebugMenuSmallPages: StringResource get() = Res.string.debug_menu_small_pages
    val DebugMenuReset: StringResource get() = Res.string.debug_menu_reset
    val DebugMenuOpen: StringResource get() = Res.string.debug_menu_open
    val TopBarBack: StringResource get() = Res.string.top_bar_back
    val StepProgressLabel: StringResource get() = Res.string.step_progress_label
    val StepProgressDescription: StringResource get() = Res.string.step_progress_description
    val HomeCallForSpeakers: StringResource get() = Res.string.home_call_for_speakers
    val HomePanelInviteDemo: StringResource get() = Res.string.home_panel_invite_demo
    val TalksSubmitPlaceholder: StringResource get() = Res.string.talks_submit_placeholder
    val TalksPanelInvitePlaceholder: StringResource get() = Res.string.talks_panel_invite_placeholder
}
