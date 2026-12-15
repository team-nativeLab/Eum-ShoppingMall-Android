package com.nativelap.eumshoppingmall.ui.events

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.androidx.compose.koinViewModel

/** 이벤트 상세(A-55). */
@Composable
fun EventDetailRoute(
    uiModel: EventDetailUiModel,
    onBackClick: () -> Unit,
    onBrowseProductsClick: () -> Unit,
) {
    val viewModel: DiscountPolicyViewModel = koinViewModel()
    val discountState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.load() }
    EventDetailScreen(
        uiModel = uiModel,
        discountState = discountState,
        onEvent = { event ->
            when (event) {
                EventDetailScreenEvent.BackClicked -> onBackClick()
                EventDetailScreenEvent.BrowseProductsClicked -> onBrowseProductsClick()
            }
        },
    )
}
