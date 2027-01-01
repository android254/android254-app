package ke.kotlinke.android254.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/** Component sizes shared across the app. */
@Immutable
object Android254Sizes {
    /** Minimum touch target for any interactive element. */
    val touchMin = 48.dp
    val iconContainer = 40.dp
    val iconSm = 16.dp
    val iconMd = 20.dp
    val iconLg = 24.dp

    /** Fixed height of a skeleton list row (Figma: Skeleton / ListItem). */
    val skeletonListItemHeight = 72.dp

    /** Height of the title bone in a skeleton list row. */
    val skeletonLineLarge = 14.dp

    /** Height of the body bone in a skeleton list row. */
    val skeletonLineSmall = 12.dp

    /** Minimum height of a ListItem with one text line (Figma: ListItem / One line, 56dp). */
    val listItemOneLine = 56.dp

    /** Minimum height of a ListItem with two text lines (Figma: ListItem / Two lines, 72dp). */
    val listItemTwoLines = 72.dp

    /** Minimum height of a ListItem with three text lines (Figma: ListItem / Three lines, 88dp). */
    val listItemThreeLines = 88.dp

    /** Square tile behind the icon in a StateMessage (Figma: StateMessage / Icon tile). */
    val stateIconTile = 72.dp

    /** Minimum height of a Toast pill (Figma: Toast / min 56dp). */
    val toastMinHeight = 56.dp

    /** Square cell that holds one icon and its name in IconCatalog. */
    val iconCatalogCell = 96.dp

    /** Border width of an Outlined control in its enabled and disabled states (Figma: Button / Outlined). */
    val outlineBorder = 1.dp

    /** Focus ring width on any focusable control (Figma: Button / Focused). */
    val focusRing = 3.dp

    /** Surface gap between a control's edge and its focus ring, so the ring stands apart from the fill (see FocusRing.kt). */
    val focusGap = 2.dp

    /** Visual height of a Chip pill. Its touch target is still at least touchMin (Figma: Chip, 32dp). */
    val chipHeight = 32.dp

    /** Minimum height of the count pill in a Topic chip (Figma: Chip / Count, min 20dp). */
    val chipCountHeight = 20.dp

    /** Visual height of a SegmentedButton pill. Its touch target is still at least touchMin (Figma: SegmentedButton, 40dp). */
    val segmentedHeight = 40.dp

    /** Size of the check drawn on the selected segment (Figma: SegmentedButton / Check, 18dp). */
    val segmentedCheck = 18.dp

    /** Thickness of the indicator under the selected tab in a TabRow (Figma: Community / Content tab, 3dp). */
    val tabIndicatorHeight = 3.dp

    /** Minimum height of a single-line TextField field and of a SearchField (Figma: TextField / Single, SearchField). */
    val fieldMinHeight = 56.dp

    /** Minimum height of a multiline TextField field (Figma: TextField / Multiline, 136dp). */
    val fieldMultilineMinHeight = 136.dp

    /** Border width of a TextField that is focused or in error (Figma: TextField / Focused and Error, 2dp). */
    val fieldFocusBorder = 2.dp

    /** Width of a Switch track (Figma: Switch, 52dp). Its touch target is still at least touchMin. */
    val switchWidth = 52.dp

    /** Height of a Switch track (Figma: Switch, 32dp). Its touch target is still at least touchMin. */
    val switchHeight = 32.dp

    /** Diameter of the thumb when a Switch is on (Figma: Switch / Thumb, 24dp). */
    val switchThumbChecked = 24.dp

    /** Diameter of the thumb when a Switch is off (Figma: Switch / Thumb, 16dp). */
    val switchThumbUnchecked = 16.dp

    /** Border width of an off Switch track (Figma: Switch / Off, 2dp). */
    val switchTrackBorder = 2.dp

    /** Inset of the on thumb from the track's end edge (Figma: Switch / On, 4dp). */
    val switchInsetChecked = 4.dp

    /** Inset of the off thumb from the track's border (Figma: Switch / Off, 8dp). */
    val switchInsetUnchecked = 8.dp

    /** Avatar diameters from Figma (Indicators & identity: Avatar, node 65:70). */
    val avatarXs = 24.dp
    val avatarSm = 32.dp
    val avatarMd = 40.dp
    val avatarLg = 48.dp
    val avatarXl = 64.dp

    /** Maximum width of an Android254Card, so a card on a tablet stays readable (Figma: Card, 560dp). */
    val cardMaxWidth = 560.dp

    /** Fixed width of a MemberCard in the People you should meet row (Figma: MemberCard, 152dp). */
    val memberCardWidth = 152.dp

    /** Minimum height of a ShortcutTile (Figma: ShortcutTile, min 56dp). */
    val shortcutTileMinHeight = 56.dp

    /** Left padding of a ShortcutTile, which is 10dp, while the right and vertical padding is 8dp (Figma: ShortcutTile). */
    val shortcutTilePaddingStart = 10.dp

    /** Square icon tile in a ShortcutTile (Figma: ShortcutTile / Icon tile, 32dp). */
    val shortcutIconTile = 32.dp

    /** Width of the date block in a Compact EventCard (Figma: EventCard / DateBlock, 56dp). */
    val eventDateBlockWidth = 56.dp

    /** Height of the date block in a Compact EventCard (Figma: EventCard / DateBlock, 64dp). */
    val eventDateBlockHeight = 64.dp

    /** Overlap between avatars in a Featured EventCard's stack (Figma: AvatarStack, -8dp). */
    val avatarStackOverlap = 8.dp

    /** Ring of surface colour around each avatar in a stack (Figma: AvatarStack, 2dp stroke). */
    val avatarStackBorder = 2.dp

    /** Side of the QR in a Compact TicketCard (Figma: TicketCard / QRCode, 64dp). */
    val ticketQrCompact = 64.dp

    /** Padding around the QR on a Compact TicketCard's white plate (Figma: QR plate, 6dp). */
    val ticketQrPlateCompact = 6.dp

    /** Side of the QR in a full TicketCard (Figma: TicketCard / QRCode, 216dp). */
    val ticketQrFull = 216.dp

    /** Padding around the QR on a full TicketCard's white plate (Figma: QR plate, 12dp). */
    val ticketQrPlateFull = 12.dp

    /** Badge dot diameter (Figma: Badge / Dot, node 65:41). */
    val badgeDot = 6.dp

    /** Smallest Badge count pill, which grows with its label (Figma: Badge / Count, node 65:42). */
    val badgeCountMin = 16.dp

    /** The company or sponsor logo tile on a JobCard and a SponsorRow (Figma: JobCard / Logo, SponsorLogo, 48dp). */
    val logoTile = 48.dp

    /** The monogram mark on a sponsor placeholder logo (Figma: SponsorLogo / Mark, 28dp). */
    val sponsorMark = 28.dp

    /** The smaller monogram mark on a Wide sponsor tile in a SponsorLogoRow (Figma: SponsorLogo / Mark, 20dp). */
    val sponsorMarkWide = 20.dp

    /** The "+N" overflow tile at the end of a SponsorLogoRow (Figma: SponsorLogoRow / Overflow, 64dp wide). */
    val sponsorOverflowWidth = 64.dp

    /** Width of the selected indicator pill behind an item's icon in a navigation bar or rail (Figma: NavigationBarItem / Indicator, 64dp). */
    val navigationIndicatorWidth = 64.dp

    /** Height of the selected indicator pill in a navigation bar or rail (Figma: NavigationBarItem / Indicator, 32dp). */
    val navigationIndicatorHeight = 32.dp

    /** Width of a navigation rail's content column, one item wide (Figma: NavigationRail, 80dp). */
    val navigationRailWidth = 80.dp

    /** Minimum height of a rail footer item, a compact action (Figma: NavigationRailSecondaryItem, 56dp). */
    val navigationSecondaryItemMinHeight = 56.dp

    /** Width of a rail footer item's icon pill (Figma: NavigationRailSecondaryItem / Indicator, 48dp). */
    val navigationSecondaryIndicatorWidth = 48.dp

    /** Height of a rail footer item's icon pill (Figma: NavigationRailSecondaryItem / Indicator, 28dp). */
    val navigationSecondaryIndicatorHeight = 28.dp

    val menuMinWidth = 112.dp

    val menuMaxWidth = 280.dp

    /** Width of the divider above a rail footer (Figma: NavigationRail / Divider, 48dp). */
    val navigationRailDividerWidth = 48.dp

    /** Thickness of the divider above a rail footer (Figma: NavigationRail / Divider, 1dp). */
    val navigationRailDividerHeight = 1.dp

    /** Height of the top app bar (Figma: TopAppBar, 64dp). */
    val topBarHeight = 64.dp

    /** Height of the step progress track (Figma: StepIndicator / Track, 4dp). */
    val stepProgressHeight = 4.dp

    val statusTimelineMarker = 24.dp
    val statusTimelineStroke = 2.dp
    val scannerFrame = 248.dp
    val scannerFrameMin = 120.dp
    val scannerCorner = 38.dp
    val scannerStroke = 2.dp
    val scannerIndicator = 48.dp

    val dialogIconTile = 64.dp
    val dialogIcon = 32.dp

    val ratingFaceTile = 64.dp
    val ratingFace = 28.dp
    val ratingFaceSelected = 36.dp

    /** Diameter of a SelectableCard's radio (Figma: OptionCard / Radio, 20dp). */
    val selectableRadio = 20.dp

    /** Stroke of a SelectableCard's radio ring (Figma: Radio, 2dp stroke). */
    val selectableRadioBorder = 2.dp

    /** Diameter of a SelectableCard's selected dot (Figma: Radio / Dot, 10dp). */
    val selectableRadioDot = 10.dp

    /** Stroke of a selected SelectableCard's outline (Figma: OptionCard selected, 2dp). Unselected uses outlineBorder. */
    val selectedCardBorder = 2.dp

    /** Stroke of the lightest network map spoke (1 shared topic; Figma: 1.5dp). */
    val networkSpokeMin = 1.5.dp

    /** Stroke of the heaviest network map spoke (6 or more shared topics; Figma: 4dp). */
    val networkSpokeMax = 4.dp

    /** Stroke of a dashed "Know each other" link in the network map. */
    val networkLinkStroke = 1.dp

    /** Length of a dash and of its gap in a network map link. */
    val networkLinkDash = 4.dp

    /** Ring around the viewer's avatar at the centre of the network map. */
    val networkCentreRing = 3.dp

    /** Length of a legend line sample in the network map. */
    val networkLegendLine = 24.dp

    /** Side of a checkbox SelectableCard's box (Figma: OptionCard / Checkbox, 18dp). */
    val selectableCheckbox = 18.dp

    /** Side of the check drawn in a checked SelectableCard checkbox (Figma: Checkbox / Check, 14dp). */
    val selectableCheck = 14.dp

    val achievementMinHeight = 182.dp
    val achievementMedallion = 56.dp
    val achievementIcon = 28.dp
    val achievementDash = 4.dp
    val achievementLock = 24.dp
    val achievementLockBorder = 2.dp
    val achievementLockOffset = 3.dp
    val achievementLockRise = 6.dp
    val achievementLockDrop = 4.dp
}

internal val LocalSizes = staticCompositionLocalOf { Android254Sizes }
