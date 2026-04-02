package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.datasource.local.MetricLocalDataSource
import cn.andrew.digitalhealth.data.datasource.remote.MetricRemoteDataSource
import cn.andrew.digitalhealth.data.local.mapper.toEntities
import cn.andrew.digitalhealth.data.local.mapper.toMetricItemDtos
import cn.andrew.digitalhealth.data.mapper.toDomain
import cn.andrew.digitalhealth.domain.entity.Metric
import cn.andrew.digitalhealth.domain.repository.MetricRepository as MetricRepositoryContract
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class MetricRepository @Inject constructor(
    private val remoteDataSource: MetricRemoteDataSource,
    private val localDataSource: MetricLocalDataSource
) : MetricRepositoryContract {

    override fun observeMemberMetrics(memberId: Long): Flow<List<Metric>> {
        return localDataSource.observeByMember(memberId).map { records ->
            records.toMetricItemDtos().map { it.toDomain() }
        }
    }

    override suspend fun fetchMemberMetrics(memberId: Long, limit: Int): List<Metric> {
        return try {
            val response = remoteDataSource.getMemberMetrics(memberId, limit)
            if (response.code == 200) {
                val items = response.data?.items.orEmpty()
                localDataSource.clearByMember(memberId)
                val entities = items.toEntities(memberId)
                if (entities.isNotEmpty()) {
                    localDataSource.insertAll(entities)
                }
                items.map { it.toDomain() }
            } else {
                localDataSource.getByMember(memberId).toMetricItemDtos().map { it.toDomain() }
            }
        } catch (_: Exception) {
            localDataSource.getByMember(memberId).toMetricItemDtos().map { it.toDomain() }
        }
    }
}
