package cn.andrew.digitalhealth.data.datasource.remote

import cn.andrew.digitalhealth.data.datasource.remote.api.ApiService
import cn.andrew.digitalhealth.presentation.view.metric.MetricsResponse

class MetricRemoteDataSource(
    private val apiService: ApiService
) {
    suspend fun getMemberMetrics(memberId: Long, limit: Int): MetricsResponse {
        return apiService.getMemberMetrics(memberId, limit)
    }
}
