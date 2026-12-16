package com.nativelap.eumshoppingmall.feature.auth

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.kakao.sdk.common.model.ClientError
import com.kakao.sdk.common.model.ClientErrorCause
import com.kakao.sdk.user.UserApiClient
import com.nativelap.eumshoppingmall.core.domain.auth.LegalDocumentType
import com.nativelap.eumshoppingmall.core.domain.auth.SocialProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun AuthLoginScreen(
    googleClientId: String,
    kakaoEnabled: Boolean,
    onSignedIn: () -> Unit,
    onClose: () -> Unit,
    onSignup: () -> Unit,
    onRecovery: (Boolean) -> Unit,
    onLegal: (LegalDocumentType) -> Unit,
    onSocialSignupRequired: () -> Unit,
    loginNotice: String? = null,
) {
    val viewModel: AuthViewModel = koinViewModel()
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    AuthForm("로그인", state.message, state.busy, state.messageIsError) {
        loginNotice?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        AuthInput("이메일", state.email, { viewModel.update { copy(email = it) } }, KeyboardType.Email)
        AuthInput("비밀번호", state.password, { viewModel.update { copy(password = it) } }, KeyboardType.Password, true)
        Button(onClick = { viewModel.login(onSignedIn) }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text("로그인") }
        TextButton(onClick = { onRecovery(false) }) { Text("이메일 찾기") }
        TextButton(onClick = { onRecovery(true) }) { Text("비밀번호 찾기") }
        TextButton(onClick = onSignup) { Text("회원가입") }
        TextButton(onClick = onClose) { Text("닫기") }
        Button(onClick = {
            UserApiClient.instance.loginWithKakaoTalk(context) { token, error ->
                if (token != null) {
                    viewModel.socialLogin(SocialProvider.Kakao, token.accessToken, onSignedIn, onSocialSignupRequired)
                } else if (!error.isKakaoUserCancellation()) {
                    if (error == null) {
                        viewModel.reportSocialLoginFailure()
                    } else {
                        UserApiClient.instance.loginWithKakaoAccount(context) { accountToken, accountError ->
                            when {
                                accountToken != null -> viewModel.socialLogin(SocialProvider.Kakao, accountToken.accessToken, onSignedIn, onSocialSignupRequired)
                                accountError.isKakaoUserCancellation() -> Unit
                                else -> viewModel.reportSocialLoginFailure()
                            }
                        }
                    }
                }
            }
        }, enabled = kakaoEnabled, modifier = Modifier.fillMaxWidth()) { Text("카카오로 로그인") }
        Button(onClick = {
            scope.launch {
                try {
                    val idToken = fetchGoogleIdToken(context, googleClientId)
                    if (idToken != null) viewModel.socialLogin(SocialProvider.Google, idToken, onSignedIn, onSocialSignupRequired)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: GetCredentialException) {
                    viewModel.reportSocialLoginFailure()
                } catch (_: Exception) {
                    viewModel.reportSocialLoginFailure()
                }
            }
        }, enabled = googleClientId.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Google로 로그인") }
        if (!kakaoEnabled || googleClientId.isBlank()) {
            Text("소셜 로그인 설정이 없는 항목은 사용할 수 없습니다. 프로젝트 로컬 설정을 확인해 주세요.")
        }
        if (state.isSocialSignupRequired) {
            Text("계정 생성을 위해 추가 정보를 입력해 주세요.")
            AuthInput("이름", state.name, { viewModel.update { copy(name = it) } })
            AuthInput("휴대폰 (선택)", state.phone, { viewModel.update { copy(phone = it) } }, KeyboardType.Phone)
            ConsentRow("이용약관 동의 (필수)", state.terms) { viewModel.update { copy(terms = it) } }
            TextButton(onClick = { onLegal(LegalDocumentType.Terms) }) { Text(stringResource(R.string.auth_social_signup_terms_view)) }
            ConsentRow("개인정보 처리방침 동의 (필수)", state.privacy) { viewModel.update { copy(privacy = it) } }
            TextButton(onClick = { onLegal(LegalDocumentType.Privacy) }) { Text(stringResource(R.string.auth_social_signup_privacy_view)) }
            ConsentRow("마케팅 정보 수신 동의 (선택)", state.marketing) { viewModel.update { copy(marketing = it) } }
            Button(onClick = { viewModel.completeSocialSignup(onSignedIn) }, enabled = state.terms && state.privacy && !state.busy) { Text("가입 완료") }
        }
    }
}

internal fun Throwable?.isKakaoUserCancellation(): Boolean = this is ClientError && reason == ClientErrorCause.Cancelled

@Composable
fun AuthSignupScreen(onComplete: () -> Unit, onLegal: (LegalDocumentType) -> Unit) {
    val viewModel: AuthViewModel = koinViewModel()
    val state by viewModel.state.collectAsState()
    AuthForm("회원가입", state.message, state.busy, state.messageIsError) {
        AuthInput("이메일", state.email, { viewModel.update { copy(email = it) } }, KeyboardType.Email)
        Button(onClick = viewModel::requestVerification, enabled = !state.busy) { Text("인증번호 받기") }
        AuthInput("이메일 인증번호", state.code, { viewModel.update { copy(code = it) } }, KeyboardType.Number)
        Button(onClick = viewModel::confirmVerification, enabled = !state.busy) { Text("이메일 인증") }
        AuthInput("이름", state.name, { viewModel.update { copy(name = it) } })
        AuthInput("휴대폰 (선택)", state.phone, { viewModel.update { copy(phone = it) } }, KeyboardType.Phone)
        AuthInput("비밀번호", state.password, { viewModel.update { copy(password = it) } }, KeyboardType.Password, true)
        AuthInput("비밀번호 확인", state.passwordConfirmation, { viewModel.update { copy(passwordConfirmation = it) } }, KeyboardType.Password, true)
        ConsentRow("이용약관 동의 (필수)", state.terms) { viewModel.update { copy(terms = it) } }
        TextButton(onClick = { onLegal(LegalDocumentType.Terms) }) { Text("이용약관 보기") }
        ConsentRow("개인정보 처리방침 동의 (필수)", state.privacy) { viewModel.update { copy(privacy = it) } }
        TextButton(onClick = { onLegal(LegalDocumentType.Privacy) }) { Text("개인정보 처리방침 보기") }
        ConsentRow("마케팅 정보 수신 동의 (선택)", state.marketing) { viewModel.update { copy(marketing = it) } }
        Button(onClick = { viewModel.signup(onComplete) }, enabled = !state.busy && state.terms && state.privacy && state.isEmailVerified, modifier = Modifier.fillMaxWidth()) { Text("가입하기") }
    }
}

@Composable
fun AccountRecoveryScreen(findPassword: Boolean, onClose: () -> Unit) {
    val viewModel: AuthViewModel = koinViewModel()
    val state by viewModel.state.collectAsState()
    AuthForm(if (findPassword) "비밀번호 재설정" else "이메일 찾기", state.message, state.busy, state.messageIsError) {
        if (findPassword) {
            AuthInput("이메일", state.email, { viewModel.update { copy(email = it) } }, KeyboardType.Email)
            Button(onClick = viewModel::sendResetCode, enabled = !state.busy) { Text("인증번호 받기") }
            AuthInput("인증번호", state.code, { viewModel.update { copy(code = it) } }, KeyboardType.Number)
            AuthInput("새 비밀번호", state.newPassword, { viewModel.update { copy(newPassword = it) } }, KeyboardType.Password, true)
            Button(onClick = viewModel::resetPassword, enabled = !state.busy) { Text("비밀번호 변경") }
        } else {
            AuthInput("이름", state.name, { viewModel.update { copy(name = it) } })
            AuthInput("휴대폰 번호", state.phone, { viewModel.update { copy(phone = it) } }, KeyboardType.Phone)
            Button(onClick = viewModel::findEmail, enabled = !state.busy) { Text("이메일 찾기") }
        }
        TextButton(onClick = onClose) { Text("닫기") }
    }
}

@Composable
fun LegalDocumentScreen(type: LegalDocumentType, onClose: () -> Unit) {
    val viewModel: AuthViewModel = koinViewModel()
    val state by viewModel.state.collectAsState()
    androidx.compose.runtime.LaunchedEffect(type) { viewModel.loadLegal(type) }
    val title = (state.legalDocument as? LegalDocumentUiState.Success)?.document?.title ?: "약관"
    AuthForm(title, null, state.legalDocument is LegalDocumentUiState.Loading) {
        when (val legalState = state.legalDocument) {
            LegalDocumentUiState.Idle,
            LegalDocumentUiState.Loading,
            -> Text("약관을 불러오는 중입니다.", style = MaterialTheme.typography.bodyMedium)

            is LegalDocumentUiState.Success -> Text(legalState.document.body, style = MaterialTheme.typography.bodyMedium)

            is LegalDocumentUiState.Error -> {
                Text(legalState.message, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { viewModel.loadLegal(type) }, enabled = state.legalDocument !is LegalDocumentUiState.Loading) { Text("다시 시도") }
            }
        }
        TextButton(onClick = onClose) { Text("닫기") }
    }
}

@Composable
private fun AuthForm(
    title: String,
    message: String?,
    busy: Boolean,
    messageIsError: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(AuthSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AuthSpacing.control),
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        if (busy) CircularProgressIndicator()
        message?.let {
            Text(
                it,
                color = if (messageIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
        content()
    }
}

private object AuthSpacing {
    val screen = 24.dp
    val control = 12.dp
}

private suspend fun fetchGoogleIdToken(context: Context, clientId: String): String? {
    val credentialManager = CredentialManager.create(context)
    val googleOption = GetGoogleIdOption.Builder()
        .setServerClientId(clientId)
        .setFilterByAuthorizedAccounts(false)
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleOption).build()
    val response = credentialManager.getCredential(context, request)
    return GoogleIdTokenCredential.createFrom(response.credential.data).idToken
}

@Composable
private fun AuthInput(label: String, value: String, onChange: (String) -> Unit, keyboard: KeyboardType = KeyboardType.Text, secret: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        singleLine = true,
    )
}

@Composable
private fun ConsentRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.Start,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChecked)
        Text(label, modifier = Modifier.padding(top = 12.dp))
    }
}
