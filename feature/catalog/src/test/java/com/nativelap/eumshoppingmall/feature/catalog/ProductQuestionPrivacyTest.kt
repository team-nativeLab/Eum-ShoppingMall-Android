package com.nativelap.eumshoppingmall.feature.catalog

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductQuestionPrivacyTest {
    @Test
    fun privateQuestionBodyIsHiddenFromOtherUsersEvenWhenResponseHasContent() {
        assertFalse(shouldDisplayQuestionBody(isPrivate = true, isMine = false))
        assertTrue(shouldDisplayQuestionBody(isPrivate = true, isMine = true))
        assertTrue(shouldDisplayQuestionBody(isPrivate = false, isMine = false))
    }

    @Test
    fun onlyOwnWaitingQuestionCanBeDeleted() {
        assertTrue(canDeleteProductQuestion(isMine = true, status = "WAITING"))
        assertFalse(canDeleteProductQuestion(isMine = true, status = "ANSWERED"))
        assertFalse(canDeleteProductQuestion(isMine = true, status = "PENDING"))
        assertFalse(canDeleteProductQuestion(isMine = false, status = "WAITING"))
    }
}
