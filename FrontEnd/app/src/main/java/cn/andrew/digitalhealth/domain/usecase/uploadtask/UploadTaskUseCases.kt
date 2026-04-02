package cn.andrew.digitalhealth.domain.usecase.uploadtask

import cn.andrew.digitalhealth.domain.entity.UploadTask
import cn.andrew.digitalhealth.domain.repository.UploadTaskRepository
import javax.inject.Inject

class ObserveUploadTasksUseCase @Inject constructor(
    private val repository: UploadTaskRepository
) {
    operator fun invoke() = repository.observeUploadTasks()
}

class SaveUploadTaskUseCase @Inject constructor(
    private val repository: UploadTaskRepository
) {
    suspend operator fun invoke(task: UploadTask) = repository.saveUploadTask(task)
}

class RemoveUploadTaskUseCase @Inject constructor(
    private val repository: UploadTaskRepository
) {
    suspend operator fun invoke(taskId: String) = repository.removeUploadTask(taskId)
}
