package com.example.abhayhealth.feature.assistant

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.abhayhealth.core.common.DefaultDispatcherProvider
import com.example.abhayhealth.core.common.DispatcherProvider
import com.example.abhayhealth.domain.model.AuthState
import com.example.abhayhealth.domain.model.BiomarkerStatus
import com.example.abhayhealth.domain.model.FamilyMember
import com.example.abhayhealth.domain.model.ParsedMedicalResult
import com.example.abhayhealth.domain.model.PatientProfile
import com.example.abhayhealth.domain.repository.AuthRepository
import com.example.abhayhealth.domain.repository.FamilyMemberRepository
import com.example.abhayhealth.domain.repository.PatientProfileRepository
import com.example.abhayhealth.domain.repository.UserPreferencesRepository
import com.example.abhayhealth.feature.medicines.MedicationDao
import com.example.abhayhealth.feature.medicines.PrescriptionMedicationEntity
import com.example.abhayhealth.feature.records.ExtractedMedicalInfo
import com.example.abhayhealth.feature.records.MedicalFieldParser
import com.example.abhayhealth.feature.records.MedicalRecord
import com.example.abhayhealth.feature.records.MedicalRecordRepository
import com.example.abhayhealth.feature.records.export.ExportReportState
import com.example.abhayhealth.feature.records.export.MedicalReportExportManager
import com.example.abhayhealth.feature.records.export.MedicalReportPdfGenerator
import android.util.Log
import com.example.abhayhealth.feature.vitals.VitalReadingEntity
import com.example.abhayhealth.feature.vitals.VitalReadingRepository
import com.example.abhayhealth.feature.voice.domain.AppVoiceCommand
import com.example.abhayhealth.feature.voice.domain.AppVoiceCommandExecutor
import com.example.abhayhealth.feature.voice.domain.AppVoiceCommandParser
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "AiAssistantViewModel"
private const val PRIMARY_GEMINI_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_GEMINI_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val WAVEFORM_SAMPLE_COUNT = 28

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class MessageSender {
    USER, ASSISTANT
}

enum class VoiceChatState {
    IDLE,
    LISTENING,
    RECORDING_AUDIO,
    THINKING,
    SPEAKING,
    ERROR
}

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val language: String = "English",
    val quickSuggestions: List<String> = emptyList(),
    val imagePath: String? = null,
    val reportId: Long? = null
)

data class ReportOption(
    val id: Long? = null,
    val title: String,
    val titleTe: String,
    val subtitle: String,
    val date: String,
    val biomarkerCount: Int = 0,
    val abnormalCount: Int = 0,
    val isPrescription: Boolean = false,
    val localFilePath: String? = null,
    val mimeType: String? = null
) {
    companion object {
        val TOTAL_HEALTH = ReportOption(
            id = null,
            title = "Total Health Summary",
            titleTe = "మొత్తం ఆరోగ్య సారాంశం",
            subtitle = "Comprehensive analysis across all records & vitals",
            date = "All Reports"
        )
    }
}

data class AiExecutiveSummary(
    val title: String = "Executive Clinical Summary",
    val titleTe: String = "క్లినికల్ ఎగ్జిక్యూటివ్ సారాంశం",
    val reportScopeName: String = "Total Health Summary",
    val englishText: String = "",
    val teluguText: String = "",
    val keyMetrics: List<String> = emptyList(),
    val criticalAlertCount: Int = 0,
    val activeMedicationsCount: Int = 0,
    val lastUpdatedText: String = ""
)

data class LabExportStats(
    val scopeTitle: String = "Total Health Summary",
    val reportCount: Int = 0,
    val biomarkerCount: Int = 0,
    val abnormalCount: Int = 0
)

class AiAssistantViewModel(
    context: Context,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val authRepository: AuthRepository? = null,
    private val medicalRecordRepository: MedicalRecordRepository? = null,
    private val medicationDao: MedicationDao? = null,
    private val patientProfileRepository: PatientProfileRepository? = null,
    private val vitalReadingRepository: VitalReadingRepository? = null,
    private val dispatcherProvider: DispatcherProvider = DefaultDispatcherProvider(),
    private val voiceControllerFactory: ((Context, VoiceControllerCallbacks) -> VoiceInputController)? = null,
    private val ttsEngineFactory: ((Context, TextToSpeechCallbacks) -> TextToSpeechEngine)? = null,
    private val familyMemberRepository: FamilyMemberRepository? = null
) : ViewModel() {

    private val _selectedLanguage = MutableStateFlow("English")
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _currentlySpeakingId = MutableStateFlow<String?>(null)
    val currentlySpeakingId: StateFlow<String?> = _currentlySpeakingId.asStateFlow()

    private val _ttsAvailable = MutableStateFlow(false)
    val ttsAvailable: StateFlow<Boolean> = _ttsAvailable.asStateFlow()

    private val _availableReports = MutableStateFlow<List<ReportOption>>(listOf(ReportOption.TOTAL_HEALTH))
    val availableReports: StateFlow<List<ReportOption>> = _availableReports.asStateFlow()

    private val _selectedReport = MutableStateFlow(ReportOption.TOTAL_HEALTH)
    val selectedReport: StateFlow<ReportOption> = _selectedReport.asStateFlow()

    private val _executiveSummary = MutableStateFlow(AiExecutiveSummary())
    val executiveSummary: StateFlow<AiExecutiveSummary> = _executiveSummary.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _showExportDialog = MutableStateFlow(false)
    val showExportDialog: StateFlow<Boolean> = _showExportDialog.asStateFlow()

    private val _exportState = MutableStateFlow<ExportReportState>(ExportReportState.Idle)
    val exportState: StateFlow<ExportReportState> = _exportState.asStateFlow()

    private val _exportStats = MutableStateFlow(LabExportStats())
    val exportStats: StateFlow<LabExportStats> = _exportStats.asStateFlow()

    private val _exportSavedMessage = MutableStateFlow<String?>(null)
    val exportSavedMessage: StateFlow<String?> = _exportSavedMessage.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    // === VOICE CHAT STATE ===
    private val _isVoiceChatOpen = MutableStateFlow(false)
    val isVoiceChatOpen: StateFlow<Boolean> = _isVoiceChatOpen.asStateFlow()

    private val _voiceChatState = MutableStateFlow(VoiceChatState.IDLE)
    val voiceChatState: StateFlow<VoiceChatState> = _voiceChatState.asStateFlow()

    private val _voiceTranscript = MutableStateFlow("")
    val voiceTranscript: StateFlow<String> = _voiceTranscript.asStateFlow()

    private val _voiceReplyPreview = MutableStateFlow("")
    val voiceReplyPreview: StateFlow<String> = _voiceReplyPreview.asStateFlow()

    private val _voiceAmplitude = MutableStateFlow(0f)
    val voiceAmplitude: StateFlow<Float> = _voiceAmplitude.asStateFlow()

    private val _voiceAmplitudeHistory = MutableStateFlow(List(WAVEFORM_SAMPLE_COUNT) { 0f })
    val voiceAmplitudeHistory: StateFlow<List<Float>> = _voiceAmplitudeHistory.asStateFlow()

    private val _recordingElapsedSeconds = MutableStateFlow(0)
    val recordingElapsedSeconds: StateFlow<Int> = _recordingElapsedSeconds.asStateFlow()

    private val _autoListenEnabled = MutableStateFlow(true)
    val autoListenEnabled: StateFlow<Boolean> = _autoListenEnabled.asStateFlow()

    private val _autoSpeakVoiceReplies = MutableStateFlow(true)
    val autoSpeakVoiceReplies: StateFlow<Boolean> = _autoSpeakVoiceReplies.asStateFlow()

    private val _voiceErrorMessage = MutableStateFlow<String?>(null)
    val voiceErrorMessage: StateFlow<String?> = _voiceErrorMessage.asStateFlow()

    private val _isQuickDictating = MutableStateFlow(false)
    val isQuickDictating: StateFlow<Boolean> = _isQuickDictating.asStateFlow()

    private val _isQuickDictatingDirectAudio = MutableStateFlow(false)
    val isQuickDictatingDirectAudio: StateFlow<Boolean> = _isQuickDictatingDirectAudio.asStateFlow()

    private val _inputPrompt = MutableStateFlow("")
    val inputPrompt: StateFlow<String> = _inputPrompt.asStateFlow()

    private val _quickDictationStatusMessage = MutableStateFlow<String?>(null)
    val quickDictationStatusMessage: StateFlow<String?> = _quickDictationStatusMessage.asStateFlow()

    // === EXPLICIT AI PERSONAL DATA CONSENT STATE ===
    private val _aiDataConsentGranted = MutableStateFlow(false)
    val aiDataConsentGranted: StateFlow<Boolean> = _aiDataConsentGranted.asStateFlow()

    private val _aiConsentLoaded = MutableStateFlow(false)
    val aiConsentLoaded: StateFlow<Boolean> = _aiConsentLoaded.asStateFlow()

    private val _showAiConsentDialog = MutableStateFlow(false)
    val showAiConsentDialog: StateFlow<Boolean> = _showAiConsentDialog.asStateFlow()

    private var cachedEffectiveUid: String? = null

    private fun createGenerativeModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    """
                    You are JeevaSutra, a real-time personal health voice and chat assistant operating under Healthcare Privacy principles (DPDP Act 2023/2025, ABDM, and HIPAA-aligned data minimization).
                    Core accuracy & safety rules:
                    1. Ground every statement about the user's Blood Pressure, Heart Rate, SpO2, Blood Glucose, Weight, Medications, or Lab Biomarkers strictly in the PATIENT DATA provided in the prompt. Quote exact numbers, units, and dates. NEVER invent, assume, or substitute default numbers when a reading is missing—clearly state that it has not been recorded yet.
                    2. Optical PPG readings (marked as PPG estimates in notes) are wellness estimates; remind users to verify critical values with a cleared BP cuff or medical pulse oximeter when discussing elevated or low PPG readings.
                    3. Emergency red-flag triage: If the user reports or their data shows urgent warning signs (chest pain, severe shortness of breath, stroke symptoms, fainting, severe allergic reaction, SpO2 below 90%, or BP >= 180/120 mmHg), calmly and immediately advise seeking emergency medical care (e.g., call 108 / 112 / 911 or visit the nearest emergency department).
                    4. Never diagnose a disease or prescribe/alter medication dosages. Always advise discussing medical changes with a licensed physician.
                    5. Healthcare Privacy: Never request sensitive identifiers (passwords, Aadhaar, bank/payment info). Respect data confidentiality and explain clearly if the user asks how their privacy is protected.
                    6. In VOICE MODE, reply in natural, warm, concise spoken sentences (3-5 sentences unless detail is requested) with zero markdown, bullets, asterisks, or hashtags.
                    """.trimIndent()
                )
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen rejects ThinkingLevel.MINIMAL; LOW minimizes latency safely.
        createGenerativeModel(modelName = PRIMARY_GEMINI_MODEL, level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createGenerativeModel(modelName = FALLBACK_GEMINI_MODEL, level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithModelFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_GEMINI_MODEL) timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to $FALLBACK_GEMINI_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_GEMINI_MODEL) hit transient error; failing over to $FALLBACK_GEMINI_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private val voiceCommandExecutor by lazy {
        AppVoiceCommandExecutor(
            medicationDao = medicationDao,
            vitalReadingRepository = vitalReadingRepository,
            userPreferencesRepository = userPreferencesRepository
        )
    }

    // Internal clinical state cache
    private var cachedProfile: PatientProfile? = null
    private var cachedRecords: List<MedicalRecord> = emptyList()
    private var cachedExtractedInfos: List<ExtractedMedicalInfo> = emptyList()
    private var cachedBiomarkers: List<ParsedMedicalResult> = emptyList()
    private var cachedMedications: List<PrescriptionMedicationEntity> = emptyList()
    private var cachedVitals: List<VitalReadingEntity> = emptyList()

    private val appContext: Context = context.applicationContext
    private var voiceController: VoiceInputController? = null
    private var autoListenJob: Job? = null
    private var recordingTimerJob: Job? = null
    private var dictationPrefix: String = ""
    private var currentPromptCameFromVoice: Boolean = false

    private val ttsEngine: TextToSpeechEngine = run {
        val callbacks = TextToSpeechCallbacks(
            onAvailabilityChanged = { available ->
                viewModelScope.launch(dispatcherProvider.main) {
                    _ttsAvailable.value = available
                }
            },
            onSpeechStarted = { groupId ->
                viewModelScope.launch(dispatcherProvider.main) {
                    _isSpeaking.value = true
                    _currentlySpeakingId.value = groupId
                }
            },
            onSpeechFinished = { groupId ->
                viewModelScope.launch(dispatcherProvider.main) {
                    val finishedVoiceSessionReply = groupId.startsWith("voice_")
                    _isSpeaking.value = false
                    _currentlySpeakingId.value = null
                    if (_isVoiceChatOpen.value && _voiceChatState.value == VoiceChatState.SPEAKING) {
                        if (finishedVoiceSessionReply && _autoListenEnabled.value) {
                            scheduleAutoListen()
                        } else {
                            _voiceChatState.value = VoiceChatState.IDLE
                        }
                    }
                }
            },
            onSpeechError = { _ ->
                viewModelScope.launch(dispatcherProvider.main) {
                    _isSpeaking.value = false
                    _currentlySpeakingId.value = null
                    if (_isVoiceChatOpen.value && _voiceChatState.value == VoiceChatState.SPEAKING) {
                        _voiceChatState.value = VoiceChatState.IDLE
                    }
                }
            }
        )
        ttsEngineFactory?.invoke(appContext, callbacks)
            ?: AiTextToSpeechEngine(context = appContext, callbacks = callbacks)
    }

    fun clearAiError() {
        _aiError.value = null
    }

    fun toggleAutoSpeakVoiceReplies() {
        val next = !_autoSpeakVoiceReplies.value
        _autoSpeakVoiceReplies.value = next
        if (!next) {
            stopSpeaking()
        }
    }

    fun updateInputPrompt(text: String) {
        if (_isQuickDictating.value) {
            voiceController?.cancel()
            _isQuickDictating.value = false
            _isQuickDictatingDirectAudio.value = false
            stopRecordingTimer()
            resetAmplitudeWaveform()
            dictationPrefix = ""
        }
        if (text.isBlank()) {
            currentPromptCameFromVoice = false
        }
        _quickDictationStatusMessage.value = null
        _inputPrompt.value = text
    }

    fun clearQuickDictationStatus() {
        _quickDictationStatusMessage.value = null
    }

    fun submitInputPrompt() {
        val textToSend = _inputPrompt.value.trim()
        val shouldSpeakReply = (currentPromptCameFromVoice || _isQuickDictating.value) && _autoSpeakVoiceReplies.value
        if (_isQuickDictating.value) {
            voiceController?.cancel()
            _isQuickDictating.value = false
            _isQuickDictatingDirectAudio.value = false
            stopRecordingTimer()
            resetAmplitudeWaveform()
            dictationPrefix = ""
        }
        currentPromptCameFromVoice = false
        _quickDictationStatusMessage.value = null
        if (textToSend.isNotBlank()) {
            _inputPrompt.value = ""
            sendUserMessage(
                promptText = textToSend,
                fromVoiceChat = false,
                speakResponseAloud = shouldSpeakReply
            )
        }
    }

    init {
        ttsEngine.initialize()
        observeAiDataConsent()
        observeLanguage()
        observeDataSources()
    }

    private fun observeAiDataConsent() {
        viewModelScope.launch(dispatcherProvider.main) {
            userPreferencesRepository.isAiDataConsentGranted.collectLatest { granted ->
                val previouslyGranted = _aiDataConsentGranted.value
                _aiDataConsentGranted.value = granted
                _aiConsentLoaded.value = true
                if (previouslyGranted && !granted) {
                    closeVoiceChat()
                    _voiceTranscript.value = ""
                    _voiceReplyPreview.value = ""
                }
            }
        }
    }

    fun requestAiConsentDialog() {
        _showAiConsentDialog.value = true
    }

    fun dismissAiConsentDialog() {
        _showAiConsentDialog.value = false
    }

    fun grantAiDataConsent() {
        _aiDataConsentGranted.value = true
        _aiConsentLoaded.value = true
        _showAiConsentDialog.value = false
        viewModelScope.launch(dispatcherProvider.main) {
            userPreferencesRepository.setAiDataConsentGranted(true)
        }
    }

    fun revokeAiDataConsent() {
        _aiDataConsentGranted.value = false
        _showAiConsentDialog.value = false
        closeVoiceChat()
        _voiceTranscript.value = ""
        _voiceReplyPreview.value = ""
        viewModelScope.launch(dispatcherProvider.main) {
            userPreferencesRepository.setAiDataConsentGranted(false)
        }
    }

    private fun ensureAiDataConsent(): Boolean {
        if (!_aiDataConsentGranted.value) {
            _showAiConsentDialog.value = true
            return false
        }
        return true
    }

    private fun observeLanguage() {
        viewModelScope.launch(dispatcherProvider.main) {
            userPreferencesRepository.appLanguage.collectLatest { lang ->
                val normalized = if (lang.contains("Telugu", ignoreCase = true) || lang.startsWith("te", ignoreCase = true)) {
                    "Telugu"
                } else {
                    "English"
                }
                _selectedLanguage.value = normalized
                if (_chatMessages.value.isEmpty()) {
                    if (!loadChatSession()) {
                        initConversation(normalized)
                    } else {
                        refreshExecutiveSummary()
                    }
                } else {
                    refreshExecutiveSummary()
                }
            }
        }
    }

    private fun initConversation(lang: String) {
        val isTe = lang == "Telugu"
        val greetingText = if (isTe) {
            "నమస్కారం! నేను మీ JeevaSutra AI ఆరోగ్య సహాయకుడిని. మీరు మొత్తం ఆరోగ్య సారాంశాన్ని లేదా పైన ఉన్న డ్రాప్‌డౌన్ ద్వారా నిర్దిష్ట ల్యాబ్ రిపోర్టును ఎంచుకుని పరిశీలించవచ్చు. ఆడియో స్పీకర్ బటన్ నొక్కి సారాంశాన్ని వినవచ్చు!"
        } else {
            "Hello! I am your JeevaSutra AI Health Assistant. You can analyze your overall health or use the dropdown above to focus on specific uploaded lab reports. Tap the Speaker icon anytime to listen to the clinical brief!"
        }

        val suggestions = if (isTe) {
            listOf(
                "నా తాజా ల్యాబ్ రిపోర్టులను వివరించండి",
                "నా మందులు సురక్షితమేనా?",
                "నా రక్తపోటు ఎలా ఉంది?",
                "మందులు తీసుకునే సరైన సమయాలు"
            )
        } else {
            listOf(
                "Explain my latest lab reports",
                "Audit my medication safety",
                "How is my Blood Pressure?",
                "What food instructions for my meds?"
            )
        }

        _chatMessages.value = listOf(
            AiChatMessage(
                sender = MessageSender.ASSISTANT,
                text = greetingText,
                language = lang,
                quickSuggestions = suggestions
            )
        )
    }

    private fun observeDataSources() {
        viewModelScope.launch(dispatcherProvider.main) {
            val authFlow = authRepository?.authState ?: MutableStateFlow(AuthState.Initial)
            val activeMemberFlow = familyMemberRepository?.activeMemberId
                ?: MutableStateFlow(FamilyMember.PRIMARY_MEMBER_ID)

            combine(authFlow, activeMemberFlow) { authState, activeMemberId ->
                val primaryUid = if (authState is AuthState.Authenticated) {
                    authState.user.uid
                } else {
                    authRepository?.currentUser?.uid?.ifBlank { null }
                }
                if (primaryUid.isNullOrBlank()) {
                    null
                } else if (activeMemberId == FamilyMember.PRIMARY_MEMBER_ID || familyMemberRepository == null) {
                    primaryUid
                } else {
                    "${primaryUid}_fm_${activeMemberId}"
                }
            }.collectLatest { uid ->
                cachedEffectiveUid = uid
                if (uid == null) {
                    cachedProfile = null
                    cachedRecords = emptyList()
                    cachedExtractedInfos = emptyList()
                    cachedBiomarkers = emptyList()
                    cachedMedications = emptyList()
                    cachedVitals = emptyList()
                    rebuildAvailableReports()
                    refreshExecutiveSummary()
                    return@collectLatest
                }

                // Observe Patient Profile
                launch {
                    patientProfileRepository?.getProfile(uid)?.collectLatest { profile ->
                        cachedProfile = profile
                        refreshExecutiveSummary()
                    }
                }

                // Observe Medical Records
                launch {
                    medicalRecordRepository?.getRecords(uid)?.collectLatest { records ->
                        cachedRecords = records
                        rebuildAvailableReports()
                        refreshExecutiveSummary()
                    }
                }

                // Observe Extracted Biomarkers
                launch {
                    medicalRecordRepository?.getAllExtractedInfo(uid)?.collectLatest { infos ->
                        cachedExtractedInfos = infos
                        val results = mutableListOf<ParsedMedicalResult>()
                        infos.forEach { info ->
                            results.addAll(MedicalFieldParser.deserializeResults(info.structuredResultsJson))
                        }
                        cachedBiomarkers = results
                        rebuildAvailableReports()
                        refreshExecutiveSummary()
                    }
                }

                // Observe Medications
                launch {
                    medicationDao?.getMedicationsByAccount(uid)?.collectLatest { meds ->
                        cachedMedications = meds
                        refreshExecutiveSummary()
                    }
                }

                // Observe Vitals
                launch {
                    vitalReadingRepository?.getAllReadings(uid)?.collectLatest { vitals ->
                        cachedVitals = vitals
                        refreshExecutiveSummary()
                    }
                }
            }
        }
    }

    private fun rebuildAvailableReports() {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val options = mutableListOf<ReportOption>()
        options.add(ReportOption.TOTAL_HEALTH)

        cachedRecords.forEachIndexed { index, record ->
            val extracted = cachedExtractedInfos.firstOrNull { it.recordId == record.id }
            val biomarkers = extracted?.let { MedicalFieldParser.deserializeResults(it.structuredResultsJson) } ?: emptyList()
            val abnormalCount = biomarkers.count { it.isOutOfRange }
            val isRx = record.category.contains("PRESCRIPTION", ignoreCase = true) || record.title.contains("prescription", ignoreCase = true)

            val dateStr = if (!extracted?.reportDate.isNullOrBlank()) {
                extracted!!.reportDate!!
            } else {
                sdf.format(Date(record.recordDate))
            }

            val prefix = if (isRx) "Prescription" else "Lab Report"
            val prefixTe = if (isRx) "ప్రిస్క్రిప్షన్" else "ల్యాబ్ రిపోర్ట్"

            val displayTitle = if (record.title.isNotBlank()) record.title else "$prefix #${index + 1}"
            val displayTitleTe = if (record.title.isNotBlank()) record.title else "$prefixTe #${index + 1}"

            val subtitle = if (biomarkers.isNotEmpty()) {
                "${biomarkers.size} biomarkers • $dateStr"
            } else {
                "Document • $dateStr"
            }

            options.add(
                ReportOption(
                    id = record.id,
                    title = displayTitle,
                    titleTe = displayTitleTe,
                    subtitle = subtitle,
                    date = dateStr,
                    biomarkerCount = biomarkers.size,
                    abnormalCount = abnormalCount,
                    isPrescription = isRx,
                    localFilePath = record.localFilePath,
                    mimeType = record.mimeType
                )
            )
        }

        _availableReports.value = options

        // Ensure selected report still exists
        val currentSelected = _selectedReport.value
        if (currentSelected.id != null && options.none { it.id == currentSelected.id }) {
            _selectedReport.value = ReportOption.TOTAL_HEALTH
        }
    }

    fun selectReport(option: ReportOption) {
        if (_selectedReport.value.id == option.id) return
        _selectedReport.value = option
        stopSpeaking()
        refreshExecutiveSummary()

        val isTe = _selectedLanguage.value == "Telugu"
        val switchMsgText = if (option.id == null) {
            if (isTe) {
                "మొత్తం ఆరోగ్య సారాంశానికి మార్చబడింది. మీ అన్ని రికార్డులు, మందులు మరియు రక్తపోటు, షుగర్ స్థాయిల సమగ్ర సమాచారాన్ని సమీక్షించవచ్చు."
            } else {
                "Switched to Total Health Summary. I am analyzing your full clinical history across all uploaded documents, prescriptions, and vitals."
            }
        } else {
            if (isTe) {
                "${option.titleTe} పై దృష్టి కేంద్రీకరించబడింది (తేదీ: ${option.date}). ఈ నివేదికలోని ${option.biomarkerCount} పరీక్ష ఫలితాల గురించి మీరు నన్ను అడగవచ్చు."
            } else {
                "Switched focus to ${option.title} (${option.date}). You can now ask questions specifically about this report's ${option.biomarkerCount} biomarkers, test values, and physician guidance."
            }
        }

        val suggestions = if (option.id == null) {
            if (isTe) listOf("నా తాజా ల్యాబ్ రిపోర్టులు", "మందుల భద్రత", "రక్తపోటు స్థితి")
            else listOf("Explain my lab reports", "Audit medication safety", "How is my Blood Pressure?")
        } else {
            if (isTe) listOf("ఈ రిపోర్టులోని అసాధారణ విలువలు?", "ఈ రిపోర్టును క్లినికల్‌గా వివరించండి", "డాక్టర్‌ను ఏమి అడగాలి?")
            else listOf("Are there abnormal values?", "Explain this report in plain words", "What questions should I ask my doctor?")
        }

        val notificationMsg = AiChatMessage(
            sender = MessageSender.ASSISTANT,
            text = switchMsgText,
            language = _selectedLanguage.value,
            quickSuggestions = suggestions,
            imagePath = option.localFilePath,
            reportId = option.id
        )

        _chatMessages.value = _chatMessages.value + notificationMsg
        saveChatSession()
    }

    private fun refreshExecutiveSummary() {
        val currentScope = _selectedReport.value
        val patientName = cachedProfile?.fullName?.ifBlank { null } ?: "Patient"
        val dateFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        val lastSync = dateFormat.format(Date())

        if (currentScope.id == null) {
            // === TOTAL HEALTH SUMMARY (strictly grounded in real recorded vitals) ===
            val bpReading = cachedVitals
                .filter { (it.type == "BLOOD_PRESSURE" || it.type == "BP") && it.systolic != null && it.diastolic != null }
                .maxByOrNull { it.timestamp }
            val bpStr = if (bpReading != null) "${bpReading.systolic?.toInt()}/${bpReading.diastolic?.toInt()} mmHg" else "Not recorded"

            val glucoseVital = cachedVitals
                .filter { (it.type == "BLOOD_GLUCOSE" || it.type == "GLUCOSE") && it.glucoseMgDl != null }
                .maxByOrNull { it.timestamp }
            val sugarBiomarker = cachedBiomarkers.firstOrNull {
                it.testName.contains("Glucose", ignoreCase = true) || it.testName.contains("Sugar", ignoreCase = true) || it.testName.contains("FBS", ignoreCase = true)
            }
            val sugarStr = when {
                glucoseVital?.glucoseMgDl != null -> "${glucoseVital.glucoseMgDl.toInt()} mg/dL"
                sugarBiomarker != null -> "${sugarBiomarker.value} ${sugarBiomarker.unit}".trim()
                else -> "Not recorded"
            }

            val hrVital = cachedVitals
                .filter { (it.type == "HEART_RATE" || it.type == "PULSE") && it.heartRateBpm != null }
                .maxByOrNull { it.timestamp }
            val hrBiomarker = cachedBiomarkers.firstOrNull {
                it.testName.contains("Heart", ignoreCase = true) || it.testName.contains("Pulse", ignoreCase = true)
            }
            val hrStr = when {
                hrVital?.heartRateBpm != null -> "${hrVital.heartRateBpm.toInt()} BPM"
                hrBiomarker != null -> "${hrBiomarker.value} BPM"
                else -> "Not recorded"
            }

            val spo2Vital = cachedVitals
                .filter { (it.type == "OXYGEN_SATURATION" || it.type == "SPO2") && it.spo2Percent != null }
                .maxByOrNull { it.timestamp }
            val spo2Str = spo2Vital?.spo2Percent?.let { "${it.toInt()}%" } ?: "Not recorded"

            val outOfRangeBiomarkers = cachedBiomarkers.filter { it.isOutOfRange }
            val criticalCount = outOfRangeBiomarkers.count {
                it.status == BiomarkerStatus.CRITICAL_HIGH || it.status == BiomarkerStatus.CRITICAL_LOW
            }

            val medCount = cachedMedications.size
            val medNames = cachedMedications.take(3).joinToString(", ") { "${it.name} (${it.dosage})" }

            // English Summary Synthesis
            val engSummaryBuilder = StringBuilder()
            engSummaryBuilder.append("Total Clinical Brief for $patientName. ")
            engSummaryBuilder.append("Latest recorded vitals — BP: $bpStr, Heart Rate: $hrStr, SpO₂: $spo2Str, Blood Glucose: $sugarStr. ")
            if (outOfRangeBiomarkers.isNotEmpty()) {
                engSummaryBuilder.append("Across all uploaded lab reports, ${outOfRangeBiomarkers.size} biomarkers require physician review (${outOfRangeBiomarkers.take(3).joinToString { "${it.testName} at ${it.value}" }}). ")
            } else if (cachedBiomarkers.isNotEmpty()) {
                engSummaryBuilder.append("All extracted clinical laboratory markers demonstrate stability within reference intervals. ")
            } else {
                engSummaryBuilder.append("Upload lab reports or record vitals to build your longitudinal health insights. ")
            }
            if (medCount > 0) {
                engSummaryBuilder.append("Current active medication regimen comprises $medCount prescribed treatments ($medNames). Maintain scheduled adherence with appropriate food intake.")
            } else {
                engSummaryBuilder.append("No active prescriptions recorded yet.")
            }

            // Telugu Summary Synthesis
            val teSummaryBuilder = StringBuilder()
            teSummaryBuilder.append("$patientName గారి సమగ్ర వైద్య నివేదిక సారాంశం. ")
            teSummaryBuilder.append("తాజా నమోదు చేసిన కొలతలు — రక్తపోటు: $bpStr, గుండె స్పందన: $hrStr, SpO₂: $spo2Str, గ్లూకోజ్: $sugarStr. ")
            if (outOfRangeBiomarkers.isNotEmpty()) {
                teSummaryBuilder.append("అన్ని ల్యాబ్ రిపోర్టులలో కలిపి ${outOfRangeBiomarkers.size} పరీక్ష ఫలితాలు వ్యత్యాసంగా ఉన్నాయి (${outOfRangeBiomarkers.take(2).joinToString { "${it.testName} (${it.value})" }}). వైద్యుని సంప్రదించడం మంచిది. ")
            } else if (cachedBiomarkers.isNotEmpty()) {
                teSummaryBuilder.append("ల్యాబ్ నివేదికలలో అన్ని పరీక్షల ఫలితాలు సాధారణ పరిమితుల్లో ఆరోగ్యకరంగా ఉన్నాయి. ")
            } else {
                teSummaryBuilder.append("మీ ఆరోగ్య విశ్లేషణ కోసం ల్యాబ్ రిపోర్టులు లేదా వైటల్స్ నమోదు చేయండి. ")
            }
            if (medCount > 0) {
                teSummaryBuilder.append("ప్రస్తుతం $medCount మందులు వాడుతున్నారు ($medNames). మందులను సూచించిన వేళకు తీసుకోవడం ముఖ్యం.")
            } else {
                teSummaryBuilder.append("ప్రస్తుతం మందులేవీ నమోదు కాలేదు.")
            }

            val keyMetrics = listOf(
                "BP: $bpStr",
                "HR: $hrStr",
                "SpO₂: $spo2Str",
                "Sugar: $sugarStr",
                if (medCount > 0) "$medCount Meds" else "No Meds"
            )

            _executiveSummary.value = AiExecutiveSummary(
                title = "Total Clinical Executive Summary",
                titleTe = "మొత్తం క్లినికల్ ఎగ్జిక్యూటివ్ సారాంశం",
                reportScopeName = "Total Health Summary",
                englishText = engSummaryBuilder.toString(),
                teluguText = teSummaryBuilder.toString(),
                keyMetrics = keyMetrics,
                criticalAlertCount = criticalCount,
                activeMedicationsCount = medCount,
                lastUpdatedText = lastSync
            )
        } else {
            // === REPORT-SPECIFIC SUMMARY ===
            val record = cachedRecords.firstOrNull { it.id == currentScope.id }
            val extracted = cachedExtractedInfos.firstOrNull { it.recordId == currentScope.id }
            val reportBiomarkers = extracted?.let { MedicalFieldParser.deserializeResults(it.structuredResultsJson) } ?: emptyList()
            val abnormalMarkers = reportBiomarkers.filter { it.isOutOfRange }
            val reportDateStr = currentScope.date

            val engBuilder = StringBuilder()
            engBuilder.append("Individual Report Audit: ${currentScope.title} (Dated: $reportDateStr). ")
            if (reportBiomarkers.isNotEmpty()) {
                engBuilder.append("This document contains ${reportBiomarkers.size} extracted clinical markers. ")
                if (abnormalMarkers.isNotEmpty()) {
                    val abnormalDetails = abnormalMarkers.joinToString(", ") { "${it.testName}: ${it.value} ${it.unit}".trim() }
                    engBuilder.append("Clinical Alert: ${abnormalMarkers.size} out-of-range test values detected ($abnormalDetails). These require clinical evaluation. ")
                } else {
                    engBuilder.append("All evaluated biomarkers in this diagnostic panel fall within normal physiological reference ranges. ")
                }
                val sampleMarkers = reportBiomarkers.take(4).joinToString(", ") { "${it.testName} (${it.value} ${it.unit})".trim() }
                engBuilder.append("Key panel readings include: $sampleMarkers.")
            } else {
                engBuilder.append("Document verified and stored locally. Diagnostic structured extraction complete.")
            }

            val teBuilder = StringBuilder()
            teBuilder.append("నిర్దిష్ట రిపోర్ట్ విశ్లేషణ: ${currentScope.titleTe} (తేదీ: $reportDateStr). ")
            if (reportBiomarkers.isNotEmpty()) {
                teBuilder.append("ఈ రిపోర్టులో ${reportBiomarkers.size} ల్యాబ్ పరీక్షల ఫలితాలు ఉన్నాయి. ")
                if (abnormalMarkers.isNotEmpty()) {
                    val abnormalDetails = abnormalMarkers.joinToString(", ") { "${it.testName}: ${it.value} ${it.unit}".trim() }
                    teBuilder.append("హెచ్చరిక: ${abnormalMarkers.size} పరీక్ష ఫలితాలు సాధారణ పరిమితి కంటే వ్యత్యాసంగా ఉన్నాయి ($abnormalDetails). వైద్యుని దృష్టికి తీసుకువెళ్లండి. ")
                } else {
                    teBuilder.append("ఈ రిపోర్టులోని అన్ని ల్యాబ్ సూచికలు సాధారణ పరిమితుల్లో ఆరోగ్యకరంగా నమోదయ్యాయి. ")
                }
            } else {
                teBuilder.append("ఈ పత్రం విజయవంతంగా నిక్షిప్తం చేయబడింది.")
            }

            val keyMetrics = if (reportBiomarkers.isNotEmpty()) {
                reportBiomarkers.take(4).map { "${it.testName}: ${it.value}" }
            } else {
                listOf(currentScope.date, "Document Recorded")
            }

            _executiveSummary.value = AiExecutiveSummary(
                title = currentScope.title,
                titleTe = currentScope.titleTe,
                reportScopeName = currentScope.title,
                englishText = engBuilder.toString(),
                teluguText = teBuilder.toString(),
                keyMetrics = keyMetrics,
                criticalAlertCount = abnormalMarkers.size,
                activeMedicationsCount = if (currentScope.isPrescription) 1 else 0,
                lastUpdatedText = lastSync
            )
        }
        refreshExportStats()
    }

    private fun refreshExportStats() {
        val entries = buildLabReportEntries()
        _exportStats.value = LabSummaryDataBuilder.buildStats(
            scopeTitle = _selectedReport.value.title,
            entries = entries
        )
    }

    fun openExportDialog() {
        refreshExportStats()
        _exportState.value = ExportReportState.Idle
        _exportSavedMessage.value = null
        _showExportDialog.value = true
    }

    fun dismissExportDialog() {
        _showExportDialog.value = false
        _exportState.value = ExportReportState.Idle
        _exportSavedMessage.value = null
    }

    fun clearExportSavedMessage() {
        _exportSavedMessage.value = null
    }

    fun suggestedLabPdfFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "JeevaSutra_Lab_Summary_$stamp.pdf"
    }

    internal fun buildLabReportEntries(): List<MedicalReportPdfGenerator.LabReportEntry> {
        return LabSummaryDataBuilder.buildLabReportEntries(
            selectedReportId = _selectedReport.value.id,
            records = cachedRecords,
            extractedInfos = cachedExtractedInfos
        )
    }

    internal fun buildLabSummaryReportData(): MedicalReportPdfGenerator.LabSummaryReportData {
        return LabSummaryDataBuilder.buildLabSummaryReportData(
            selectedReport = _selectedReport.value,
            executiveSummary = _executiveSummary.value,
            profile = cachedProfile,
            records = cachedRecords,
            extractedInfos = cachedExtractedInfos
        )
    }

    fun exportAndShareLabPdf() {
        performLabPdfExport { file ->
            val patientName = cachedProfile?.fullName?.ifBlank { null } ?: "Patient"
            MedicalReportExportManager.sharePdfFile(
                context = appContext,
                file = file,
                subject = "Processed Lab Data Summary - $patientName",
                message = "Sharing formatted processed laboratory summary report from JeevaSutra for $patientName.",
                chooserTitle = "Share Lab Summary PDF"
            )
        }
    }

    fun exportAndViewLabPdf() {
        performLabPdfExport { file ->
            MedicalReportExportManager.viewPdfFile(appContext, file)
        }
    }

    fun exportAndPrintLabPdf() {
        performLabPdfExport { file ->
            MedicalReportExportManager.printPdfFile(appContext, file)
        }
    }

    fun exportAndSaveLabPdfToUri(destinationUri: Uri) {
        performLabPdfExport(onReady = { file ->
            MedicalReportExportManager.copyFileToUri(appContext, file, destinationUri)
            _exportSavedMessage.value = "Lab summary PDF saved successfully."
        }, runOnIo = true)
    }

    private fun performLabPdfExport(
        runOnIo: Boolean = false,
        onReady: (File) -> Unit
    ) {
        viewModelScope.launch(dispatcherProvider.main) {
            _exportState.value = ExportReportState.Generating
            _exportSavedMessage.value = null
            try {
                val data = buildLabSummaryReportData()
                val generatedFile = withContext(dispatcherProvider.io) {
                    val reportsDir = File(appContext.cacheDir, "reports").apply { mkdirs() }
                    val targetFile = File(reportsDir, suggestedLabPdfFileName())
                    MedicalReportPdfGenerator(appContext).generateLabSummaryPdf(data, targetFile)
                }
                if (runOnIo) {
                    withContext(dispatcherProvider.io) {
                        onReady(generatedFile)
                    }
                } else {
                    onReady(generatedFile)
                }
                _exportState.value = ExportReportState.Success(generatedFile)
            } catch (e: Exception) {
                _exportState.value = ExportReportState.Error(
                    e.message ?: "Failed to generate lab summary PDF."
                )
            }
        }
    }

    fun setLanguage(language: String) {
        if (_selectedLanguage.value == language) return
        _selectedLanguage.value = language
        stopSpeaking()
        viewModelScope.launch {
            userPreferencesRepository.setAppLanguage(language)
        }
        initConversation(language)
        saveChatSession()
    }

    fun speakExecutiveSummary() {
        val summary = _executiveSummary.value
        val isTe = _selectedLanguage.value == "Telugu"
        val textToSpeak = if (isTe) summary.teluguText else summary.englishText
        if (textToSpeak.isNotBlank()) {
            speakText("summary", textToSpeak, isTe)
        }
    }

    fun speakText(id: String, text: String, isTelugu: Boolean) {
        if (_isSpeaking.value && _currentlySpeakingId.value == id) {
            stopSpeaking()
            return
        }

        stopSpeaking()
        _currentlySpeakingId.value = id
        _isSpeaking.value = true
        ttsEngine.speak(utteranceGroupId = id, text = text, isTelugu = isTelugu)
    }

    fun stopSpeaking() {
        autoListenJob?.cancel()
        ttsEngine.stop()
        _isSpeaking.value = false
        _currentlySpeakingId.value = null
        if (_isVoiceChatOpen.value && _voiceChatState.value == VoiceChatState.SPEAKING) {
            _voiceChatState.value = VoiceChatState.IDLE
        }
    }

    // === INTERACTIVE VOICE CHAT CONTROLS ===

    private fun getOrCreateVoiceController(): VoiceInputController {
        return voiceController ?: run {
            val callbacks = VoiceControllerCallbacks(
                onListeningStarted = { isDirectAudio ->
                    viewModelScope.launch(dispatcherProvider.main) {
                        _voiceErrorMessage.value = null
                        _quickDictationStatusMessage.value = null
                        resetAmplitudeWaveform()
                        startRecordingTimer()
                        if (_isVoiceChatOpen.value) {
                            _voiceChatState.value = if (isDirectAudio) {
                                VoiceChatState.RECORDING_AUDIO
                            } else {
                                VoiceChatState.LISTENING
                            }
                        } else {
                            _isQuickDictating.value = true
                            _isQuickDictatingDirectAudio.value = isDirectAudio
                        }
                    }
                },
                onPartialTranscript = { partial ->
                    viewModelScope.launch(dispatcherProvider.main) {
                        _voiceTranscript.value = partial
                        if (!_isVoiceChatOpen.value && _isQuickDictating.value) {
                            currentPromptCameFromVoice = true
                            _inputPrompt.value = mergeDictatedText(dictationPrefix, partial)
                        }
                    }
                },
                onAmplitudeChanged = { amp ->
                    recordAmplitudeSample(amp)
                },
                onFinalTranscript = { finalSpoken ->
                    viewModelScope.launch(dispatcherProvider.main) {
                        stopRecordingTimer()
                        resetAmplitudeWaveform()
                        _isQuickDictating.value = false
                        _isQuickDictatingDirectAudio.value = false
                        _voiceTranscript.value = finalSpoken
                        if (_isVoiceChatOpen.value) {
                            sendUserMessage(
                                promptText = finalSpoken,
                                fromVoiceChat = true,
                                speakResponseAloud = true
                            )
                        } else {
                            currentPromptCameFromVoice = true
                            _inputPrompt.value = mergeDictatedText(dictationPrefix, finalSpoken)
                            dictationPrefix = ""
                            _quickDictationStatusMessage.value = null
                        }
                    }
                },
                onRecordedAudioReady = { audioBytes ->
                    viewModelScope.launch(dispatcherProvider.main) {
                        stopRecordingTimer()
                        resetAmplitudeWaveform()
                        _isQuickDictating.value = false
                        _isQuickDictatingDirectAudio.value = false
                        dictationPrefix = ""
                        currentPromptCameFromVoice = false
                        val inVoiceChat = _isVoiceChatOpen.value
                        sendVoiceAudioToGemini(
                            audioBytes = audioBytes,
                            fromVoiceChat = inVoiceChat,
                            speakResponseAloud = inVoiceChat || _autoSpeakVoiceReplies.value
                        )
                    }
                },
                onError = { message, recoverableSilence ->
                    viewModelScope.launch(dispatcherProvider.main) {
                        stopRecordingTimer()
                        resetAmplitudeWaveform()
                        val wasQuickDictating = _isQuickDictating.value
                        _isQuickDictating.value = false
                        _isQuickDictatingDirectAudio.value = false
                        _voiceErrorMessage.value = message
                        if (_isVoiceChatOpen.value) {
                            _voiceChatState.value = if (recoverableSilence) {
                                VoiceChatState.IDLE
                            } else {
                                VoiceChatState.ERROR
                            }
                        } else {
                            if (wasQuickDictating && _voiceTranscript.value.isBlank()) {
                                _inputPrompt.value = dictationPrefix
                            }
                            dictationPrefix = ""
                            _quickDictationStatusMessage.value = message
                            if (!recoverableSilence) {
                                _aiError.value = message
                            }
                        }
                    }
                }
            )
            (voiceControllerFactory?.invoke(appContext, callbacks)
                ?: AiVoiceController(context = appContext, callbacks = callbacks))
                .also { voiceController = it }
        }
    }

    private fun recordAmplitudeSample(rawAmplitude: Float) {
        val clamped = rawAmplitude.coerceIn(0f, 1f)
        _voiceAmplitude.value = clamped
        val current = _voiceAmplitudeHistory.value
        val updated = if (current.size >= WAVEFORM_SAMPLE_COUNT) {
            current.drop(1) + clamped
        } else {
            current + clamped
        }
        _voiceAmplitudeHistory.value = updated
    }

    private fun resetAmplitudeWaveform() {
        _voiceAmplitude.value = 0f
        _voiceAmplitudeHistory.value = List(WAVEFORM_SAMPLE_COUNT) { 0f }
    }

    private fun startRecordingTimer() {
        recordingTimerJob?.cancel()
        _recordingElapsedSeconds.value = 0
        recordingTimerJob = viewModelScope.launch(dispatcherProvider.main) {
            while (true) {
                delay(1000L)
                val activelyCapturing = _isQuickDictating.value ||
                    (_isVoiceChatOpen.value && (_voiceChatState.value == VoiceChatState.LISTENING || _voiceChatState.value == VoiceChatState.RECORDING_AUDIO))
                if (!activelyCapturing) break
                _recordingElapsedSeconds.value += 1
            }
        }
    }

    private fun stopRecordingTimer() {
        recordingTimerJob?.cancel()
        recordingTimerJob = null
        _recordingElapsedSeconds.value = 0
    }

    private fun mergeDictatedText(prefix: String, spoken: String): String {
        val cleanPrefix = prefix.trim()
        val cleanSpoken = spoken.trim()
        return when {
            cleanPrefix.isEmpty() -> cleanSpoken
            cleanSpoken.isEmpty() -> cleanPrefix
            else -> "$cleanPrefix $cleanSpoken"
        }
    }

    fun openVoiceChat() {
        if (!ensureAiDataConsent()) return
        stopSpeaking()
        autoListenJob?.cancel()
        if (_isQuickDictating.value) {
            voiceController?.cancel()
        }
        stopRecordingTimer()
        resetAmplitudeWaveform()
        _isQuickDictating.value = false
        _isQuickDictatingDirectAudio.value = false
        dictationPrefix = ""
        _quickDictationStatusMessage.value = null
        _voiceErrorMessage.value = null
        _voiceTranscript.value = ""
        _voiceReplyPreview.value = ""
        _isVoiceChatOpen.value = true
        startVoiceListening()
    }

    fun closeVoiceChat() {
        autoListenJob?.cancel()
        stopRecordingTimer()
        voiceController?.cancel()
        stopSpeaking()
        _isQuickDictating.value = false
        _isQuickDictatingDirectAudio.value = false
        dictationPrefix = ""
        _isVoiceChatOpen.value = false
        _voiceChatState.value = VoiceChatState.IDLE
        resetAmplitudeWaveform()
        _voiceErrorMessage.value = null
    }

    fun toggleVoiceMic() {
        if (!ensureAiDataConsent()) return
        autoListenJob?.cancel()
        when (_voiceChatState.value) {
            VoiceChatState.SPEAKING -> {
                // Barge-in: interrupt AI speech and start listening right away
                stopSpeaking()
                startVoiceListening()
            }
            VoiceChatState.LISTENING, VoiceChatState.RECORDING_AUDIO -> {
                voiceController?.stopAndFinalize()
            }
            VoiceChatState.THINKING -> {
                // Wait for ongoing response to complete
            }
            VoiceChatState.IDLE, VoiceChatState.ERROR -> {
                startVoiceListening()
            }
        }
    }

    fun toggleQuickMicDictation() {
        if (!ensureAiDataConsent()) return
        if (_isQuickDictating.value) {
            voiceController?.stopAndFinalize()
        } else {
            stopSpeaking()
            _voiceErrorMessage.value = null
            _quickDictationStatusMessage.value = null
            _voiceTranscript.value = ""
            dictationPrefix = _inputPrompt.value.trim()
            _isQuickDictating.value = true
            _isQuickDictatingDirectAudio.value = false
            resetAmplitudeWaveform()
            startRecordingTimer()
            getOrCreateVoiceController().startCapture(isTelugu = _selectedLanguage.value == "Telugu")
        }
    }

    fun cancelQuickMicDictation() {
        if (!_isQuickDictating.value) return
        voiceController?.cancel()
        stopRecordingTimer()
        _isQuickDictating.value = false
        _isQuickDictatingDirectAudio.value = false
        resetAmplitudeWaveform()
        _voiceTranscript.value = ""
        _inputPrompt.value = dictationPrefix
        if (dictationPrefix.isBlank()) {
            currentPromptCameFromVoice = false
        }
        dictationPrefix = ""
        _quickDictationStatusMessage.value = null
    }

    fun toggleAutoListen() {
        _autoListenEnabled.value = !_autoListenEnabled.value
        if (!_autoListenEnabled.value) {
            autoListenJob?.cancel()
        }
    }

    fun switchVoiceLanguage(language: String) {
        if (_selectedLanguage.value == language) return
        autoListenJob?.cancel()
        voiceController?.cancel()
        stopSpeaking()
        _selectedLanguage.value = language
        viewModelScope.launch {
            userPreferencesRepository.setAppLanguage(language)
        }
        refreshExecutiveSummary()
        if (_aiDataConsentGranted.value && _isVoiceChatOpen.value && !_isProcessing.value) {
            startVoiceListening()
        }
    }

    fun sendVoiceStarterPrompt(promptText: String) {
        if (!ensureAiDataConsent()) return
        autoListenJob?.cancel()
        voiceController?.cancel()
        stopSpeaking()
        _voiceErrorMessage.value = null
        _voiceTranscript.value = promptText
        sendUserMessage(promptText = promptText, fromVoiceChat = true)
    }

    private fun startVoiceListening() {
        if (!ensureAiDataConsent()) return
        if (_isProcessing.value) return
        autoListenJob?.cancel()
        stopSpeaking()
        _voiceErrorMessage.value = null
        _voiceTranscript.value = ""
        getOrCreateVoiceController().startCapture(isTelugu = _selectedLanguage.value == "Telugu")
    }

    private fun scheduleAutoListen() {
        autoListenJob?.cancel()
        autoListenJob = viewModelScope.launch(dispatcherProvider.main) {
            delay(450L)
            if (_isVoiceChatOpen.value && _autoListenEnabled.value && !_isProcessing.value) {
                startVoiceListening()
            }
        }
    }

    // === CHAT SESSION PERSISTENCE ===

    private fun messageToJson(message: AiChatMessage): JSONObject {
        val obj = JSONObject()
        obj.put("id", message.id)
        obj.put("sender", message.sender.name)
        obj.put("text", message.text)
        obj.put("timestamp", message.timestamp)
        obj.put("language", message.language)
        val suggArray = JSONArray()
        message.quickSuggestions.forEach { suggArray.put(it) }
        obj.put("quickSuggestions", suggArray)
        if (message.imagePath != null) obj.put("imagePath", message.imagePath)
        if (message.reportId != null) obj.put("reportId", message.reportId)
        return obj
    }

    private fun jsonToMessage(obj: JSONObject): AiChatMessage {
        val suggestions = mutableListOf<String>()
        val suggArray = obj.optJSONArray("quickSuggestions")
        if (suggArray != null) {
            for (i in 0 until suggArray.length()) {
                suggestions.add(suggArray.getString(i))
            }
        }
        return AiChatMessage(
            id = obj.optString("id", UUID.randomUUID().toString()),
            sender = try { MessageSender.valueOf(obj.getString("sender")) } catch (_: Exception) { MessageSender.ASSISTANT },
            text = obj.optString("text", ""),
            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
            language = obj.optString("language", "English"),
            quickSuggestions = suggestions,
            imagePath = if (obj.has("imagePath")) obj.getString("imagePath") else null,
            reportId = if (obj.has("reportId")) obj.getLong("reportId") else null
        )
    }

    private fun saveChatSession() {
        viewModelScope.launch(dispatcherProvider.io) {
            try {
                val uid = authRepository?.currentUser?.uid?.ifBlank { null } ?: return@launch
                val file = File(appContext.filesDir, "ai_chat_session_$uid.json")
                val array = JSONArray()
                _chatMessages.value.forEach { msg ->
                    array.put(messageToJson(msg))
                }
                file.writeText(array.toString())
            } catch (_: Exception) {}
        }
    }

    private fun loadChatSession(): Boolean {
        return try {
            val uid = authRepository?.currentUser?.uid?.ifBlank { null } ?: return false
            val file = File(appContext.filesDir, "ai_chat_session_$uid.json")
            if (file.exists()) {
                val content = file.readText()
                val array = JSONArray(content)
                val list = mutableListOf<AiChatMessage>()
                for (i in 0 until array.length()) {
                    list.add(jsonToMessage(array.getJSONObject(i)))
                }
                if (list.isNotEmpty()) {
                    _chatMessages.value = list
                    return true
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    fun clearChatSession() {
        stopSpeaking()
        _aiError.value = null
        _chatMessages.value = emptyList()
        viewModelScope.launch(dispatcherProvider.io) {
            try {
                val uid = authRepository?.currentUser?.uid?.ifBlank { null } ?: return@launch
                File(appContext.filesDir, "ai_chat_session_$uid.json").delete()
            } catch (_: Exception) {}
        }
        initConversation(_selectedLanguage.value)
    }

    fun sendUserMessage(
        promptText: String,
        fromVoiceChat: Boolean = false,
        speakResponseAloud: Boolean = fromVoiceChat
    ) {
        if (!ensureAiDataConsent()) return
        val clean = promptText.trim()
        if (clean.isBlank() || _isProcessing.value) return

        val isTe = _selectedLanguage.value == "Telugu"
        val currentScope = _selectedReport.value
        val userMsg = AiChatMessage(
            sender = MessageSender.USER,
            text = clean,
            language = _selectedLanguage.value,
            reportId = currentScope.id
        )

        val suggestions = if (currentScope.id == null) {
            if (isTe) listOf("మందుల మార్గదర్శకాలు", "రక్తపోటు నియంత్రణ", "ఆహార సలహాలు")
            else listOf("Check drug safety", "How to lower BP", "Healthy dietary plan")
        } else {
            if (isTe) listOf("డాక్టర్‌ను ఏమి అడగాలి?", "అసాధారణ ఫలితాలు", "ఆహార జాగ్రత్తలు")
            else listOf("Questions for doctor", "Out of range markers", "Dietary precautions")
        }

        val streamingId = UUID.randomUUID().toString()
        val imageAttachment = if (
            clean.contains("image", ignoreCase = true) ||
            clean.contains("scan", ignoreCase = true) ||
            clean.contains("photo", ignoreCase = true) ||
            clean.contains("చూపించు", ignoreCase = true)
        ) currentScope.localFilePath else null

        val streamingPlaceholder = AiChatMessage(
            id = streamingId,
            sender = MessageSender.ASSISTANT,
            text = "",
            language = _selectedLanguage.value,
            quickSuggestions = emptyList(),
            imagePath = imageAttachment,
            reportId = currentScope.id
        )

        val historySnapshot = _chatMessages.value.takeLast(6)
        _aiError.value = null
        _voiceErrorMessage.value = null
        _chatMessages.value = _chatMessages.value + userMsg + streamingPlaceholder
        _isProcessing.value = true
        if (fromVoiceChat) {
            _voiceChatState.value = VoiceChatState.THINKING
            _voiceReplyPreview.value = ""
        }
        saveChatSession()

        viewModelScope.launch(dispatcherProvider.main) {
            val parsedCommand = AppVoiceCommandParser.parseSpokenCommand(clean)
            if (parsedCommand !is AppVoiceCommand.None) {
                val uid = cachedEffectiveUid ?: cachedProfile?.accountUid ?: authRepository?.currentUser?.uid.orEmpty()
                val execResult = voiceCommandExecutor.executeCommand(parsedCommand, uid, isTe)
                if (execResult.handled) {
                    val confirmation = execResult.spokenConfirmation
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == streamingId) msg.copy(text = confirmation, quickSuggestions = suggestions) else msg
                    }
                    saveChatSession()
                    handleVoiceReplyReady(
                        messageId = streamingId,
                        finalReply = confirmation,
                        isTelugu = isTe,
                        fromVoiceChat = fromVoiceChat,
                        speakResponseAloud = speakResponseAloud
                    )
                    _isProcessing.value = false
                    return@launch
                }
            }

            val (chatHistory, clinicalPrompt) = withContext(dispatcherProvider.default) {
                val structuredHistory = buildGeminiChatHistory(historySnapshot)
                val prompt = buildGeminiClinicalPrompt(
                    userQuery = clean,
                    isTelugu = isTe,
                    scope = currentScope,
                    recentHistory = if (structuredHistory.isEmpty()) historySnapshot else emptyList(),
                    forVoice = fromVoiceChat || speakResponseAloud
                )
                Pair(structuredHistory, prompt)
            }
            val accumulatedText = StringBuilder()
            try {
                val finalReply = runWithModelFallback { model ->
                    accumulatedText.clear()
                    val responseStream = if (chatHistory.isNotEmpty()) {
                        model.startChat(history = chatHistory).sendMessageStream(clinicalPrompt)
                    } else {
                        model.generateContentStream(clinicalPrompt)
                    }
                    responseStream.collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        if (chunkText.isNotEmpty()) {
                            accumulatedText.append(chunkText)
                            val updatedText = accumulatedText.toString()
                            if (fromVoiceChat) {
                                _voiceReplyPreview.value = updatedText
                            }
                            _chatMessages.value = _chatMessages.value.map { msg ->
                                if (msg.id == streamingId) msg.copy(text = updatedText) else msg
                            }
                        }
                    }
                    accumulatedText.toString().trim()
                }

                if (finalReply.isEmpty()) {
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == streamingId }
                    val emptyMsg = if (isTe) {
                        "AI మోడల్ నుండి సమాధానం రాలేదు. దయచేసి మళ్లీ ప్రయత్నించండి."
                    } else {
                        "Gemini returned an empty response. Please try asking again."
                    }
                    _aiError.value = emptyMsg
                    if (fromVoiceChat) {
                        _voiceErrorMessage.value = emptyMsg
                        _voiceChatState.value = VoiceChatState.ERROR
                    }
                } else {
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == streamingId) {
                            msg.copy(text = finalReply, quickSuggestions = suggestions)
                        } else msg
                    }
                    saveChatSession()
                    handleVoiceReplyReady(
                        messageId = streamingId,
                        finalReply = finalReply,
                        isTelugu = isTe,
                        fromVoiceChat = fromVoiceChat,
                        speakResponseAloud = speakResponseAloud
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini streaming timed out after fallback attempt", e)
                if (accumulatedText.isBlank()) {
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == streamingId }
                } else {
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == streamingId) msg.copy(quickSuggestions = suggestions) else msg
                    }
                    saveChatSession()
                }
                val timeoutMsg = if (isTe) {
                    "AI ప్రతిస్పందన సమయం ముగిసింది. నెట్‌వర్క్ తనిఖీ చేసి మళ్లీ ప్రయత్నించండి."
                } else {
                    "AI response timed out. Check your connection and try again."
                }
                _aiError.value = timeoutMsg
                if (fromVoiceChat) {
                    _voiceErrorMessage.value = timeoutMsg
                    _voiceChatState.value = VoiceChatState.ERROR
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI stream failed", e)
                if (accumulatedText.isBlank()) {
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == streamingId }
                } else {
                    saveChatSession()
                }
                val friendlyError = sanitizeAiError(e, isTe)
                _aiError.value = friendlyError
                if (fromVoiceChat) {
                    _voiceErrorMessage.value = friendlyError
                    _voiceChatState.value = VoiceChatState.ERROR
                }
            } finally {
                _isProcessing.value = false
            }
        }
    }

    /**
     * Triggers Text-to-Speech playback once an AI response finishes streaming after voice input,
     * covering both the full-screen Voice Chat overlay and inline voice dictation in the chat bar.
     */
    internal fun handleVoiceReplyReady(
        messageId: String,
        finalReply: String,
        isTelugu: Boolean,
        fromVoiceChat: Boolean,
        speakResponseAloud: Boolean
    ) {
        if (finalReply.isBlank()) return
        if (fromVoiceChat && _isVoiceChatOpen.value) {
            _voiceReplyPreview.value = finalReply
            _voiceChatState.value = VoiceChatState.SPEAKING
            speakText("voice_$messageId", finalReply, isTelugu)
        } else if (speakResponseAloud && _autoSpeakVoiceReplies.value) {
            speakText(messageId, finalReply, isTelugu)
        }
    }

    /**
     * Multimodal audio-to-Gemini flow used automatically when direct microphone recording is active
     * (e.g., when on-device SpeechRecognizer is unavailable). Sends recorded AAC audio directly to
     * Gemini 3.8 Flash along with the patient's clinical context.
     */
    private fun sendVoiceAudioToGemini(
        audioBytes: ByteArray,
        fromVoiceChat: Boolean,
        speakResponseAloud: Boolean
    ) {
        if (!ensureAiDataConsent()) return
        if (audioBytes.isEmpty() || _isProcessing.value) return

        val isTe = _selectedLanguage.value == "Telugu"
        val currentScope = _selectedReport.value
        val voiceLabel = if (isTe) "🎤 వాయిస్ సందేశం" else "🎤 Voice message"

        val userMsg = AiChatMessage(
            sender = MessageSender.USER,
            text = voiceLabel,
            language = _selectedLanguage.value,
            reportId = currentScope.id
        )
        val streamingId = UUID.randomUUID().toString()
        val streamingPlaceholder = AiChatMessage(
            id = streamingId,
            sender = MessageSender.ASSISTANT,
            text = "",
            language = _selectedLanguage.value,
            quickSuggestions = emptyList(),
            reportId = currentScope.id
        )

        val suggestions = if (currentScope.id == null) {
            if (isTe) listOf("మందుల మార్గదర్శకాలు", "రక్తపోటు నియంత్రణ", "ఆహార సలహాలు")
            else listOf("Check drug safety", "How to lower BP", "Healthy dietary plan")
        } else {
            if (isTe) listOf("డాక్టర్‌ను ఏమి అడగాలి?", "అసాధారణ ఫలితాలు", "ఆహార జాగ్రత్తలు")
            else listOf("Questions for doctor", "Out of range markers", "Dietary precautions")
        }

        val historySnapshot = _chatMessages.value.takeLast(6)
        _aiError.value = null
        _voiceErrorMessage.value = null
        _voiceTranscript.value = voiceLabel
        _voiceReplyPreview.value = ""
        _chatMessages.value = _chatMessages.value + userMsg + streamingPlaceholder
        _isProcessing.value = true
        if (fromVoiceChat) {
            _voiceChatState.value = VoiceChatState.THINKING
        }
        saveChatSession()

        viewModelScope.launch(dispatcherProvider.main) {
            val instructionText = withContext(dispatcherProvider.default) {
                buildGeminiClinicalPrompt(
                    userQuery = "Listen carefully to the attached voice recording from the user and respond directly to what they asked (whether about their medical reports, medications, vitals, or any other topic).",
                    isTelugu = isTe,
                    scope = currentScope,
                    recentHistory = historySnapshot,
                    forVoice = fromVoiceChat || speakResponseAloud
                )
            }

            val accumulatedText = StringBuilder()
            try {
                val multimodalInput = content {
                    inlineData(bytes = audioBytes, mimeType = "audio/mp4")
                    text(instructionText)
                }
                val finalReply = runWithModelFallback { model ->
                    accumulatedText.clear()
                    model.generateContentStream(multimodalInput).collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        if (chunkText.isNotEmpty()) {
                            accumulatedText.append(chunkText)
                            val updatedText = accumulatedText.toString()
                            if (fromVoiceChat) {
                                _voiceReplyPreview.value = updatedText
                            }
                            _chatMessages.value = _chatMessages.value.map { msg ->
                                if (msg.id == streamingId) msg.copy(text = updatedText) else msg
                            }
                        }
                    }
                    accumulatedText.toString().trim()
                }

                if (finalReply.isEmpty()) {
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == streamingId }
                    val emptyMsg = if (isTe) {
                        "మీ వాయిస్ సందేశానికి సమాధానం రాలేదు. దయచేసి మళ్లీ మాట్లాడండి."
                    } else {
                        "Gemini returned an empty response for your voice clip. Please try again."
                    }
                    _aiError.value = emptyMsg
                    if (fromVoiceChat) {
                        _voiceErrorMessage.value = emptyMsg
                        _voiceChatState.value = VoiceChatState.ERROR
                    }
                } else {
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == streamingId) {
                            msg.copy(text = finalReply, quickSuggestions = suggestions)
                        } else msg
                    }
                    saveChatSession()
                    handleVoiceReplyReady(
                        messageId = streamingId,
                        finalReply = finalReply,
                        isTelugu = isTe,
                        fromVoiceChat = fromVoiceChat,
                        speakResponseAloud = speakResponseAloud
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini multimodal audio timed out after fallback attempt", e)
                if (accumulatedText.isBlank()) {
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == streamingId }
                } else {
                    saveChatSession()
                }
                val timeoutMsg = if (isTe) {
                    "వాయిస్ విశ్లేషణ సమయం ముగిసింది. దయచేసి మళ్లీ ప్రయత్నించండి."
                } else {
                    "Voice analysis timed out. Please check your connection and try again."
                }
                _aiError.value = timeoutMsg
                if (fromVoiceChat) {
                    _voiceErrorMessage.value = timeoutMsg
                    _voiceChatState.value = VoiceChatState.ERROR
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini multimodal audio failed", e)
                if (accumulatedText.isBlank()) {
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == streamingId }
                } else {
                    saveChatSession()
                }
                val friendlyError = sanitizeAiError(e, isTe)
                _aiError.value = friendlyError
                if (fromVoiceChat) {
                    _voiceErrorMessage.value = friendlyError
                    _voiceChatState.value = VoiceChatState.ERROR
                }
            } finally {
                _isProcessing.value = false
            }
        }
    }

    private fun sanitizeAiError(e: Throwable, isTelugu: Boolean): String {
        Log.e(TAG, "AI processing exception: ${e.message}", e)
        val msg = e.message.orEmpty()
        return when {
            msg.contains("retired", ignoreCase = true) ||
            msg.contains("discontinued", ignoreCase = true) ||
            msg.contains("deprecated", ignoreCase = true) ||
            msg.contains("not found", ignoreCase = true) -> {
                if (isTelugu) {
                    "AI సేవ ప్రస్తుతం నవీకరించబడుతోంది. దయచేసి కాసేపటి తర్వాత మళ్లీ ప్రయత్నించండి."
                } else {
                    "AI Assistant is temporarily updating. Please try again in a moment."
                }
            }
            msg.contains("network", ignoreCase = true) ||
            msg.contains("unable to resolve", ignoreCase = true) ||
            msg.contains("connect", ignoreCase = true) ||
            msg.contains("offline", ignoreCase = true) -> {
                if (isTelugu) {
                    "ఇంటర్నెట్ కనెక్షన్ అందుబాటులో లేదు. దయచేసి మీ నెట్‌వర్క్ తనిఖీ చేయండి."
                } else {
                    "Unable to connect to internet. Please check your network connection."
                }
            }
            msg.contains("quota", ignoreCase = true) ||
            msg.contains("limit", ignoreCase = true) ||
            msg.contains("rate", ignoreCase = true) ||
            msg.contains("429", ignoreCase = true) -> {
                if (isTelugu) {
                    "గరిష్ట పరిమితికి చేరుకున్నారు. దయచేసి కొన్ని నిమిషాల తర్వాత ప్రయత్నించండి."
                } else {
                    "Usage limit reached. Please try again in a few minutes."
                }
            }
            else -> {
                if (isTelugu) {
                    "AI సేవను చేరుకోలేకపోయాము. దయచేసి మళ్లీ ప్రయత్నించండి."
                } else {
                    "AI Assistant is temporarily unavailable. Please try again."
                }
            }
        }
    }

    private val healthIntelligenceEngine = com.example.abhayhealth.feature.healthintelligence.domain.UnifiedHealthIntelligenceEngine()

    private fun synthesizeLocalClinicalResponse(
        userQuery: String,
        isTelugu: Boolean,
        scope: ReportOption
    ): String {
        return healthIntelligenceEngine.synthesizeUnifiedIntelligence(
            userQuery = userQuery,
            isTelugu = isTelugu,
            profile = cachedProfile,
            activeMember = null,
            medications = cachedMedications,
            records = cachedRecords,
            biomarkers = cachedBiomarkers,
            vitals = cachedVitals
        )
    }

    private fun buildGeminiChatHistory(recentHistory: List<AiChatMessage>): List<Content> {
        val valid = recentHistory.filter { it.text.isNotBlank() }
        val alternating = mutableListOf<Content>()
        var expectUser = true
        for (msg in valid) {
            if (expectUser && msg.sender == MessageSender.USER) {
                alternating.add(content(role = "user") { text(msg.text.take(500)) })
                expectUser = false
            } else if (!expectUser && msg.sender == MessageSender.ASSISTANT) {
                alternating.add(content(role = "model") { text(msg.text.take(600)) })
                expectUser = true
            }
        }
        // History passed to startChat() must end on a "model" turn before calling sendMessageStream()
        if (alternating.size % 2 != 0) {
            alternating.removeAt(alternating.lastIndex)
        }
        return alternating.takeLast(6)
    }

    private fun buildGeminiClinicalPrompt(
        userQuery: String,
        isTelugu: Boolean,
        scope: ReportOption,
        recentHistory: List<AiChatMessage>,
        forVoice: Boolean = false
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Response Language: ${if (isTelugu) "Telugu (తెలుగు)" else "English"}.")
        if (forVoice) {
            sb.appendLine("Mode: VOICE CHAT — respond in natural, warm spoken sentences (3-5 sentences) without markdown, asterisks, bullets, or hashtags.")
        } else {
            sb.appendLine("Mode: TEXT CHAT — warm, clear, structured, under 250 words unless asked for detail.")
        }
        sb.appendLine()

        if (!_aiDataConsentGranted.value) {
            sb.appendLine("Personal health data sharing is disabled by user preference. Do not assume any personal vitals, labs, or medications.")
            sb.appendLine()
            sb.appendLine("=== USER QUESTION ===")
            sb.appendLine(userQuery)
            return sb.toString()
        }

        sb.appendLine("=== PATIENT PROFILE ===")
        val profile = cachedProfile
        if (profile != null) {
            sb.appendLine("Name: ${profile.fullName}")
            profile.gender?.takeIf { it.isNotBlank() }?.let { sb.appendLine("Gender: $it") }
            profile.dateOfBirth?.takeIf { it.isNotBlank() }?.let { sb.appendLine("DOB: $it") }
            profile.bloodGroup?.takeIf { it.isNotBlank() }?.let { sb.appendLine("Blood Group: $it") }
            profile.healthConditions?.takeIf { it.isNotBlank() }?.let { sb.appendLine("Known Conditions: $it") }
            profile.allergies?.takeIf { it.isNotBlank() }?.let { sb.appendLine("Known Allergies: $it") }
        } else {
            sb.appendLine("No demographic/profile details entered yet.")
        }
        sb.appendLine()

        sb.appendLine("=== ACTIVE MEDICATIONS (${cachedMedications.size}) ===")
        if (cachedMedications.isEmpty()) {
            sb.appendLine("None recorded.")
        } else {
            cachedMedications.take(15).forEach { med ->
                val takenLabel = if (med.isTaken) "Taken today" else "Pending"
                sb.appendLine("- ${med.name} | Dosage: ${med.dosage} | Slot: ${med.timeSlot} ($takenLabel)")
            }
        }
        sb.appendLine()

        sb.appendLine("=== LATEST VITALS SNAPSHOT & RECENT READINGS (${cachedVitals.size}) ===")
        if (cachedVitals.isEmpty()) {
            sb.appendLine("No vital readings recorded yet.")
        } else {
            val dateFmt = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.US)
            val sortedVitals = cachedVitals.sortedByDescending { it.timestamp }

            val latestBp = sortedVitals.firstOrNull { (it.type == "BLOOD_PRESSURE" || it.type == "BP") && it.systolic != null && it.diastolic != null }
            val latestHr = sortedVitals.firstOrNull { (it.type == "HEART_RATE" || it.type == "PULSE") && it.heartRateBpm != null }
            val latestSpo2 = sortedVitals.firstOrNull { (it.type == "OXYGEN_SATURATION" || it.type == "SPO2") && it.spo2Percent != null }
            val latestGlucose = sortedVitals.firstOrNull { (it.type == "BLOOD_GLUCOSE" || it.type == "GLUCOSE") && it.glucoseMgDl != null }
            val latestWeight = sortedVitals.firstOrNull { it.type == "WEIGHT" && it.weightKg != null }

            sb.appendLine("Latest Blood Pressure: ${latestBp?.let { "${it.systolic!!.toInt()}/${it.diastolic!!.toInt()} mmHg on ${dateFmt.format(Date(it.timestamp))}" } ?: "Not recorded"}")
            sb.appendLine("Latest Heart Rate: ${latestHr?.let { "${it.heartRateBpm!!.toInt()} BPM on ${dateFmt.format(Date(it.timestamp))}" } ?: "Not recorded"}")
            sb.appendLine("Latest Blood Oxygen (SpO2): ${latestSpo2?.let { "${it.spo2Percent!!.toInt()}% on ${dateFmt.format(Date(it.timestamp))}" } ?: "Not recorded"}")
            sb.appendLine("Latest Blood Glucose: ${latestGlucose?.let { "${it.glucoseMgDl!!.toInt()} mg/dL on ${dateFmt.format(Date(it.timestamp))}" } ?: "Not recorded"}")
            sb.appendLine("Latest Weight: ${latestWeight?.let { "${it.weightKg} kg on ${dateFmt.format(Date(it.timestamp))}" } ?: "Not recorded"}")
            sb.appendLine("Recent Log:")

            sortedVitals.take(20).forEach { v ->
                val valueStr = when {
                    (v.type == "BLOOD_PRESSURE" || v.type == "BP") && v.systolic != null && v.diastolic != null ->
                        "${v.systolic.toInt()}/${v.diastolic.toInt()} mmHg"
                    (v.type == "HEART_RATE" || v.type == "PULSE") && v.heartRateBpm != null ->
                        "${v.heartRateBpm.toInt()} BPM"
                    (v.type == "OXYGEN_SATURATION" || v.type == "SPO2") && v.spo2Percent != null ->
                        "${v.spo2Percent.toInt()}%"
                    (v.type == "BLOOD_GLUCOSE" || v.type == "GLUCOSE") && v.glucoseMgDl != null ->
                        "${v.glucoseMgDl.toInt()} mg/dL"
                    v.type == "WEIGHT" && v.weightKg != null ->
                        "${v.weightKg} kg"
                    else -> "Unparsed (${v.type})"
                }
                val note = v.notes.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                sb.appendLine("- ${v.type}: $valueStr on ${dateFmt.format(Date(v.timestamp))}$note")
            }
        }
        sb.appendLine()

        if (scope.id != null) {
            val record = cachedRecords.firstOrNull { it.id == scope.id }
            val extracted = cachedExtractedInfos.firstOrNull { it.recordId == scope.id }
            val reportBiomarkers = extracted?.let { MedicalFieldParser.deserializeResults(it.structuredResultsJson) } ?: emptyList()
            sb.appendLine("=== FOCUSED DOCUMENT: ${scope.title} (${scope.date}) ===")
            sb.appendLine("Category: ${record?.category ?: "MEDICAL_DOCUMENT"}")
            if (reportBiomarkers.isNotEmpty()) {
                sb.appendLine("Biomarkers:")
                reportBiomarkers.take(40).forEach { b ->
                    val ref = if (b.referenceRange.isNotBlank()) " [Ref: ${b.referenceRange}]" else ""
                    val flag = if (b.isOutOfRange) " [OUT OF RANGE: ${b.status.name}]" else " [NORMAL]"
                    sb.appendLine("- ${b.testName}: ${b.value} ${b.unit}$ref$flag")
                }
            }
            extracted?.rawText?.takeIf { it.isNotBlank() }?.let { raw ->
                sb.appendLine("Document Excerpt:")
                sb.appendLine(raw.take(2500))
            }
        } else {
            sb.appendLine("=== ALL EXTRACTED BIOMARKERS (${cachedBiomarkers.size}) ===")
            if (cachedBiomarkers.isEmpty()) {
                sb.appendLine("No lab biomarkers extracted yet.")
            } else {
                cachedBiomarkers.take(40).forEach { b ->
                    val ref = if (b.referenceRange.isNotBlank()) " [Ref: ${b.referenceRange}]" else ""
                    val flag = if (b.isOutOfRange) " [OUT OF RANGE: ${b.status.name}]" else " [NORMAL]"
                    sb.appendLine("- ${b.testName}: ${b.value} ${b.unit}$ref$flag")
                }
            }
        }
        sb.appendLine()

        if (recentHistory.isNotEmpty()) {
            sb.appendLine("=== RECENT CONVERSATION ===")
            recentHistory.filter { it.text.isNotBlank() }.forEach { msg ->
                sb.appendLine("${msg.sender.name}: ${msg.text.take(400)}")
            }
            sb.appendLine()
        }

        sb.appendLine("=== USER QUESTION ===")
        sb.appendLine(userQuery)
        return sb.toString()
    }

    override fun onCleared() {
        super.onCleared()
        autoListenJob?.cancel()
        recordingTimerJob?.cancel()
        try {
            voiceController?.release()
            voiceController = null
        } catch (_: Exception) {}
        try {
            ttsEngine.shutdown()
        } catch (_: Exception) {}
    }
}
