package com.nativelap.eumshoppingmall.core.domain.reviews

import com.nativelap.eumshoppingmall.core.model.reviews.ReviewImageUpload

class GetReviewSummaryUseCase(private val repository: ReviewRepository) {
    suspend operator fun invoke(productId: Long) = repository.summary(productId)
}
class GetReviewsUseCase(private val repository: ReviewRepository) {
    suspend operator fun invoke(productId: Long, page: Int = 0) = repository.reviews(productId, page)
}
class GetReviewPageUseCase(private val repository: ReviewRepository) {
    suspend operator fun invoke(productId: Long, page: Int = 0) = repository.reviewPage(productId, page)
}
class GetReviewableItemsUseCase(private val repository: ReviewRepository) {
    suspend operator fun invoke() = repository.reviewableItems()
}
class CreateReviewUseCase(private val repository: ReviewRepository) {
    suspend operator fun invoke(productId: Long, orderItemId: Long, rating: Int, content: String, imageKeys: List<String>) = repository.create(productId, orderItemId, rating, content, imageKeys)
}
class UpdateReviewUseCase(private val repository: ReviewRepository) {
    suspend operator fun invoke(productId: Long, reviewId: Long, rating: Int?, content: String?) = repository.update(productId, reviewId, rating, content)
}
class DeleteReviewUseCase(private val repository: ReviewRepository) {
    suspend operator fun invoke(productId: Long, reviewId: Long) = repository.delete(productId, reviewId)
}
class ReportReviewUseCase(private val repository: ReviewRepository) {
    suspend operator fun invoke(productId: Long, reviewId: Long, reason: String, detail: String?) = repository.report(productId, reviewId, reason, detail)
}
class UploadReviewImageUseCase(private val repository: ReviewRepository) {
    suspend operator fun invoke(file: ReviewImageUpload) = repository.uploadReviewImage(file)
}
class GetProductQuestionsUseCase(private val repository: ReviewRepository) {
    suspend operator fun invoke(productId: Long, page: Int = 0) = repository.questions(productId, page)
}
class GetProductQuestionPageUseCase(private val repository: ReviewRepository) {
    suspend operator fun invoke(productId: Long, page: Int = 0) = repository.questionPage(productId, page)
}
class CreateProductQuestionUseCase(private val repository: ReviewRepository) {
    suspend operator fun invoke(productId: Long, title: String, content: String, isPrivate: Boolean) = repository.createQuestion(productId, title, content, isPrivate)
}
class DeleteProductQuestionUseCase(private val repository: ReviewRepository) {
    suspend operator fun invoke(productId: Long, questionId: Long) = repository.deleteQuestion(productId, questionId)
}
