package com.nativelap.eumshoppingmall.navigation

import com.nativelap.eumshoppingmall.ui.common.MainNavigationTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class NavEntryIdentityRegistryTest {
    @Test
    fun equalDestinationInstancesReceiveDistinctViewModelStoreKeys() {
        val registry = NavEntryIdentityRegistry()
        val firstEntry = EumDestination.ProductDetail("42")
        val secondEntry = EumDestination.ProductDetail("42")

        val firstContentKey = registry.contentKey(MainNavigationTab.Home, firstEntry, firstEntry)
        val secondContentKey = registry.contentKey(MainNavigationTab.Home, secondEntry, secondEntry)

        assertNotEquals(firstContentKey, secondContentKey)
        assertEquals(firstContentKey, registry.contentKey(MainNavigationTab.Home, firstEntry, firstEntry))
    }

    @Test
    fun sameDestinationOnSeparateTabsReceivesDistinctViewModelStoreKeys() {
        val registry = NavEntryIdentityRegistry()
        val destination = EumDestination.Home

        val homeContentKey = registry.contentKey(MainNavigationTab.Home, destination, destination)
        val categoryContentKey = registry.contentKey(MainNavigationTab.Categories, destination, destination)

        assertNotEquals(homeContentKey, categoryContentKey)
    }

    @Test
    fun reenteredDestinationGetsNewKeyAfterPop() {
        val registry = NavEntryIdentityRegistry()
        val firstEntry = EumDestination.ProductDetail("42")
        val firstContentKey = registry.contentKey(MainNavigationTab.Home, firstEntry, firstEntry)

        registry.remove(firstContentKey)
        val reentered = EumDestination.ProductDetail("42")
        val reenteredContentKey = registry.contentKey(MainNavigationTab.Home, reentered, reentered)

        assertNotEquals(firstContentKey, reenteredContentKey)
    }
}
