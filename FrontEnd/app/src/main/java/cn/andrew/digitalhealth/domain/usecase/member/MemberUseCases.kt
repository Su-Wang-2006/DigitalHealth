package cn.andrew.digitalhealth.domain.usecase.member

import android.content.Context
import cn.andrew.digitalhealth.domain.repository.MemberRepository
import javax.inject.Inject

class ObserveMembersUseCase @Inject constructor(private val repository: MemberRepository) {
    operator fun invoke() = repository.observeMembers()
}

class FetchPrimaryMemberUseCase @Inject constructor(private val repository: MemberRepository) {
    suspend operator fun invoke() = repository.fetchPrimaryMember()
}

class FetchMemberListUseCase @Inject constructor(private val repository: MemberRepository) {
    suspend operator fun invoke() = repository.fetchMemberList()
}

class CreateMemberUseCase @Inject constructor(private val repository: MemberRepository) {
    suspend operator fun invoke(
        context: Context,
        name: String,
        birthday: String,
        gender: String,
        avatarUri: String?
    ) = repository.createMember(context, name, birthday, gender, avatarUri)
}


