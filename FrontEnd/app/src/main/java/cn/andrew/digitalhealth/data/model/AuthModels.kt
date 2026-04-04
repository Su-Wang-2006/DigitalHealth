package cn.andrew.digitalhealth.data.model

// --- 登录相关 ---
data class LoginRequest(
    val phone: String,
    val password: String
)

data class LoginResponse(
    val code: Int,
    val msg: String,
    val token: String?
)

// --- 注册相关 ---
data class RegisterRequest(
    val phone: String,
    val password: String
)

data class RegisterResponse(
    val code: Int,
    val msg: String,
    val userId: String?
)

