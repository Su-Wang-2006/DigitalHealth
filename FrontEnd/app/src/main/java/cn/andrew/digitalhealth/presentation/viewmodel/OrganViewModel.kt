package cn.andrew.digitalhealth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.domain.usecase.organ.FetchHealthPortraitUseCase
import cn.andrew.digitalhealth.domain.usecase.organ.GetCachedHealthPortraitUseCase
import cn.andrew.digitalhealth.presentation.ui.organ.state.OrganUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class OrganViewModel @Inject constructor(
    private val fetchHealthPortraitUseCase: FetchHealthPortraitUseCase,
    private val getCachedHealthPortraitUseCase: GetCachedHealthPortraitUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrganUiState())
    val uiState: StateFlow<OrganUiState> = _uiState.asStateFlow()

    fun fetchHealthPortrait(memberId: Long, force: Boolean = false) {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (!force && currentState.currentMemberId == memberId && !currentState.isLoading) {
                return@launch
            }
            val cachedPortrait = withContext(Dispatchers.IO) {
                runCatching { getCachedHealthPortraitUseCase(memberId) }.getOrNull()
            }
            if (cachedPortrait != null) {
                _uiState.update { it.copy(portraitData = cachedPortrait, currentMemberId = memberId) }
                if (!force) return@launch
            }

            try {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                val portraitData = withContext(Dispatchers.IO) {
                    fetchHealthPortraitUseCase(memberId)
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        portraitData = portraitData,
                        currentMemberId = memberId
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = if (it.portraitData == null) e.message else null
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearData() {
        _uiState.update { OrganUiState() }
    }
}
