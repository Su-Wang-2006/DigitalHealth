package cn.andrew.digitalhealth.domain.usecase.organ

import cn.andrew.digitalhealth.domain.repository.OrganRepository
import javax.inject.Inject

class GetCachedHealthPortraitUseCase @Inject constructor(
    private val repository: OrganRepository
) {
    suspend operator fun invoke(memberId: Long) = repository.getCachedHealthPortrait(memberId)
}
