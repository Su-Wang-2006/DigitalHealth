package cn.andrew.digitalhealth.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cn.andrew.digitalhealth.data.local.entity.UploadTaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UploadTaskDao {

    @Query("SELECT * FROM upload_tasks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<UploadTaskEntity>>

    @Query("SELECT * FROM upload_tasks ORDER BY createdAt DESC")
    suspend fun getAll(): List<UploadTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: UploadTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<UploadTaskEntity>)

    @Query("DELETE FROM upload_tasks WHERE id = :taskId")
    suspend fun deleteById(taskId: String)

    @Query("DELETE FROM upload_tasks")
    suspend fun clearAll()
}
