package com.nativelap.eumshoppingmall.feature.home

import com.nativelap.eumshoppingmall.core.domain.DiscoveryRepository
import com.nativelap.eumshoppingmall.core.domain.DiscoveryUseCases
import com.nativelap.eumshoppingmall.core.domain.ProductQuery
import com.nativelap.eumshoppingmall.core.model.DiscoveryBrand
import com.nativelap.eumshoppingmall.core.model.DiscoveryBrandDetail
import com.nativelap.eumshoppingmall.core.model.DiscoveryCategory
import com.nativelap.eumshoppingmall.core.model.DiscoveryEvent
import com.nativelap.eumshoppingmall.core.model.DiscoveryEventDetail
import com.nativelap.eumshoppingmall.core.model.DiscoveryFacets
import com.nativelap.eumshoppingmall.core.model.DiscoveryHome
import com.nativelap.eumshoppingmall.core.model.DiscoveryPage
import com.nativelap.eumshoppingmall.core.model.DiscoveryPopup
import com.nativelap.eumshoppingmall.core.model.DiscoveryProduct
import com.nativelap.eumshoppingmall.core.model.DiscoveryProductSuggestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeRetryStateTest {
    @Test
    fun retryResultReplacesErrorWithContentOrCurrentFailure() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = FakeDiscoveryRepository()
            val viewModel = HomeViewModel(DiscoveryUseCases(repository))
            advanceUntilIdle()
            assertTrue(viewModel.state.value.home is HomeLoadState.Error)

            repository.failHome = false
            viewModel.retryHome()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.home is HomeLoadState.Content)

            repository.failHome = true
            viewModel.retryHome()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.home is HomeLoadState.Error)
        } finally {
            Dispatchers.resetMain()
        }
    }
}

class HomeStatusSlotVisibilityTest {
    @Test
    fun normalContentDoesNotCreateInsetSlot() {
        val loaded = HomeUiState(
            home = HomeLoadState.Content(DiscoveryHome(emptyList())),
            popups = HomeLoadState.Content(emptyList()),
            categories = HomeLoadState.Content(emptyList()),
            featuredProducts = HomeLoadState.Content(emptyList()),
            todayProducts = HomeLoadState.Content(emptyList()),
            discountedProducts = HomeLoadState.Content(emptyList()),
            recommendedProducts = HomeLoadState.Content(emptyList()),
            featuredBrands = HomeLoadState.Content(emptyList()),
        )

        assertTrue(!shouldShowHomeStatusSlot(loaded))
        assertTrue(shouldShowHomeStatusSlot(loaded.copy(home = HomeLoadState.Loading)))
        assertTrue(shouldShowHomeStatusSlot(loaded.copy(home = HomeLoadState.Error("offline"))))
    }
}

private class FakeDiscoveryRepository : DiscoveryRepository {
    var failHome = true

    override suspend fun getHome(): DiscoveryHome {
        check(!failHome) { "offline" }
        return DiscoveryHome(emptyList())
    }

    override suspend fun getPopups() = emptyList<DiscoveryPopup>()
    override suspend fun getCategories() = emptyList<DiscoveryCategory>()
    override suspend fun getFeaturedBrands() = emptyList<DiscoveryBrand>()
    override suspend fun getBrands() = emptyList<DiscoveryBrand>()
    override suspend fun getBrand(brandId: Long) = DiscoveryBrandDetail(DiscoveryBrand(brandId, "", null, null, null), null, null)
    override suspend fun getProducts(query: ProductQuery) = DiscoveryPage<DiscoveryProduct>(emptyList(), 0, 0, 0, 0)
    override suspend fun getProductFacets(categoryId: Long?, query: String?) = DiscoveryFacets(0, 0, emptyList(), emptyList(), emptyList())
    override suspend fun getProductSuggestions(query: String) = emptyList<DiscoveryProductSuggestion>()
    override suspend fun getRecommendedProducts(limit: Int) = emptyList<DiscoveryProduct>()
    override suspend fun getRecommendedKeywords() = emptyList<String>()
    override suspend fun getEvents() = emptyList<DiscoveryEvent>()
    override suspend fun getEvent(eventId: Long) = DiscoveryEventDetail(DiscoveryEvent(eventId, "", null, null, null, null))
}
