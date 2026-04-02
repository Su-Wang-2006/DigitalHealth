// MemberModels.kt
package cn.andrew.digitalhealth.data.model

// 缁熶竴浣跨敤杩欎竴涓疄浣擄紝瀵瑰簲鍚庣鐨?MemberItem
data class MemberItem(
    val id: Long,
    val name: String,
    val birthday: String, // 蹇呴』鍙?birthday锛屽搴斿悗绔?MemberItem 鐨?private String birthday
    val gender: String,
    val avatarUrl: String?
)

data class MemberListResponse(
    val code: Int,
    val msg: String,
    val data: List<MemberItem>? // 蹇呴』鍙?data锛屽搴斿悗绔?MemberListResponse 鐨?private List<MemberItem> data
)

data class PrimaryMemberResponse(
    val code: Int,
    val msg: String,
    val data: MemberItem? // 瀵瑰簲鍚庣 PrimaryMemberResponse 鐨?private MemberItem data
)

data class CreateMemberResponse(
    val code: Int,
    val msg: String,
    val data: MemberItem? // 瀵瑰簲鍚庣 CreateMemberResponse 鐨?private MemberItem data
)

