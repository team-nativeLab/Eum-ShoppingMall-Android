package com.nativelap.eumshoppingmall.core.session

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class SessionExpiredEventBus {
    private val mutableEvents = MutableSharedFlow<SessionExpiredEvent>(replay = 0, extraBufferCapacity = 1)
    val events = mutableEvents.asSharedFlow()

    fun emit(generation: Long) {
        mutableEvents.tryEmit(SessionExpiredEvent(generation))
    }
}

data class SessionExpiredEvent(val generation: Long)
