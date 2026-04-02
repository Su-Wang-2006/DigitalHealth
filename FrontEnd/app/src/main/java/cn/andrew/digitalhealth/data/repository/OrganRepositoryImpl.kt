package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.datasource.local.OrganLocalDataSource
import cn.andrew.digitalhealth.data.datasource.remote.OrganRemoteDataSource
import cn.andrew.digitalhealth.data.mapper.toDomain
import cn.andrew.digitalhealth.data.local.entity.OrganPortraitEntity
import com.google.gson.Gson
import cn.andrew.digitalhealth.domain.entity.OrganPortrait
import cn.andrew.digitalhealth.domain.repository.OrganRepository
import javax.inject.Inject

class OrganRepositoryImpl @Inject constructor(
    private val remoteDataSource: OrganRemoteDataSource,
    private val localDataSource: OrganLocalDataSource
) : OrganRepository {

    private val gson = Gson()

    override suspend fun getCachedHealthPortrait(memberId: Long): OrganPortrait? {
        return localDataSource.getByMemberId(memberId)?.let { entity ->
            gson.fromJson(entity.portraitJson, OrganPortrait::class.java)
        }
    }

    override suspend fun fetchHealthPortrait(memberId: Long): OrganPortrait {
        val portrait = remoteDataSource.getHealthPortrait(memberId).toDomain()
        localDataSource.upsert(
            OrganPortraitEntity(
                memberId = memberId,
                portraitJson = gson.toJson(portrait),
                updatedAt = System.currentTimeMillis()
            )
        )
        return portrait
    }
}
