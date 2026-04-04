package cn.andrew.digitalhealth.presentation.ui.auth.state

data class AuthUiState(
    val phone: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

sealed interface AuthEffect {
    data object NavigateToHome : AuthEffect
    data object NavigateToProfileSetup : AuthEffect
}
