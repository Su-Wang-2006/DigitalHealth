package cn.andrew.digitalhealth.presentation.ui.organ.state

import cn.andrew.digitalhealth.domain.entity.OrganPortrait

data class OrganUiState(
    val portraitData: OrganPortrait? = null,
    val currentMemberId: Long? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
