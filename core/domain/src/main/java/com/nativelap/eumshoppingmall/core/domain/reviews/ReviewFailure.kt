package com.nativelap.eumshoppingmall.core.domain.reviews

sealed class ReviewFailure(message: String? = null) : Exception(message) {
    data object Unauthorized : ReviewFailure()
    data object AlreadyWritten : ReviewFailure()
    data object NotAllowed : ReviewFailure()
    data object QuestionAnswered : ReviewFailure()
    data object Validation : ReviewFailure()
    data object Network : ReviewFailure()
    data object Unavailable : ReviewFailure()
}
