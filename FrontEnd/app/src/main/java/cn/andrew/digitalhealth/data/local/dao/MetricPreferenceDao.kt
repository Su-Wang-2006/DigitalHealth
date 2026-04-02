package cn.andrew.digitalhealth.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cn.andrew.digitalhealth.data.local.entity.MetricPreferenceEntity

@Dao
interface MetricPreferenceDao {

    @Query("SELECT * FROM metric_preferences ORDER BY categoryOrder ASC, itemOrder ASC")
    suspend fun getAll(): List<MetricPreferenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<MetricPreferenceEntity>)

    @Query("DELETE FROM metric_preferences")
    suspend fun clearAll()
}
