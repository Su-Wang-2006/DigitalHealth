package cn.andrew.digitalhealth.presentation.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.domain.entity.OrganPortrait
import cn.andrew.digitalhealth.domain.usecase.organ.FetchHealthPortraitUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OrganViewModel @Inject constructor(
    private val fetchHealthPortraitUseCase: FetchHealthPortraitUseCase
) : ViewModel() {

    var portraitData by mutableStateOf<OrganPortrait?>(null)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun fetchHealthPortrait(memberId: Long) {
        viewModelScope.launch {
            try {
                isLoading = true
                errorMessage = null
                portraitData = fetchHealthPortraitUseCase(memberId)
            } catch (e: Exception) {
                errorMessage = e.message
            } finally {
                isLoading = false
            }
        }
    }

    fun clearData() {
        portraitData = null
        errorMessage = null
    }
}
