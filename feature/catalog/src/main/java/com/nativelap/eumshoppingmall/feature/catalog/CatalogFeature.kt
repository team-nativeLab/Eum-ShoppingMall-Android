package com.nativelap.eumshoppingmall.feature.catalog

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.nativelap.eumshoppingmall.core.domain.catalog.GetProductDetailUseCase
import com.nativelap.eumshoppingmall.core.domain.catalog.GetRelatedProductsUseCase
import com.nativelap.eumshoppingmall.core.domain.catalog.GetShippingLegalDocumentUseCase
import com.nativelap.eumshoppingmall.core.domain.catalog.GetShippingPolicyUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.CreateProductQuestionUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.DeleteProductQuestionUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.GetProductQuestionPageUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.ReviewFailure
import com.nativelap.eumshoppingmall.core.model.catalog.LegalDocument
import com.nativelap.eumshoppingmall.core.model.catalog.ProductDetail
import com.nativelap.eumshoppingmall.core.model.catalog.ProductImage
import com.nativelap.eumshoppingmall.core.model.catalog.ProductSummary
import com.nativelap.eumshoppingmall.core.model.catalog.ShippingPolicy
import com.nativelap.eumshoppingmall.core.model.reviews.ProductQuestion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface CatalogDetailState {
    data object Loading : CatalogDetailState
    data class Ready(
        val product: ProductDetail,
        val related: List<ProductSummary>,
        val shipping: ShippingPolicy?,
        val shippingDocument: LegalDocument?,
        val questions: List<ProductQuestion>,
        val questionPage: Int,
        val questionHasNext: Boolean,
        val questionPageSize: Int,
        val questionTotalElements: Long,
        val questionTotalPages: Int,
        val questionLoadingMore: Boolean = false,
        val questionLoadMoreFailed: Boolean = false,
        val shippingPolicyFailed: Boolean = false,
        val shippingDocumentFailed: Boolean = false,
        val relatedFailed: Boolean = false,
        val questionsFailed: Boolean = false,
    ) : CatalogDetailState
    data object Failure : CatalogDetailState
}

sealed interface ProductQuestionState {
    data object Idle : ProductQuestionState
    data object Submitting : ProductQuestionState
    data class Submitted(val question: ProductQuestion) : ProductQuestionState
    data object Deleted : ProductQuestionState
    data class Failed(val message: String, val requiresLogin: Boolean = false) : ProductQuestionState
}

class CatalogFeatureViewModel(
    private val getDetail: GetProductDetailUseCase,
    private val getRelated: GetRelatedProductsUseCase,
    private val getShipping: GetShippingPolicyUseCase,
    private val getShippingDocument: GetShippingLegalDocumentUseCase,
    private val getQuestionPage: GetProductQuestionPageUseCase,
    private val createQuestionUseCase: CreateProductQuestionUseCase,
    private val deleteQuestionUseCase: DeleteProductQuestionUseCase,
) : ViewModel() {
    private val mutableState = MutableStateFlow<CatalogDetailState>(CatalogDetailState.Loading)
    val state: StateFlow<CatalogDetailState> = mutableState.asStateFlow()
    private val mutableQuestionState = MutableStateFlow<ProductQuestionState>(ProductQuestionState.Idle)
    val questionState: StateFlow<ProductQuestionState> = mutableQuestionState.asStateFlow()
    private val mutableQuestionProductName = MutableStateFlow<String?>(null)
    val questionProductName: StateFlow<String?> = mutableQuestionProductName.asStateFlow()
    private var lastLoginState: Boolean? = null
    private var loadGeneration = 0L

    fun onLoginStateChanged(productId: Long, isLoggedIn: Boolean) {
        if (lastLoginState == isLoggedIn) return
        val previousLoginState = lastLoginState
        lastLoginState = isLoggedIn
        if (previousLoginState == null) return
        loadGeneration += 1
        if (!isLoggedIn) {
            val current = mutableState.value as? CatalogDetailState.Ready
            if (current != null) {
                mutableState.value = current.copy(
                    questions = emptyList(),
                    questionPage = 0,
                    questionHasNext = false,
                    questionPageSize = 0,
                    questionTotalElements = 0L,
                    questionTotalPages = 0,
                    questionLoadingMore = false,
                    questionLoadMoreFailed = false,
                )
            }
            clearQuestionState()
            load(productId)
        }
    }

    fun loadQuestionProductName(productId: Long) {
        viewModelScope.launch {
            mutableQuestionProductName.value = try {
                getDetail(productId).name
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        }
    }

    fun load(productId: Long) {
        val generation = ++loadGeneration
        viewModelScope.launch {
            mutableState.value = CatalogDetailState.Loading
            try {
                val product = getDetail(productId)
                val relatedResult = getOptionalResult { getRelated(productId) }
                val shippingResult = getOptionalResult { getShipping() }
                val legalResult = getOptionalResult { getShippingDocument() }
                val questionsResult = getOptionalResult { getQuestionPage(productId, 0) }
                if (generation != loadGeneration) return@launch
                mutableState.value = CatalogDetailState.Ready(
                    product = product,
                    related = relatedResult.value.orEmpty(),
                    shipping = shippingResult.value,
                    shippingDocument = legalResult.value,
                    shippingPolicyFailed = shippingResult.failed,
                    shippingDocumentFailed = legalResult.failed,
                    relatedFailed = relatedResult.failed,
                    questionsFailed = questionsResult.failed,
                    questions = questionsResult.value?.items.orEmpty(),
                    questionPage = questionsResult.value?.page ?: 0,
                    questionHasNext = questionsResult.value?.hasNext == true,
                    questionPageSize = questionsResult.value?.size ?: 0,
                    questionTotalElements = questionsResult.value?.totalElements ?: 0L,
                    questionTotalPages = questionsResult.value?.totalPages ?: 0,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (generation == loadGeneration) mutableState.value = CatalogDetailState.Failure
            }
        }
    }

    fun loadMoreQuestions(productId: Long) {
        val current = mutableState.value as? CatalogDetailState.Ready ?: return
        if (!current.questionHasNext || current.questionLoadingMore) return
        viewModelScope.launch {
            val before = mutableState.value as? CatalogDetailState.Ready ?: return@launch
            if (!before.questionHasNext || before.questionLoadingMore) return@launch
            val generation = loadGeneration
            mutableState.value = before.copy(questionLoadingMore = true, questionLoadMoreFailed = false)
            try {
                val nextPage = getQuestionPage(productId, before.questionPage + 1)
                val latest = mutableState.value as? CatalogDetailState.Ready ?: return@launch
                if (generation != loadGeneration || latest.questionPage != before.questionPage) return@launch
                mutableState.value = latest.copy(
                    questions = (latest.questions + nextPage.items).distinctBy { it.id },
                    questionPage = nextPage.page,
                    questionHasNext = nextPage.hasNext,
                    questionPageSize = nextPage.size,
                    questionTotalElements = nextPage.totalElements,
                    questionTotalPages = nextPage.totalPages,
                    questionLoadingMore = false,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                val latest = mutableState.value as? CatalogDetailState.Ready ?: return@launch
                mutableState.value = latest.copy(questionLoadingMore = false, questionLoadMoreFailed = true)
            }
        }
    }

    fun retryRelatedProducts(productId: Long) {
        viewModelScope.launch {
            val current = mutableState.value as? CatalogDetailState.Ready ?: return@launch
            val generation = loadGeneration
            mutableState.value = current.copy(relatedFailed = false)
            try {
                val related = getRelated(productId)
                val latest = mutableState.value as? CatalogDetailState.Ready ?: return@launch
                if (generation != loadGeneration || latest.product.id != productId) return@launch
                mutableState.value = latest.copy(related = related, relatedFailed = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                val latest = mutableState.value as? CatalogDetailState.Ready ?: return@launch
                if (generation != loadGeneration || latest.product.id != productId) return@launch
                mutableState.value = latest.copy(relatedFailed = true)
            }
        }
    }

    fun retryQuestions(productId: Long) {
        viewModelScope.launch {
            val current = mutableState.value as? CatalogDetailState.Ready ?: return@launch
            val generation = loadGeneration
            mutableState.value = current.copy(questionsFailed = false)
            try {
                val questions = getQuestionPage(productId, 0)
                val latest = mutableState.value as? CatalogDetailState.Ready ?: return@launch
                if (generation != loadGeneration || latest.product.id != productId) return@launch
                mutableState.value = latest.copy(
                    questions = questions.items,
                    questionPage = questions.page,
                    questionHasNext = questions.hasNext,
                    questionPageSize = questions.size,
                    questionTotalElements = questions.totalElements,
                    questionTotalPages = questions.totalPages,
                    questionsFailed = false,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                val latest = mutableState.value as? CatalogDetailState.Ready ?: return@launch
                if (generation != loadGeneration || latest.product.id != productId) return@launch
                mutableState.value = latest.copy(questionsFailed = true)
            }
        }
    }

    fun createQuestion(productId: Long, title: String, content: String, isPrivate: Boolean) {
        viewModelScope.launch {
            mutableQuestionState.value = ProductQuestionState.Submitting
            try {
                mutableQuestionState.value = ProductQuestionState.Submitted(
                    createQuestionUseCase(productId, title, content, isPrivate),
                )
                load(productId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: ReviewFailure) {
                mutableQuestionState.value = when (failure) {
                    ReviewFailure.Unauthorized -> ProductQuestionState.Failed("로그인 후 문의를 작성할 수 있습니다.", requiresLogin = true)
                    ReviewFailure.Network -> ProductQuestionState.Failed("네트워크 연결을 확인한 뒤 다시 시도해 주세요.")
                    ReviewFailure.Validation -> ProductQuestionState.Failed("제목과 내용을 확인해 주세요.")
                    ReviewFailure.QuestionAnswered -> ProductQuestionState.Failed("답변이 등록된 문의는 수정할 수 없습니다.")
                    ReviewFailure.AlreadyWritten, ReviewFailure.NotAllowed, ReviewFailure.Unavailable -> ProductQuestionState.Failed("문의를 등록하지 못했습니다. 다시 시도해 주세요.")
                }
            } catch (_: Exception) {
                mutableQuestionState.value = ProductQuestionState.Failed("문의를 등록하지 못했습니다. 다시 시도해 주세요.")
            }
        }
    }

    fun deleteQuestion(productId: Long, questionId: Long) {
        viewModelScope.launch {
            try {
                deleteQuestionUseCase(productId, questionId)
                mutableQuestionState.value = ProductQuestionState.Deleted
                load(productId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: ReviewFailure) {
                mutableQuestionState.value = when (failure) {
                    ReviewFailure.Unauthorized -> ProductQuestionState.Failed("로그인 후 문의를 삭제할 수 있습니다.", requiresLogin = true)
                    ReviewFailure.Network -> ProductQuestionState.Failed("네트워크 연결을 확인한 뒤 다시 시도해 주세요.")
                    ReviewFailure.QuestionAnswered -> ProductQuestionState.Failed("답변이 등록된 문의는 삭제할 수 없습니다.")
                    ReviewFailure.Validation, ReviewFailure.AlreadyWritten, ReviewFailure.NotAllowed, ReviewFailure.Unavailable -> ProductQuestionState.Failed("문의를 삭제하지 못했습니다. 다시 시도해 주세요.")
                }
            } catch (_: Exception) {
                mutableQuestionState.value = ProductQuestionState.Failed("문의를 삭제하지 못했습니다. 다시 시도해 주세요.")
            }
        }
    }

    fun clearQuestionState() {
        mutableQuestionState.value = ProductQuestionState.Idle
    }

    private suspend fun <T> getOptionalResult(block: suspend () -> T): OptionalFetch<T> = try {
        OptionalFetch(block(), false)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        OptionalFetch(null, true)
    }
}

private data class OptionalFetch<T>(val value: T?, val failed: Boolean)

internal fun questionTitleForDisplay(title: String, isPrivate: Boolean, isMine: Boolean): String = if (shouldDisplayQuestionBody(isPrivate, isMine)) title else "비공개 문의"

internal fun shouldDisplayQuestionBody(isPrivate: Boolean, isMine: Boolean): Boolean = !isPrivate || isMine

internal fun canDeleteProductQuestion(isMine: Boolean, status: String): Boolean = isMine && status == "WAITING"

internal fun shippingIslandRangeText(ranges: String): String? = ranges.trim().takeIf(String::isNotEmpty)
    ?.let { "도서산간 우편번호: $it" }

internal fun productStatusLabel(status: String): String = when (status) {
    "ON_SALE" -> "판매 중"
    "SOLD_OUT" -> "품절"
    "HIDDEN" -> "판매 중지"
    "DELETED" -> "판매 종료"
    else -> "상태 확인 필요"
}

internal fun questionStatusLabel(status: String): String = when (status) {
    "WAITING" -> "답변 대기"
    "ANSWERED" -> "답변 완료"
    else -> "상태 확인 필요"
}

internal fun shippingFeeTypeLabel(type: String?): String = when (type) {
    "DEFAULT" -> "기본 배송비 정책"
    "FREE" -> "무료 배송"
    "FIXED" -> "고정 배송비"
    "CONDITIONAL_FREE" -> "조건부 무료 배송"
    else -> "배송 안내 확인 필요"
}

internal fun localizedServerDateTime(value: String): String = try {
    OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm", Locale.KOREAN))
} catch (_: Exception) {
    try {
        LocalDateTime.parse(value).format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm", Locale.KOREAN))
    } catch (_: Exception) {
        "날짜 정보 없음"
    }
}

val catalogFeatureModule = module {
    viewModel { CatalogFeatureViewModel(get(), get(), get(), get(), get(), get(), get()) }
    viewModel { CatalogProductsViewModel(get()) }
}

private fun resolveApiImageUrl(value: String, apiBaseUrl: String): String? {
    val imageUrl = value.trim()
    val uri = Uri.parse(imageUrl)
    val baseUri = Uri.parse(apiBaseUrl)
    val imagePort = uri.port.takeIf { it >= 0 } ?: 443
    val basePort = baseUri.port.takeIf { it >= 0 } ?: 443
    val sameOrigin = uri.scheme.equals("https", ignoreCase = true) &&
        uri.host.equals(baseUri.host, ignoreCase = true) && imagePort == basePort
    return when {
        baseUri.scheme.equals("https", ignoreCase = true) && imageUrl.startsWith("/") && !imageUrl.startsWith("//") && uri.host == null -> baseUri.buildUpon().encodedPath(imageUrl).build().toString()
        sameOrigin -> imageUrl
        else -> null
    }
}

data class CatalogSkuSelection(val skuId: Long, val quantity: Int)

@Composable
fun CatalogDetailFeatureRoute(
    viewModel: CatalogFeatureViewModel,
    productId: Long,
    onBack: () -> Unit = {},
    onCart: () -> Unit = {},
    onBuyNow: (List<CatalogSkuSelection>) -> Unit = {},
    onPriceInquiry: (String) -> Unit,
    onProductClick: (Long) -> Unit = {},
    onReviewsClick: (Long) -> Unit = {},
    onReviewWriteClick: (Long) -> Unit = {},
    onQuestionWriteClick: (Long) -> Unit = {},
    isFavorite: Boolean = false,
    onFavoriteClick: (Long, Boolean) -> Unit = { _, _ -> },
    isLoggedIn: Boolean = false,
    onLoginRequired: () -> Unit = {},
    onAddToCart: suspend (List<CatalogSkuSelection>) -> Unit = {},
    imageBaseUrl: String,
) {
    val state by viewModel.state.collectAsState()
    val questionState by viewModel.questionState.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalView.current.findViewTreeLifecycleOwner()
    var hasObservedInitialResume by remember(productId, lifecycleOwner) {
        mutableStateOf(lifecycleOwner?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true)
    }
    var selected by remember(productId) { mutableStateOf(emptyMap<Long, Int>()) }
    var favorite by remember(productId, isFavorite) { mutableStateOf(isFavorite) }
    var selectedTabIndex by remember(productId) { mutableIntStateOf(0) }
    val detailListState = rememberLazyListState()
    LaunchedEffect(productId, lifecycleOwner) { viewModel.load(productId) }
    DisposableEffect(lifecycleOwner, productId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (hasObservedInitialResume) viewModel.load(productId) else hasObservedInitialResume = true
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }
    LaunchedEffect(isLoggedIn, productId) { viewModel.onLoginStateChanged(productId, isLoggedIn) }
    LaunchedEffect(questionState) { if ((questionState as? ProductQuestionState.Failed)?.requiresLogin == true) onLoginRequired() }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("뒤로") }
            TextButton(onClick = onCart) { Text("장바구니") }
        }
        PrimaryScrollableTabRow(selectedTabIndex = selectedTabIndex) {
            listOf("상품 설명", "배송 안내", "리뷰", "상품 문의").forEachIndexed { index, title ->
                Tab(selected = selectedTabIndex == index, onClick = { selectedTabIndex = index }, text = { Text(title) })
            }
        }
        when (val value = state) {
            CatalogDetailState.Loading -> CircularProgressIndicator(Modifier.padding(24.dp))

            CatalogDetailState.Failure -> Column(Modifier.padding(24.dp)) {
                Text("상품 정보를 불러오지 못했습니다.")
                Button(onClick = { viewModel.load(productId) }) { Text("다시 시도") }
            }

            is CatalogDetailState.Ready -> {
                val product = value.product
                LaunchedEffect(product.id, product.skus) {
                    if (product.skus.size == 1 && selected.isEmpty()) {
                        selected = mapOf(product.skus.single().id to 1)
                    }
                }
                LaunchedEffect(selectedTabIndex) {
                    val sectionIndex = when (selectedTabIndex) {
                        1 -> 2
                        2 -> 3
                        3 -> 4
                        else -> 0
                    }
                    detailListState.animateScrollToItem(sectionIndex)
                }
                LazyColumn(Modifier.weight(1f), state = detailListState, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("상품 이미지 (${product.images.size})", style = MaterialTheme.typography.labelMedium)
                            val detailImages = product.images.ifEmpty {
                                product.imageUrl?.let { url -> listOf(ProductImage(url)) }.orEmpty()
                            }
                            detailImages.forEach { image ->
                                val safeImageUrl = resolveApiImageUrl(image.url, imageBaseUrl)
                                var imageLoadFailed by remember(image.url) { mutableStateOf(false) }
                                if (safeImageUrl == null || imageLoadFailed) {
                                    Text("이미지를 불러올 수 없습니다.", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    AsyncImage(
                                        model = safeImageUrl,
                                        contentDescription = image.alt.ifBlank { product.name },
                                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                        contentScale = ContentScale.Crop,
                                        placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceVariant),
                                        onError = { imageLoadFailed = true },
                                    )
                                }
                            }
                            product.brand?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
                            TextButton(
                                onClick = {
                                    if (!isLoggedIn) {
                                        onLoginRequired()
                                    } else {
                                        favorite = !favorite
                                        onFavoriteClick(product.id, favorite)
                                    }
                                },
                                modifier = Modifier.semantics { contentDescription = if (favorite) "즐겨찾기 해제" else "즐겨찾기 추가" },
                            ) { Text(if (favorite) "♥ 즐겨찾기" else "♡ 즐겨찾기") }
                            Text(product.name, style = MaterialTheme.typography.headlineSmall)
                            product.rating?.let { Text("★ $it · 리뷰 ${product.reviewCount}") }
                            if (product.priceVisible) {
                                product.price?.let { Text("판매가 ${it}원", style = MaterialTheme.typography.titleLarge) }
                                product.listPrice?.let { Text("정가 ${it}원") }
                            } else {
                                Text("가격은 1:1 문의로 확인해 주세요.")
                                Button(onClick = { onPriceInquiry(product.name) }) { Text("1:1 상품 문의") }
                            }
                            Text("판매 상태 ${productStatusLabel(product.status)} · ${if (product.soldOut) "품절" else "구매 가능"}")
                            Text("배송 ${shippingFeeTypeLabel(product.shippingFeeType)} ${product.shippingFee?.let { "${it}원" }.orEmpty()}")
                            product.shippingEstimate?.let { Text("배송 예정 $it") }
                            product.description?.let { Text(it) }
                            product.specifications.forEach { specification ->
                                Text("${specification.label}: ${specification.value}")
                            }
                        }
                    }
                    item {
                        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("옵션", style = MaterialTheme.typography.titleMedium)
                            if (product.skus.isEmpty()) Text("구매 가능한 옵션 정보가 없습니다.", color = MaterialTheme.colorScheme.error)
                            product.skus.forEach { sku ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text(sku.optionName)
                                        sku.price?.let { Text("${it}원") }
                                    }
                                    if (sku.soldOut) {
                                        Text("품절")
                                    } else {
                                        TextButton(onClick = {
                                            selected = selected + (sku.id to ((selected[sku.id] ?: 0) + 1))
                                        }) { Text(if ((selected[sku.id] ?: 0) == 0) "선택" else "수량 ${selected[sku.id]}") }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("배송·교환 안내", style = MaterialTheme.typography.titleMedium)
                            value.shipping?.let {
                                Text("배송비 ${it.shippingFee}원 · 무료 배송 기준 ${it.freeShippingThreshold?.let { threshold -> "${threshold}원" } ?: "없음"}")
                                Text("반품 배송비 ${it.returnShippingFee}원 · 교환 배송비 ${it.exchangeShippingFee}원")
                                Text("원격 지역 배송비 적용 ${if (it.remoteAreaFeeEnabled) "예" else "아니요"}")
                                Text("제주 추가 배송비 ${it.jejuExtraFee}원 · 도서산간 추가 배송비 ${it.islandExtraFee}원")
                                shippingIslandRangeText(it.islandZipRanges)?.let { rangeText -> Text(rangeText) }
                                Text(if (it.combineReturnShipping) "합배송 반품 배송비 적용" else "합배송 반품 배송비 미적용")
                            }
                            if (value.shippingPolicyFailed) {
                                Text("배송 정책을 불러오지 못했습니다.", color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = { viewModel.load(product.id) }) { Text("배송 정보 다시 시도") }
                            }
                            value.shippingDocument?.let {
                                Text(it.title)
                                Text(it.body)
                            }
                            if (value.shippingDocumentFailed) {
                                Text("배송 안내 문서를 불러오지 못했습니다.", color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = { viewModel.load(product.id) }) { Text("배송 안내 다시 시도") }
                            }
                        }
                    }
                    item {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("리뷰 ${product.reviewCount}", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { onReviewsClick(product.id) }) { Text("리뷰 전체 보기") }
                            TextButton(onClick = { if (isLoggedIn) onReviewWriteClick(product.id) else onLoginRequired() }) { Text("리뷰 작성") }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("상품 문의", style = MaterialTheme.typography.titleMedium)
                            if (value.questionsFailed) {
                                Text("상품 문의를 불러오지 못했습니다.", color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = { viewModel.retryQuestions(product.id) }) { Text("문의 다시 시도") }
                            }
                            TextButton(onClick = { if (isLoggedIn) onQuestionWriteClick(product.id) else onLoginRequired() }) { Text("문의 작성") }
                        }
                    }
                    when (val questionResult = questionState) {
                        ProductQuestionState.Deleted -> item { Text("문의가 삭제되었습니다.", Modifier.padding(horizontal = 16.dp)) }
                        is ProductQuestionState.Failed -> item { Text(questionResult.message, Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error) }
                        else -> Unit
                    }
                    items(value.questions, key = { it.id }) { question ->
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text("${questionTitleForDisplay(question.title, question.isPrivate, question.isMine)} · ${questionStatusLabel(question.status)} · ${localizedServerDateTime(question.createdAt)}")
                            if (!shouldDisplayQuestionBody(question.isPrivate, question.isMine)) {
                                Text("비밀글입니다.")
                            } else {
                                question.content?.let { Text(it) }
                                question.answer?.let { Text("답변: $it") }
                            }
                            if (canDeleteProductQuestion(question.isMine, question.status)) TextButton(onClick = { viewModel.deleteQuestion(product.id, question.id) }) { Text("문의 삭제") }
                            HorizontalDivider()
                        }
                    }
                    if (value.questionHasNext || value.questionLoadMoreFailed || value.questionLoadingMore) {
                        item {
                            when {
                                value.questionLoadingMore -> CircularProgressIndicator(Modifier.padding(16.dp))
                                value.questionLoadMoreFailed -> TextButton(onClick = { viewModel.loadMoreQuestions(product.id) }) { Text("문의 더보기 다시 시도") }
                                else -> TextButton(onClick = { viewModel.loadMoreQuestions(product.id) }) { Text("문의 더보기") }
                            }
                        }
                    }
                    item {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("연관 상품", style = MaterialTheme.typography.titleMedium)
                            if (value.relatedFailed) {
                                Text("연관 상품을 불러오지 못했습니다.", color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = { viewModel.retryRelatedProducts(product.id) }) { Text("연관 상품 다시 시도") }
                            }
                            value.related.forEach { related ->
                                Text(related.name, Modifier.fillMaxWidth().clickable { onProductClick(related.id) }.padding(vertical = 8.dp))
                                if (related.priceVisible) related.price?.let { Text("${it}원") } else Text("가격 문의")
                            }
                        }
                    }
                }
                val skuSelection = selected.map { CatalogSkuSelection(it.key, it.value) }
                if (product.priceVisible) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { coroutineScope.launch { onAddToCart(skuSelection) } }, enabled = skuSelection.isNotEmpty() && !product.soldOut, modifier = Modifier.weight(1f)) { Text("장바구니 담기") }
                        Button(onClick = { onBuyNow(skuSelection) }, enabled = skuSelection.isNotEmpty() && !product.soldOut, modifier = Modifier.weight(1f)) { Text("바로 구매") }
                    }
                }
            }
        }
    }
}

@Composable
fun ProductQuestionWriteFeatureRoute(
    viewModel: CatalogFeatureViewModel,
    productId: Long,
    isLoggedIn: Boolean,
    onLoginRequired: () -> Unit,
    onBack: () -> Unit,
    onSubmitted: () -> Unit,
) {
    val state by viewModel.questionState.collectAsState()
    val productName by viewModel.questionProductName.collectAsState()
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(true) }
    var didHandleSubmission by remember(productId) { mutableStateOf(false) }
    LaunchedEffect(productId) { viewModel.loadQuestionProductName(productId) }
    LaunchedEffect(isLoggedIn) { if (!isLoggedIn) onLoginRequired() }
    LaunchedEffect(state) {
        if (state is ProductQuestionState.Submitted && !didHandleSubmission) {
            didHandleSubmission = true
            viewModel.clearQuestionState()
            onSubmitted()
        }
    }
    LaunchedEffect(state) { if ((state as? ProductQuestionState.Failed)?.requiresLogin == true) onLoginRequired() }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("뒤로") }
        Text("상품 문의 작성", style = MaterialTheme.typography.headlineSmall)
        productName?.let { Text(it) }
        OutlinedTextField(title, { title = it.take(100) }, label = { Text("제목") }, supportingText = { Text("${title.length}/100") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(content, { content = it.take(2000) }, label = { Text("내용") }, supportingText = { Text("${content.length}/2000") }, modifier = Modifier.fillMaxWidth(), minLines = 5)
        Row(Modifier.semantics { contentDescription = "비밀글 여부" }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("비밀글")
            Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
        }
        when (val value = state) {
            ProductQuestionState.Idle -> Unit
            ProductQuestionState.Submitting -> CircularProgressIndicator()
            is ProductQuestionState.Submitted -> Text("문의가 등록되었습니다.")
            ProductQuestionState.Deleted -> Unit
            is ProductQuestionState.Failed -> Text(value.message, color = MaterialTheme.colorScheme.error)
        }
        Button(onClick = {
            if (!isLoggedIn) onLoginRequired() else viewModel.createQuestion(productId, title.trim(), content.trim(), isPrivate)
        }, enabled = isLoggedIn && title.isNotBlank() && content.isNotBlank() && state !is ProductQuestionState.Submitting) { Text("등록") }
    }
}
