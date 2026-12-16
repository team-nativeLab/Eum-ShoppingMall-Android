package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.network.AUTHENTICATED_API_SERVICE
import com.nativelap.eumshoppingmall.core.network.ApiCreateProductQuestionRequest
import com.nativelap.eumshoppingmall.core.network.ApiCreateReviewRequest
import com.nativelap.eumshoppingmall.core.network.ApiExecutor
import com.nativelap.eumshoppingmall.core.network.ApiProductQuestion
import com.nativelap.eumshoppingmall.core.network.ApiProductReview
import com.nativelap.eumshoppingmall.core.network.ApiProductReviewSummary
import com.nativelap.eumshoppingmall.core.network.ApiReviewReportRequest
import com.nativelap.eumshoppingmall.core.network.ApiReviewableItem
import com.nativelap.eumshoppingmall.core.network.ApiService
import com.nativelap.eumshoppingmall.core.network.ApiUpdateReviewRequest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.koin.core.qualifier.named

interface ReviewRemoteDataSource {
    suspend fun summary(productId: Long): ApiProductReviewSummary
    suspend fun reviews(productId: Long, page: Int): com.nativelap.eumshoppingmall.core.network.ApiPage<ApiProductReview>
    suspend fun reviewableItems(): List<ApiReviewableItem>
    suspend fun create(productId: Long, request: ApiCreateReviewRequest): ApiProductReview
    suspend fun update(productId: Long, reviewId: Long, request: ApiUpdateReviewRequest): ApiProductReview
    suspend fun delete(productId: Long, reviewId: Long)
    suspend fun report(productId: Long, reviewId: Long, request: ApiReviewReportRequest)
    suspend fun upload(bytes: ByteArray, fileName: String, mimeType: String): String
    suspend fun questions(productId: Long, page: Int): com.nativelap.eumshoppingmall.core.network.ApiPage<ApiProductQuestion>
    suspend fun createQuestion(productId: Long, request: ApiCreateProductQuestionRequest): ApiProductQuestion
    suspend fun deleteQuestion(productId: Long, questionId: Long)
}

class ReviewRemoteDataSourceImpl(private val authenticatedApi: ApiService, private val executor: ApiExecutor) : ReviewRemoteDataSource {
    override suspend fun summary(productId: Long) = executor.execute { authenticatedApi.getReviewSummary(productId) }
    override suspend fun reviews(productId: Long, page: Int) = executor.execute { authenticatedApi.getReviews(productId, page = page) }
    override suspend fun reviewableItems() = executor.execute { authenticatedApi.getReviewableItems() }
    override suspend fun create(productId: Long, request: ApiCreateReviewRequest) = executor.execute { authenticatedApi.createReview(productId, request) }
    override suspend fun update(productId: Long, reviewId: Long, request: ApiUpdateReviewRequest) = executor.execute { authenticatedApi.updateReview(productId, reviewId, request) }
    override suspend fun delete(productId: Long, reviewId: Long) = executor.executeUnit { authenticatedApi.deleteReview(productId, reviewId) }
    override suspend fun report(productId: Long, reviewId: Long, request: ApiReviewReportRequest) {
        executor.execute { authenticatedApi.reportReview(productId, reviewId, request) }
    }
    override suspend fun upload(bytes: ByteArray, fileName: String, mimeType: String): String {
        val body = bytes.toRequestBody(mimeType.toMediaType())
        val part = MultipartBody.Part.createFormData("file", fileName, body)
        return executor.execute { authenticatedApi.uploadReviewImage(file = part) }.fileKey
    }
    override suspend fun questions(productId: Long, page: Int) = executor.execute { authenticatedApi.getProductQuestions(productId, page = page) }
    override suspend fun createQuestion(productId: Long, request: ApiCreateProductQuestionRequest) = executor.execute { authenticatedApi.createProductQuestion(productId, request) }
    override suspend fun deleteQuestion(productId: Long, questionId: Long) = executor.executeUnit { authenticatedApi.deleteProductQuestion(productId, questionId) }
}
