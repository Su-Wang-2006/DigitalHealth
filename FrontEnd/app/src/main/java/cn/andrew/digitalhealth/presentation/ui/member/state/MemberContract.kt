package cn.andrew.digitalhealth.presentation.ui.member.state

import cn.andrew.digitalhealth.presentation.model.MemberItem

data class MemberUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val primaryMember: MemberItem? = null,
    val memberList: List<MemberItem> = emptyList(),
    val selectedMemberName: String = "",
    val selectedMemberGender: String = "",
    val selectedMemberAge: Int? = null
)

sealed interface MemberEffect {
    data object MemberCreated : MemberEffect
}
