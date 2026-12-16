package com.nativelap.eumshoppingmall.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nativelap.eumshoppingmall.core.domain.DiscoveryUseCases
import com.nativelap.eumshoppingmall.core.domain.ProductQuery
import com.nativelap.eumshoppingmall.core.model.DiscoveryCategory
import com.nativelap.eumshoppingmall.core.model.DiscoveryHome
import com.nativelap.eumshoppingmall.core.model.DiscoveryPopup
import com.nativelap.eumshoppingmall.core.model.DiscoveryProduct
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface HomeLoadState<out T> {
    data object Loading : HomeLoadState<Nothing>
    data class Content<T>(val value: T) : HomeLoadState<T>
    data class Error(val message: String?) : HomeLoadState<Nothing>
}

data class HomeUiState(
    val home: HomeLoadState<DiscoveryHome> = HomeLoadState.Loading,
    val popups: HomeLoadState<List<DiscoveryPopup>> = HomeLoadState.Loading,
    val categories: HomeLoadState<List<DiscoveryCategory>> = HomeLoadState.Loading,
    val featuredProducts: HomeLoadState<List<DiscoveryProduct>> = HomeLoadState.Loading,
    val todayProducts: HomeLoadState<List<DiscoveryProduct>> = HomeLoadState.Loading,
    val discountedProducts: HomeLoadState<List<DiscoveryProduct>> = HomeLoadState.Loading,
    val recommendedProducts: HomeLoadState<List<DiscoveryProduct>> = HomeLoadState.Loading,
    val featuredBrands: HomeLoadState<List<com.nativelap.eumshoppingmall.core.model.DiscoveryBrand>> = HomeLoadState.Loading,
    val popup: DiscoveryPopup? = null,
)

class HomeViewModel(private val discovery: DiscoveryUseCases) : ViewModel() {
    private val mutableState = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = mutableState.asStateFlow()
    private var dismissedPopupId: Long? = null

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val categories = async { runCatching { discovery.categories() } }
            val featured = async { runCatching { discovery.products(ProductQuery(collection = "featured")) } }
            val today = async { runCatching { discovery.products(ProductQuery(collection = "today")) } }
            val discounted = async { runCatching { discovery.products(ProductQuery(collection = "discounted")) } }
            val recommended = async { runCatching { discovery.recommendedProducts() } }
            val brands = async { runCatching { discovery.featuredBrands() } }
            val popups = async { runCatching { discovery.popups() } }
            val home = async { runCatching { discovery.home() } }
            val loadedHome = home.await()
            val loadedPopups = popups.await()
            mutableState.value = HomeUiState(
                loadedHome.fold({ HomeLoadState.Content(it) }, { error(it) }),
                loadedPopups.fold({ HomeLoadState.Content(it) }, { error(it) }),
                categories.await().fold({ HomeLoadState.Content(it) }, { error(it) }),
                featured.await().fold({ HomeLoadState.Content(it.content) }, { error(it) }),
                today.await().fold({ HomeLoadState.Content(it.content) }, { error(it) }),
                discounted.await().fold({ HomeLoadState.Content(it.content) }, { error(it) }),
                recommended.await().fold({ HomeLoadState.Content(it) }, { error(it) }),
                brands.await().fold({ HomeLoadState.Content(it) }, { error(it) }),
                loadedPopups.getOrNull()?.firstOrNull()?.takeIf { it.id != dismissedPopupId },
            )
        }
    }

    fun retryHome() = retry(discovery::home) { current, load -> current.copy(home = load) }

    fun retryCategories() = retry(discovery::categories) { current, load -> current.copy(categories = load) }

    fun retryFeaturedBrands() = retry(discovery::featuredBrands) { current, load -> current.copy(featuredBrands = load) }

    fun retryFeaturedProducts() = retryProducts("featured") { current, load -> current.copy(featuredProducts = load) }

    fun retryTodayProducts() = retryProducts("today") { current, load -> current.copy(todayProducts = load) }

    fun retryDiscountedProducts() = retryProducts("discounted") { current, load -> current.copy(discountedProducts = load) }

    fun retryRecommendedProducts() = retry(discovery::recommendedProducts) { current, load -> current.copy(recommendedProducts = load) }

    fun retryPopups() = retry(discovery::popups) { current, load ->
        current.copy(
            popups = load,
            popup = (load as? HomeLoadState.Content)?.value?.firstOrNull()?.takeIf { it.id != dismissedPopupId },
        )
    }

    fun dismissPopup() {
        dismissedPopupId = mutableState.value.popup?.id
        mutableState.value = mutableState.value.copy(popup = null)
    }

    private fun error(throwable: Throwable): HomeLoadState.Error {
        if (throwable is CancellationException) throw throwable
        return HomeLoadState.Error(throwable.message)
    }

    private fun retryProducts(
        collection: String,
        update: (HomeUiState, HomeLoadState<List<DiscoveryProduct>>) -> HomeUiState,
    ) = retry(
        request = { discovery.products(ProductQuery(collection = collection)).content },
        update = update,
    )

    private fun <T> retry(
        request: suspend () -> T,
        update: (HomeUiState, HomeLoadState<T>) -> HomeUiState,
    ) {
        viewModelScope.launch {
            mutableState.value = update(mutableState.value, HomeLoadState.Loading)
            val load = try {
                HomeLoadState.Content(request())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                HomeLoadState.Error(exception.message)
            }
            mutableState.value = update(mutableState.value, load)
        }
    }
}
