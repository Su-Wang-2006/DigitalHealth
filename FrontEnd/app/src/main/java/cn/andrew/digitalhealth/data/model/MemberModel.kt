// MemberModels.kt
package cn.andrew.digitalhealth.data.model

// 统一使用这一个实体，对应后端的 MemberItem
data class MemberItem(
    val id: Long,
    val name: String,
    val birthday: String, // 必须叫 birthday，对应后端 MemberItem 的 private String birthday
    val gender: String,
    val avatarUrl: String?
)

data class MemberListResponse(
    val code: Int,
    val msg: String,
    val data: List<MemberItem>? // 必须叫 data，对应后端 MemberListResponse 的 private List<MemberItem> data
)

data class PrimaryMemberResponse(
    val code: Int,
    val msg: String,
    val data: MemberItem? // 对应后端 PrimaryMemberResponse 的 private MemberItem data
)

data class CreateMemberResponse(
    val code: Int,
    val msg: String,
    val data: MemberItem? // 对应后端 CreateMemberResponse 的 private MemberItem data
)