package cn.andrew.digitalhealth.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "organ_portraits")
data class OrganPortraitEntity(
    @PrimaryKey
    val memberId: Long,
    val portraitJson: String,
    val updatedAt: Long
)
