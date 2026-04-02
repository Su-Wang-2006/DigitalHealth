package cn.andrew.digitalhealth.domain.repository

import cn.andrew.digitalhealth.domain.entity.UploadTask
import kotlinx.coroutines.flow.Flow

interface UploadTaskRepository {
    fun observeUploadTasks(): Flow<List<UploadTask>>
    suspend fun saveUploadTask(task: UploadTask)
    suspend fun removeUploadTask(taskId: String)
}
