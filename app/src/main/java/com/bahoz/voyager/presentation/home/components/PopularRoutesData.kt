package com.bahoz.voyager.presentation.home

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Train
import com.bahoz.voyager.core.utils.EuropeanHubCatalog
import com.bahoz.voyager.core.utils.EuropeanHub
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.bahoz.voyager.presentation.components.VoyagerDatePickerDialog
import com.bahoz.voyager.presentation.components.VoyagerTimePickerDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.LocalVoyagerColors
import com.bahoz.voyager.core.theme.VoyagerDimens
import com.bahoz.voyager.core.theme.VoyagerTheme
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.CityImageProvider
import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.domain.models.TransitMode
import com.bahoz.voyager.presentation.components.AerodynamicCardShape
import com.bahoz.voyager.presentation.components.BadgeTone
import com.bahoz.voyager.presentation.components.VoyagerBadge
import com.bahoz.voyager.presentation.components.VoyagerButton
import com.bahoz.voyager.presentation.components.VoyagerButtonVariant
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import com.bahoz.voyager.presentation.components.VoyagerIconToggle
import com.bahoz.voyager.presentation.components.VoyagerSegmentedToggle
import java.time.LocalDate
import com.bahoz.voyager.presentation.search.JourneyViewModel
import com.bahoz.voyager.presentation.search.ResultsState
import com.bahoz.voyager.presentation.search.SearchState
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale


// ──────────────────────────────────────────────────────────────
// Popular Route Model & Seed Data
// ──────────────────────────────────────────────────────────────

data class PopularRoute(
    val id: String,
    val from: String,
    val to: String,
    val duration: String,
    val tag: String?,
    val imageUrl: String = "",
    val fromStation: Station,
    val toStation: Station
)

val popularRoutes = listOf(
    PopularRoute(
        id = "1",
        from = "Lyon",
        to = "Turin",
        duration = "3h 45m",
        tag = "Scenic Alps",
        imageUrl = "https://images.unsplash.com/photo-1516483638261-f4dbaf036963?w=1440&auto=format&fit=crop&q=85",
        fromStation = Station(
            id = "45.7606,4.8594",
            name = "Lyon Part-Dieu",
            cityName = "Lyon",
            countryCode = "FR",
            latitude = 45.7606,
            longitude = 4.8594
        ),
        toStation = Station(
            id = "45.0712,7.6644",
            name = "Torino Porta Susa",
            cityName = "Turin",
            countryCode = "IT",
            latitude = 45.0712,
            longitude = 7.6644
        )
    ),
    PopularRoute(
        id = "2",
        from = "Paris",
        to = "Barcelona",
        duration = "6h 45m",
        tag = "High-Speed",
        imageUrl = "https://images.unsplash.com/photo-1583422409516-2895a77efded?w=1440&auto=format&fit=crop&q=85",
        fromStation = Station(
            id = "48.8448,2.3735",
            name = "Paris Gare de Lyon",
            cityName = "Paris",
            countryCode = "FR",
            latitude = 48.8448,
            longitude = 2.3735
        ),
        toStation = Station(
            id = "41.3791,2.1401",
            name = "Barcelona-Sants",
            cityName = "Barcelona",
            countryCode = "ES",
            latitude = 41.3791,
            longitude = 2.1401
        )
    ),
    PopularRoute(
        id = "3",
        from = "Zürich",
        to = "Milan",
        duration = "3h 17m",
        tag = "Scenic Alps",
        imageUrl = "https://images.unsplash.com/photo-1513581166391-887a96ddeafd?w=1440&auto=format&fit=crop&q=85",
        fromStation = Station(
            id = "47.3779,8.5403",
            name = "Zürich HB",
            cityName = "Zürich",
            countryCode = "CH",
            latitude = 47.3779,
            longitude = 8.5403
        ),
        toStation = Station(
            id = "45.4859,9.2043",
            name = "Milano Centrale",
            cityName = "Milan",
            countryCode = "IT",
            latitude = 45.4859,
            longitude = 9.2043
        )
    ),
    PopularRoute(
        id = "4",
        from = "Munich",
        to = "Vienna",
        duration = "4h 02m",
        tag = "High-Speed",
        imageUrl = "https://images.unsplash.com/photo-1516550893923-42d28e5677af?w=1440&auto=format&fit=crop&q=85",
        fromStation = Station(
            id = "48.1402,11.5583",
            name = "München Hbf",
            cityName = "München",
            countryCode = "DE",
            latitude = 48.1402,
            longitude = 11.5583
        ),
        toStation = Station(
            id = "48.1851,16.3761",
            name = "Wien Hbf",
            cityName = "Wien",
            countryCode = "AT",
            latitude = 48.1851,
            longitude = 16.3761
        )
    ),
    PopularRoute(
        id = "5",
        from = "Brussels",
        to = "Amsterdam",
        duration = "1h 52m",
        tag = "High-Speed",
        imageUrl = "https://images.unsplash.com/photo-1534351590666-13e3e96b5017?w=1440&auto=format&fit=crop&q=85",
        fromStation = Station(
            id = "50.8357,4.3365",
            name = "Bruxelles-Midi",
            cityName = "Bruxelles",
            countryCode = "BE",
            latitude = 50.8357,
            longitude = 4.3365
        ),
        toStation = Station(
            id = "52.3791,4.9003",
            name = "Amsterdam Centraal",
            cityName = "Amsterdam",
            countryCode = "NL",
            latitude = 52.3791,
            longitude = 4.9003
        )
    ),
    PopularRoute(
        id = "6",
        from = "Sofia",
        to = "Istanbul",
        duration = "10h 30m",
        tag = "Epic Route",
        imageUrl = "https://images.unsplash.com/photo-1524231757912-21f4fe3a7200?w=1440&auto=format&fit=crop&q=85",
        fromStation = Station(
            id = "42.7121,23.3210",
            name = "Sofia Central",
            cityName = "Sofia",
            countryCode = "BG",
            latitude = 42.7121,
            longitude = 23.3210
        ),
        toStation = Station(
            id = "41.0169,28.7686",
            name = "İstanbul (Halkalı)",
            cityName = "Istanbul",
            countryCode = "TR",
            latitude = 41.0169,
            longitude = 28.7686
        )
    )
)

