package com.nativelap.eumshoppingmall.ui.productinquiry

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.nativelap.eumshoppingmall.core.domain.reviews.CreateProductQuestionUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/**
 * 상품 문의 작성(A-44). 서버 연동 전이라 제출은 저장하지 않고 준비 중 안내([onUnavailableAction])만 보여 주며 화면을 닫지 않는다.
 * 제목·내용·비공개 설정은 화면 상태일 뿐 저장되지 않는다.
 */
@Composable
fun ProductInquiryRoute(
    productId: Long?,
    onBackClick: () -> Unit,
    onSubmitted: () -> Unit,
    onUnavailableAction: () -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    var isPrivate by rememberSaveable { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val createQuestion = remember { GlobalContext.get().get<CreateProductQuestionUseCase>() }
    ProductInquiryScreen(
        title = title,
        content = content,
        isPrivate = isPrivate,
        onEvent = { event ->
            when (event) {
                ProductInquiryScreenEvent.BackClicked -> onBackClick()

                is ProductInquiryScreenEvent.TitleChanged -> title = event.title.take(MAX_QUESTION_TITLE_LENGTH)

                is ProductInquiryScreenEvent.ContentChanged -> content = event.content.take(MAX_QUESTION_CONTENT_LENGTH)

                is ProductInquiryScreenEvent.PrivateModeChanged -> isPrivate = event.isPrivate

                ProductInquiryScreenEvent.SubmitClicked -> {
                    val validProductId = productId?.takeIf {
                        resolveProductInquirySubmit(it, title, content) == ProductInquirySubmitOutcome.Ready
                    }
                    if (validProductId == null) {
                        onUnavailableAction()
                    } else if (!isSubmitting && title.isNotBlank() && content.isNotBlank() && title.length <= 100 && content.length <= 2000) {
                        isSubmitting = true
                        scope.launch {
                            try {
                                createQuestion(validProductId, title.trim(), content.trim(), isPrivate)
                                onSubmitted()
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (exception: Exception) {
                                onUnavailableAction()
                            } finally {
                                isSubmitting = false
                            }
                        }
                    }
                }
            }
        },
    )
}

enum class ProductInquirySubmitOutcome { InvalidInput, Ready }

fun resolveProductInquirySubmit(productId: Long?, title: String, content: String): ProductInquirySubmitOutcome = if (productId != null && title.isNotBlank() && title.length <= MAX_QUESTION_TITLE_LENGTH && content.isNotBlank() && content.length <= MAX_QUESTION_CONTENT_LENGTH) {
    ProductInquirySubmitOutcome.Ready
} else {
    ProductInquirySubmitOutcome.InvalidInput
}

private const val MAX_QUESTION_TITLE_LENGTH = 100
private const val MAX_QUESTION_CONTENT_LENGTH = 2000

/** 상품 문의 완료(A-45). */
@Composable
fun ProductInquiryCompleteRoute(
    onBackClick: () -> Unit,
    onInquiriesClick: () -> Unit,
) {
    ProductInquiryCompleteScreen(
        onEvent = { event ->
            when (event) {
                ProductInquiryCompleteEvent.BackClicked -> onBackClick()
                ProductInquiryCompleteEvent.InquiriesClicked -> onInquiriesClick()
            }
        },
    )
}
