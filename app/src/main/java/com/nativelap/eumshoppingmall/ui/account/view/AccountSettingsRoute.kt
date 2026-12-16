package com.nativelap.eumshoppingmall.ui.account.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.nativelap.eumshoppingmall.ui.account.viewmodel.AccountSettingUiModel
import com.nativelap.eumshoppingmall.ui.account.viewmodel.AccountSettingsScreenEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * 설정(A-35). 알림·마케팅 수신 설정은 저장·전송 경로가 없어 토글을 비활성으로 두고 준비 중으로 고지한다.
 * 로그아웃은 서버 세션 폐기 후 로컬 세션을 정리한다.
 * 약관·개인정보처리방침·이용안내는 [onPolicyClick]이 목적지로 연결한다(ID: terms, privacy, guide). 그 밖의 ID는 준비 중이다.
 */
@Composable
fun AccountSettingsRoute(
    isLoggedIn: Boolean,
    appVersionLabel: String,
    onBackClick: () -> Unit,
    onLoginClick: () -> Unit,
    onPolicyClick: (policyId: String) -> Boolean,
    onLogoutConfirmed: suspend () -> Unit,
    onLogoutComplete: () -> Unit,
    onLogoutFailure: () -> Unit,
    onUnavailableAction: () -> Unit,
) {
    var isLogoutDialogVisible by rememberSaveable { mutableStateOf(false) }
    var isLoggingOut by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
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
        )
    }
    AccountSettingsScreen(
        uiModel = uiModel,
        onEvent = { event ->
            when (event) {
                AccountSettingsScreenEvent.BackClicked -> onBackClick()

                AccountSettingsScreenEvent.LoginClicked -> onLoginClick()

                is AccountSettingsScreenEvent.PolicyClicked -> if (!onPolicyClick(event.policyId)) onUnavailableAction()

                AccountSettingsScreenEvent.DeviceNotificationChanged,
                is AccountSettingsScreenEvent.MarketingChanged,
                -> onUnavailableAction()

                AccountSettingsScreenEvent.LogoutClicked -> isLogoutDialogVisible = true

                AccountSettingsScreenEvent.LogoutDismissed -> isLogoutDialogVisible = false

                AccountSettingsScreenEvent.LogoutConfirmed -> if (!isLoggingOut) {
                    isLoggingOut = true
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        try {
                            onLogoutConfirmed()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            onLogoutFailure()
                        } finally {
                            isLoggingOut = false
                            isLogoutDialogVisible = false
                            onLogoutComplete()
                        }
                    }
                }

                AccountSettingsScreenEvent.NotificationSettingsClicked,
                AccountSettingsScreenEvent.WithdrawalClicked,
                -> onUnavailableAction()
            }
        },
    )
}
