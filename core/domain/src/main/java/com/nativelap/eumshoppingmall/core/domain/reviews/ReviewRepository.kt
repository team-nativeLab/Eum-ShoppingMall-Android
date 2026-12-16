package com.nativelap.eumshoppingmall.core.domain.reviews

import com.nativelap.eumshoppingmall.core.model.reviews.PagedResult
import com.nativelap.eumshoppingmall.core.model.reviews.ProductQuestion
import com.nativelap.eumshoppingmall.core.model.reviews.ProductReview
import com.nativelap.eumshoppingmall.core.model.reviews.ReviewImageUpload
import com.nativelap.eumshoppingmall.core.model.reviews.ReviewSummary
import com.nativelap.eumshoppingmall.core.model.reviews.ReviewableItem

interface ReviewRepository {
    suspend fun summary(productId: Long): ReviewSummary
    suspend fun reviews(productId: Long, page: Int = 0): List<ProductReview>
    suspend fun reviewPage(productId: Long, page: Int = 0): PagedResult<ProductReview>
    suspend fun reviewableItems(): List<ReviewableItem>
    suspend fun create(productId: Long, orderItemId: Long, rating: Int, content: String, imageKeys: List<String>): ProductReview
    suspend fun update(productId: Long, reviewId: Long, rating: Int?, content: String?): ProductReview
    suspend fun delete(productId: Long, reviewId: Long)
    suspend fun report(productId: Long, reviewId: Long, reason: String, detail: String?)
    suspend fun uploadReviewImage(file: ReviewImageUpload): String
    suspend fun questions(productId: Long, page: Int = 0): List<ProductQuestion>
    suspend fun questionPage(productId: Long, page: Int = 0): PagedResult<ProductQuestion>
    suspend fun createQuestion(productId: Long, title: String, content: String, isPrivate: Boolean): ProductQuestion
    suspend fun deleteQuestion(productId: Long, questionId: Long)
}
