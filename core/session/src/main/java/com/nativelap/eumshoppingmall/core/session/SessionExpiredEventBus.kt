package com.nativelap.eumshoppingmall.core.session

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class SessionExpiredEventBus {
    private val mutableEvents = MutableSharedFlow<Unit>(replay = 0, extraBufferCapacity = 1)
    val events = mutableEvents.asSharedFlow()

    fun emit() {
        mutableEvents.tryEmit(Unit)
    }
}
