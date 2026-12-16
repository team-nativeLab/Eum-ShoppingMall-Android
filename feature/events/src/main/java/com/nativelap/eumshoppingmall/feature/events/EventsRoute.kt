package com.nativelap.eumshoppingmall.feature.events

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.nativelap.eumshoppingmall.core.model.DiscoveryEvent
import com.nativelap.eumshoppingmall.ui.events.EventDetailScreen
import com.nativelap.eumshoppingmall.ui.events.EventDetailScreenEvent
import com.nativelap.eumshoppingmall.ui.events.EventDetailUiModel
import com.nativelap.eumshoppingmall.ui.events.EventListScreen
import com.nativelap.eumshoppingmall.ui.events.EventListScreenEvent
import com.nativelap.eumshoppingmall.ui.events.EventListTab
import com.nativelap.eumshoppingmall.ui.events.EventUiModel
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate

@Composable
fun EventsRoute(
    onEventClick: (Long) -> Unit,
    onBackClick: () -> Unit = {},
    onBrowseProducts: (String?) -> Unit = {},
    selectedEventId: Long? = null,
    viewModel: EventsViewModel = koinViewModel(),
) {
    if (selectedEventId != null) {
        EventDetailRoute(
            eventId = selectedEventId,
            onBackClick = onBackClick,
            onBrowseProducts = onBrowseProducts,
            viewModel = viewModel,
        )
    } else {
        val eventsState by viewModel.events.collectAsState()
        var selectedTab by rememberSaveable { mutableStateOf(EventListTab.All) }
        when (val state = eventsState) {
            EventsLoadState.Loading -> CircularProgressIndicator()

            is EventsLoadState.Error -> Column {
                Text("이벤트를 불러오지 못했습니다.")
                Button(onClick = viewModel::refresh) { Text("다시 시도") }
            }

            is EventsLoadState.Content -> EventListScreen(
                events = state.value.map(DiscoveryEvent::toEventUiModel),
                today = LocalDate.now(),
                selectedTab = selectedTab,
                onEvent = { event ->
                    when (event) {
                        EventListScreenEvent.BackClicked -> onBackClick()
                        is EventListScreenEvent.EventClicked -> event.eventId.toLongOrNull()?.let(onEventClick)
                        is EventListScreenEvent.TabSelected -> selectedTab = event.tab
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun EventDetailRoute(
    eventId: Long,
    onBackClick: () -> Unit,
    onBrowseProducts: (String?) -> Unit = {},
    viewModel: EventsViewModel = koinViewModel(),
) {
    val detailState by viewModel.detail.collectAsState()
    val discountViewModel: com.nativelap.eumshoppingmall.ui.events.DiscountPolicyViewModel = koinViewModel()
    val discountState by discountViewModel.uiState.collectAsState()
    LaunchedEffect(eventId) { viewModel.loadEvent(eventId) }
    LaunchedEffect(discountViewModel) { discountViewModel.load() }
    when (val state = detailState) {
        null, EventsLoadState.Loading -> CircularProgressIndicator()

        is EventsLoadState.Error -> Column {
            Text("이벤트를 불러오지 못했습니다.")
            Button(onClick = { viewModel.loadEvent(eventId) }) { Text("다시 시도") }
        }

        is EventsLoadState.Content -> {
            val event = state.value.event
            EventDetailScreen(
                uiModel = EventDetailUiModel(
                    title = event.heroTitle ?: event.title,
                    period = listOfNotNull(event.startAt, event.endAt).joinToString(" – "),
                    description = listOfNotNull(
                        event.heroDescription?.takeIf(String::isNotBlank),
                        event.body?.takeIf(String::isNotBlank),
                    ).joinToString("\n\n"),
                ),
                onEvent = { eventAction ->
                    when (eventAction) {
                        EventDetailScreenEvent.BackClicked -> onBackClick()
                        EventDetailScreenEvent.BrowseProductsClicked -> onBrowseProducts(event.searchKeyword)
                    }
                },
                modifier = Modifier.fillMaxSize(),
                discountState = discountState,
            )
        }
    }
}

private fun DiscoveryEvent.toEventUiModel(): EventUiModel = EventUiModel(
    id = id.toString(),
    title = title,
    startDate = startAt.toEventDate(),
    endDate = endAt.toEventDate(),
    iconRes = com.nativelap.eumshoppingmall.feature.events.R.drawable.ic_calendar,
    status = status,
    subtitle = subtitle,
)

private fun String?.toEventDate(): LocalDate? = runCatching {
    this?.take(10)?.let(LocalDate::parse)
}.getOrNull()
