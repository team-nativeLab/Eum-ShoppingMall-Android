package com.nativelap.eumshoppingmall.feature.events

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.nativelap.eumshoppingmall.feature.events.R
import com.nativelap.eumshoppingmall.ui.events.EventDetailScreen
import com.nativelap.eumshoppingmall.ui.events.EventDetailUiModel
import com.nativelap.eumshoppingmall.ui.events.EventListScreen
import com.nativelap.eumshoppingmall.ui.events.EventListTab
import com.nativelap.eumshoppingmall.ui.events.EventUiModel
import com.nativelap.eumshoppingmall.ui.preview.ResponsiveUiPreview
import com.nativelap.eumshoppingmall.ui.theme.EumShoppingMallTheme
import java.time.LocalDate

@ResponsiveUiPreview
@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun EventListScreenPreview() {
    EumShoppingMallTheme {
        EventListScreen(
            events = listOf(
                EventUiModel("event-1", "현장 안전용품 특별 기획전", LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), R.drawable.ic_calendar),
                EventUiModel("event-2", "겨울맞이 안전장비 할인", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), R.drawable.ic_calendar),
                EventUiModel("event-3", "신규 회원 웰컴 혜택", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), R.drawable.ic_clock),
            ),
            today = LocalDate.of(2026, 11, 23),
            selectedTab = EventListTab.All,
            onEvent = {},
        )
    }
}

@ResponsiveUiPreview
@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun EventDetailScreenPreview() {
    EumShoppingMallTheme {
        EventDetailScreen(
            uiModel = EventDetailUiModel(
                title = stringResource(R.string.ui_audit_event_detail_title),
                period = stringResource(R.string.ui_audit_event_period),
                benefit = stringResource(R.string.ui_audit_event_benefit),
                participation = stringResource(R.string.ui_audit_event_how),
                notice = stringResource(R.string.ui_audit_event_notice),
            ),
            onEvent = {},
        )
    }
}
