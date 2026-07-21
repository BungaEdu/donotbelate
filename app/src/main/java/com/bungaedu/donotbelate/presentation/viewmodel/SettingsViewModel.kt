package com.bungaedu.donotbelate.presentation.viewmodel

import androidx.lifecycle.ViewModel
import com.bungaedu.donotbelate.data.repository.TtsSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsViewModel(
    private val ttsSettingsRepository: TtsSettingsRepository
) : ViewModel() {

    private val _muteDuringCall = MutableStateFlow(ttsSettingsRepository.isMuteDuringCall())
    val muteDuringCall: StateFlow<Boolean> = _muteDuringCall.asStateFlow()

    private val _outputAlwaysPhone = MutableStateFlow(ttsSettingsRepository.isOutputAlwaysPhone())
    val outputAlwaysPhone: StateFlow<Boolean> = _outputAlwaysPhone.asStateFlow()

    fun onMuteDuringCallChanged(value: Boolean) {
        ttsSettingsRepository.setMuteDuringCall(value)
        _muteDuringCall.value = value
    }

    fun onOutputAlwaysPhoneChanged(value: Boolean) {
        ttsSettingsRepository.setOutputAlwaysPhone(value)
        _outputAlwaysPhone.value = value
    }
}
