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
    val TalksSubmitTitle: StringResource get() = Res.string.talks_submit_title
    val TalksSubmitSaveDraft: StringResource get() = Res.string.talks_submit_save_draft
    val TalksSubmitContinue: StringResource get() = Res.string.talks_submit_continue
    val TalksSubmitSubmit: StringResource get() = Res.string.talks_submit_submit
    val TalksSubmitTryAgain: StringResource get() = Res.string.talks_submit_try_again
    val TalksSubmitLoadErrorTitle: StringResource get() = Res.string.talks_submit_load_error_title
    val TalksSubmitLoadErrorBody: StringResource get() = Res.string.talks_submit_load_error_body
    val TalksSubmitDraftSaved: StringResource get() = Res.string.talks_submit_draft_saved
    val TalksSubmitSaveFailed: StringResource get() = Res.string.talks_submit_save_failed
    val TalksSubmitSubmitFailed: StringResource get() = Res.string.talks_submit_submit_failed
    val TalksStepPitch: StringResource get() = Res.string.talks_step_pitch
    val TalksStepContent: StringResource get() = Res.string.talks_step_content
    val TalksStepPanel: StringResource get() = Res.string.talks_step_panel
    val TalksStepExperience: StringResource get() = Res.string.talks_step_experience
    val TalksStepMaterials: StringResource get() = Res.string.talks_step_materials
    val TalksCfpOpen: StringResource get() = Res.string.talks_cfp_open
    val TalksCfpClosed: StringResource get() = Res.string.talks_cfp_closed
    val TalksPitchHeadline: StringResource get() = Res.string.talks_pitch_headline
    val TalksPitchIntro: StringResource get() = Res.string.talks_pitch_intro
    val TalksPitchTitleLabel: StringResource get() = Res.string.talks_pitch_title_label
    val TalksPitchTitleHint: StringResource get() = Res.string.talks_pitch_title_hint
    val TalksPitchTitleSupport: StringResource get() = Res.string.talks_pitch_title_support
    val TalksPitchTitleError: StringResource get() = Res.string.talks_pitch_title_error
    val TalksFormatHeading: StringResource get() = Res.string.talks_format_heading
    val TalksFormatLightning: StringResource get() = Res.string.talks_format_lightning
    val TalksFormatLightningBody: StringResource get() = Res.string.talks_format_lightning_body
    val TalksFormatFull: StringResource get() = Res.string.talks_format_full
    val TalksFormatFullBody: StringResource get() = Res.string.talks_format_full_body
    val TalksFormatWorkshop: StringResource get() = Res.string.talks_format_workshop
    val TalksFormatWorkshopBody: StringResource get() = Res.string.talks_format_workshop_body
    val TalksFormatPanel: StringResource get() = Res.string.talks_format_panel
    val TalksFormatPanelBody: StringResource get() = Res.string.talks_format_panel_body
    val TalksFormatMinutes: StringResource get() = Res.string.talks_format_minutes
    val TalksReturningTitle: StringResource get() = Res.string.talks_returning_title
    val TalksReturningBody: StringResource get() = Res.string.talks_returning_body
    val TalksBlindReviewTitle: StringResource get() = Res.string.talks_blind_review_title
    val TalksBlindReviewBody: StringResource get() = Res.string.talks_blind_review_body
    val TalksContentHeadline: StringResource get() = Res.string.talks_content_headline
    val TalksContentIntro: StringResource get() = Res.string.talks_content_intro
    val TalksAbstractLabel: StringResource get() = Res.string.talks_abstract_label
    val TalksAbstractTip: StringResource get() = Res.string.talks_abstract_tip
    val TalksAbstractError: StringResource get() = Res.string.talks_abstract_error
    val TalksTakeawaysRange: StringResource get() = Res.string.talks_takeaways_range
    val TalksTakeawaysHeading: StringResource get() = Res.string.talks_takeaways_heading
    val TalksTakeawayLabel: StringResource get() = Res.string.talks_takeaway_label
    val TalksTakeawaysError: StringResource get() = Res.string.talks_takeaways_error
    val TalksTakeawaysAdd: StringResource get() = Res.string.talks_takeaways_add
    val TalksLevelHeading: StringResource get() = Res.string.talks_level_heading
    val TalksLevelError: StringResource get() = Res.string.talks_level_error
    val TalksLevelBeginner: StringResource get() = Res.string.talks_level_beginner
    val TalksLevelIntermediate: StringResource get() = Res.string.talks_level_intermediate
    val TalksLevelAdvanced: StringResource get() = Res.string.talks_level_advanced
    val TalksTopicsRange: StringResource get() = Res.string.talks_topics_range
    val TalksTopicsHeading: StringResource get() = Res.string.talks_topics_heading
    val TalksTopicsError: StringResource get() = Res.string.talks_topics_error
}
