package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.reviews.ReviewFailure
import com.nativelap.eumshoppingmall.core.domain.reviews.ReviewRepository
import com.nativelap.eumshoppingmall.core.model.reviews.PagedResult
import com.nativelap.eumshoppingmall.core.model.reviews.ProductQuestion
import com.nativelap.eumshoppingmall.core.model.reviews.ProductReview
import com.nativelap.eumshoppingmall.core.model.reviews.ReviewImage
import com.nativelap.eumshoppingmall.core.model.reviews.ReviewImageUpload
import com.nativelap.eumshoppingmall.core.model.reviews.ReviewSummary
import com.nativelap.eumshoppingmall.core.model.reviews.ReviewableItem
import com.nativelap.eumshoppingmall.core.network.ApiCreateProductQuestionRequest
import com.nativelap.eumshoppingmall.core.network.ApiCreateReviewRequest
import com.nativelap.eumshoppingmall.core.network.ApiException
import com.nativelap.eumshoppingmall.core.network.ApiReviewReportRequest
import com.nativelap.eumshoppingmall.core.network.ApiUpdateReviewRequest

class ReviewRepositoryImpl(private val remote: ReviewRemoteDataSource) : ReviewRepository {
    override suspend fun summary(productId: Long) = reviewOperation { remote.summary(productId) }.let {
        ReviewSummary(it.productId, it.averageRating, it.totalCount, it.ratingCounts, it.photoReviewCount)
    }

    override suspend fun reviews(productId: Long, page: Int) = reviewPage(productId, page).items

    override suspend fun reviewPage(productId: Long, page: Int) = reviewOperation { remote.reviews(productId, page) }.let { response ->
        PagedResult(response.content.orEmpty().map { it.toDomain() }, response.page ?: page, response.size ?: response.content.orEmpty().size, response.totalElements ?: 0L, response.totalPages ?: 0)
    }

    override suspend fun reviewableItems() = reviewOperation { remote.reviewableItems() }.map {
        ReviewableItem(it.orderItemId, it.orderNo, it.productId, it.productName, it.optionLabel, it.imageUrl)
    }

    override suspend fun create(productId: Long, orderItemId: Long, rating: Int, content: String, imageKeys: List<String>): ProductReview {
        require(
            rating in 1..5 && content.length <= MAX_REVIEW_CONTENT_LENGTH &&
                imageKeys.size <= MAX_REVIEW_IMAGES && imageKeys.distinct().size == imageKeys.size,
        )
        return reviewOperation { remote.create(productId, ApiCreateReviewRequest(orderItemId, rating, content, imageKeys)) }.toDomain()
    }

    override suspend fun update(productId: Long, reviewId: Long, rating: Int?, content: String?): ProductReview {
        require(rating == null || rating in 1..5)
        require(content == null || content.length <= MAX_REVIEW_CONTENT_LENGTH)
        return reviewOperation { remote.update(productId, reviewId, ApiUpdateReviewRequest(rating, content)) }.toDomain()
    }

    override suspend fun delete(productId: Long, reviewId: Long) = reviewOperation { remote.delete(productId, reviewId) }

    override suspend fun report(productId: Long, reviewId: Long, reason: String, detail: String?) = reviewOperation { remote.report(productId, reviewId, ApiReviewReportRequest(reason, detail)) }

    override suspend fun uploadReviewImage(file: ReviewImageUpload): String {
        require(file.bytes.size <= MAX_UPLOAD_BYTES && file.mimeType in ALLOWED_IMAGE_TYPES)
        return reviewOperation { remote.upload(file.bytes, file.fileName, file.mimeType) }
    }

    override suspend fun questions(productId: Long, page: Int) = questionPage(productId, page).items

    override suspend fun questionPage(productId: Long, page: Int) = reviewOperation { remote.questions(productId, page) }.let { response ->
        PagedResult(response.content.orEmpty().map { it.toDomain() }, response.page ?: page, response.size ?: response.content.orEmpty().size, response.totalElements ?: 0L, response.totalPages ?: 0)
    }

    override suspend fun createQuestion(productId: Long, title: String, content: String, isPrivate: Boolean): ProductQuestion {
        require(title.length <= MAX_QUESTION_TITLE_LENGTH && content.length <= MAX_QUESTION_CONTENT_LENGTH)
        return reviewOperation { remote.createQuestion(productId, ApiCreateProductQuestionRequest(title, content, isPrivate)) }.toDomain()
    }

    override suspend fun deleteQuestion(productId: Long, questionId: Long) = reviewOperation { remote.deleteQuestion(productId, questionId) }

    private suspend fun <T> reviewOperation(block: suspend () -> T): T = try {
        block()
    } catch (exception: ApiException) {
        val error = exception.error
        throw when {
            error.httpStatus == 401 || error.code == "SESSION_EXPIRED" -> ReviewFailure.Unauthorized
            error.code == "REVIEW_ALREADY_WRITTEN" -> ReviewFailure.AlreadyWritten
            error.code == "REVIEW_NOT_ALLOWED" -> ReviewFailure.NotAllowed
            error.code == "PRODUCT_QUESTION_ANSWERED" -> ReviewFailure.QuestionAnswered
            error.code == "INVALID_INPUT" || error.httpStatus == 400 -> ReviewFailure.Validation
            error is com.nativelap.eumshoppingmall.core.network.ApiError.Network -> ReviewFailure.Network
            else -> ReviewFailure.Unavailable
        }
    }
}

private fun com.nativelap.eumshoppingmall.core.network.ApiProductReview.toDomain() = ProductReview(
    id, authorName, rating, content, optionLabel, createdAt, adminReply, isMine, images.map { ReviewImage(it.url) },
)

private fun com.nativelap.eumshoppingmall.core.network.ApiProductQuestion.toDomain() = ProductQuestion(
    id, authorName, title, content, isPrivate, status, createdAt, answer, isMine,
)

private const val MAX_REVIEW_CONTENT_LENGTH = 2000
private const val MAX_REVIEW_IMAGES = 4
private const val MAX_UPLOAD_BYTES = 5 * 1024 * 1024
private const val MAX_QUESTION_TITLE_LENGTH = 100
private const val MAX_QUESTION_CONTENT_LENGTH = 2000
private val ALLOWED_IMAGE_TYPES = setOf("image/jpeg", "image/png", "image/gif", "image/webp")
