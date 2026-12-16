package com.nativelap.eumshoppingmall.feature.support.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nativelap.eumshoppingmall.feature.support.viewmodel.InquirySubmitState
import com.nativelap.eumshoppingmall.feature.support.viewmodel.LoadState
import com.nativelap.eumshoppingmall.feature.support.viewmodel.PrivacyConsentPolicyState
import com.nativelap.eumshoppingmall.feature.support.viewmodel.SupportApiUiState
import com.nativelap.eumshoppingmall.feature.support.viewmodel.isGuestInquirySubmissionAllowed
import com.nativelap.eumshoppingmall.ui.audit.components.UiAuditPrimaryButton
import com.nativelap.eumshoppingmall.ui.audit.components.UiAuditScreenScaffold
import com.nativelap.eumshoppingmall.ui.audit.components.UiAuditSectionCard
import com.nativelap.eumshoppingmall.ui.audit.components.UiAuditTextField
import com.nativelap.eumshoppingmall.ui.theme.EumRadius
import com.nativelap.eumshoppingmall.ui.theme.EumSpacing
import com.nativelap.eumshoppingmall.ui.theme.eumColors

@Composable
internal fun CustomerSupportScreen(
    state: SupportApiUiState,
    query: String,
    categories: List<String>,
    selectedCategory: String,
    expandedFaqIds: Set<Long>,
    onBack: () -> Unit,
    onWrite: () -> Unit,
    onNoticeClick: (Long?) -> Unit,
    onCallClick: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onFaqToggle: (Long) -> Unit,
) {
    UiAuditScreenScaffold("고객센터", onBack) { padding ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding).padding(top = EumSpacing.x24, bottom = EumSpacing.x40),
            verticalArrangement = Arrangement.spacedBy(EumSpacing.x24),
        ) {
            Surface(
                shape = RoundedCornerShape(EumRadius.x12),
                color = MaterialTheme.eumColors.surface,
                border = BorderStroke(EumSpacing.x1, MaterialTheme.eumColors.line),
            ) {
                Column(Modifier.fillMaxWidth().padding(EumSpacing.x20), verticalArrangement = Arrangement.spacedBy(EumSpacing.x12)) {
                    Text("고객센터", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.eumColors.textSecondary)
                    when (val company = state.supportCompany) {
                        LoadState.Loading -> Text("고객센터 연락처를 불러오는 중…")

                        LoadState.Empty -> Text("고객센터 정보를 준비 중입니다.")

                        is LoadState.Error -> Text("고객센터 정보를 불러오지 못했습니다.")

                        is LoadState.Data -> {
                            val displayedPhone = company.value.customerCenterPhone?.takeIf(String::isNotBlank)
                            val hours = company.value.customerCenterHours?.takeIf(String::isNotBlank)
                            val displayedDialNumber = normalizeCustomerCenterNumber(displayedPhone)
                            val dialNumber = displayedDialNumber?.let { displayed ->
                                normalizeCustomerCenterNumber(company.value.customerCenterTel)?.takeIf { telNumber -> telNumber == displayed } ?: displayed
                            }
                            if (displayedPhone == null && hours == null) {
                                Text("고객센터 정보를 준비 중입니다.")
                            } else {
                                displayedPhone?.let { Text(it, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.eumColors.textPrimary) }
                                hours?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.eumColors.textSecondary) }
                                if (dialNumber != null) Button(onClick = { onCallClick(dialNumber) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("전화 걸기") }
                            }
                        }
                    }
                    Button(onClick = onWrite, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("1:1 문의하기") }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(EumSpacing.x12)) {
                Text("공지사항", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.eumColors.textPrimary)
                when {
                    state.selectedNotice != null -> {
                        TextButton(onClick = { onNoticeClick(null) }) { Text("공지 목록") }
                        when (val detail = state.selectedNotice) {
                            LoadState.Loading -> Text("불러오는 중…")
                            LoadState.Empty -> Text("등록된 공지가 없습니다.")
                            is LoadState.Error -> Text(detail.message)
                            is LoadState.Data -> UiAuditSectionCard(detail.value.title, detail.value.content.orEmpty(), descriptionMaxLines = Int.MAX_VALUE)
                            null -> Unit
                        }
                    }

                    else -> when (val notices = state.notices) {
                        LoadState.Loading -> Text("불러오는 중…")

                        LoadState.Empty -> Text("등록된 공지가 없습니다.")

                        is LoadState.Error -> Text(notices.message)

                        is LoadState.Data -> notices.value.forEach { notice ->
                            Column(Modifier.fillMaxWidth().clickable { onNoticeClick(notice.id) }.padding(vertical = EumSpacing.x8)) {
                                Text(notice.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.eumColors.textPrimary)
                                notice.publishedAt?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.eumColors.textSecondary) }
                            }
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(EumSpacing.x12)) {
                Text("자주 묻는 질문", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.eumColors.textPrimary)
                UiAuditTextField("FAQ 검색", query, "검색어를 입력해 주세요", onQueryChange)
                if (query.isBlank()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(EumSpacing.x8)) {
                        categories.forEach { category ->
                            val isSelected = selectedCategory == category
                            Surface(
                                modifier = Modifier.clickable(role = Role.RadioButton, onClick = { onCategorySelected(category) }).semantics { selected = isSelected },
                                shape = RoundedCornerShape(EumRadius.capsule),
                                color = if (isSelected) MaterialTheme.eumColors.textPrimary else MaterialTheme.eumColors.surface,
                                border = if (isSelected) null else BorderStroke(EumSpacing.x1, MaterialTheme.eumColors.lineStrong),
                            ) { Text(category, Modifier.padding(horizontal = EumSpacing.x12, vertical = EumSpacing.x8), color = if (isSelected) MaterialTheme.eumColors.inverse else MaterialTheme.eumColors.textPrimary) }
                        }
                    }
                }
                when (val faqs = state.faqs) {
                    LoadState.Loading -> Text("불러오는 중…")

                    LoadState.Empty -> Text("등록된 FAQ가 없습니다.")

                    is LoadState.Error -> Text(faqs.message)

                    is LoadState.Data -> {
                        val visibleFaqs = faqs.value.filter { faq ->
                            (selectedCategory == "전체" || faq.category.isNullOrBlank() || faq.category == selectedCategory) &&
                                (query.isBlank() || faq.question.contains(query, true) || faq.answer.contains(query, true))
                        }
                        if (query.isNotBlank()) Text("검색 결과 ${visibleFaqs.size}건", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.eumColors.textSecondary)
                        if (visibleFaqs.isEmpty()) Text("검색 결과가 없습니다. 다른 단어로 검색하거나 1:1 문의를 남겨 주세요.")
                        visibleFaqs.forEach { faq ->
                            Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { onFaqToggle(faq.id) }.semantics { selected = faq.id in expandedFaqIds }.padding(vertical = EumSpacing.x12)) {
                                Text("Q  ${faq.question}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.eumColors.textPrimary)
                                if (faq.id in expandedFaqIds) Text("A  ${faq.answer}", Modifier.padding(top = EumSpacing.x12), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.eumColors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun normalizeCustomerCenterNumber(rawNumber: String?): String? {
    val normalizedInput = rawNumber?.trim()?.takeIf(String::isNotBlank) ?: return null
    val hasInternationalPrefix = normalizedInput.startsWith("+")
    if (!Regex("^[+0-9()\\s-]+$").matches(normalizedInput) || normalizedInput.drop(1).contains('+')) return null
    val digitsOnly = normalizedInput.filter(Char::isDigit)
    if (digitsOnly.length !in 8..15) return null
    return if (hasInternationalPrefix) "+$digitsOnly" else digitsOnly
}

@Composable
internal fun InquiryWriteContent(
    type: String,
    title: String,
    content: String,
    phone: String,
    email: String,
    privacyAgreed: Boolean,
    privacyConsentPolicy: PrivacyConsentPolicyState,
    submitState: InquirySubmitState,
    validationMessage: String,
    onBack: () -> Unit,
    onTypeChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPrivacyChange: (Boolean) -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    onPrivacyPolicyRetry: () -> Unit,
    onSubmit: () -> Unit,
) {
    UiAuditScreenScaffold(
        title = "1:1 문의하기",
        onBackClick = onBack,
        bottomActionLabel = "문의 등록",
        onBottomActionClick = onSubmit,
        isBottomActionEnabled = isGuestInquirySubmissionAllowed(
            type,
            title,
            content,
            phone,
            email,
            privacyAgreed,
            privacyConsentPolicy,
            submitState,
        ),
    ) { padding ->
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding).padding(top = EumSpacing.x20, bottom = EumSpacing.x40), verticalArrangement = Arrangement.spacedBy(EumSpacing.x16)) {
            Text("문의 내용을 남겨 주시면 확인 후 답변드릴게요.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.eumColors.textSecondary)
            Text("현재는 비회원 문의 접수를 이용할 수 있습니다.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.eumColors.textSecondary)
            Text("문의 유형", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.eumColors.textPrimary)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(EumSpacing.x8)) {
                listOf("주문/결제", "배송", "상품", "기타").forEach { typeOption ->
                    val isTypeSelected = type == typeOption
                    Surface(
                        modifier = Modifier.clickable(role = Role.RadioButton) { onTypeChange(typeOption) }.semantics { selected = isTypeSelected },
                        shape = RoundedCornerShape(EumRadius.capsule),
                        color = if (isTypeSelected) MaterialTheme.eumColors.textPrimary else MaterialTheme.eumColors.surface,
                        border = if (isTypeSelected) null else BorderStroke(EumSpacing.x1, MaterialTheme.eumColors.lineStrong),
                    ) {
                        Text(typeOption, Modifier.padding(horizontal = EumSpacing.x12, vertical = EumSpacing.x8), color = if (isTypeSelected) MaterialTheme.eumColors.inverse else MaterialTheme.eumColors.textPrimary)
                    }
                }
            }
            UiAuditTextField("제목", title, "문의 제목을 입력해 주세요", onTitleChange)
            UiAuditTextField("문의 내용", content, "문의 내용을 입력해 주세요", onContentChange, minHeight = EumSpacing.x150, maxLines = 8)
            Text("${content.length}/5,000", Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.eumColors.textSecondary)
            UiAuditTextField("연락처 전화번호", phone, "전화번호", onPhoneChange)
            UiAuditTextField("연락처 이메일", email, "이메일", onEmailChange)
            when (privacyConsentPolicy) {
                PrivacyConsentPolicyState.Loading -> Text("개인정보처리방침을 확인하고 있습니다. 확인이 끝날 때까지 문의를 접수할 수 없습니다.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.eumColors.textSecondary)

                PrivacyConsentPolicyState.NotRegistered -> Text("개인정보처리방침이 등록되지 않아 문의를 접수할 수 없습니다.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)

                PrivacyConsentPolicyState.EmptyBody -> Text("개인정보처리방침 내용이 비어 있어 문의를 접수할 수 없습니다.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)

                PrivacyConsentPolicyState.Error -> {
                    Text("개인정보처리방침을 불러오지 못해 문의를 접수할 수 없습니다. 다시 시도해 주세요.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    TextButton(
                        onClick = onPrivacyPolicyRetry,
                        modifier = Modifier.heightIn(min = EumSpacing.x52),
                    ) { Text("개인정보처리방침 다시 확인") }
                }

                is PrivacyConsentPolicyState.Available -> Text("개인정보처리방침을 확인했습니다.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.eumColors.textSecondary)
            }
            Row(
                Modifier.fillMaxWidth().toggleable(
                    value = privacyAgreed,
                    enabled = privacyConsentPolicy is PrivacyConsentPolicyState.Available,
                    role = Role.Checkbox,
                    onValueChange = onPrivacyChange,
                ).padding(vertical = EumSpacing.x8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = privacyAgreed, onCheckedChange = null)
                Text("문의 답변을 위해 개인정보를 수집·이용하는 데 동의합니다.", Modifier.padding(start = EumSpacing.x8), style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onPrivacyPolicyClick) { Text("개인정보처리방침에서 수집 항목과 보유 기간 확인") }
            Text("사진 첨부는 현재 문의 접수에서 지원하지 않습니다.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.eumColors.textSecondary)
            if (validationMessage.isNotEmpty()) Text(validationMessage, color = MaterialTheme.colorScheme.error)
            when (submitState) {
                InquirySubmitState.Idle -> Unit

                InquirySubmitState.Submitting -> Row(horizontalArrangement = Arrangement.spacedBy(EumSpacing.x8), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Text("접수 중…")
                }

                is InquirySubmitState.Error -> Text(submitState.message, color = MaterialTheme.colorScheme.error)

                is InquirySubmitState.Accepted -> UiAuditSectionCard("문의가 접수되었습니다", "접수번호 ${submitState.receipt.id} · ${submitState.receipt.status}")
            }
        }
    }
}

@Composable
internal fun PublicContentContent(title: String, state: SupportApiUiState, legalType: String?, fixedCode: String?, companyInfo: Boolean, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(EumSpacing.x20), verticalArrangement = Arrangement.spacedBy(EumSpacing.x12)) {
        Button(onClick = onBack) { Text("뒤로") }
        Text(title, style = MaterialTheme.typography.headlineMedium)
        when {
            legalType != null -> {
                val legalDocument = state.legalDocument
                val isPlaceholderGuide = legalType == "guide" &&
                    (legalDocument as? LoadState.Data)?.value?.content?.let(::isDevelopmentPlaceholderContent) == true
                when (val document = legalDocument) {
                    null, LoadState.Loading -> Text("불러오는 중…")

                    LoadState.Empty -> Text("등록된 문서가 없습니다.")

                    is LoadState.Error -> Text(document.message)

                    is LoadState.Data -> if (isPlaceholderGuide) {
                        UiAuditSectionCard(
                            "이용안내 준비 중",
                            "현재 서버가 개발용 예시를 제공하고 있어 실제 이용안내로 사용할 수 없습니다. 운영 안내가 준비되면 다시 확인해 주세요.",
                        )
                    } else {
                        Text(document.value.content?.takeIf(String::isNotBlank) ?: "문서 내용을 준비 중입니다.")
                    }
                }
                if (!isPlaceholderGuide) {
                    Text("문서 버전", style = MaterialTheme.typography.titleLarge)
                    when (val versions = state.legalDocumentVersions) {
                        null, LoadState.Loading -> Text("문서 버전을 불러오는 중…")
                        LoadState.Empty -> Text("등록된 문서 버전이 없습니다.")
                        is LoadState.Error -> Text("문서 본문은 표시했지만 버전 이력을 불러오지 못했습니다.")
                        is LoadState.Data -> versions.value.forEach { version -> Text("${version.title} · ${version.version} · ${version.effectiveAt}") }
                    }
                }
            }

            companyInfo -> {
                when (val company = state.companyInfo) {
                    null, LoadState.Loading -> Text("불러오는 중…")

                    LoadState.Empty -> Text("회사 정보를 준비 중입니다.")

                    is LoadState.Error -> Text(company.message)

                    is LoadState.Data -> {
                        val info = company.value
                        val values = listOf(info.companyName, info.representative, info.businessRegistrationNumber, info.mailOrderSalesNumber, info.address, info.email, info.privacyOfficer, info.customerCenterPhone, info.customerCenterHours).filterNotNull().filter(String::isNotBlank)
                        if (values.isEmpty()) Text("회사 정보를 준비 중입니다.") else values.forEach { Text(it) }
                    }
                }
                when (val about = state.companyContent) {
                    null, LoadState.Loading -> Text("회사 소개를 불러오는 중…")

                    LoadState.Empty -> Text("회사 소개를 준비 중입니다.")

                    is LoadState.Error -> Text(about.message)

                    is LoadState.Data -> {
                        if (about.value.title.isNullOrBlank() && about.value.body.isNullOrBlank()) {
                            Text("회사 소개를 준비 중입니다.")
                        } else {
                            about.value.title?.takeIf(String::isNotBlank)?.let { Text(it, style = MaterialTheme.typography.titleLarge) }
                            Text(about.value.body.orEmpty())
                        }
                    }
                }
            }

            fixedCode != null -> when (val content = state.fixedContent) {
                null, LoadState.Loading -> Text("불러오는 중…")

                LoadState.Empty -> Text("내용을 준비 중입니다.")

                is LoadState.Error -> Text(content.message)

                is LoadState.Data -> {
                    if (content.value.title.isNullOrBlank() && content.value.body.isNullOrBlank()) {
                        Text("내용을 준비 중입니다.")
                    } else {
                        content.value.title?.takeIf(String::isNotBlank)?.let { Text(it, style = MaterialTheme.typography.titleLarge) }
                        Text(content.value.body.orEmpty())
                    }
                }
            }
        }
    }
}

internal fun isDevelopmentPlaceholderContent(content: String?): Boolean = content?.let {
    "개발용 목데이터입니다." in it || "실제 약관이 아닙니다." in it
} == true

@Composable
internal fun MemberInquiryPendingContent(onBack: () -> Unit, onWriteGuestInquiry: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(EumSpacing.x20), verticalArrangement = Arrangement.spacedBy(EumSpacing.x16)) {
        Button(onClick = onBack) { Text("뒤로") }
        Text("회원 문의 내역", style = MaterialTheme.typography.headlineMedium)
        Text("회원 문의 조회 API는 서버 계약을 기다리고 있습니다. 비회원 문의 접수는 지금 이용할 수 있습니다.")
        Button(onClick = onWriteGuestInquiry) { Text("1:1 문의하기") }
    }
}
