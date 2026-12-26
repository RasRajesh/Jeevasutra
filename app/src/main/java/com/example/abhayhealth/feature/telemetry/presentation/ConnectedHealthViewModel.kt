package com.example.abhayhealth.feature.telemetry.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.abhayhealth.core.common.DefaultDispatcherProvider
import com.example.abhayhealth.core.common.DispatcherProvider
import com.example.abhayhealth.domain.model.AuthState
import com.example.abhayhealth.domain.repository.AuthRepository
import com.example.abhayhealth.feature.healthconnect.HealthConnectManager
import com.example.abhayhealth.feature.healthconnect.HealthConnectSyncManager
import com.example.abhayhealth.feature.telemetry.data.HealthTelemetryEntity
import com.example.abhayhealth.feature.telemetry.data.HealthTelemetryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ConnectedHealthUiState(
    val primaryAccountUid: String = "",
    val isSdkAvailable: Boolean = false,
    val hasPermissions: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncCount: Int = 0,
    val telemetryItems: List<HealthTelemetryEntity> = emptyList()
)

class ConnectedHealthViewModel(
    private val healthConnectManager: HealthConnectManager?,
    private val telemetryRepository: HealthTelemetryRepository?,
    private val authRepository: AuthRepository?,
    private val vitalReadingRepository: com.example.abhayhealth.feature.vitals.VitalReadingRepository? = null,
    private val dispatcherProvider: DispatcherProvider = DefaultDispatcherProvider()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConnectedHealthUiState())
    val uiState: StateFlow<ConnectedHealthUiState> = _uiState.asStateFlow()

    private val syncManager by lazy {
        if (healthConnectManager != null && telemetryRepository != null) {
            HealthConnectSyncManager(
                healthConnectManager = healthConnectManager,
                telemetryRepository = telemetryRepository,
                vitalReadingRepository = vitalReadingRepository
            )
        } else null
    }

    init {
        checkStatusAndObserve()
    }

    fun checkStatusAndObserve() {
        viewModelScope.launch(dispatcherProvider.main) {
            val isAvailable = healthConnectManager?.isSdkAvailable() ?: false
            val hasPerms = healthConnectManager?.hasAllPermissions() ?: false

            _uiState.value = _uiState.value.copy(
                isSdkAvailable = isAvailable,
                hasPermissions = hasPerms
            )

            val authFlow = authRepository?.authState ?: MutableStateFlow(AuthState.Initial)
            authFlow.collectLatest { authState ->
                val uid = if (authState is AuthState.Authenticated) {
                    authState.user.uid
                } else {
                    authRepository?.currentUser?.uid?.ifBlank { null }
                }

                if (uid.isNullOrBlank()) return@collectLatest

                _uiState.value = _uiState.value.copy(primaryAccountUid = uid)

                telemetryRepository?.getTelemetryByAccount(uid)?.collectLatest { list ->
                    _uiState.value = _uiState.value.copy(telemetryItems = list)
                }
            }
        }
    }

    fun triggerSyncNow() {
        viewModelScope.launch(dispatcherProvider.main) {
            val uid = _uiState.value.primaryAccountUid
            if (uid.isBlank()) return@launch

            _uiState.value = _uiState.value.copy(isSyncing = true)

            val count = withContext(dispatcherProvider.io) {
                syncManager?.syncLast30Days(uid) ?: 0
            }

            _uiState.value = _uiState.value.copy(
                isSyncing = false,
                lastSyncCount = count
            )
        }
    }
}
