package cn.andrew.digitalhealth.domain.usecase.member

import cn.andrew.digitalhealth.domain.repository.MemberRepository
import cn.andrew.digitalhealth.domain.request.CreateMemberCommand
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
    suspend operator fun invoke(command: CreateMemberCommand) = repository.createMember(command)
}
