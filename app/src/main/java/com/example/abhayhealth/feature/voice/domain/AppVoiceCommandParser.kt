package com.example.abhayhealth.feature.voice.domain

import com.example.abhayhealth.feature.healthintelligence.domain.VisualCategory

object AppVoiceCommandParser {

    /**
     * Parses ONLY explicit imperative app-navigation or mutation commands.
     * Health questions ("What is my heart rate?", "How is my blood pressure?",
     * "Check my hemoglobin", "What is my SpO2?") intentionally return [AppVoiceCommand.None]
     * so they are answered accurately by the Gemini AI Assistant with full clinical context.
     */
    fun parseSpokenCommand(spokenText: String): AppVoiceCommand {
        val lower = spokenText.lowercase().trim()

        if (lower.isBlank()) return AppVoiceCommand.None

        // 1. Explicit Language Switch Commands
        if (lower.contains("telugu") || lower.contains("తెలుగు")) {
            if (lower.contains("switch") || lower.contains("change") || lower.contains("మార్చు") || lower.contains("భాష")) {
                return AppVoiceCommand.SwitchLanguage("Telugu")
            }
        }
        if (lower.contains("english") || lower.contains("ఇంగ్లీష్")) {
            if (lower.contains("switch") || lower.contains("change") || lower.contains("మార్చు") || lower.contains("భాష")) {
                return AppVoiceCommand.SwitchLanguage("English")
            }
        }

        // 2. Explicit Add Medication Commands
        if (lower.contains("add medicine") || lower.contains("add tablet") || lower.contains("మందు జోడించు") || lower.contains("మందు వేసుకో") || lower.contains("add prescription")) {
            val medName = extractMedicineName(lower)
            val dosage = extractDosage(lower)
            val slot = extractTimeSlot(lower)
            return AppVoiceCommand.AddMedication(name = medName, dosage = dosage, timeSlot = slot)
        }

        val isImperativeLaunch = lower.startsWith("open ") ||
            lower.startsWith("start ") ||
            lower.startsWith("launch ") ||
            lower.startsWith("run ") ||
            lower.contains("open ") ||
            lower.contains("start ") ||
            lower.contains("తెరువు") ||
            lower.contains("ప్రారంభించు")

        // 3. Explicit Heart Rate PPG Scanner Launch Commands (not questions like "What is my heart rate?")
        if (isImperativeLaunch && (
                lower.contains("heart check") ||
                    lower.contains("pulse check") ||
                    lower.contains("ppg") ||
                    lower.contains("గుండె స్పందన తనిఖీ")
                )
        ) {
            return AppVoiceCommand.HeartCheck
        }

        // 4. Explicit Scan Report / OCR Commands
        if (isImperativeLaunch && (
                lower.contains("scan report") ||
                    lower.contains("scan lab") ||
                    lower.contains("ocr scan") ||
                    lower.contains("రిపోర్ట్ స్కాన్") ||
                    lower.contains("ల్యాబ్ స్కాన్")
                )
        ) {
            return AppVoiceCommand.ScanReport
        }

        // 5. Explicit Doctor Visit Pack Commands
        if (isImperativeLaunch && (
                lower.contains("doctor visit pack") ||
                    lower.contains("visit pack") ||
                    lower.contains("డాక్టర్ ప్యాక్")
                )
        ) {
            return AppVoiceCommand.DoctorVisitPack
        }

        // 6. Explicit Visual Check Commands
        if (isImperativeLaunch && (lower.contains("visual check") || lower.contains("దృశ్య తనిఖీ"))) {
            val cat = when {
                lower.contains("eye") || lower.contains("కళ్ళు") || lower.contains("కన్ను") -> VisualCategory.EYES
                lower.contains("tongue") || lower.contains("నాలుక") -> VisualCategory.TONGUE
                lower.contains("nail") || lower.contains("గోళ్ళు") -> VisualCategory.NAILS
                lower.contains("skin") || lower.contains("చర్మం") || lower.contains("రష్") -> VisualCategory.SKIN
                lower.contains("lip") || lower.contains("పెదవులు") -> VisualCategory.LIPS
                lower.contains("hair") || lower.contains("జుట్టు") || lower.contains("కుదుళ్లు") -> VisualCategory.HAIR
                lower.contains("hand") || lower.contains("అరచేతులు") -> VisualCategory.HANDS
                lower.contains("foot") || lower.contains("feet") || lower.contains("పాదం") -> VisualCategory.FEET
                else -> VisualCategory.NAILS
            }
            return AppVoiceCommand.VisualCheck(cat)
        }

        // 7. Explicit Health Connect Navigation
        if (isImperativeLaunch && (lower.contains("health connect") || lower.contains("హెల్త్ కనెక్ట్"))) {
            return AppVoiceCommand.NavigateTab("connected_health")
        }

        return AppVoiceCommand.None
    }

    private fun extractMedicineName(input: String): String {
        val words = input.split(" ")
        val ignoreList = listOf("add", "medicine", "tablet", "prescription", "morning", "afternoon", "evening", "night", "మందు", "జోడించు", "వేసుకో", "మరియు")
        val candidate = words.firstOrNull { it !in ignoreList && !it.endsWith("mg") && !it.endsWith("ml") && it.length > 2 }
        return candidate?.replaceFirstChar { it.uppercase() } ?: "Prescribed Medication"
    }

    private fun extractDosage(input: String): String {
        val match = Regex("""\d+\s*(mg|ml|g|mcg)""").find(input)
        return match?.value ?: "500mg"
    }

    private fun extractTimeSlot(input: String): String {
        return when {
            input.contains("morning") || input.contains("ఉదయం") -> "MORNING (08:30)"
            input.contains("afternoon") || input.contains("మధ్యాహ్నం") -> "AFTERNOON (13:30)"
            input.contains("evening") || input.contains("సాయంత్రం") -> "EVENING (19:00)"
            input.contains("night") || input.contains("రాత్రి") -> "NIGHT (21:30)"
            else -> "MORNING (08:30)"
        }
    }
}
