package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.datasource.remote.OrganRemoteDataSource
import cn.andrew.digitalhealth.data.mapper.toDomain
import cn.andrew.digitalhealth.domain.entity.OrganPortrait
import cn.andrew.digitalhealth.domain.repository.OrganRepository
import javax.inject.Inject

class OrganRepositoryImpl @Inject constructor(
    private val remoteDataSource: OrganRemoteDataSource
) : OrganRepository {

    override suspend fun fetchHealthPortrait(memberId: Long): OrganPortrait {
        return remoteDataSource.getHealthPortrait(memberId).toDomain()
    }
}
