package cn.andrew.digitalhealth.data.model

// --- 鐧诲綍鐩稿叧 ---
data class LoginRequest(
    val phone: String,
    val password: String
)

data class LoginResponse(
    val code: Int,
    val msg: String,
    val token: String?
)

// --- 娉ㄥ唽鐩稿叧 ---
data class RegisterRequest(
    val phone: String,
    val password: String
)

data class RegisterResponse(
    val code: Int,
    val msg: String,
    val userId: String?
)

