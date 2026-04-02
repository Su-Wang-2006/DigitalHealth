package cn.andrew.digitalhealth.domain.entity

data class Member(
    val id: Long,
    val name: String,
    val birthday: String,
    val gender: String,
    val avatarUrl: String?
)
