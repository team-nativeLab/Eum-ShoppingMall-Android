package com.nativelap.eumshoppingmall.feature.account.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nativelap.eumshoppingmall.core.domain.GetMemberProfileUseCase
import com.nativelap.eumshoppingmall.core.model.MemberProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AccountHomeViewModel(
    private val getMemberProfile: GetMemberProfileUseCase,
) : ViewModel() {
    private val mutableProfile = MutableStateFlow<MemberProfile?>(null)
    val profile = mutableProfile.asStateFlow()
    private var profileLoadJob: Job? = null

    fun loadMemberProfile() {
        profileLoadJob?.cancel()
        profileLoadJob = viewModelScope.launch {
            try {
                mutableProfile.value = getMemberProfile()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableProfile.value = null
            }
        }
    }

    fun clearMemberProfile() {
        profileLoadJob?.cancel()
        profileLoadJob = null
        mutableProfile.value = null
    }
}
