package cn.andrew.digitalhealth.presentation.ui.archive.state

import cn.andrew.digitalhealth.presentation.model.ArchiveItem

data class UploadUiState(
    val errorMessage: String? = null,
    val isLoading: Boolean = false,
    val currentMemberId: Long? = null,
    val archiveScrollToTopToken: Int = 0,
    val archiveList: List<ArchiveItem> = emptyList(),
    val selectedArchiveItem: ArchiveItem? = null,
    val aiResult: String? = null,
    val isAnalyzing: Boolean = false,
    val structuredDataFormatted: String? = null
)

sealed interface UploadEffect {
    data object NavigateBackAfterQueued : UploadEffect
}
