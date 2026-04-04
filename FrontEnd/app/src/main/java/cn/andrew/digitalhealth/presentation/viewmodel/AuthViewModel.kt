package cn.andrew.digitalhealth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.domain.usecase.auth.LoginUseCase
import cn.andrew.digitalhealth.domain.usecase.auth.PersistSessionUseCase
import cn.andrew.digitalhealth.domain.usecase.auth.RegisterUseCase
import cn.andrew.digitalhealth.presentation.ui.auth.state.AuthEffect
import cn.andrew.digitalhealth.presentation.ui.auth.state.AuthUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase,
    private val persistSessionUseCase: PersistSessionUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<AuthEffect>()
    val effect: SharedFlow<AuthEffect> = _effect.asSharedFlow()

    fun onPhoneChanged(value: String) {
        _uiState.update { it.copy(phone = value) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(password = value) }
    }

    fun onConfirmPasswordChanged(value: String) {
        _uiState.update { it.copy(confirmPassword = value) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun performLogin() {
        val state = _uiState.value
        if (state.phone.isBlank() || state.password.isBlank()) {
            setError("手机号或密码不能为空")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            try {
                val response = loginUseCase(state.phone, state.password)
                if (response.code == 200) {
                    persistSessionUseCase(response.token.orEmpty(), state.phone)
                    _uiState.update { it.copy(isLoading = false) }
                    _effect.emit(AuthEffect.NavigateToHome)
                } else {
                    setError("登录失败: ${response.msg}")
                }
            } catch (e: Exception) {
                setError("网络请求失败: ${e.localizedMessage}")
            }
        }
    }

    fun performRegister() {
        val state = _uiState.value
        if (state.phone.isBlank() || state.password.isBlank()) {
            setError("手机号或密码不能为空")
            return
        }
        if (state.password != state.confirmPassword) {
            setError("两次输入的密码不一致")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            try {
                val response = registerUseCase(state.phone, state.password)
                if (response.code == 200) {
                    val loginResponse = loginUseCase(state.phone, state.password)
                    if (loginResponse.code == 200) {
                        persistSessionUseCase(loginResponse.token.orEmpty(), state.phone)
                        _uiState.update { it.copy(isLoading = false) }
                        _effect.emit(AuthEffect.NavigateToProfileSetup)
                    } else {
                        setError("登录失败: ${loginResponse.msg}")
                    }
                } else {
                    setError("注册失败: ${response.msg}")
                }
            } catch (e: Exception) {
                setError("网络请求失败: ${e.localizedMessage}")
            }
        }
    }

    private fun setError(message: String) {
        _uiState.update { it.copy(isLoading = false, errorMessage = message) }
    }
}
