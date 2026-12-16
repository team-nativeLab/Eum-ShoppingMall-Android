package com.nativelap.eumshoppingmall.feature.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductQuestionPrivacyTest {
    @Test
    fun privateQuestionTitleIsMaskedForOtherUsers() {
        assertEquals("비공개 문의", questionTitleForDisplay("민감한 제목", isPrivate = true, isMine = false))
        assertEquals("민감한 제목", questionTitleForDisplay("민감한 제목", isPrivate = true, isMine = true))
        assertEquals("공개 제목", questionTitleForDisplay("공개 제목", isPrivate = false, isMine = false))
    }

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
