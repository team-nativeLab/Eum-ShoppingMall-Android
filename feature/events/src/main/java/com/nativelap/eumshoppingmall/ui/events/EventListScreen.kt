package com.nativelap.eumshoppingmall.ui.events

import androidx.annotation.DrawableRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nativelap.eumshoppingmall.feature.events.R
import com.nativelap.eumshoppingmall.ui.audit.components.UiAuditIconInfoCard
import com.nativelap.eumshoppingmall.ui.audit.components.UiAuditScreenScaffold
import com.nativelap.eumshoppingmall.ui.preview.ResponsiveUiPreview
import com.nativelap.eumshoppingmall.ui.support.SupportFilterChip
import com.nativelap.eumshoppingmall.ui.theme.EumShoppingMallTheme
import com.nativelap.eumshoppingmall.ui.theme.EumSpacing
import com.nativelap.eumshoppingmall.ui.theme.eumColors
import java.time.LocalDate

/** 이벤트 목록 한 줄. 상태는 기간에서 [eventPeriodStatus]로 판정하므로 저장하지 않는다. */
data class EventUiModel(
    val id: String,
    val title: String,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    @param:DrawableRes val iconRes: Int,
    val status: String? = null,
    val subtitle: String? = null,
)

sealed interface EventListScreenEvent {
    data object BackClicked : EventListScreenEvent
    data class EventClicked(val eventId: String) : EventListScreenEvent
    data class TabSelected(val tab: EventListTab) : EventListScreenEvent
}

@Composable
fun EventListScreen(
    events: List<EventUiModel>,
    today: LocalDate,
    selectedTab: EventListTab,
    onEvent: (EventListScreenEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibleEvents = events.filterFor(selectedTab, today)
    UiAuditScreenScaffold(
        title = stringResource(R.string.ui_audit_events_title),
        onBackClick = { onEvent(EventListScreenEvent.BackClicked) },
        modifier = modifier,
    ) { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(contentPadding).padding(top = EumSpacing.x20, bottom = EumSpacing.x24),
            verticalArrangement = Arrangement.spacedBy(EumSpacing.x12),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = EumSpacing.x20),
                horizontalArrangement = Arrangement.spacedBy(EumSpacing.x8),
            ) {
                EventListTab.entries.forEach { tab ->
                    SupportFilterChip(
                        label = stringResource(tab.labelRes()),
                        isSelected = tab == selectedTab,
                        onClick = { onEvent(EventListScreenEvent.TabSelected(tab)) },
                    )
                }
            }
            if (visibleEvents.isEmpty()) {
                Text(
                    text = stringResource(selectedTab.emptyRes()),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = EumSpacing.x20, vertical = EumSpacing.x32),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.eumColors.textSecondary,
                )
            } else {
                Column(
                    modifier = Modifier.padding(horizontal = EumSpacing.x20),
                    verticalArrangement = Arrangement.spacedBy(EumSpacing.x12),
                ) {
                    visibleEvents.forEach { event ->
                        val status = event.status?.toPeriodStatus()
                            ?: event.startDate?.let { start -> event.endDate?.let { end -> eventPeriodStatus(start, end, today) } }
                            ?: EventPeriodStatus.Ongoing
                        val period = if (event.startDate != null && event.endDate != null) {
                            stringResource(
                                R.string.ui_audit_event_period_format,
                                formatEventDate(event.startDate),
                                formatEventDate(event.endDate),
                            )
                        } else {
                            null
                        }
                        UiAuditIconInfoCard(
                            iconRes = event.iconRes,
                            title = stringResource(status.labelRes()),
                            description = listOfNotNull(event.subtitle?.takeIf(String::isNotBlank), period)
                                .joinToString(" · ").ifBlank { event.title },
                            minHeight = EventCardMinHeight,
                            onClick = { onEvent(EventListScreenEvent.EventClicked(event.id)) },
                        )
                    }
                }
            }
        }
    }
}

private fun EventListTab.labelRes(): Int = when (this) {
    EventListTab.All -> R.string.ui_audit_event_tab_all
    EventListTab.Ongoing -> R.string.ui_audit_event_ongoing
    EventListTab.Upcoming -> R.string.ui_audit_event_upcoming
    EventListTab.Ended -> R.string.ui_audit_event_ended
}

private fun EventListTab.emptyRes(): Int = when (this) {
    EventListTab.All -> R.string.ui_audit_event_empty_all
    EventListTab.Ongoing -> R.string.ui_audit_event_empty_ongoing
    EventListTab.Upcoming -> R.string.ui_audit_event_empty_upcoming
    EventListTab.Ended -> R.string.ui_audit_event_empty_ended
}

private fun EventPeriodStatus.labelRes(): Int = when (this) {
    EventPeriodStatus.Upcoming -> R.string.ui_audit_event_upcoming
    EventPeriodStatus.Ongoing -> R.string.ui_audit_event_ongoing
    EventPeriodStatus.Ended -> R.string.ui_audit_event_ended
}

// Figma 이벤트 카드 높이 80dp(EumSpacing 토큰에 없음).
private val EventCardMinHeight = 80.dp
