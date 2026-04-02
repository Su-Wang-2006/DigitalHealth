package cn.andrew.digitalhealth.data.datasource.remote

import cn.andrew.digitalhealth.data.datasource.remote.api.ApiService
import cn.andrew.digitalhealth.presentation.view.metric.MetricsResponse
import javax.inject.Inject

class MetricRemoteDataSource @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getMemberMetrics(memberId: Long, limit: Int): MetricsResponse {
        return apiService.getMemberMetrics(memberId, limit)
    }
}
