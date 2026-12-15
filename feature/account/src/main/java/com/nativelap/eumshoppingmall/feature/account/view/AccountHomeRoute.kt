package com.nativelap.eumshoppingmall.feature.account.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountHomeEvent
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountHomeUiModel
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountHomeViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun AccountHomeRoute(
    uiModel: AccountHomeUiModel,
    cartItemCount: Int,
    onEvent: (AccountHomeEvent) -> Unit,
    viewModel: AccountHomeViewModel = koinViewModel(),
) {
    val serverProfile by viewModel.profile.collectAsStateWithLifecycle()
    LaunchedEffect(uiModel.isLoggedIn) {
        if (uiModel.isLoggedIn) viewModel.loadMemberProfile() else viewModel.clearMemberProfile()
    }
    val resolvedUiModel = uiModel.copy(
        memberName = serverProfile?.name.orEmpty(),
        email = serverProfile?.email.orEmpty(),
        phone = serverProfile?.phone.orEmpty(),
        pointBalance = serverProfile?.pointBalance,
    )
    AccountHomeScreen(
        uiModel = resolvedUiModel,
        cartItemCount = cartItemCount,
        onEvent = onEvent,
    )
}
