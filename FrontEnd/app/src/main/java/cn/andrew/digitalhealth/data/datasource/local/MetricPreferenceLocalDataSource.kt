package cn.andrew.digitalhealth.data.datasource.local

import cn.andrew.digitalhealth.data.local.dao.MetricPreferenceDao
import cn.andrew.digitalhealth.data.local.entity.MetricPreferenceEntity
import javax.inject.Inject

class MetricPreferenceLocalDataSource @Inject constructor(
    private val metricPreferenceDao: MetricPreferenceDao
) {
    suspend fun getAll(): List<MetricPreferenceEntity> = metricPreferenceDao.getAll()
    suspend fun replaceAll(items: List<MetricPreferenceEntity>) {
        metricPreferenceDao.clearAll()
        metricPreferenceDao.upsertAll(items)
    }
}
