package cn.andrew.digitalhealth.domain.usecase.auth

import cn.andrew.digitalhealth.domain.repository.AuthRepository
import javax.inject.Inject

class LoginUseCase @Inject constructor(private val repository: AuthRepository) {
    suspend operator fun invoke(phone: String, password: String) = repository.login(phone, password)
}

class RegisterUseCase @Inject constructor(private val repository: AuthRepository) {
    suspend operator fun invoke(phone: String, password: String) = repository.register(phone, password)
}

class PersistSessionUseCase @Inject constructor(private val repository: AuthRepository) {
    suspend operator fun invoke(token: String, userPhone: String) {
        repository.persistSession(token, userPhone)
    }
}
