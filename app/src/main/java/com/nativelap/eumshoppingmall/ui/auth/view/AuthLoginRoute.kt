package com.nativelap.eumshoppingmall.ui.auth.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nativelap.eumshoppingmall.R
import com.nativelap.eumshoppingmall.core.domain.AppAuthRepository
import com.nativelap.eumshoppingmall.core.domain.AuthResult
import com.nativelap.eumshoppingmall.ui.auth.LoginAuthResult
import com.nativelap.eumshoppingmall.ui.auth.LoginAuthenticator
import com.nativelap.eumshoppingmall.ui.auth.SocialCredentialProvider
import com.nativelap.eumshoppingmall.ui.auth.findActivity
import com.nativelap.eumshoppingmall.ui.auth.viewmodel.AuthLoginUiModel
import com.nativelap.eumshoppingmall.ui.auth.viewmodel.AuthScreenEvent
import com.nativelap.eumshoppingmall.ui.common.EumSnackbarHost
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// 안내 문구의 분모(/5회)와 맞추기 위한 표시 상한이다.
private const val MAX_LOGIN_ATTEMPTS_SHOWN = 5

/**
 * 로그인(A-13).
 *
 * 인증은 [authenticator]에 맡기고 성공하면 [onLoginSuccess]를 호출한다. 실패는 필드 아래 안내와 실패 횟수로 보여 준다.
 * 비밀번호는 저장 상태(rememberSaveable)나 NavKey에 넣지 않고, 인증에는 복사본을 넘겨 호출 직후 지우고 화면을 떠날 때도 지운다.
 * 지우기는 참조를 줄이는 최선 노력이다. 입력 필드가 만드는 문자열 복사본(AuthPasswordField의 concatToString 등)은 지울 수 없다.
 */
@Composable
fun AuthLoginRoute(
    authenticator: LoginAuthenticator,
    onLoginSuccess: () -> Unit,
    onCloseClick: () -> Unit,
    onFindEmailClick: () -> Unit = {},
    onFindPasswordClick: () -> Unit = {},
    onSignupClick: () -> Unit = {},
    socialCredentials: SocialCredentialProvider? = null,
    authRepository: AppAuthRepository? = null,
    // 장바구니 담기에서 온 로그인이면 한 번 보여 줄 안내 문구.
    loginNotice: String? = null,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    // 안내는 이 화면 항목에서 한 번만 띄운다. 회전·재구성 때는 저장된 플래그로 다시 띄우지 않는다.
    var loginNoticeShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(loginNotice) {
        if (!shouldShowLoginNotice(loginNotice, alreadyShown = loginNoticeShown)) return@LaunchedEffect
        loginNoticeShown = true
        snackbarHostState.showSnackbar(message = loginNotice ?: return@LaunchedEffect, duration = SnackbarDuration.Short)
    }
    var email by rememberSaveable { mutableStateOf("") }
    var isRemembered by rememberSaveable { mutableStateOf(false) }
    var isPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var failedAttemptCount by rememberSaveable { mutableIntStateOf(0) }
    var isServiceUnavailable by rememberSaveable { mutableStateOf(false) }
    var isCaptchaRequired by rememberSaveable { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf(charArrayOf()) }
    var isSocialProcessing by remember { mutableStateOf(false) }
    var pendingSocialSignup by remember { mutableStateOf<AuthResult.SignupRequired?>(null) }
    var socialSignupName by remember { mutableStateOf("") }
    var socialSignupPhone by remember { mutableStateOf("") }
    var socialTermsAgreed by remember { mutableStateOf(false) }
    var socialPrivacyAgreed by remember { mutableStateOf(false) }
    var socialMarketingAgreed by remember { mutableStateOf(false) }
    val socialAvailability = remember(socialCredentials, isSocialProcessing) {
        mapOf(
            "kakao" to (socialCredentials?.isAvailable("kakao") == true && !isSocialProcessing),
            "google" to (socialCredentials?.isAvailable("google") == true && !isSocialProcessing),
        )
    }
    DisposableEffect(Unit) {
        onDispose {
            password.fill('\u0000')
        }
    }

    fun submitLogin() {
        if (isSubmitting) return
        isSubmitting = true
        val submittedEmail = email.trim()
        val submittedPassword = password.copyOf()
        scope.launch {
            val loginResult = try {
                authenticator.authenticate(submittedEmail, submittedPassword)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                LoginAuthResult.ServiceUnavailable
            } finally {
                submittedPassword.fill('\u0000')
                isSubmitting = false
            }
            when (loginResult) {
                LoginAuthResult.Success -> onLoginSuccess()

                LoginAuthResult.InvalidCredentials -> {
                    isServiceUnavailable = false
                    isCaptchaRequired = false
                    failedAttemptCount += 1
                }

                LoginAuthResult.CaptchaRequired -> {
                    isServiceUnavailable = false
                    isCaptchaRequired = true
                }

                LoginAuthResult.ServiceUnavailable -> {
                    isServiceUnavailable = true
                    isCaptchaRequired = false
                }
            }
        }
    }

    Box {
        AuthLoginScreen(
            uiModel = AuthLoginUiModel(
                email = email,
                password = password,
                isRemembered = isRemembered,
                isPasswordVisible = isPasswordVisible,
                isCredentialsInvalid = failedAttemptCount > 0 && !isServiceUnavailable,
                failedAttemptCount = failedAttemptCount.coerceAtMost(MAX_LOGIN_ATTEMPTS_SHOWN),
                isServiceUnavailable = isServiceUnavailable,
                isCaptchaRequired = isCaptchaRequired,
                isSubmitEnabled = email.isNotBlank() && password.isNotEmpty() && !isSubmitting,
            ),
            socialAvailability = socialAvailability,
            onEvent = { event ->
                when (event) {
                    AuthScreenEvent.BackClicked,
                    AuthScreenEvent.CloseClicked,
                    -> onCloseClick()

                    is AuthScreenEvent.LoginEmailChanged -> email = event.value

                    is AuthScreenEvent.LoginPasswordChanged -> {
                        password.fill('\u0000')
                        password = event.value
                    }

                    is AuthScreenEvent.RememberLoginChanged -> isRemembered = event.checked

                    AuthScreenEvent.LoginPasswordVisibilityChanged -> isPasswordVisible = !isPasswordVisible

                    AuthScreenEvent.LoginSubmitted -> submitLogin()

                    is AuthScreenEvent.LoginHelpClicked -> when (event.id) {
                        "find_email" -> onFindEmailClick()
                        "find_password" -> onFindPasswordClick()
                        "signup" -> onSignupClick()
                    }

                    is AuthScreenEvent.SocialLoginClicked -> scope.launch {
                        if (isSocialProcessing) return@launch
                        val credentials = socialCredentials ?: return@launch
                        val repository = authRepository ?: return@launch
                        val activity = context.findActivity() ?: return@launch
                        isSocialProcessing = true
                        try {
                            val providerToken = credentials.tokenFor(event.providerId, activity) ?: return@launch
                            when (val result = repository.socialLogin(event.providerId, providerToken)) {
                                AuthResult.Authenticated -> onLoginSuccess()

                                is AuthResult.SignupRequired -> {
                                    pendingSocialSignup = result
                                    socialSignupName = result.name.orEmpty()
                                }
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            snackbarHostState.showSnackbar("소셜 로그인을 완료하지 못했습니다. 다시 시도해 주세요.", duration = SnackbarDuration.Short)
                        } finally {
                            isSocialProcessing = false
                        }
                    }

                    else -> Unit
                }
            },
        )
        pendingSocialSignup?.let { signup ->
            AlertDialog(
                onDismissRequest = { pendingSocialSignup = null },
                title = { Text(stringResource(R.string.auth_social_signup_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(socialSignupName, { socialSignupName = it }, label = { Text(stringResource(R.string.auth_social_signup_name)) }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(socialSignupPhone, { socialSignupPhone = it }, label = { Text(stringResource(R.string.auth_social_signup_phone)) }, modifier = Modifier.fillMaxWidth())
                        ConsentCheckRow(socialTermsAgreed, { socialTermsAgreed = it }, stringResource(R.string.auth_social_signup_terms))
                        ConsentCheckRow(socialPrivacyAgreed, { socialPrivacyAgreed = it }, stringResource(R.string.auth_social_signup_privacy))
                        ConsentCheckRow(socialMarketingAgreed, { socialMarketingAgreed = it }, stringResource(R.string.auth_social_signup_marketing))
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = socialSignupName.isNotBlank() && socialSignupPhone.matches(Regex("^\\d{2,3}-?\\d{3,4}-?\\d{4}$")) && socialTermsAgreed && socialPrivacyAgreed,
                        onClick = {
                            scope.launch {
                                val repository = authRepository ?: return@launch
                                try {
                                    when (repository.completeSocialSignup(signup.signupToken, socialSignupName.trim(), socialSignupPhone, socialTermsAgreed, socialPrivacyAgreed, socialMarketingAgreed)) {
                                        AuthResult.Authenticated -> {
                                            pendingSocialSignup = null
                                            onLoginSuccess()
                                        }

                                        is AuthResult.SignupRequired -> snackbarHostState.showSnackbar("가입을 완료하지 못했습니다. 다시 시도해 주세요.")
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    snackbarHostState.showSnackbar("가입을 완료하지 못했습니다. 입력 정보를 확인해 주세요.")
                                }
                            }
                        },
                    ) { Text(stringResource(R.string.auth_social_signup_submit)) }
                },
                dismissButton = { TextButton(onClick = { pendingSocialSignup = null }) { Text(stringResource(R.string.common_cancel)) } },
            )
        }
        EumSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding(),
        )
    }
}

@Composable
private fun ConsentCheckRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit, label: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label)
    }
}
