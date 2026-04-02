package cn.andrew.digitalhealth.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cn.andrew.digitalhealth.data.local.entity.ArchiveEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ArchiveDao {

    @Query("SELECT * FROM archives WHERE memberId = :memberId ORDER BY uploadTime DESC, id DESC")
    fun observeByMember(memberId: Long): Flow<List<ArchiveEntity>>

    @Query("SELECT * FROM archives WHERE memberId = :memberId ORDER BY uploadTime DESC, id DESC")
    suspend fun getByMember(memberId: Long): List<ArchiveEntity>

    @Query("SELECT * FROM archives WHERE id = :archiveId LIMIT 1")
    suspend fun getById(archiveId: Long): ArchiveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(archive: ArchiveEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(archives: List<ArchiveEntity>)

    @Query("DELETE FROM archives WHERE memberId = :memberId")
    suspend fun clearByMember(memberId: Long)

    @Query("DELETE FROM archives")
    suspend fun clear()
}


