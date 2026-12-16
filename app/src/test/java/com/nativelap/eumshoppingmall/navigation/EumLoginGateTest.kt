package com.nativelap.eumshoppingmall.navigation

import androidx.compose.runtime.mutableStateOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EumLoginGateTest {
    private val checkoutDestination = EumDestination.CheckoutAddress(orderedCartLineIds = listOf("line-1"))

    @Test
    fun coldStartSessionGateUsesRestoreResult() {
        val restoredSession = EumLoginSession(mutableStateOf(false))
        val failedRestore = EumLoginSession(mutableStateOf(false))

        restoredSession.restoreSession(restored = true)
        failedRestore.restoreSession(restored = false)

        assertTrue(restoredSession.isLoggedIn)
        assertFalse(failedRestore.isLoggedIn)
    }

    @Test
    fun completedLoginOrLogoutIsNotOverwrittenByLateRestoreResult() {
        val session = EumLoginSession(mutableStateOf(false))

        session.markLoggedIn()
        session.restoreSession(restored = false)
        assertTrue(session.isLoggedIn)

        session.markLoggedOut()
        session.restoreSession(restored = true)
        assertFalse(session.isLoggedIn)
    }

    @Test
    fun loggedInUserGoesToTargetDirectly() {
        assertEquals(checkoutDestination, gateDestination(checkoutDestination, isLoggedIn = true))
    }

    @Test
    fun loggedOutUserIsSentToLoginWithTargetPending() {
        assertEquals(
            EumDestination.Login(pendingDestination = checkoutDestination),
            gateDestination(checkoutDestination, isLoggedIn = false),
        )
    }

    @Test
    fun loginTargetIsNeverWrappedAgain() {
        val loginDestination = EumDestination.Login(pendingDestination = EumDestination.OrderHistory)

        assertEquals(loginDestination, gateDestination(loginDestination, isLoggedIn = false))
        assertEquals(loginDestination, gateDestination(loginDestination, isLoggedIn = true))
    }

    @Test
    fun drawerIsNeverWrappedAsPendingDestination() {
        assertEquals(EumDestination.Drawer, gateDestination(EumDestination.Drawer, isLoggedIn = false))
    }

    @Test
    fun loginSignupAndRecoveryAreAuthDestinations() {
        assertTrue(isAuthDestination(EumDestination.Login()))
        assertTrue(isAuthDestination(EumDestination.Signup))
        assertTrue(isAuthDestination(EumDestination.AccountRecovery()))
        assertTrue(isAuthDestination(EumDestination.AccountRecovery(findsPassword = true)))
        assertFalse(isAuthDestination(EumDestination.Cart))
    }

    @Test
    fun orderClaimHistoryAndReviewDestinationsRequireLogin() {
        listOf(
            EumDestination.OrderDetail("order-1"),
            EumDestination.DeliveryTracking("order-1"),
            EumDestination.ClaimHub,
            EumDestination.ClaimOrderSelection,
            EumDestination.ClaimRequest("order-1", "Cancel"),
            EumDestination.ClaimResult("request-1"),
            EumDestination.ClaimHistory,
            EumDestination.ClaimDetail("request-1"),
            EumDestination.ClaimWithdrawal("request-1"),
            EumDestination.ClaimRejection("request-1"),
            EumDestination.InquiryDetail("inquiry-1"),
            EumDestination.ReviewWrite("p1"),
            EumDestination.ProductInquiryWrite("p1"),
            EumDestination.ProductInquiryComplete("p1"),
            EumDestination.Favorites,
            EumDestination.OrderHistory,
            EumDestination.InquiryHistory,
            EumDestination.Coupons,
            EumDestination.Points,
            EumDestination.CheckoutAddress(),
            EumDestination.CheckoutPayment(),
            EumDestination.OrderComplete,
        ).forEach { destination ->
            assertTrue(destination.toString(), requiresLogin(destination))
        }
    }

    @Test
    fun publicDestinationsDoNotRequireLogin() {
        listOf(
            EumDestination.Home,
            EumDestination.ProductDetail("p1"),
            EumDestination.ProductReviews("p1"),
            EumDestination.BrandDetail("brand-a"),
            EumDestination.EventDetail("event-1"),
            EumDestination.AddressSearch,
            EumDestination.Signup,
            EumDestination.AccountRecovery(),
            EumDestination.CustomerSupport,
            EumDestination.Notifications,
            EumDestination.AccountSettings,
            EumDestination.RecentProducts,
            EumDestination.InquiryWrite(),
            EumDestination.InquiryWrite("안전모"),
            EumDestination.Terms,
            EumDestination.PrivacyPolicy,
            EumDestination.UsageGuide,
        ).forEach { destination ->
            assertFalse(destination.toString(), requiresLogin(destination))
        }
    }

    @Test
    fun gateIfProtectedWrapsOnlyProtectedDestinationsWhenLoggedOut() {
        val protectedDestination = EumDestination.OrderDetail("order-1")

        assertEquals(
            EumDestination.Login(pendingDestination = protectedDestination),
            gateIfProtected(protectedDestination, isLoggedIn = false),
        )
        assertEquals(protectedDestination, gateIfProtected(protectedDestination, isLoggedIn = true))
    }
}
