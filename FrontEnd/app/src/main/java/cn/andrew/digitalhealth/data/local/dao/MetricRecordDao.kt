package cn.andrew.digitalhealth.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cn.andrew.digitalhealth.data.local.entity.MetricRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MetricRecordDao {

    @Query(
        "SELECT * FROM metric_records " +
            "WHERE memberId = :memberId " +
            "ORDER BY time DESC, localId DESC"
    )
    fun observeByMember(memberId: Long): Flow<List<MetricRecordEntity>>

    @Query(
        "SELECT * FROM metric_records " +
            "WHERE memberId = :memberId " +
            "ORDER BY time DESC, localId DESC"
    )
    suspend fun getByMember(memberId: Long): List<MetricRecordEntity>

    @Query(
        "SELECT * FROM metric_records " +
            "WHERE memberId = :memberId AND metricName = :metricName " +
            "ORDER BY time DESC, localId DESC"
    )
    suspend fun getByMetric(memberId: Long, metricName: String): List<MetricRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<MetricRecordEntity>)

    @Query("DELETE FROM metric_records WHERE memberId = :memberId")
    suspend fun clearByMember(memberId: Long)

    @Query("DELETE FROM metric_records")
    suspend fun clear()
}


