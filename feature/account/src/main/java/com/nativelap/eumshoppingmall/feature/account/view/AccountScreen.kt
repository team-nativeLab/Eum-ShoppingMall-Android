package com.nativelap.eumshoppingmall.feature.account.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.nativelap.eumshoppingmall.core.domain.AddressInput
import com.nativelap.eumshoppingmall.feature.account.R
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountPage
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountUiState
import com.nativelap.eumshoppingmall.ui.theme.EumSpacing
import kotlinx.coroutines.launch

@Composable
fun AccountScreen(
    initialPage: AccountPage,
    state: AccountUiState,
    actions: AccountScreenActions,
    onBack: () -> Unit,
    onOpenPage: (AccountPage) -> Unit = {},
    onLogout: suspend () -> Unit = {},
    socialAvailability: Map<String, Boolean> = emptyMap(),
    onLinkSocial: suspend (String) -> String? = { null },
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var businessNumber by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }
    var representative by remember { mutableStateOf("") }
    var recipient by remember { mutableStateOf("") }
    var addressLabel by remember { mutableStateOf("") }
    var recipientPhone by remember { mutableStateOf("") }
    var zipCode by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var addressDetail by remember { mutableStateOf("") }
    var isDefaultAddress by rememberSaveable { mutableStateOf(false) }
    var editingAddressId by rememberSaveable { mutableStateOf<Long?>(null) }
    var withdrawalPassword by remember { mutableStateOf("") }
    var logoutFailed by rememberSaveable { mutableStateOf(false) }
    var logoutInProgress by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            name = ""
            currentPassword = ""
            newPassword = ""
            withdrawalPassword = ""
            businessNumber = ""
            company = ""
            representative = ""
            recipient = ""
            addressLabel = ""
            recipientPhone = ""
            zipCode = ""
            address = ""
            addressDetail = ""
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = EumSpacing.x20, vertical = EumSpacing.x16),
        verticalArrangement = Arrangement.spacedBy(EumSpacing.x12),
    ) {
        item { OutlinedButton(onClick = onBack) { Text("뒤로") } }
        item { Text(titleFor(initialPage), style = MaterialTheme.typography.headlineSmall) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(EumSpacing.x8)) {
                AccountPage.entries.filter { it != initialPage }.forEach { page ->
                    OutlinedButton(onClick = { onOpenPage(page) }, modifier = Modifier.fillMaxWidth()) { Text(titleFor(page)) }
                }
            }
        }
        if (state.loading) item { CircularProgressIndicator() }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        state.message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
        when (initialPage) {
            AccountPage.PROFILE -> {
                val profile = state.profile
                if (profile == null) {
                    item { Text("내 정보를 불러오는 중입니다.") }
                } else {
                    item { Text("이메일: ${profile.email}") }
                    profile.phone?.let { phone -> item { Text("연락처: $phone") } }
                    item {
                        OutlinedTextField(name.ifEmpty { profile.name }, { name = it }, label = { Text("이름") }, modifier = Modifier.fillMaxWidth())
                    }
                    item { Button(onClick = { actions.changeName(name.ifEmpty { profile.name }) }) { Text("이름 저장") } }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(EumSpacing.x8)) {
                            Checkbox(profile.marketingAgreed, actions.changeMarketingConsent)
                            Text("마케팅 정보 수신 동의")
                        }
                    }
                    if (profile.hasPassword) item { OutlinedTextField(currentPassword, { currentPassword = it }, label = { Text("현재 비밀번호") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(newPassword, { newPassword = it }, label = { Text(if (profile.hasPassword) "새 비밀번호" else "비밀번호 설정") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth()) }
                    item {
                        Button(onClick = {
                            actions.changePassword(currentPassword, newPassword)
                            currentPassword = ""
                            newPassword = ""
                        }) { Text("비밀번호 변경") }
                    }
                    item {
                        OutlinedButton(
                            enabled = !logoutInProgress,
                            onClick = {
                                scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                    logoutFailed = false
                                    logoutInProgress = true
                                    try {
                                        onLogout()
                                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        logoutFailed = true
                                    } finally {
                                        logoutInProgress = false
                                    }
                                }
                            },
                        ) { Text("로그아웃") }
                        if (logoutFailed) {
                            Text(stringResource(R.string.account_logout_error), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            AccountPage.SOCIAL -> {
                listOf("kakao", "google").forEach { provider ->
                    item {
                        Button(
                            onClick = {
                                scope.launch {
                                    onLinkSocial(provider)?.let { token -> actions.linkSocialAccount(provider, token) }
                                }
                            },
                            enabled = socialAvailability[provider] == true,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (provider == "kakao") "카카오 계정 연결" else "Google 계정 연결") }
                    }
                }
                if (state.socialAccounts.isEmpty()) item { Text("연결된 소셜 계정이 없습니다.") }
                items(state.socialAccounts) { account ->
                    Column(verticalArrangement = Arrangement.spacedBy(EumSpacing.x4)) {
                        Text(account.provider)
                        Text(account.email ?: "이메일 정보 없음")
                        Text(account.linkedAt)
                        OutlinedButton(onClick = { actions.unlinkSocialAccount(account.provider.lowercase()) }) { Text("연결 해제") }
                    }
                }
            }

            AccountPage.BUSINESS -> {
                state.business?.let { business ->
                    if (business.status != com.nativelap.eumshoppingmall.core.model.BusinessStatus.UNKNOWN) {
                        item { Text("상태: ${business.status.label()}") }
                    }
                    item { Text("사업자등록번호: ${business.businessRegistrationNumber}") }
                    business.rejectReason?.let { reason -> item { Text("반려 사유: $reason") } }
                }
                item { OutlinedTextField(businessNumber, { businessNumber = it }, label = { Text("사업자등록번호") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(company, { company = it }, label = { Text("상호") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(representative, { representative = it }, label = { Text("대표자") }, modifier = Modifier.fillMaxWidth()) }
                item { Button(onClick = { actions.saveBusiness(businessNumber, company, representative) }) { Text("사업자 정보 신청·수정") } }
                item { OutlinedButton(onClick = actions.removeBusiness) { Text("사업자 정보 해지") } }
            }

            AccountPage.ADDRESSES -> {
                items(state.addresses) { addressItem ->
                    Column(verticalArrangement = Arrangement.spacedBy(EumSpacing.x4)) {
                        Text("${addressItem.label} · ${addressItem.recipient}")
                        Text("${addressItem.zipCode} ${addressItem.address} ${addressItem.addressDetail.orEmpty()}")
                        Text(addressItem.recipientPhone)
                        OutlinedButton(onClick = {
                            editingAddressId = addressItem.id
                            addressLabel = addressItem.label
                            recipient = addressItem.recipient
                            recipientPhone = addressItem.recipientPhone
                            zipCode = addressItem.zipCode
                            address = addressItem.address
                            addressDetail = addressItem.addressDetail.orEmpty()
                            isDefaultAddress = addressItem.isDefault
                        }) { Text("수정") }
                        OutlinedButton(onClick = { actions.removeAddress(addressItem.id) }) { Text("삭제") }
                    }
                }
                item { Text("배송지 ${state.addresses.size}/10") }
                item { OutlinedTextField(addressLabel, { addressLabel = it }, label = { Text("배송지 이름") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(recipient, { recipient = it }, label = { Text("받는 분") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(recipientPhone, { recipientPhone = it }, label = { Text("연락처") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(zipCode, { zipCode = it }, label = { Text("우편번호") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(address, { address = it }, label = { Text("주소") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(addressDetail, { addressDetail = it }, label = { Text("상세 주소") }, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(isDefaultAddress, { isDefaultAddress = it })
                        Text("기본 배송지")
                    }
                }
                item {
                    Button(onClick = {
                        actions.saveAddress(
                            AddressInput(addressLabel, recipient, recipientPhone, zipCode, address, addressDetail.ifBlank { null }, isDefaultAddress || state.addresses.isEmpty()),
                            editingAddressId,
                        )
                        editingAddressId = null
                    }, enabled = editingAddressId != null || state.addresses.size < 10) { Text(if (editingAddressId == null) "배송지 추가" else "배송지 수정") }
                }
                if (editingAddressId != null) item { OutlinedButton(onClick = { editingAddressId = null }) { Text("수정 취소") } }
            }

            AccountPage.COUPONS -> {
                item { OutlinedTextField(code, { code = it }, label = { Text("쿠폰 코드") }, modifier = Modifier.fillMaxWidth()) }
                item { Button(onClick = { actions.redeem(code) }) { Text("코드 등록") } }
                if (state.coupons.isEmpty() && !state.loading) item { Text("보유한 쿠폰이 없습니다.") }
                items(state.coupons) { coupon ->
                    Text(
                        listOfNotNull(coupon.name, coupon.status.labelOrNull(), coupon.expiresAt.takeIf(String::isNotBlank)).joinToString(" · "),
                    )
                }
            }

            AccountPage.OFFERS -> {
                if (state.offers.isEmpty() && !state.loading) item { Text("받을 수 있는 쿠폰이 없습니다.") }
                items(state.offers) { offer ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(listOfNotNull(offer.name, offer.issueMethod.labelOrNull()).joinToString(" · "))
                        Button(onClick = { actions.claimCoupon(offer.id) }, enabled = !offer.acquired && offer.issueMethod == com.nativelap.eumshoppingmall.core.model.CouponIssueMethod.DOWNLOAD) { Text("받기") }
                    }
                }
            }

            AccountPage.POINTS -> {
                state.points?.let { points ->
                    item { Text("사용 가능 적립금: ${points.balance}원") }
                    if (points.history.isEmpty()) item { Text("적립금 내역이 없습니다.") }
                    items(points.history) { entry -> Text("${entry.description} · ${entry.amount} · ${entry.occurredAt}") }
                    if (points.page + 1 < points.totalPages) item { OutlinedButton(onClick = actions.loadNextPointsPage) { Text("더 보기") } }
                }
            }

            AccountPage.WITHDRAWAL -> {
                state.withdrawal?.let { check ->
                    item { Text("진행 중 주문: ${check.activeOrderCount}") }
                    if (!check.withdrawable) item { Text("진행 중인 주문이 완료된 후 탈퇴할 수 있습니다.") }
                    if (check.passwordRequired) item { OutlinedTextField(withdrawalPassword, { withdrawalPassword = it }, label = { Text("현재 비밀번호") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth()) }
                    item {
                        Button(
                            onClick = {
                                actions.withdraw(withdrawalPassword.takeIf { check.passwordRequired })
                                withdrawalPassword = ""
                            },
                            enabled = check.withdrawable && !state.withdrawing,
                        ) { Text("회원 탈퇴") }
                    }
                }
            }
        }
    }
}

private fun com.nativelap.eumshoppingmall.core.model.BusinessStatus.label(): String = when (this) {
    com.nativelap.eumshoppingmall.core.model.BusinessStatus.PENDING -> "심사 중"
    com.nativelap.eumshoppingmall.core.model.BusinessStatus.APPROVED -> "승인"
    com.nativelap.eumshoppingmall.core.model.BusinessStatus.REJECTED -> "반려"
    com.nativelap.eumshoppingmall.core.model.BusinessStatus.UNKNOWN -> ""
}

private fun com.nativelap.eumshoppingmall.core.model.CouponStatus.labelOrNull(): String? = when (this) {
    com.nativelap.eumshoppingmall.core.model.CouponStatus.AVAILABLE -> "사용 가능"
    com.nativelap.eumshoppingmall.core.model.CouponStatus.PAUSED -> "일시 중지"
    com.nativelap.eumshoppingmall.core.model.CouponStatus.USED -> "사용 완료"
    com.nativelap.eumshoppingmall.core.model.CouponStatus.EXPIRED -> "만료"
    com.nativelap.eumshoppingmall.core.model.CouponStatus.UNKNOWN -> null
}

private fun com.nativelap.eumshoppingmall.core.model.CouponIssueMethod.labelOrNull(): String? = when (this) {
    com.nativelap.eumshoppingmall.core.model.CouponIssueMethod.AUTOMATIC -> "자동 발급"
    com.nativelap.eumshoppingmall.core.model.CouponIssueMethod.DOWNLOAD -> "받기"
    com.nativelap.eumshoppingmall.core.model.CouponIssueMethod.CODE -> "코드 등록"
    com.nativelap.eumshoppingmall.core.model.CouponIssueMethod.ADMIN -> "관리자 발급"
    com.nativelap.eumshoppingmall.core.model.CouponIssueMethod.UNKNOWN -> null
}

private fun titleFor(page: AccountPage): String = when (page) {
    AccountPage.PROFILE -> "내 정보"
    AccountPage.SOCIAL -> "소셜 계정"
    AccountPage.BUSINESS -> "사업자 회원"
    AccountPage.ADDRESSES -> "배송지"
    AccountPage.COUPONS -> "쿠폰"
    AccountPage.OFFERS -> "쿠폰 받기"
    AccountPage.POINTS -> "적립금"
    AccountPage.WITHDRAWAL -> "회원 탈퇴"
}
