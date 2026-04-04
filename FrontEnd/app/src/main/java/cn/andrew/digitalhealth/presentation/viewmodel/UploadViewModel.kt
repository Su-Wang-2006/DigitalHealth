package cn.andrew.digitalhealth.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.core.logging.AppLogger
import cn.andrew.digitalhealth.core.util.FileUploadHelper
import cn.andrew.digitalhealth.domain.entity.UploadTask as DomainUploadTask
import cn.andrew.digitalhealth.domain.request.UploadArchiveCommand
import cn.andrew.digitalhealth.domain.usecase.archive.FetchArchivesUseCase
import cn.andrew.digitalhealth.domain.usecase.archive.FetchReportDetailUseCase
import cn.andrew.digitalhealth.domain.usecase.archive.UploadArchiveUseCase
import cn.andrew.digitalhealth.domain.usecase.uploadtask.ObserveUploadTasksUseCase
import cn.andrew.digitalhealth.domain.usecase.uploadtask.RemoveUploadTaskUseCase
import cn.andrew.digitalhealth.domain.usecase.uploadtask.SaveUploadTaskUseCase
import cn.andrew.digitalhealth.presentation.mapper.toUiModel
import cn.andrew.digitalhealth.presentation.model.ArchiveFile
import cn.andrew.digitalhealth.presentation.model.ArchiveItem
import cn.andrew.digitalhealth.presentation.model.UploadTask
import cn.andrew.digitalhealth.presentation.ui.archive.state.UploadEffect
import cn.andrew.digitalhealth.presentation.ui.archive.state.UploadUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject

private const val TAG = "UploadViewModel"

@HiltViewModel
class UploadViewModel @Inject constructor(
    private val uploadArchiveUseCase: UploadArchiveUseCase,
    private val fetchArchivesUseCase: FetchArchivesUseCase,
    private val fetchReportDetailUseCase: FetchReportDetailUseCase,
    private val observeUploadTasksUseCase: ObserveUploadTasksUseCase,
    private val saveUploadTaskUseCase: SaveUploadTaskUseCase,
    private val removeUploadTaskUseCase: RemoveUploadTaskUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(UploadUiState())
    val uiState: StateFlow<UploadUiState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<UploadEffect>()
    val effect: SharedFlow<UploadEffect> = _effect.asSharedFlow()

    private val _uploadTasks = MutableStateFlow<List<UploadTask>>(emptyList())
    val uploadTasks: StateFlow<List<UploadTask>> = _uploadTasks.asStateFlow()

    init {
        viewModelScope.launch {
            observeUploadTasksUseCase().collect { tasks ->
                _uploadTasks.value = tasks.map { it.toUiModel() }
            }
        }
    }

    fun uploadArchives(
        context: Context,
        memberId: Long,
        memberName: String,
        reportType: String,
        reportDate: String,
        files: List<ArchiveFile>
    ) {
        if (files.isEmpty()) {
            setError("请先添加档案图片")
            return
        }

        val taskId = UUID.randomUUID().toString()
        val uploadTask = DomainUploadTask(
            id = taskId,
            memberName = memberName,
            isUploading = true,
            isError = false,
            errorMsg = null,
            createdAt = System.currentTimeMillis()
        )

        viewModelScope.launch {
            saveUploadTaskUseCase(uploadTask)
            _effect.emit(UploadEffect.NavigateBackAfterQueued)
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val filePayloads = files.mapNotNull { archiveFile ->
                    FileUploadHelper.uriToFilePayload(context, archiveFile.uri, "files")
                }
                if (filePayloads.isEmpty()) {
                    throw IllegalStateException("图片处理失败")
                }

                val response = uploadArchiveUseCase(
                    UploadArchiveCommand(
                        memberId = memberId,
                        reportType = reportType,
                        reportDate = reportDate,
                        files = filePayloads
                    )
                )

                if (response.code == 200) {
                    removeUploadTaskUseCase(taskId)
                    fetchArchives(memberId)
                } else {
                    throw IllegalStateException(response.msg)
                }
            } catch (e: Exception) {
                AppLogger.e(TAG, "uploadArchives failed", e)
                saveUploadTaskUseCase(
                    uploadTask.copy(
                        isUploading = false,
                        isError = true,
                        errorMsg = e.message
                    )
                )
            }
        }
    }

    fun removeTask(taskId: String) {
        viewModelScope.launch {
            removeUploadTaskUseCase(taskId)
        }
    }

    fun selectArchiveItem(item: ArchiveItem) {
        _uiState.update {
            it.copy(
                selectedArchiveItem = item,
                aiResult = item.aiSummary,
                structuredDataFormatted = formatStructuredData(item.structuredData)
            )
        }
    }

    fun fetchArchives(memberId: Long) {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                val archiveList = fetchArchivesUseCase(memberId).map { it.toUiModel() }
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        archiveList = archiveList,
                        selectedArchiveItem = current.selectedArchiveItem?.let { selected ->
                            archiveList.find { it.id == selected.id } ?: selected
                        }
                    )
                }
            } catch (e: Exception) {
                AppLogger.e(TAG, "fetchArchives failed", e)
                setError("获取档案列表失败: ${e.localizedMessage}")
            }
        }
    }

    fun fetchReportDetail(reportId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true, errorMessage = null) }
            try {
                val item = fetchReportDetailUseCase(reportId)
                if (item != null) {
                    val archiveItem = item.toUiModel()
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            selectedArchiveItem = archiveItem,
                            aiResult = item.aiSummary,
                            structuredDataFormatted = formatStructuredData(item.structuredData)
                        )
                    }
                } else {
                    setError("获取详情失败")
                }
            } catch (e: Exception) {
                AppLogger.e(TAG, "fetchReportDetail failed", e)
                setError("获取详情失败: ${e.message}")
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun formatStructuredData(jsonString: String?): String {
        if (jsonString.isNullOrEmpty()) return "暂无结构化数据"
        return try {
            JSONObject(jsonString).toString(2)
        } catch (_: Exception) {
            jsonString
        }
    }

    private fun setError(message: String) {
        _uiState.update { it.copy(isLoading = false, isAnalyzing = false, errorMessage = message) }
    }
}
