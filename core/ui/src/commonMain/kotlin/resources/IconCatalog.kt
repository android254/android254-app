package ke.kotlinke.android254.core.ui.resources

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.painterResource

/** Every icon in [Android254Icons], named as in Figma. */
internal val Android254IconCatalog: List<IconCatalogEntry> =
    listOf(
        IconCatalogEntry("Icon/add", Android254Icons.Add),
        IconCatalogEntry("Icon/arrow_back", Android254Icons.ArrowBack),
        IconCatalogEntry("Icon/arrow_forward", Android254Icons.ArrowForward),
        IconCatalogEntry("Icon/article", Android254Icons.Article),
        IconCatalogEntry("Icon/article.filled", Android254Icons.ArticleFilled),
        IconCatalogEntry("Icon/bolt", Android254Icons.Bolt),
        IconCatalogEntry("Icon/bookmark", Android254Icons.Bookmark),
        IconCatalogEntry("Icon/bookmark.filled", Android254Icons.BookmarkFilled),
        IconCatalogEntry("Icon/brand/github", Android254Icons.BrandGithub),
        IconCatalogEntry("Icon/brand/google_play", Android254Icons.BrandGooglePlay),
        IconCatalogEntry("Icon/brand/kotlin", Android254Icons.BrandKotlin),
        IconCatalogEntry("Icon/calendar_month", Android254Icons.CalendarMonth),
        IconCatalogEntry("Icon/calendar_month.filled", Android254Icons.CalendarMonthFilled),
        IconCatalogEntry("Icon/campaign", Android254Icons.Campaign),
        IconCatalogEntry("Icon/check", Android254Icons.Check),
        IconCatalogEntry("Icon/check_circle", Android254Icons.CheckCircle),
        IconCatalogEntry("Icon/rating/1", Android254Icons.Rating1),
        IconCatalogEntry("Icon/rating/2", Android254Icons.Rating2),
        IconCatalogEntry("Icon/rating/3", Android254Icons.Rating3),
        IconCatalogEntry("Icon/rating/4", Android254Icons.Rating4),
        IconCatalogEntry("Icon/rating/5", Android254Icons.Rating5),
        IconCatalogEntry("Icon/chevron_right", Android254Icons.ChevronRight),
        IconCatalogEntry("Icon/expand_less", Android254Icons.ExpandLess),
        IconCatalogEntry("Icon/expand_more", Android254Icons.ExpandMore),
        IconCatalogEntry("Icon/chevron_left", Android254Icons.ChevronLeft),
        IconCatalogEntry("Icon/close", Android254Icons.Close),
        IconCatalogEntry("Icon/code", Android254Icons.Code),
        IconCatalogEntry("Icon/edit", Android254Icons.Edit),
        IconCatalogEntry("Icon/error", Android254Icons.Error),
        IconCatalogEntry("Icon/event", Android254Icons.Event),
        IconCatalogEntry("Icon/groups", Android254Icons.Groups),
        IconCatalogEntry("Icon/groups.filled", Android254Icons.GroupsFilled),
        IconCatalogEntry("Icon/home", Android254Icons.Home),
        IconCatalogEntry("Icon/home.filled", Android254Icons.HomeFilled),
        IconCatalogEntry("Icon/hub", Android254Icons.Hub),
        IconCatalogEntry("Icon/info", Android254Icons.Info),
        IconCatalogEntry("Icon/link", Android254Icons.Link),
        IconCatalogEntry("Icon/location_on", Android254Icons.LocationOn),
        IconCatalogEntry("Icon/mic", Android254Icons.Mic),
        IconCatalogEntry("Icon/more_vert", Android254Icons.MoreVert),
        IconCatalogEntry("Icon/notifications", Android254Icons.Notifications),
        IconCatalogEntry("Icon/notifications.filled", Android254Icons.NotificationsFilled),
        IconCatalogEntry("Icon/person", Android254Icons.Person),
        IconCatalogEntry("Icon/person.filled", Android254Icons.PersonFilled),
        IconCatalogEntry("Icon/play_circle", Android254Icons.PlayCircle),
        IconCatalogEntry("Icon/rocket_launch", Android254Icons.RocketLaunch),
        IconCatalogEntry("Icon/schedule", Android254Icons.Schedule),
        IconCatalogEntry("Icon/school", Android254Icons.School),
        IconCatalogEntry("Icon/search", Android254Icons.Search),
        IconCatalogEntry("Icon/share", Android254Icons.Share),
        IconCatalogEntry("Icon/trending_up", Android254Icons.TrendingUp),
        IconCatalogEntry("Icon/tune", Android254Icons.Tune),
        IconCatalogEntry("Icon/warning", Android254Icons.Warning),
        IconCatalogEntry("Icon/dark_mode", Android254Icons.DarkMode),
        IconCatalogEntry("Icon/light_mode", Android254Icons.LightMode),
        IconCatalogEntry("Icon/work", Android254Icons.Work),
        IconCatalogEntry("Icon/qr_code_scanner", Android254Icons.QrCodeScanner),
        IconCatalogEntry("Icon/open_in_new", Android254Icons.OpenInNew),
        IconCatalogEntry("Icon/open_in_full", Android254Icons.OpenInFull),
        IconCatalogEntry("Icon/lock", Android254Icons.Lock),
        IconCatalogEntry("Icon/menu", Android254Icons.Menu),
        IconCatalogEntry("Icon/apps", Android254Icons.Apps),
        IconCatalogEntry("Icon/settings", Android254Icons.Settings),
        IconCatalogEntry("Icon/visibility", Android254Icons.Visibility),
        IconCatalogEntry("Icon/download", Android254Icons.Download),
        IconCatalogEntry("Icon/delete", Android254Icons.Delete),
        IconCatalogEntry("Icon/translate", Android254Icons.Translate),
        IconCatalogEntry("Icon/palette", Android254Icons.Palette),
        IconCatalogEntry("Icon/business", Android254Icons.Business),
        IconCatalogEntry("Icon/logout", Android254Icons.Logout),
        IconCatalogEntry("Icon/star", Android254Icons.Star),
        IconCatalogEntry("Icon/confirmation_number", Android254Icons.ConfirmationNumber),
        IconCatalogEntry("Icon/wifi", Android254Icons.Wifi),
        IconCatalogEntry("Icon/location_city", Android254Icons.LocationCity),
        IconCatalogEntry("Icon/emoji_events", Android254Icons.EmojiEvents),
        IconCatalogEntry("Icon/star.filled", Android254Icons.StarFilled),
        IconCatalogEntry("Icon/flashlight_on", Android254Icons.FlashlightOn),
        IconCatalogEntry("Icon/undo", Android254Icons.Undo),
        IconCatalogEntry("Icon/flashlight_off", Android254Icons.FlashlightOff),
        IconCatalogEntry("Icon/no_photography", Android254Icons.NoPhotography),
    )

/**
 * A grid of every icon in the set, each with its Figma name, for checking the set against Figma. Icons are drawn in
 * the content colour and are decorative here, since the name beside each one is the label.
 */
@Composable
fun IconCatalog(modifier: Modifier = Modifier) {
    val spacing = Android254Theme.spacing
    LazyVerticalGrid(
        columns = GridCells.Adaptive(Android254Theme.sizes.iconCatalogCell),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(spacing.space16),
        horizontalArrangement = Arrangement.spacedBy(spacing.space8),
        verticalArrangement = Arrangement.spacedBy(spacing.space8),
    ) {
        items(Android254IconCatalog, key = { it.name }) { entry -> IconCatalogCell(entry) }
    }
}

@Composable
private fun IconCatalogCell(entry: IconCatalogEntry) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4),
    ) {
        Icon(
            painter = painterResource(entry.icon),
            contentDescription = null,
            modifier = Modifier.size(Android254Theme.sizes.iconLg),
            tint = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = entry.name,
            style = Android254Theme.monoTypography.meta,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun IconCatalogPreview() {
    ComponentPreviewWrapper {
        IconCatalog()
    }
}
