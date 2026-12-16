package com.nativelap.eumshoppingmall.core.model.reviews

data class ReviewSummary(val productId: Long, val averageRating: Double?, val totalCount: Int, val ratingCounts: Map<String, Int>, val photoReviewCount: Int)
data class ReviewImage(val url: String)
data class ProductReview(val id: Long, val authorName: String, val rating: Int, val content: String, val optionLabel: String, val createdAt: String, val adminReply: String?, val isMine: Boolean, val images: List<ReviewImage>)
data class ReviewableItem(val orderItemId: Long, val orderNo: String, val productId: Long, val productName: String, val optionLabel: String, val imageUrl: String?)
data class ProductQuestion(val id: Long, val authorName: String, val title: String, val content: String?, val isPrivate: Boolean, val status: String, val createdAt: String, val answer: String?, val isMine: Boolean)
data class ReviewImageUpload(val fileName: String, val mimeType: String, val bytes: ByteArray)
data class PagedResult<T>(
    val items: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
) {
    val hasNext: Boolean get() = page + 1 < totalPages
}
