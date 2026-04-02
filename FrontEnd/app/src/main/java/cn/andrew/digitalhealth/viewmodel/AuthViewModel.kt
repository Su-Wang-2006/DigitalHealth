package cn.andrew.digitalhealth.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.data.model.LoginRequest
import cn.andrew.digitalhealth.data.model.RegisterRequest
import cn.andrew.digitalhealth.data.network.RetrofitClient
import cn.andrew.digitalhealth.data.network.UserSession
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {

    // --- 共享状态 ---
    var phone: String by mutableStateOf("")
    var password: String by mutableStateOf("")
    var confirmPassword: String by mutableStateOf("")
    var isLoading: Boolean by mutableStateOf(false)     // 控制加载圈
    var errorMessage: String? by mutableStateOf(null) // 统一的错误提示消息
    var isPasswordVisible: Boolean by mutableStateOf(false)

    // --- 登录专用状态 ---
    var isRememberMe: Boolean by mutableStateOf(false)

    /**
     * 执行登录逻辑 (供登录按钮直接调用)
     * @param onSuccess 成功回调，带回 token
     */
    fun performLogin(onSuccess: (String) -> Unit) {
        if (phone.isBlank() || password.isBlank()) {
            errorMessage = "电话或密码不能为空"
            return
        }

        viewModelScope.launch {
            prepareRequest()
            loginInternal(onSuccess) // 执行核心登录逻辑
        }
    }

    /**
     * 执行注册逻辑
     * 注册成功后会自动执行登录逻辑
     * @param onSuccess 最终登录成功后的回调，带回 token
     */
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

                val request =
                    RegisterRequest(phone, password)
                val response = RetrofitClient.apiService.register(request)

                if (response.code == 200) {
                    // --- 关键步骤：注册成功后，直接调用内部登录逻辑 ---
                    // 注意：此时 prepareRequest 已经在上面执行过，isLoading 仍为 true
                    loginInternal(onSuccess)
                } else {
                    errorMessage = "注册失败: ${response.msg}"
                    isLoading = false // 只有失败了才在这里关闭加载
                }
            } catch (e: Exception) {
                handleException(e)
                isLoading = false
            }
        }
    }

    /**
     * 内部共享的登录逻辑 (抽取出来以便注册后复用)
     * 这是一个挂起函数，必须在协程中运行
     */
    private suspend fun loginInternal(onSuccess: (String) -> Unit) {
        try {
            // 注意：如果是由 performLogin 调用的，prepareRequest 会被重复执行一次，这没关系
            val request =
                LoginRequest(phone, password)
            val response = RetrofitClient.apiService.login(request)

            if (response.code == 200) {
                UserSession.token = response.token ?: ""
                // --- 直接把当前登录用的手机号存下来 ---
                UserSession.userPhone = phone
                onSuccess(UserSession.token)
            } else {
                errorMessage = "登录失败: ${response.msg}"
            }
        } catch (e: Exception) {
            handleException(e)
        } finally {
            isLoading = false // 最终无论成功还是失败，都关闭加载动画
        }
    }

    // --- 内部辅助方法 ---

    private fun prepareRequest() {
        isLoading = true
        errorMessage = null
    }

    private fun handleException(e: Exception) {
        errorMessage = "网络请求错误: ${e.localizedMessage}"
        e.printStackTrace()
    }

    fun clearError() {
        errorMessage = null
    }
}