package cn.andrew.digitalhealth.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cn.andrew.digitalhealth.data.local.entity.OrganPortraitEntity

@Dao
interface OrganPortraitDao {

    @Query("SELECT * FROM organ_portraits WHERE memberId = :memberId LIMIT 1")
    suspend fun getByMemberId(memberId: Long): OrganPortraitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: OrganPortraitEntity)

    @Query("DELETE FROM organ_portraits WHERE memberId = :memberId")
    suspend fun deleteByMemberId(memberId: Long)
}
