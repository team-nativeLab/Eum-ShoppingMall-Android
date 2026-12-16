package com.nativelap.eumshoppingmall.ui.cart.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nativelap.eumshoppingmall.core.domain.GetShippingPolicyUseCase
import com.nativelap.eumshoppingmall.core.model.ShippingPolicyDefaults
import com.nativelap.eumshoppingmall.core.model.ShippingPolicyLoadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

class CartViewModel(
    private val getShippingPolicy: GetShippingPolicyUseCase,
) : ViewModel() {
    private var shippingPolicyRetryJob: Job? = null

    init {
        requestShippingPolicy()
    }

    fun retryShippingPolicy() {
        requestShippingPolicy()
    }

    private fun requestShippingPolicy() {
        if (shippingPolicyRetryJob?.isActive == true) return
        shippingPolicyRetryJob = viewModelScope.launch {
            refreshShippingPolicy {
                ShippingPolicyDefaults.publish(getShippingPolicy())
            }
        }
    }
}

internal suspend fun refreshShippingPolicy(loadShippingPolicy: suspend () -> Unit) {
    ShippingPolicyDefaults.markLoading()
    try {
        loadShippingPolicy()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        ShippingPolicyDefaults.markError()
    } finally {
        if (ShippingPolicyDefaults.state.value.loadStatus == ShippingPolicyLoadStatus.Loading) {
            ShippingPolicyDefaults.markError()
        }
    }
}

val cartModule = module {
    viewModel { CartViewModel(get()) }
}
