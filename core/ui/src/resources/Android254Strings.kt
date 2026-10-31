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
}
