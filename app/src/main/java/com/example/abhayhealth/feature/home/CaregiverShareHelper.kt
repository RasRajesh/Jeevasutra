package com.example.abhayhealth.feature.home

import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * 1-Tap Caregiver WhatsApp Sharing Helper.
 * Formats daily medication completion status or vital alert messages and launches
 * WhatsApp (or default sharing chooser) via Android Intent.ACTION_SEND.
 */
object CaregiverShareHelper {

    fun shareMedicationCompletionToWhatsApp(
        context: Context,
        patientName: String,
        completedCount: Int,
        totalCount: Int,
        isTelugu: Boolean = false
    ) {
        val message = if (isTelugu) {
            "✅ జీవసూత్ర ఆరోగ్య సమాచారం: $patientName నేడు $completedCount / $totalCount మందులు పూర్తి చేసారు! (JeevaSutra Family Health)"
        } else {
            "✅ JeevaSutra Family Health Alert: $patientName completed all $completedCount / $totalCount prescribed medicines today! (Verified on-device)"
        }

        launchWhatsAppIntent(context, message)
    }

    fun shareVitalAlertToWhatsApp(
        context: Context,
        patientName: String,
        vitalType: String,
        readingText: String,
        isTelugu: Boolean = false
    ) {
        val message = if (isTelugu) {
            "⚠️ జీవసూత్ర ఆరోగ్య హెచ్చరిక: $patientName యొక్క $vitalType నమోదు: $readingText. దయచేసి పరిశీలించండి."
        } else {
            "⚠️ JeevaSutra Health Alert for $patientName: $vitalType reading logged as $readingText. Please check on them."
        }

        launchWhatsAppIntent(context, message)
    }

    private fun launchWhatsAppIntent(context: Context, message: String) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                setPackage("com.whatsapp")
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback to general sharing chooser if WhatsApp is not installed
            val chooserIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(chooserIntent, "Share Caregiver Update"))
        }
    }
}
