package com.example.abhayhealth.feature.voice.domain

import com.example.abhayhealth.feature.healthintelligence.domain.VisualCategory

object AppVoiceCommandParser {

    fun parseSpokenCommand(spokenText: String): AppVoiceCommand {
        val lower = spokenText.lowercase().trim()

        if (lower.isBlank()) return AppVoiceCommand.None

        // 1. Language Switch Commands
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

        // 2. Add Medication Commands
        if (lower.contains("add medicine") || lower.contains("add tablet") || lower.contains("మందు జోడించు") || lower.contains("మందు వేసుకో") || lower.contains("add prescription")) {
            val medName = extractMedicineName(lower)
            val dosage = extractDosage(lower)
            val slot = extractTimeSlot(lower)
            return AppVoiceCommand.AddMedication(name = medName, dosage = dosage, timeSlot = slot)
        }

        // 3. Heart Rate PPG Check Commands
        if (lower.contains("heart check") || lower.contains("heart rate") || lower.contains("pulse check") || lower.contains("గుండె స్పందన") || lower.contains("పల్స్")) {
            return AppVoiceCommand.HeartCheck
        }

        // 4. Scan Report / OCR Commands
        if (lower.contains("scan report") || lower.contains("scan lab") || lower.contains("ocr scan") || lower.contains("రిపోర్ట్ స్కాన్") || lower.contains("ల్యాబ్ స్కాన్")) {
            return AppVoiceCommand.ScanReport
        }

        // 5. Doctor Visit Pack Commands
        if (lower.contains("doctor visit pack") || lower.contains("visit pack") || lower.contains("డాక్టర్ ప్యాక్") || lower.contains("డాక్టర్ విజిట్")) {
            return AppVoiceCommand.DoctorVisitPack
        }

        // 6. Visual Check Commands (Nails, Tongue, Eyes, Skin, Lips, Hair, Hands, Feet)
        if (lower.contains("visual check") || lower.contains("taniikhii") || lower.contains("తనిఖీ") || lower.contains("పరిశీలన") || lower.contains("check my")) {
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

        // 7. Query Vital Readings
        if (lower.contains("what is my") || lower.contains("my bp") || lower.contains("my blood pressure") || lower.contains("నా బీపీ") || lower.contains("నా గ్లూకోజ్")) {
            val metric = when {
                lower.contains("bp") || lower.contains("blood pressure") || lower.contains("రక్తపోటు") -> "BLOOD_PRESSURE"
                lower.contains("sugar") || lower.contains("glucose") || lower.contains("గ్లూకోజ్") -> "BLOOD_GLUCOSE"
                lower.contains("pulse") || lower.contains("heart") || lower.contains("గుండె") -> "HEART_RATE"
                lower.contains("spo2") || lower.contains("oxygen") || lower.contains("ఆక్సిజన్") -> "OXYGEN_SATURATION"
                else -> "BLOOD_PRESSURE"
            }
            return AppVoiceCommand.QueryVital(metric)
        }

        // 8. Health Connect Telemetry Commands
        if (lower.contains("health connect") || lower.contains("wearable") || lower.contains("హెల్త్ కనెక్ట్")) {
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
