package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.reviews.ReviewFailure
import com.nativelap.eumshoppingmall.core.network.ApiError
import com.nativelap.eumshoppingmall.core.network.ApiException
import com.nativelap.eumshoppingmall.core.network.ApiPage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ReviewRepositoryImplTest {
    @Test
    fun duplicateReviewCodeMapsToDomainFailure() {
        val repository = ReviewRepositoryImpl(FailingReviewRemoteDataSource())

        val failure = org.junit.Assert.assertThrows(ReviewFailure::class.java) {
            runBlocking { repository.create(1L, 4L, 5, "review", emptyList()) }
        }

        assertSame(ReviewFailure.AlreadyWritten, failure)
    }

    @Test
    fun reviewPagePreservesServerPaginationMetadata() {
        val remote = FailingReviewRemoteDataSource().apply {
            reviewPageResponse = ApiPage(content = emptyList(), page = 1, size = 10, totalElements = 22, totalPages = 3)
        }

        val page = runBlocking { ReviewRepositoryImpl(remote).reviewPage(1L, 1) }

        assertEquals(1, page.page)
        assertEquals(10, page.size)
        assertEquals(22L, page.totalElements)
        assertEquals(3, page.totalPages)
        assertEquals(true, page.hasNext)
    }

    @Test
    fun questionPagePreservesServerPaginationMetadata() {
        val remote = FailingReviewRemoteDataSource().apply {
            questionPageResponse = ApiPage(content = emptyList(), page = 2, size = 5, totalElements = 13, totalPages = 3)
        }

        val page = runBlocking { ReviewRepositoryImpl(remote).questionPage(1L, 2) }

        assertEquals(2, page.page)
        assertEquals(5, page.size)
        assertEquals(13L, page.totalElements)
        assertEquals(3, page.totalPages)
        assertEquals(false, page.hasNext)
    }
}

private class FailingReviewRemoteDataSource : ReviewRemoteDataSource {
    var reviewPageResponse: ApiPage<com.nativelap.eumshoppingmall.core.network.ApiProductReview>? = null
    var questionPageResponse: ApiPage<com.nativelap.eumshoppingmall.core.network.ApiProductQuestion>? = null
    override suspend fun summary(productId: Long): com.nativelap.eumshoppingmall.core.network.ApiProductReviewSummary = error("unused")

    override suspend fun reviews(productId: Long, page: Int): ApiPage<com.nativelap.eumshoppingmall.core.network.ApiProductReview> = reviewPageResponse ?: error("unused")
    override suspend fun reviewableItems(): List<com.nativelap.eumshoppingmall.core.network.ApiReviewableItem> = error("unused")
    override suspend fun create(productId: Long, request: com.nativelap.eumshoppingmall.core.network.ApiCreateReviewRequest): com.nativelap.eumshoppingmall.core.network.ApiProductReview = throw ApiException(ApiError.Rejected(409, "REVIEW_ALREADY_WRITTEN", null, emptyList()))
    override suspend fun update(productId: Long, reviewId: Long, request: com.nativelap.eumshoppingmall.core.network.ApiUpdateReviewRequest): com.nativelap.eumshoppingmall.core.network.ApiProductReview = error("unused")
    override suspend fun delete(productId: Long, reviewId: Long): Unit = error("unused")
    override suspend fun report(productId: Long, reviewId: Long, request: com.nativelap.eumshoppingmall.core.network.ApiReviewReportRequest): Unit = error("unused")
    override suspend fun upload(bytes: ByteArray, fileName: String, mimeType: String): String = error("unused")
    override suspend fun questions(productId: Long, page: Int): com.nativelap.eumshoppingmall.core.network.ApiPage<com.nativelap.eumshoppingmall.core.network.ApiProductQuestion> = questionPageResponse ?: error("unused")
    override suspend fun createQuestion(productId: Long, request: com.nativelap.eumshoppingmall.core.network.ApiCreateProductQuestionRequest): com.nativelap.eumshoppingmall.core.network.ApiProductQuestion = error("unused")
    override suspend fun deleteQuestion(productId: Long, questionId: Long): Unit = error("unused")
}
