package com.example.abhayhealth.feature.voice.domain

import com.example.abhayhealth.feature.healthintelligence.domain.VisualCategory

/**
 * Sealed class representing structured hands-free AI voice commands across JeevaSutra.
 */
sealed class AppVoiceCommand {
    data class AddMedication(
        val name: String,
        val dosage: String = "1 Tablet",
        val timeSlot: String = "MORNING (08:30)"
    ) : AppVoiceCommand()

    object ScanReport : AppVoiceCommand()
    object HeartCheck : AppVoiceCommand()
    object DoctorVisitPack : AppVoiceCommand()
    data class VisualCheck(val category: VisualCategory) : AppVoiceCommand()
    data class SwitchLanguage(val targetLanguage: String) : AppVoiceCommand()
    data class NavigateTab(val tabRoute: String) : AppVoiceCommand()
    data class QueryVital(val metricName: String) : AppVoiceCommand()
    object None : AppVoiceCommand()
}
