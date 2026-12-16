package com.nativelap.eumshoppingmall.feature.reviews

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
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
import com.nativelap.eumshoppingmall.core.domain.reviews.CreateReviewUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.DeleteReviewUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.GetReviewPageUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.GetReviewSummaryUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.GetReviewableItemsUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.ReportReviewUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.ReviewFailure
import com.nativelap.eumshoppingmall.core.domain.reviews.UpdateReviewUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.UploadReviewImageUseCase
import com.nativelap.eumshoppingmall.core.model.reviews.ProductReview
import com.nativelap.eumshoppingmall.core.model.reviews.ReviewImageUpload
import com.nativelap.eumshoppingmall.core.model.reviews.ReviewSummary
import com.nativelap.eumshoppingmall.core.model.reviews.ReviewableItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface ReviewsState {
    data object Loading : ReviewsState
    data class Ready(
        val summary: ReviewSummary,
        val reviews: List<ProductReview>,
        val page: Int,
        val hasNext: Boolean,
        val pageSize: Int,
        val totalElements: Long,
        val totalPages: Int,
        val loadingMore: Boolean = false,
        val loadMoreFailed: Boolean = false,
    ) : ReviewsState
    data object Failure : ReviewsState
}

sealed interface ReviewWriteState {
    data object Loading : ReviewWriteState
    data class Ready(val items: List<ReviewableItem>) : ReviewWriteState
    data object Submitting : ReviewWriteState
    data class Submitted(val review: ProductReview) : ReviewWriteState
    data class Failed(val message: String, val requiresLogin: Boolean = false) : ReviewWriteState
}

sealed interface ReviewActionState {
    data object Idle : ReviewActionState
    data object Updated : ReviewActionState
    data object Deleted : ReviewActionState
    data object Reported : ReviewActionState
    data class Failed(val message: String, val requiresLogin: Boolean = false) : ReviewActionState
}

sealed interface ReviewEditState {
    data object Loading : ReviewEditState
    data class Ready(val review: ProductReview) : ReviewEditState
    data object NotFound : ReviewEditState
    data class Failed(val message: String, val requiresLogin: Boolean = false) : ReviewEditState
}

class ReviewsFeatureViewModel(
    private val getSummary: GetReviewSummaryUseCase,
    private val getReviewPage: GetReviewPageUseCase,
    private val getReviewableItems: GetReviewableItemsUseCase,
    private val createReview: CreateReviewUseCase,
    private val updateReview: UpdateReviewUseCase,
    private val deleteReview: DeleteReviewUseCase,
    private val reportReview: ReportReviewUseCase,
    private val uploadImage: UploadReviewImageUseCase,
) : ViewModel() {
    private val mutableState = MutableStateFlow<ReviewsState>(ReviewsState.Loading)
    val state: StateFlow<ReviewsState> = mutableState.asStateFlow()
    private val mutableWriteState = MutableStateFlow<ReviewWriteState>(ReviewWriteState.Loading)
    val writeState: StateFlow<ReviewWriteState> = mutableWriteState.asStateFlow()
    private val mutableActionState = MutableStateFlow<ReviewActionState>(ReviewActionState.Idle)
    val actionState: StateFlow<ReviewActionState> = mutableActionState.asStateFlow()
    private val mutableEditState = MutableStateFlow<ReviewEditState>(ReviewEditState.Loading)
    val editState: StateFlow<ReviewEditState> = mutableEditState.asStateFlow()
    private var editLoadGeneration = 0L

    fun load(productId: Long) {
        viewModelScope.launch {
            mutableState.value = ReviewsState.Loading
            try {
                val summary = getSummary(productId)
                val firstPage = getReviewPage(productId, 0)
                mutableState.value = ReviewsState.Ready(
                    summary = summary,
                    reviews = firstPage.items,
                    page = firstPage.page,
                    hasNext = firstPage.hasNext,
                    pageSize = firstPage.size,
                    totalElements = firstPage.totalElements,
                    totalPages = firstPage.totalPages,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.value = ReviewsState.Failure
            }
        }
    }

    fun loadMoreReviews(productId: Long) {
        val current = mutableState.value as? ReviewsState.Ready ?: return
        if (!current.hasNext || current.loadingMore) return
        viewModelScope.launch {
            val before = mutableState.value as? ReviewsState.Ready ?: return@launch
            if (!before.hasNext || before.loadingMore) return@launch
            mutableState.value = before.copy(loadingMore = true, loadMoreFailed = false)
            try {
                val nextPage = getReviewPage(productId, before.page + 1)
                val latest = mutableState.value as? ReviewsState.Ready ?: return@launch
                if (latest.page != before.page) return@launch
                mutableState.value = latest.copy(
                    reviews = (latest.reviews + nextPage.items).distinctBy { it.id },
                    page = nextPage.page,
                    hasNext = nextPage.hasNext,
                    pageSize = nextPage.size,
                    totalElements = nextPage.totalElements,
                    totalPages = nextPage.totalPages,
                    loadingMore = false,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                val latest = mutableState.value as? ReviewsState.Ready ?: return@launch
                mutableState.value = latest.copy(loadingMore = false, loadMoreFailed = true)
            }
        }
    }

    fun loadReviewById(productId: Long, reviewId: Long) {
        val generation = ++editLoadGeneration
        mutableEditState.value = ReviewEditState.Loading
        mutableActionState.value = ReviewActionState.Idle
        viewModelScope.launch {
            try {
                var page = 0
                while (true) {
                    val result = getReviewPage(productId, page)
                    if (generation != editLoadGeneration) return@launch
                    result.items.firstOrNull { it.id == reviewId }?.let { review ->
                        mutableEditState.value = ReviewEditState.Ready(review)
                        return@launch
                    }
                    if (!result.hasNext) {
                        mutableEditState.value = ReviewEditState.NotFound
                        return@launch
                    }
                    val nextPage = result.page + 1
                    if (nextPage <= page || nextPage >= result.totalPages) {
                        mutableEditState.value = ReviewEditState.Failed("리뷰 페이지 정보를 확인할 수 없습니다.")
                        return@launch
                    }
                    page = nextPage
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: ReviewFailure) {
                mutableEditState.value = when (failure) {
                    ReviewFailure.Unauthorized -> ReviewEditState.Failed("로그인 후 리뷰를 수정할 수 있습니다.", requiresLogin = true)
                    ReviewFailure.Network -> ReviewEditState.Failed("네트워크 연결을 확인한 뒤 다시 시도해 주세요.")
                    else -> ReviewEditState.Failed("리뷰를 불러오지 못했습니다. 다시 시도해 주세요.")
                }
            } catch (_: Exception) {
                mutableEditState.value = ReviewEditState.Failed("리뷰를 불러오지 못했습니다. 다시 시도해 주세요.")
            }
        }
    }

    fun loadReviewableItems() {
        viewModelScope.launch {
            mutableWriteState.value = ReviewWriteState.Loading
            try {
                mutableWriteState.value = ReviewWriteState.Ready(getReviewableItems())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: ReviewFailure) {
                mutableWriteState.value = failure.toWriteState()
            } catch (_: Exception) {
                mutableWriteState.value = ReviewWriteState.Failed("작성 가능한 구매 상품을 불러오지 못했습니다.")
            }
        }
    }

    fun upload(fileName: String, mimeType: String, bytes: ByteArray, onFinished: (String?) -> Unit) {
        if (bytes.size > MAX_UPLOAD_BYTES) {
            mutableWriteState.value = ReviewWriteState.Failed("사진은 5MB 이하로 선택해 주세요.")
            onFinished(null)
            return
        }
        viewModelScope.launch {
            try {
                onFinished(uploadImage(ReviewImageUpload(fileName, mimeType, bytes)))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: ReviewFailure) {
                mutableWriteState.value = failure.toWriteState()
                onFinished(null)
            } catch (_: Exception) {
                mutableWriteState.value = ReviewWriteState.Failed("사진을 등록하지 못했습니다.")
                onFinished(null)
            }
        }
    }

    fun failUpload(onFinished: (String?) -> Unit) {
        mutableWriteState.value = ReviewWriteState.Failed("사진 파일을 읽지 못했습니다.")
        onFinished(null)
    }

    fun submit(productId: Long, orderItemId: Long, rating: Int, content: String, imageKeys: List<String>) {
        viewModelScope.launch {
            mutableWriteState.value = ReviewWriteState.Submitting
            try {
                mutableWriteState.value = ReviewWriteState.Submitted(createReview(productId, orderItemId, rating, content, imageKeys))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: ReviewFailure) {
                mutableWriteState.value = when (failure) {
                    ReviewFailure.Unauthorized -> ReviewWriteState.Failed("로그인 후 리뷰를 작성할 수 있습니다.", requiresLogin = true)
                    ReviewFailure.AlreadyWritten -> ReviewWriteState.Failed("이 주문 상품에는 이미 리뷰를 작성했습니다.")
                    ReviewFailure.NotAllowed -> ReviewWriteState.Failed("배송 완료된 주문 상품만 리뷰를 작성할 수 있습니다.")
                    ReviewFailure.QuestionAnswered -> ReviewWriteState.Failed("요청한 작업을 완료할 수 없습니다.")
                    ReviewFailure.Validation -> ReviewWriteState.Failed("별점과 리뷰 내용을 확인해 주세요.")
                    ReviewFailure.Network -> ReviewWriteState.Failed("네트워크 연결을 확인한 뒤 다시 시도해 주세요.")
                    ReviewFailure.Unavailable -> ReviewWriteState.Failed("리뷰를 등록하지 못했습니다. 다시 시도해 주세요.")
                }
            } catch (_: Exception) {
                mutableWriteState.value = ReviewWriteState.Failed("리뷰를 등록하지 못했습니다. 다시 시도해 주세요.")
            }
        }
    }

    fun edit(productId: Long, reviewId: Long, rating: Int, content: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                val updatedReview = updateReview(productId, reviewId, rating, content)
                mutableEditState.value = ReviewEditState.Ready(updatedReview)
                mutableActionState.value = ReviewActionState.Updated
                load(productId)
                onSuccess()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: ReviewFailure) {
                mutableActionState.value = failure.toActionState()
            } catch (_: Exception) {
                mutableActionState.value = ReviewActionState.Failed("리뷰를 수정하지 못했습니다. 다시 시도해 주세요.")
            }
        }
    }

    fun delete(productId: Long, reviewId: Long) {
        viewModelScope.launch {
            try {
                deleteReview(productId, reviewId)
                mutableActionState.value = ReviewActionState.Deleted
                load(productId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: ReviewFailure) {
                mutableActionState.value = failure.toActionState()
            } catch (_: Exception) {
                mutableActionState.value = ReviewActionState.Failed("리뷰를 삭제하지 못했습니다. 다시 시도해 주세요.")
            }
        }
    }

    fun report(productId: Long, reviewId: Long, reason: String) {
        viewModelScope.launch {
            try {
                reportReview(productId, reviewId, reason, null)
                mutableActionState.value = ReviewActionState.Reported
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: ReviewFailure) {
                mutableActionState.value = failure.toActionState()
            } catch (_: Exception) {
                mutableActionState.value = ReviewActionState.Failed("리뷰를 신고하지 못했습니다. 다시 시도해 주세요.")
            }
        }
    }

    private fun ReviewFailure.toActionState() = when (this) {
        ReviewFailure.Unauthorized -> ReviewActionState.Failed("로그인 후 이용할 수 있습니다.", requiresLogin = true)
        ReviewFailure.Network -> ReviewActionState.Failed("네트워크 연결을 확인한 뒤 다시 시도해 주세요.")
        ReviewFailure.AlreadyWritten -> ReviewActionState.Failed("이미 작성한 리뷰입니다.")
        ReviewFailure.NotAllowed -> ReviewActionState.Failed("이 리뷰에 허용되지 않은 작업입니다.")
        ReviewFailure.QuestionAnswered -> ReviewActionState.Failed("요청한 작업을 완료할 수 없습니다.")
        ReviewFailure.Validation -> ReviewActionState.Failed("입력 내용을 확인해 주세요.")
        ReviewFailure.Unavailable -> ReviewActionState.Failed("요청을 완료하지 못했습니다. 다시 시도해 주세요.")
    }

    private fun ReviewFailure.toWriteState() = when (this) {
        ReviewFailure.Unauthorized -> ReviewWriteState.Failed("로그인 후 리뷰를 작성할 수 있습니다.", requiresLogin = true)
        ReviewFailure.AlreadyWritten -> ReviewWriteState.Failed("이 주문 상품에는 이미 리뷰를 작성했습니다.")
        ReviewFailure.NotAllowed -> ReviewWriteState.Failed("배송 완료된 주문 상품만 리뷰를 작성할 수 있습니다.")
        ReviewFailure.QuestionAnswered -> ReviewWriteState.Failed("요청한 작업을 완료할 수 없습니다.")
        ReviewFailure.Validation -> ReviewWriteState.Failed("입력한 정보를 확인해 주세요.")
        ReviewFailure.Network -> ReviewWriteState.Failed("네트워크 연결을 확인한 뒤 다시 시도해 주세요.")
        ReviewFailure.Unavailable -> ReviewWriteState.Failed("요청을 완료하지 못했습니다. 다시 시도해 주세요.")
    }
}

private const val MAX_UPLOAD_BYTES = 5 * 1024 * 1024
private const val MAX_REVIEW_IMAGES = 4
val reviewsFeatureModule = module { viewModel { ReviewsFeatureViewModel(get(), get(), get(), get(), get(), get(), get(), get()) } }

@Composable
fun ReviewsFeatureRoute(
    viewModel: ReviewsFeatureViewModel,
    productId: Long,
    onBack: () -> Unit,
    onLoginRequired: () -> Unit,
    onWriteClick: (Long) -> Unit,
    onEditClick: (Long, Long) -> Unit = { _, _ -> },
    isLoggedIn: Boolean = false,
    imageBaseUrl: String,
) {
    val state by viewModel.state.collectAsState()
    val actionState by viewModel.actionState.collectAsState()
    val lifecycleOwner = LocalView.current.findViewTreeLifecycleOwner()
    var hasObservedInitialResume by remember(productId, lifecycleOwner) {
        mutableStateOf(lifecycleOwner?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true)
    }
    var reportTargetId by remember { mutableStateOf<Long?>(null) }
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
    LaunchedEffect(actionState) { if ((actionState as? ReviewActionState.Failed)?.requiresLogin == true) onLoginRequired() }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        TextButton(onClick = onBack) { Text("뒤로") }
        when (val value = state) {
            ReviewsState.Loading -> CircularProgressIndicator(Modifier.padding(24.dp))

            ReviewsState.Failure -> Column(Modifier.padding(24.dp)) {
                Text("리뷰를 불러오지 못했습니다.")
                Button(onClick = { viewModel.load(productId) }) { Text("다시 시도") }
            }

            is ReviewsState.Ready -> {
                Text("리뷰 ${value.summary.totalCount}개 · 평균 ${value.summary.averageRating ?: "-"}", Modifier.padding(16.dp), style = MaterialTheme.typography.titleLarge)
                when (val action = actionState) {
                    ReviewActionState.Deleted -> Text("리뷰가 삭제되었습니다.", Modifier.padding(horizontal = 16.dp))
                    ReviewActionState.Updated -> Text("리뷰가 수정되었습니다.", Modifier.padding(horizontal = 16.dp))
                    ReviewActionState.Reported -> Text("리뷰를 신고했습니다.", Modifier.padding(horizontal = 16.dp))
                    is ReviewActionState.Failed -> Text(action.message, Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error)
                    ReviewActionState.Idle -> Unit
                }
                Button(onClick = { if (isLoggedIn) onWriteClick(productId) else onLoginRequired() }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { Text("리뷰 작성") }
                if (value.reviews.isEmpty()) Text("첫 리뷰를 작성해 주세요.", Modifier.padding(24.dp))
                LazyColumn {
                    items(value.reviews, key = { it.id }) { review ->
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${review.authorName} · ${review.rating}점 · ${review.createdAt}")
                            Text(review.optionLabel)
                            Text(review.content)
                            review.images.chunked(REVIEW_IMAGE_ROW_SIZE).forEach { imageRow ->
                                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                                    imageRow.forEach { image ->
                                        val safeImageUrl = resolveApiImageUrl(image.url, imageBaseUrl)
                                        var imageLoadFailed by remember(image.url) { mutableStateOf(false) }
                                        if (safeImageUrl == null || imageLoadFailed) {
                                            Text("리뷰 이미지를 불러올 수 없습니다.")
                                        } else {
                                            AsyncImage(
                                                model = safeImageUrl,
                                                contentDescription = "${review.authorName} 리뷰 사진",
                                                modifier = Modifier.weight(1f).aspectRatio(1f),
                                                contentScale = ContentScale.Crop,
                                                placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceVariant),
                                                onError = { imageLoadFailed = true },
                                            )
                                        }
                                    }
                                    repeat(REVIEW_IMAGE_ROW_SIZE - imageRow.size) {
                                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                                    }
                                }
                            }
                            review.adminReply?.let { Text("판매자 답변: $it") }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (review.isMine) {
                                    TextButton(onClick = { onEditClick(productId, review.id) }) { Text("수정") }
                                    TextButton(onClick = { viewModel.delete(productId, review.id) }) { Text("삭제") }
                                } else {
                                    TextButton(onClick = { reportTargetId = review.id }) { Text("신고") }
                                }
                            }
                        }
                    }
                    if (value.hasNext || value.loadingMore || value.loadMoreFailed) {
                        item {
                            when {
                                value.loadingMore -> CircularProgressIndicator(Modifier.padding(16.dp))
                                value.loadMoreFailed -> TextButton(onClick = { viewModel.loadMoreReviews(productId) }) { Text("리뷰 더보기 다시 시도") }
                                else -> TextButton(onClick = { viewModel.loadMoreReviews(productId) }) { Text("리뷰 더보기") }
                            }
                        }
                    }
                }
            }
        }
    }
    reportTargetId?.let { reviewId ->
        AlertDialog(
            onDismissRequest = { reportTargetId = null },
            title = { Text("신고 사유 선택") },
            text = {
                Column {
                    listOf("SPAM" to "스팸·광고", "ABUSE" to "욕설·비방", "OBSCENE" to "음란·불쾌한 표현", "PRIVACY" to "개인정보 노출", "IRRELEVANT" to "상품과 무관한 내용", "OTHER" to "기타").forEach { (reason, label) ->
                        TextButton(onClick = {
                            viewModel.report(productId, reviewId, reason)
                            reportTargetId = null
                        }) { Text(label) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { reportTargetId = null }) { Text("취소") } },
        )
    }
}

@Composable
fun ReviewWriteFeatureRoute(
    viewModel: ReviewsFeatureViewModel,
    productId: Long,
    onBack: () -> Unit,
    onSubmitted: () -> Unit,
    isLoggedIn: Boolean = false,
    onLoginRequired: () -> Unit = {},
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state by viewModel.writeState.collectAsState()
    var selectedOrderItem by remember { mutableStateOf<Long?>(null) }
    var rating by remember { mutableStateOf(0) }
    var content by remember { mutableStateOf("") }
    var imageKeys by remember { mutableStateOf(emptyList<String>()) }
    var pendingUploadCount by remember { mutableIntStateOf(0) }
    var pickerOpen by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        pickerOpen = false
        val availableSlots = (MAX_REVIEW_IMAGES - imageKeys.size - pendingUploadCount).coerceAtLeast(0)
        val reservedUris = uris.take(availableSlots)
        pendingUploadCount += reservedUris.size
        reservedUris.forEach { uri ->
            coroutineScope.launch {
                uploadUri(context, uri, viewModel) { key ->
                    pendingUploadCount = (pendingUploadCount - 1).coerceAtLeast(0)
                    if (key != null && imageKeys.size + pendingUploadCount < MAX_REVIEW_IMAGES) {
                        imageKeys = imageKeys + key
                    }
                }
            }
        }
    }
    LaunchedEffect(isLoggedIn) { if (!isLoggedIn) onLoginRequired() else viewModel.loadReviewableItems() }
    LaunchedEffect(state) { if (state is ReviewWriteState.Submitted) onSubmitted() }
    LaunchedEffect(state) { if ((state as? ReviewWriteState.Failed)?.requiresLogin == true) onLoginRequired() }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("뒤로") }
        Text("리뷰 작성", style = MaterialTheme.typography.headlineSmall)
        when (val value = state) {
            ReviewWriteState.Loading -> CircularProgressIndicator()

            is ReviewWriteState.Ready -> {
                val eligible = value.items.filter { it.productId == productId }
                if (eligible.isEmpty()) Text("배송 완료되고 아직 리뷰를 작성하지 않은 상품이 없습니다.")
                eligible.forEach { item ->
                    TextButton(onClick = { selectedOrderItem = item.orderItemId }) {
                        Text("${if (selectedOrderItem == item.orderItemId) "✓ " else ""}${item.productName} · ${item.optionLabel} · 주문 ${item.orderNo}")
                    }
                }
            }

            ReviewWriteState.Submitting -> CircularProgressIndicator()

            is ReviewWriteState.Submitted -> Text("리뷰가 등록되었습니다.")

            is ReviewWriteState.Failed -> Text(value.message, color = MaterialTheme.colorScheme.error)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..5).forEach { value -> TextButton(onClick = { rating = value }, modifier = Modifier.semantics { contentDescription = "$value 점 별점" }) { Text(if (rating >= value) "★" else "☆") } }
        }
        OutlinedTextField(content, { content = it }, label = { Text("리뷰 내용") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
        Text("사진 ${imageKeys.size + pendingUploadCount}/$MAX_REVIEW_IMAGES · 사진당 5MB 이하")
        TextButton(
            onClick = {
                pickerOpen = true
                picker.launch("image/*")
            },
            enabled = imageKeys.size + pendingUploadCount < MAX_REVIEW_IMAGES && !pickerOpen,
        ) { Text("사진 추가") }
        if (pendingUploadCount > 0) Text("사진 업로드 중")
        Button(
            onClick = { selectedOrderItem?.let { viewModel.submit(productId, it, rating, content, imageKeys) } },
            enabled = isLoggedIn && selectedOrderItem != null && rating in 1..5 && content.isNotBlank() && pendingUploadCount == 0 && state !is ReviewWriteState.Submitting,
        ) { Text("등록") }
    }
}

@Composable
fun ReviewEditFeatureRoute(
    viewModel: ReviewsFeatureViewModel,
    productId: Long,
    reviewId: Long,
    onBack: () -> Unit,
    onSubmitted: () -> Unit,
    isLoggedIn: Boolean = false,
    onLoginRequired: () -> Unit = {},
) {
    val editState by viewModel.editState.collectAsState()
    val actionState by viewModel.actionState.collectAsState()
    var rating by remember { mutableStateOf(0) }
    var content by remember { mutableStateOf("") }
    LaunchedEffect(productId, reviewId, isLoggedIn) {
        if (isLoggedIn) viewModel.loadReviewById(productId, reviewId) else onLoginRequired()
    }
    LaunchedEffect(editState) { if ((editState as? ReviewEditState.Failed)?.requiresLogin == true) onLoginRequired() }
    LaunchedEffect(actionState) { if ((actionState as? ReviewActionState.Failed)?.requiresLogin == true) onLoginRequired() }
    val review = (editState as? ReviewEditState.Ready)?.review
    LaunchedEffect(review?.id) {
        review?.let {
            rating = it.rating
            content = it.content
        }
    }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("뒤로") }
        Text("리뷰 수정", style = MaterialTheme.typography.headlineSmall)
        when (actionState) {
            ReviewActionState.Updated -> Text("리뷰가 수정되었습니다.")
            is ReviewActionState.Failed -> Text((actionState as ReviewActionState.Failed).message, color = MaterialTheme.colorScheme.error)
            else -> Unit
        }
        when (val value = editState) {
            ReviewEditState.Loading -> CircularProgressIndicator()

            ReviewEditState.NotFound -> Text("수정할 리뷰를 찾을 수 없습니다.")

            is ReviewEditState.Failed -> Text(value.message, color = MaterialTheme.colorScheme.error)

            is ReviewEditState.Ready -> {
                OutlinedTextField(rating.toString(), {}, label = { Text("별점 (1–5)") }, modifier = Modifier.fillMaxWidth())
                TextButton(onClick = { rating = if (rating >= 5) 1 else rating + 1 }) { Text("별점 변경: $rating") }
                OutlinedTextField(content, { content = it }, label = { Text("리뷰 내용") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
                Button(onClick = { viewModel.edit(productId, reviewId, rating, content, onSubmitted) }, enabled = rating in 1..5 && content.isNotBlank()) { Text("수정 완료") }
            }
        }
    }
}

private suspend fun uploadUri(context: android.content.Context, uri: Uri, viewModel: ReviewsFeatureViewModel, onFinished: (String?) -> Unit) {
    val fileData = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readNBytes(MAX_UPLOAD_BYTES + 1) }
                ?: return@withContext null
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "review-image.jpg"
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            Triple(name, mime, bytes)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }
    if (fileData == null) {
        viewModel.failUpload(onFinished)
        return
    }
    viewModel.upload(fileData.first, fileData.second, fileData.third, onFinished)
}

private const val REVIEW_IMAGE_ROW_SIZE = 4

internal fun localizedReviewDateTime(value: String): String = try {
    OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm", Locale.KOREAN))
} catch (_: Exception) {
    try {
        LocalDateTime.parse(value).format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm", Locale.KOREAN))
    } catch (_: Exception) {
        "날짜 정보 없음"
    }
}

internal fun reviewOptionLabel(value: String): String = if (value == "DEFAULT") "기본 옵션" else value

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
