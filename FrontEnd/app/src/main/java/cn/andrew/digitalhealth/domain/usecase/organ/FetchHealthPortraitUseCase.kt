package cn.andrew.digitalhealth.domain.usecase.organ

import cn.andrew.digitalhealth.domain.repository.OrganRepository
import javax.inject.Inject

class FetchHealthPortraitUseCase @Inject constructor(
    private val repository: OrganRepository
) {
    suspend operator fun invoke(memberId: Long) = repository.fetchHealthPortrait(memberId)
}
