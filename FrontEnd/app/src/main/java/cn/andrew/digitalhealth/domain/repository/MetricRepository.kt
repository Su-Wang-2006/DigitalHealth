package cn.andrew.digitalhealth.domain.repository

import cn.andrew.digitalhealth.domain.entity.Metric
import cn.andrew.digitalhealth.domain.entity.MetricPreferenceCategory
import kotlinx.coroutines.flow.Flow

interface MetricRepository {
    fun observeMemberMetrics(memberId: Long): Flow<List<Metric>>
    suspend fun fetchMemberMetrics(memberId: Long, limit: Int): List<Metric>
    suspend fun getMetricPreferences(): List<MetricPreferenceCategory>
    suspend fun saveMetricPreferences(categories: List<MetricPreferenceCategory>)
}
