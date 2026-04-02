package cn.andrew.digitalhealth.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import cn.andrew.digitalhealth.data.local.dao.ArchiveDao
import cn.andrew.digitalhealth.data.local.dao.ChatMessageDao
import cn.andrew.digitalhealth.data.local.dao.ChatSessionDao
import cn.andrew.digitalhealth.data.local.dao.MemberDao
import cn.andrew.digitalhealth.data.local.dao.MetricRecordDao
import cn.andrew.digitalhealth.data.local.entity.ArchiveEntity
import cn.andrew.digitalhealth.data.local.entity.ChatMessageEntity
import cn.andrew.digitalhealth.data.local.entity.ChatSessionEntity
import cn.andrew.digitalhealth.data.local.entity.MemberEntity
import cn.andrew.digitalhealth.data.local.entity.MetricRecordEntity

@Database(
    entities = [
        MemberEntity::class,
        ArchiveEntity::class,
        MetricRecordEntity::class,
        ChatMessageEntity::class,
        ChatSessionEntity::class,
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun memberDao(): MemberDao
    abstract fun archiveDao(): ArchiveDao
    abstract fun metricRecordDao(): MetricRecordDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun chatSessionDao(): ChatSessionDao
}
