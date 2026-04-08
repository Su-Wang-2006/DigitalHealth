package cn.andrew.digitalhealth.presentation.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.core.logging.AppLogger
import cn.andrew.digitalhealth.core.util.FileUploadHelper
import cn.andrew.digitalhealth.domain.request.CreateMemberCommand
import cn.andrew.digitalhealth.domain.usecase.member.CreateMemberUseCase
import cn.andrew.digitalhealth.domain.usecase.member.FetchMemberListUseCase
import cn.andrew.digitalhealth.domain.usecase.member.FetchPrimaryMemberUseCase
import cn.andrew.digitalhealth.presentation.mapper.toUiModel
import cn.andrew.digitalhealth.presentation.model.MemberItem
import cn.andrew.digitalhealth.presentation.ui.common.component.calculateAge
import cn.andrew.digitalhealth.presentation.ui.member.state.MemberEffect
import cn.andrew.digitalhealth.presentation.ui.member.state.MemberUiState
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
import kotlinx.coroutines.withContext
import javax.inject.Inject

private const val TAG = "MemberViewModel"

@HiltViewModel
class MemberViewModel @Inject constructor(
    private val fetchPrimaryMemberUseCase: FetchPrimaryMemberUseCase,
    private val fetchMemberListUseCase: FetchMemberListUseCase,
    private val createMemberUseCase: CreateMemberUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MemberUiState())
    val uiState: StateFlow<MemberUiState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<MemberEffect>()
    val effect: SharedFlow<MemberEffect> = _effect.asSharedFlow()

    fun selectMember(name: String, gender: String, birthday: String) {
        _uiState.update {
            it.copy(
                selectedMemberName = name,
                selectedMemberGender = gender,
                selectedMemberAge = calculateAge(birthday)
            )
        }
        AppLogger.d(TAG, "Selected member: $name / $gender")
    }

    fun selectMember(member: MemberItem) {
        selectMember(member.name, member.gender, member.birthday)
    }

    fun fetchPrimaryMember() {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                val primaryMember = withContext(Dispatchers.IO) {
                    fetchPrimaryMemberUseCase()?.toUiModel()
                }
                _uiState.update { current ->
                    resolveSelection(current.copy(primaryMember = primaryMember, isLoading = false))
                }
            } catch (e: Exception) {
                setError("网络请求失败: ${e.localizedMessage}")
                AppLogger.e(TAG, "fetchPrimaryMember failed", e)
            }
        }
    }

    fun fetchMemberList() {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                val memberList = withContext(Dispatchers.IO) {
                    fetchMemberListUseCase().map { it.toUiModel() }
                }
                _uiState.update { current ->
                    resolveSelection(current.copy(memberList = memberList, isLoading = false))
                }
            } catch (e: Exception) {
                setError("网络请求失败: ${e.localizedMessage}")
                AppLogger.e(TAG, "fetchMemberList failed", e)
            }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val primaryMember = withContext(Dispatchers.IO) {
                    fetchPrimaryMemberUseCase()?.toUiModel()
                }
                val memberList = withContext(Dispatchers.IO) {
                    fetchMemberListUseCase().map { it.toUiModel() }
                }
                _uiState.update { current ->
                    resolveSelection(
                        current.copy(
                            isLoading = false,
                            primaryMember = primaryMember,
                            memberList = memberList
                        )
                    )
                }
            } catch (e: Exception) {
                setError("网络请求失败: ${e.localizedMessage}")
                AppLogger.e(TAG, "refreshAll failed", e)
            }
        }
    }

    fun createMember(
        context: Context,
        name: String,
        birthday: String,
        gender: String,
        avatarUri: String?
    ) {
        if (name.isBlank()) {
            setError("姓名不能为空")
            return
        }

        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }

                val avatarPayload = avatarUri
                    ?.takeIf { it.isNotBlank() }
                    ?.let { FileUploadHelper.uriToFilePayload(context, Uri.parse(it), "avatar") }

                val response = createMemberUseCase(
                    CreateMemberCommand(
                        name = name,
                        birthday = birthday,
                        gender = gender,
                        avatar = avatarPayload
                    )
                ).toUiModel()

                if (response.code == 200) {
                    val memberList = withContext(Dispatchers.IO) {
                        fetchMemberListUseCase().map { it.toUiModel() }
                    }
                    _uiState.update { current ->
                        resolveSelection(
                            current.copy(
                                isLoading = false,
                                memberList = memberList,
                                primaryMember = current.primaryMember ?: response.data
                            )
                        )
                    }
                    _effect.emit(MemberEffect.MemberCreated)
                } else {
                    setError(response.msg)
                }
            } catch (e: Exception) {
                setError("网络请求失败: ${e.localizedMessage}")
                AppLogger.e(TAG, "createMember failed", e)
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun resetState() {
        _uiState.update { it.copy(errorMessage = null, isLoading = false) }
    }

    private fun resolveSelection(state: MemberUiState): MemberUiState {
        val selectedMember = when {
            state.selectedMemberName.isNotBlank() -> {
                state.memberList.find { it.name == state.selectedMemberName }
                    ?: state.primaryMember
                    ?: state.memberList.firstOrNull()
            }

            else -> state.primaryMember ?: state.memberList.firstOrNull()
        }

        return state.copy(
            selectedMemberName = selectedMember?.name.orEmpty(),
            selectedMemberGender = selectedMember?.gender.orEmpty(),
            selectedMemberAge = selectedMember?.birthday?.let(::calculateAge)
        )
    }

    private fun setError(message: String) {
        _uiState.update { it.copy(isLoading = false, errorMessage = message) }
    }
}
