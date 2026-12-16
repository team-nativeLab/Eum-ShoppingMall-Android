package com.nativelap.eumshoppingmall.feature.account.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nativelap.eumshoppingmall.core.domain.AddressInput
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountPage
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountViewModel
import org.koin.androidx.compose.koinViewModel

data class AccountScreenActions(
    val changeName: (String) -> Unit,
    val changePassword: (String, String) -> Unit,
    val changeMarketingConsent: (Boolean) -> Unit,
    val linkSocialAccount: (String, String) -> Unit,
    val unlinkSocialAccount: (String) -> Unit,
    val saveBusiness: (String, String, String) -> Unit,
    val removeBusiness: () -> Unit,
    val saveAddress: (AddressInput, Long?) -> Unit,
    val removeAddress: (Long) -> Unit,
    val redeem: (String) -> Unit,
    val claimCoupon: (Long) -> Unit,
    val loadNextPointsPage: () -> Unit,
    val withdraw: (String?) -> Unit,
)

@Composable
fun AccountRoute(
    initialPage: AccountPage,
    onBack: () -> Unit,
    onOpenPage: (AccountPage) -> Unit = {},
    onLogout: suspend () -> Unit = {},
    socialAvailability: Map<String, Boolean> = emptyMap(),
    onLinkSocial: suspend (String) -> String? = { null },
    onWithdrawn: suspend () -> Unit,
    viewModel: AccountViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(initialPage, viewModel) { viewModel.load(initialPage) }
    val actions = AccountScreenActions(
        changeName = viewModel::changeName,
        changePassword = viewModel::changePassword,
        changeMarketingConsent = viewModel::changeMarketingConsent,
        linkSocialAccount = viewModel::linkSocialAccount,
        unlinkSocialAccount = viewModel::unlinkSocialAccount,
        saveBusiness = viewModel::saveBusiness,
        removeBusiness = viewModel::removeBusiness,
        saveAddress = viewModel::saveAddress,
        removeAddress = viewModel::removeAddress,
        redeem = viewModel::redeem,
        claimCoupon = viewModel::claimCoupon,
        loadNextPointsPage = viewModel::loadNextPointsPage,
        withdraw = { password -> viewModel.withdrawMember(password, null, null, onWithdrawn) },
    )
    AccountScreen(
        initialPage = initialPage,
        state = state,
        actions = actions,
        onBack = onBack,
        onOpenPage = onOpenPage,
        onLogout = onLogout,
        socialAvailability = socialAvailability,
        onLinkSocial = onLinkSocial,
    )
}
