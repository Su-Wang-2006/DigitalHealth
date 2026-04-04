// MemberModels.kt
package cn.andrew.digitalhealth.data.model

// 统一使用这一组模型，对应后端的 MemberItem / Response 结构
data class MemberItem(
    val id: Long,
    val name: String,
    val birthday: String, // 必须使用 birthday 字段名，对应后端 MemberItem 的 birthday
    val gender: String,
    val avatarUrl: String?
)

data class MemberListResponse(
    val code: Int,
    val msg: String,
    val data: List<MemberItem>? // 对应后端 MemberListResponse 的 data 字段
)

data class PrimaryMemberResponse(
    val code: Int,
    val msg: String,
    val data: MemberItem? // 对应后端 PrimaryMemberResponse 的 data 字段
)

data class CreateMemberResponse(
    val code: Int,
    val msg: String,
    val data: MemberItem? // 对应后端 CreateMemberResponse 的 data 字段
)

