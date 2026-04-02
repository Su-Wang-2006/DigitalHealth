package cn.andrew.digitalhealth.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "members")
data class MemberEntity(
    @PrimaryKey
    val id: Long,
    val name: String,
    val birthday: String,
    val gender: String,
    val avatarUrl: String?
)


