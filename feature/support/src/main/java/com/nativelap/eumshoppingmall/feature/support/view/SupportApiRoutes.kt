package com.nativelap.eumshoppingmall.feature.support.view

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nativelap.eumshoppingmall.core.model.CompanyInfo
import com.nativelap.eumshoppingmall.core.model.Faq
import com.nativelap.eumshoppingmall.core.model.FixedContent
import com.nativelap.eumshoppingmall.core.model.LegalDocument
import com.nativelap.eumshoppingmall.core.model.LegalDocumentVersion
import com.nativelap.eumshoppingmall.core.model.Notice
import com.nativelap.eumshoppingmall.feature.support.viewmodel.InquirySubmitState
import com.nativelap.eumshoppingmall.feature.support.viewmodel.LoadState
import com.nativelap.eumshoppingmall.feature.support.viewmodel.PrivacyConsentPolicyState
import com.nativelap.eumshoppingmall.feature.support.viewmodel.SupportApiUiState
import com.nativelap.eumshoppingmall.feature.support.viewmodel.SupportApiViewModel
import kotlinx.coroutines.flow.first
import org.koin.androidx.compose.koinViewModel

@Composable
fun SupportApiHomeRoute(onBack: () -> Unit, onWriteInquiry: () -> Unit) {
    val viewModel: SupportApiViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("전체") }
    var expandedFaqIds by remember { mutableStateOf(emptySet<Long>()) }
    val categories = remember(state.faqs) {
        val apiCategories = (state.faqs as? LoadState.Data)?.value.orEmpty().mapNotNull { faq -> faq.category?.takeIf(String::isNotBlank) }.distinct()
        listOf("전체") + apiCategories
    }
    LaunchedEffect(categories) { if (selectedCategory !in categories) selectedCategory = "전체" }
    LaunchedEffect(viewModel) { viewModel.loadSupportHome() }
    SupportApiHomeScreen(
        state = state,
        query = query,
        categories = categories,
        selectedCategory = selectedCategory,
        expandedFaqIds = expandedFaqIds,
        onBack = onBack,
        onWriteInquiry = onWriteInquiry,
        onNoticeClick = viewModel::loadNotice,
        onCallClick = { phone ->
            try {
                context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$phone".toUri()))
            } catch (_: ActivityNotFoundException) {
                Unit
            }
        },
        onQueryChange = { query = it },
        onCategorySelected = { selectedCategory = it },
        onFaqToggle = { id -> expandedFaqIds = if (id in expandedFaqIds) expandedFaqIds - id else expandedFaqIds + id },
    )
}

@Composable
fun GuestInquiryRoute(onBack: () -> Unit, onPrivacyPolicyClick: () -> Unit, prefilledProductName: String = "") {
    val viewModel: SupportApiViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var isPrivacyPolicyCheckComplete by remember(viewModel) { mutableStateOf(false) }
    LaunchedEffect(viewModel) {
        viewModel.loadPrivacyConsentPolicy()
        viewModel.uiState.first { uiState -> uiState.privacyConsentPolicy !is PrivacyConsentPolicyState.Loading }
        isPrivacyPolicyCheckComplete = true
    }
    var type by remember(prefilledProductName) { mutableStateOf(if (prefilledProductName.isBlank()) "" else "상품") }
    var title by remember(prefilledProductName) { mutableStateOf(prefilledProductName.takeIf(String::isNotBlank)?.let { "$it 가격 문의".take(200) }.orEmpty()) }
    var content by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var agreed by remember { mutableStateOf(false) }
    var validationMessage by remember { mutableStateOf("") }
    val privacyConsentPolicy = if (isPrivacyPolicyCheckComplete) state.privacyConsentPolicy else PrivacyConsentPolicyState.Loading
    InquiryWriteScreen(
        type = type,
        title = title,
        content = content,
        phone = phone,
        email = email,
        privacyAgreed = agreed,
        submitState = state.inquirySubmission,
        privacyConsentPolicy = privacyConsentPolicy,
        validationMessage = validationMessage,
        onBack = onBack,
        onTypeChange = { type = it.take(50) },
        onTitleChange = { title = it.take(200) },
        onContentChange = { content = it.take(5000) },
        onPhoneChange = { phone = it },
        onEmailChange = { email = it.take(255) },
        onPrivacyChange = { agreed = it },
        onPrivacyPolicyClick = onPrivacyPolicyClick,
        onPrivacyPolicyRetry = viewModel::loadPrivacyConsentPolicy,
        onSubmit = {
            val validation = when {
                privacyConsentPolicy !is PrivacyConsentPolicyState.Available -> "개인정보처리방침을 확인할 수 없어 문의를 접수할 수 없습니다."
                type.isBlank() || title.isBlank() || content.isBlank() -> "문의 유형, 제목, 내용을 입력해 주세요."
                phone.isBlank() && email.isBlank() -> "답변을 받을 전화번호 또는 이메일을 입력해 주세요."
                !agreed -> "개인정보 수집·이용에 동의해 주세요."
                email.isNotBlank() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "이메일 형식을 확인해 주세요."
                phone.isNotBlank() && !Regex("^\\d{2,3}-?\\d{3,4}-?\\d{4}$").matches(phone) -> "전화번호 형식을 확인해 주세요."
                else -> ""
            }
            validationMessage = validation
            if (validation.isEmpty()) viewModel.submitGuestInquiry(type, title, content, phone.ifBlank { null }, email.ifBlank { null }, privacyAgreed = agreed)
        },
    )
}

@Composable
fun PublicContentRoute(title: String, legalType: String? = null, fixedCode: String? = null, companyInfo: Boolean = false, onBack: () -> Unit) {
    val viewModel: SupportApiViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(legalType, fixedCode, companyInfo) {
        when {
            legalType != null -> viewModel.loadLegalDocument(legalType)
            companyInfo -> viewModel.loadCompany()
            fixedCode != null -> viewModel.loadFixedContent(fixedCode)
        }
    }
    PublicContentScreen(title, state, legalType, fixedCode, companyInfo, onBack)
}

@Composable
fun MemberInquiryPendingScreen(onBack: () -> Unit, onWriteGuestInquiry: () -> Unit) = MemberInquiryPendingContent(onBack, onWriteGuestInquiry)

@Composable
fun SupportApiHomeScreen(
    state: SupportApiUiState,
    query: String,
    categories: List<String>,
    selectedCategory: String,
    expandedFaqIds: Set<Long>,
    onBack: () -> Unit,
    onWriteInquiry: () -> Unit,
    onNoticeClick: (Long?) -> Unit,
    onCallClick: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onFaqToggle: (Long) -> Unit,
) = CustomerSupportScreen(state, query, categories, selectedCategory, expandedFaqIds, onBack, onWriteInquiry, onNoticeClick, onCallClick, onQueryChange, onCategorySelected, onFaqToggle)

@Composable
fun InquiryWriteScreen(
    type: String,
    title: String,
    content: String,
    phone: String,
    email: String,
    privacyAgreed: Boolean,
    submitState: InquirySubmitState,
    privacyConsentPolicy: PrivacyConsentPolicyState,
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
) = InquiryWriteContent(type, title, content, phone, email, privacyAgreed, privacyConsentPolicy, submitState, validationMessage, onBack, onTypeChange, onTitleChange, onContentChange, onPhoneChange, onEmailChange, onPrivacyChange, onPrivacyPolicyClick, onPrivacyPolicyRetry, onSubmit)

@Composable
fun PublicContentScreen(title: String, state: SupportApiUiState, legalType: String?, fixedCode: String?, companyInfo: Boolean, onBack: () -> Unit) = PublicContentContent(title, state, legalType, fixedCode, companyInfo, onBack)
