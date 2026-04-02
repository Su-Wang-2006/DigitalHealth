package cn.andrew.digitalhealth.domain.repository

import cn.andrew.digitalhealth.domain.entity.OrganPortrait

interface OrganRepository {
    suspend fun fetchHealthPortrait(memberId: Long): OrganPortrait
}
