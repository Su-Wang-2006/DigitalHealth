package cn.andrew.digitalhealth.domain.usecase.auth

import cn.andrew.digitalhealth.domain.repository.AuthRepository

class LoginUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(phone: String, password: String) = repository.login(phone, password)
}

class RegisterUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(phone: String, password: String) = repository.register(phone, password)
}


