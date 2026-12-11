package com.example.abhayhealth.feature.visualhealth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.abhayhealth.core.common.DefaultDispatcherProvider
import com.example.abhayhealth.core.common.DispatcherProvider
import com.example.abhayhealth.domain.model.AuthState
import com.example.abhayhealth.domain.repository.AuthRepository
import com.example.abhayhealth.feature.healthintelligence.domain.AssessmentReportData
import com.example.abhayhealth.feature.healthintelligence.domain.VisualCategory
import com.example.abhayhealth.feature.visualhealth.data.VisualHealthEntity
import com.example.abhayhealth.feature.visualhealth.data.VisualHealthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class VisualHealthUiState(
    val primaryAccountUid: String = "",
    val selectedCategory: VisualCategory = VisualCategory.NAILS,
    val capturedImageUri: String? = null,
    val selectedSymptoms: List<String> = emptyList(),
    val assessmentReport: AssessmentReportData? = null,
    val pastSessions: List<VisualHealthEntity> = emptyList(),
    val isAnalyzing: Boolean = false
)

class VisualHealthViewModel(
    private val visualHealthRepository: VisualHealthRepository?,
    private val authRepository: AuthRepository?,
    private val dispatcherProvider: DispatcherProvider = DefaultDispatcherProvider()
) : ViewModel() {

    private val _uiState = MutableStateFlow(VisualHealthUiState())
    val uiState: StateFlow<VisualHealthUiState> = _uiState.asStateFlow()

    init {
        observeSessions()
    }

    private fun observeSessions() {
        viewModelScope.launch(dispatcherProvider.main) {
            val authFlow = authRepository?.authState ?: MutableStateFlow(AuthState.Initial)
            authFlow.collectLatest { authState ->
                val uid = if (authState is AuthState.Authenticated) {
                    authState.user.uid
                } else {
                    authRepository?.currentUser?.uid?.ifBlank { null }
                }

                if (uid.isNullOrBlank()) {
                    _uiState.value = VisualHealthUiState()
                    return@collectLatest
                }

                _uiState.value = _uiState.value.copy(primaryAccountUid = uid)

                visualHealthRepository?.getVisualSessions(uid)?.collectLatest { list ->
                    _uiState.value = _uiState.value.copy(pastSessions = list)
                }
            }
        }
    }

    fun selectCategory(category: VisualCategory) {
        _uiState.value = _uiState.value.copy(
            selectedCategory = category,
            capturedImageUri = null,
            selectedSymptoms = emptyList(),
            assessmentReport = null
        )
    }

    fun setCapturedImage(imageUri: String) {
        _uiState.value = _uiState.value.copy(capturedImageUri = imageUri)
    }

    fun toggleSymptom(symptom: String) {
        val list = _uiState.value.selectedSymptoms.toMutableList()
        if (list.contains(symptom)) list.remove(symptom) else list.add(symptom)
        _uiState.value = _uiState.value.copy(selectedSymptoms = list)
    }

    fun analyzeAndSaveSession() {
        viewModelScope.launch(dispatcherProvider.main) {
            _uiState.value = _uiState.value.copy(isAnalyzing = true)

            val category = _uiState.value.selectedCategory
            val imageUri = _uiState.value.capturedImageUri
            val symptoms = _uiState.value.selectedSymptoms
            val uid = _uiState.value.primaryAccountUid

            val report = withContext(dispatcherProvider.io) {
                val generated = visualHealthRepository?.analyzeVisualCategory(category, imageUri, symptoms)
                    ?: AssessmentReportData(category = category, imageUri = imageUri)

                if (uid.isNotBlank()) {
                    val entity = VisualHealthEntity(
                        accountUid = uid,
                        categoryName = category.name,
                        imageUri = imageUri,
                        urgencyLevel = generated.urgencyLevel.name
                    )
                    visualHealthRepository?.saveVisualSession(entity)
                }
                generated
            }

            _uiState.value = _uiState.value.copy(isAnalyzing = false, assessmentReport = report)
        }
    }
}
