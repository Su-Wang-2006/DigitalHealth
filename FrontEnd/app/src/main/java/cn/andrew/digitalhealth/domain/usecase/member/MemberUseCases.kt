package cn.andrew.digitalhealth.domain.usecase.member

import android.content.Context
import cn.andrew.digitalhealth.domain.repository.MemberRepository

class ObserveMembersUseCase(private val repository: MemberRepository) {
    operator fun invoke() = repository.observeMembers()
}

class FetchPrimaryMemberUseCase(private val repository: MemberRepository) {
    suspend operator fun invoke() = repository.fetchPrimaryMember()
}

class FetchMemberListUseCase(private val repository: MemberRepository) {
    suspend operator fun invoke() = repository.fetchMemberList()
}

class CreateMemberUseCase(private val repository: MemberRepository) {
    suspend operator fun invoke(
        context: Context,
        name: String,
        birthday: String,
        gender: String,
        avatarUri: String?
    ) = repository.createMember(context, name, birthday, gender, avatarUri)
}


