package com.nativelap.eumshoppingmall.ui.account.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.nativelap.eumshoppingmall.feature.auth.AuthViewModel
import com.nativelap.eumshoppingmall.ui.account.viewmodel.AccountSettingUiModel
import com.nativelap.eumshoppingmall.ui.account.viewmodel.AccountSettingsScreenEvent
import org.koin.androidx.compose.koinViewModel

/**
 * 설정(A-35). 기기 알림 토글과 일부 설정은 준비 중이며 마케팅 동의 철회는 서버에 반영한다.
 * 약관·개인정보처리방침·이용안내는 [onPolicyClick]이 목적지로 연결한다(ID: terms, privacy, guide). 그 밖의 ID는 준비 중이다.
 */
@Composable
fun AccountSettingsRoute(
    isLoggedIn: Boolean,
    appVersionLabel: String,
    onBackClick: () -> Unit,
    onLoginClick: () -> Unit,
    onPolicyClick: (policyId: String) -> Boolean,
    onUnavailableAction: () -> Unit,
    onMarketingConsentWithdraw: (succeeded: Boolean) -> Unit = {},
    onLogout: () -> Unit = {},
) {
    var isLogoutDialogVisible by remember { mutableStateOf(false) }
    val authViewModel: AuthViewModel = koinViewModel()
    val uiModel = remember(isLoggedIn, appVersionLabel, isLogoutDialogVisible) {
        AccountSettingUiModel(
            isLoggedIn = isLoggedIn,
            isDeviceNotificationEnabled = false,
            isAppMarketingEnabled = false,
            isSmsMarketingEnabled = false,
            isEmailMarketingEnabled = false,
            isNightMarketingEnabled = false,
            isDeviceNotificationWarningVisible = false,
            isMarketingToastVisible = false,
            isLogoutDialogVisible = isLogoutDialogVisible,
            appVersionLabel = appVersionLabel,
            lastConsentChangedLabel = "",
            areTogglesAvailable = false,
            isMarketingConsentWithdrawalAvailable = isLoggedIn,
        )
    }
    AccountSettingsScreen(
        uiModel = uiModel,
        onEvent = { event ->
            when (event) {
                AccountSettingsScreenEvent.BackClicked -> onBackClick()

                AccountSettingsScreenEvent.LoginClicked -> onLoginClick()

                is AccountSettingsScreenEvent.PolicyClicked -> if (!onPolicyClick(event.policyId)) onUnavailableAction()

                AccountSettingsScreenEvent.DeviceNotificationChanged -> onUnavailableAction()

                is AccountSettingsScreenEvent.MarketingChanged -> if (event.settingId == "withdraw") {
                    authViewModel.saveMarketing(false, onMarketingConsentWithdraw)
                } else {
                    onUnavailableAction()
                }

                AccountSettingsScreenEvent.NotificationSettingsClicked,
                AccountSettingsScreenEvent.WithdrawalClicked,
                -> onUnavailableAction()

                AccountSettingsScreenEvent.LogoutDismissed -> isLogoutDialogVisible = false

                AccountSettingsScreenEvent.LogoutClicked -> isLogoutDialogVisible = true

                AccountSettingsScreenEvent.LogoutConfirmed -> {
                    isLogoutDialogVisible = false
                    onLogout()
                }
            }
        },
    )
}
