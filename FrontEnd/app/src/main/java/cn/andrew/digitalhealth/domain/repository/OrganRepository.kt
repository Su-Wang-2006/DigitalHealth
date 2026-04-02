package cn.andrew.digitalhealth.domain.repository

import cn.andrew.digitalhealth.domain.entity.OrganPortrait

interface OrganRepository {
    suspend fun getCachedHealthPortrait(memberId: Long): OrganPortrait?
    suspend fun fetchHealthPortrait(memberId: Long): OrganPortrait
}
