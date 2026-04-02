package cn.andrew.digitalhealth.domain.repository

import cn.andrew.digitalhealth.domain.entity.Metric
import kotlinx.coroutines.flow.Flow

interface MetricRepository {
    fun observeMemberMetrics(memberId: Long): Flow<List<Metric>>
    suspend fun fetchMemberMetrics(memberId: Long, limit: Int): List<Metric>
}

