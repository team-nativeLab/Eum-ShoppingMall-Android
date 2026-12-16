package com.nativelap.eumshoppingmall.feature.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nativelap.eumshoppingmall.core.domain.DiscoveryUseCases
import com.nativelap.eumshoppingmall.core.model.DiscoveryEvent
import com.nativelap.eumshoppingmall.core.model.DiscoveryEventDetail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface EventsLoadState<out T> {
    data object Loading : EventsLoadState<Nothing>
    data class Content<T>(val value: T) : EventsLoadState<T>
    data class Error(val message: String?) : EventsLoadState<Nothing>
}

class EventsViewModel(private val discovery: DiscoveryUseCases) : ViewModel() {
    private val mutableEvents = MutableStateFlow<EventsLoadState<List<DiscoveryEvent>>>(EventsLoadState.Loading)
    val events: StateFlow<EventsLoadState<List<DiscoveryEvent>>> = mutableEvents.asStateFlow()
    private val mutableDetail = MutableStateFlow<EventsLoadState<DiscoveryEventDetail>?>(null)
    val detail: StateFlow<EventsLoadState<DiscoveryEventDetail>?> = mutableDetail.asStateFlow()

    init {
        refresh()
    }

    fun refresh() = viewModelScope.launch {
        mutableEvents.value = EventsLoadState.Loading
        mutableEvents.value = try {
            EventsLoadState.Content(discovery.events())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            EventsLoadState.Error(error.message)
        }
    }

    fun loadEvent(eventId: Long) = viewModelScope.launch {
        mutableDetail.value = EventsLoadState.Loading
        mutableDetail.value = try {
            EventsLoadState.Content(discovery.event(eventId))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            EventsLoadState.Error(error.message)
        }
    }
}
