package cn.andrew.digitalhealth.presentation.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.core.session.UserSession
import cn.andrew.digitalhealth.domain.usecase.auth.LoginUseCase
import cn.andrew.digitalhealth.domain.usecase.auth.RegisterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase
) : ViewModel() {

    var phone: String by mutableStateOf("")
    var password: String by mutableStateOf("")
    var confirmPassword: String by mutableStateOf("")
    var isLoading: Boolean by mutableStateOf(false)
    var errorMessage: String? by mutableStateOf(null)
    var isPasswordVisible: Boolean by mutableStateOf(false)
    var isRememberMe: Boolean by mutableStateOf(false)

    fun performLogin(onSuccess: (String) -> Unit) {
        if (phone.isBlank() || password.isBlank()) {
            errorMessage = "电话或密码不能为空"
            return
        }

        viewModelScope.launch {
            prepareRequest()
            loginInternal(onSuccess)
        }
    }

    fun performRegister(onSuccess: (String) -> Unit) {
        if (phone.isBlank() || password.isBlank()) {
            errorMessage = "电话或密码不能为空"
            return
        }
        if (password != confirmPassword) {
            errorMessage = "两次输入的密码不一致"
            return
        }

        viewModelScope.launch {
            try {
                prepareRequest()
                val response = registerUseCase(phone, password)
                if (response.code == 200) {
                    loginInternal(onSuccess)
                } else {
                    errorMessage = "注册失败: ${response.msg}"
                    isLoading = false
                }
            } catch (e: Exception) {
                handleException(e)
                isLoading = false
            }
        }
    }

    private suspend fun loginInternal(onSuccess: (String) -> Unit) {
        try {
            val response = loginUseCase(phone, password)
            if (response.code == 200) {
                UserSession.token = response.token.orEmpty()
                UserSession.userPhone = phone
                onSuccess(UserSession.token)
            } else {
                errorMessage = "登录失败: ${response.msg}"
            }
        } catch (e: Exception) {
            handleException(e)
        } finally {
            isLoading = false
        }
    }

    private fun prepareRequest() {
        isLoading = true
        errorMessage = null
    }

    private fun handleException(e: Exception) {
        errorMessage = "网络请求错误: ${e.localizedMessage}"
    }

    fun clearError() {
        errorMessage = null
    }
}
