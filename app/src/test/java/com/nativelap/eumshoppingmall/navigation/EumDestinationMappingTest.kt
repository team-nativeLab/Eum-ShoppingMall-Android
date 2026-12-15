package com.nativelap.eumshoppingmall.navigation

import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountPage
import com.nativelap.eumshoppingmall.ui.catalog.ProductListPreset
import com.nativelap.eumshoppingmall.ui.common.MainNavigationTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class EumDestinationMappingTest {
    @Test
    fun eachTabHasDistinctRootDestination() {
        val rootDestinations = MainNavigationTab.entries.map { tab -> tab.rootDestination() }

        assertEquals(
            listOf(
                EumDestination.Home,
                EumDestination.Categories,
                EumDestination.Search,
                EumDestination.Cart,
                EumDestination.MyPage,
            ),
            rootDestinations,
        )
    }

    @Test
    fun tabOrderMatchesFigmaBottomNavigation() {
        assertEquals(
            listOf("Home", "Categories", "Search", "Cart", "MyPage"),
            MainNavigationTab.entries.map { tab -> tab.name },
        )
        assertEquals(MainNavigationTab.Home, EumStartTab)
    }

    @Test
    fun drawerMenuIdsMapToDrawerDestinations() {
        assertEquals(EumDestination.EventList, EumMenuDestinations.drawerMenu("events"))
        assertNull(EumMenuDestinations.drawerMenu("removed-menu"))
        assertEquals(EumDestination.CustomerSupport, EumMenuDestinations.drawerMenu("support"))
        assertEquals(EumDestination.CompanyIntro, EumMenuDestinations.drawerMenu("company"))
        assertEquals(EumDestination.Login(), EumMenuDestinations.drawerMenu("login"))
        assertEquals(EumDestination.ProductList(preset = ProductListPreset.Best), EumMenuDestinations.drawerMenu("best"))
        assertEquals(EumDestination.ProductList(preset = ProductListPreset.Recommended), EumMenuDestinations.drawerMenu("recommended"))
        assertEquals(EumDestination.ProductList(preset = ProductListPreset.Discount), EumMenuDestinations.drawerMenu("discount"))
        assertEquals(EumDestination.Favorites, EumMenuDestinations.drawerMenu("favorites"))
        assertEquals(EumDestination.UsageGuide, EumMenuDestinations.drawerMenu("guide"))
        assertEquals(EumDestination.Terms, EumMenuDestinations.drawerMenu("terms"))
        assertEquals(EumDestination.PrivacyPolicy, EumMenuDestinations.drawerMenu("privacy"))
        assertEquals(EumDestination.Notifications, EumMenuDestinations.drawerMenu("notifications"))
        assertEquals(EumDestination.AccountSettings, EumMenuDestinations.drawerMenu("settings"))
    }

    @Test
    fun everyDrawerMenuIdResolvesToADestination() {
        listOf("best", "recommended", "discount", "favorites", "events", "support", "guide", "terms", "privacy", "company", "notifications", "settings")
            .forEach { menuId -> assertNotNull(menuId, EumMenuDestinations.drawerMenu(menuId)) }
    }

    @Test
    fun myPageShortcutIdsMapToFirstLevelDestinations() {
        assertEquals(EumDestination.OrderHistory, EumMenuDestinations.myPageShortcut("orders"))
        assertEquals(EumDestination.Favorites, EumMenuDestinations.myPageShortcut("favorites"))
        assertEquals(EumDestination.RecentProducts, EumMenuDestinations.myPageShortcut("recent"))
        assertEquals(EumDestination.Account(AccountPage.COUPONS.name), EumMenuDestinations.myPageShortcut("coupons"))
        assertEquals(EumDestination.Account(AccountPage.POINTS.name), EumMenuDestinations.myPageShortcut("points"))
        assertNull(EumMenuDestinations.myPageShortcut("unknown"))
    }

    @Test
    fun myPageMenuRowIdsMapToFirstLevelDestinations() {
        assertNull(EumMenuDestinations.myPageMenuRow("removed-menu"))
        assertEquals(EumDestination.CustomerSupport, EumMenuDestinations.myPageMenuRow("customer"))
        assertEquals(EumDestination.InquiryHistory, EumMenuDestinations.myPageMenuRow("inquiries"))
        assertEquals(EumDestination.ClaimHub, EumMenuDestinations.myPageMenuRow("returns"))
        assertEquals(EumDestination.Account(AccountPage.PROFILE.name), EumMenuDestinations.myPageMenuRow("profile"))
        assertEquals(EumDestination.Account(AccountPage.ADDRESSES.name), EumMenuDestinations.myPageMenuRow("addresses"))
    }
}
