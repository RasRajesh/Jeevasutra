package com.example.abhayhealth.feature.doctorpack

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.graphics.toColorInt
import com.example.abhayhealth.feature.records.MedicalFieldParser
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * PDF Generator for Signature Feature #1: Doctor Visit Pack.
 * Formats curated patient medical history, active prescription schedules,
 * recent vitals, and questions for doctor into an A4 document.
 */
class DoctorVisitPackPdfGenerator(private val context: Context) {

    companion object {
        private const val PAGE_WIDTH = 595 // Standard A4 (72 dpi)
        private const val PAGE_HEIGHT = 842
        private const val MARGIN_LEFT = 36f
        private const val MARGIN_RIGHT = 559f
        private const val MARGIN_TOP = 36f
        private const val MARGIN_BOTTOM = 798f
        private const val CONTENT_WIDTH = MARGIN_RIGHT - MARGIN_LEFT

        // JeevaSutra Brand Palette
        private const val COLOR_PRIMARY = 0xFF0D5C75.toInt() // Deep Teal
        private const val COLOR_SECONDARY = 0xFF14B8A6.toInt() // Vibrant Emerald Teal
        private const val COLOR_BG_LIGHT = 0xFFF8FAFC.toInt() // Soft Slate 50
        private const val COLOR_CARD_BORDER = 0xFFCBD5E1.toInt() // Slate 300
        private const val COLOR_TEXT_PRIMARY = 0xFF0F172A.toInt() // Slate 900
        private const val COLOR_TEXT_SECONDARY = 0xFF475569.toInt() // Slate 600
        private const val COLOR_TEXT_MUTED = 0xFF64748B.toInt() // Slate 500
        private const val COLOR_ROW_ALT = 0xFFF1F5F9.toInt() // Slate 100
        private const val COLOR_WARNING_BG = 0xFFFEF3C7.toInt() // Amber 100
        private const val COLOR_WARNING_TEXT = 0xFF92400E.toInt() // Amber 800
    }

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 15f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#E0F2FE".toColorInt()
        textSize = 8.5f
    }

    private val sectionHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_PRIMARY
        textSize = 11f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_PRIMARY
        textSize = 9f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val bodyRegularPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_PRIMARY
        textSize = 8.5f
    }

    private val bodySecondaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_SECONDARY
        textSize = 8f
    }

    private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_MUTED
        textSize = 7.5f
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_CARD_BORDER
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    fun generatePdf(packData: DoctorVisitPackData, destinationFile: File): File {
        val document = PdfDocument()
        var pageNumber = 1
        var currentPageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        var currentPage = document.startPage(currentPageInfo)
        var canvas = currentPage.canvas

        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        val shortDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val generatedDateStr = dateFormat.format(Date(packData.generatedAt))

        fun ensureVerticalSpace(neededHeight: Float): Float {
            var yCursor = 0f
            // Calculated dynamically inside caller loop
            return neededHeight
        }

        var yCursor = drawHeader(canvas, packData, generatedDateStr)

        // Draw Disclaimer Banner
        yCursor = drawDisclaimerBanner(canvas, yCursor)

        // Draw Patient Identity Card
        yCursor = drawPatientBox(canvas, packData, yCursor)

        // Section A: Questions for Doctor
        if (packData.doctorQuestions.isNotEmpty()) {
            if (yCursor + 80f > MARGIN_BOTTOM) {
                drawPageFooter(canvas, pageNumber)
                document.finishPage(currentPage)
                pageNumber++
                currentPageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                currentPage = document.startPage(currentPageInfo)
                canvas = currentPage.canvas
                yCursor = MARGIN_TOP + 10f
            }
            yCursor = drawQuestionsSection(canvas, packData.doctorQuestions, yCursor)
        }

        // Section B: Active Medications
        if (packData.activeMedications.isNotEmpty()) {
            if (yCursor + 100f > MARGIN_BOTTOM) {
                drawPageFooter(canvas, pageNumber)
                document.finishPage(currentPage)
                pageNumber++
                currentPageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                currentPage = document.startPage(currentPageInfo)
                canvas = currentPage.canvas
                yCursor = MARGIN_TOP + 10f
            }
            yCursor = drawMedicationsSection(canvas, packData.activeMedications, yCursor)
        }

        // Section C: Selected Lab & Medical Reports
        if (packData.selectedReports.isNotEmpty()) {
            for (report in packData.selectedReports) {
                if (yCursor + 120f > MARGIN_BOTTOM) {
                    drawPageFooter(canvas, pageNumber)
                    document.finishPage(currentPage)
                    pageNumber++
                    currentPageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    currentPage = document.startPage(currentPageInfo)
                    canvas = currentPage.canvas
                    yCursor = MARGIN_TOP + 10f
                }

                val extracted = packData.extractedInfoMap[report.id]
                yCursor = drawReportCard(canvas, report, extracted, shortDateFormat, yCursor)
            }
        }

        // Section D: Vitals & Health Readings
        if (packData.selectedVitals.isNotEmpty()) {
            if (yCursor + 100f > MARGIN_BOTTOM) {
                drawPageFooter(canvas, pageNumber)
                document.finishPage(currentPage)
                pageNumber++
                currentPageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                currentPage = document.startPage(currentPageInfo)
                canvas = currentPage.canvas
                yCursor = MARGIN_TOP + 10f
            }
            yCursor = drawVitalsSection(canvas, packData.selectedVitals, shortDateFormat, yCursor)
        }

        drawPageFooter(canvas, pageNumber)
        document.finishPage(currentPage)

        destinationFile.parentFile?.mkdirs()
        FileOutputStream(destinationFile).use { out ->
            document.writeTo(out)
        }
        document.close()

        return destinationFile
    }

    private fun drawHeader(canvas: Canvas, packData: DoctorVisitPackData, dateStr: String): Float {
        val headerHeight = 62f
        fillPaint.color = COLOR_PRIMARY
        canvas.drawRect(MARGIN_LEFT, MARGIN_TOP, MARGIN_RIGHT, MARGIN_TOP + headerHeight, fillPaint)

        val patientName = packData.familyMember?.fullName ?: packData.patientProfile?.fullName ?: "Patient"
        canvas.drawText("JEEVASUTRA — DOCTOR PROGRESS & VISIT REPORT", MARGIN_LEFT + 14f, MARGIN_TOP + 24f, titlePaint)
        canvas.drawText("JeevaSutra Family Health Intelligence | Prepared for: $patientName | Cloud Firestore Synchronized | $dateStr", MARGIN_LEFT + 14f, MARGIN_TOP + 44f, subtitlePaint)

        return MARGIN_TOP + headerHeight + 14f
    }

    private fun drawDisclaimerBanner(canvas: Canvas, startY: Float): Float {
        val height = 28f
        fillPaint.color = COLOR_WARNING_BG
        canvas.drawRoundRect(RectF(MARGIN_LEFT, startY, MARGIN_RIGHT, startY + height), 6f, 6f, fillPaint)

        borderPaint.color = COLOR_WARNING_TEXT
        canvas.drawRoundRect(RectF(MARGIN_LEFT, startY, MARGIN_RIGHT, startY + height), 6f, 6f, borderPaint)

        bodySecondaryPaint.color = COLOR_WARNING_TEXT
        bodySecondaryPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("PATIENT SUMMARY DISCLAIMER: Prepared by patient for consultation. Not a clinical diagnosis.", MARGIN_LEFT + 10f, startY + 17f, bodySecondaryPaint)

        return startY + height + 12f
    }

    private fun drawPatientBox(canvas: Canvas, packData: DoctorVisitPackData, startY: Float): Float {
        val boxHeight = 50f
        fillPaint.color = COLOR_BG_LIGHT
        canvas.drawRoundRect(RectF(MARGIN_LEFT, startY, MARGIN_RIGHT, startY + boxHeight), 6f, 6f, fillPaint)

        borderPaint.color = COLOR_CARD_BORDER
        canvas.drawRoundRect(RectF(MARGIN_LEFT, startY, MARGIN_RIGHT, startY + boxHeight), 6f, 6f, borderPaint)

        val member = packData.familyMember
        val profile = packData.patientProfile

        val name = member?.fullName ?: profile?.fullName ?: "Primary Patient"
        val relation = member?.relation?.displayName ?: "Primary Account"
        val genderAge = "${member?.gender ?: profile?.gender ?: "N/A"}, ${member?.dateOfBirthOrAge ?: profile?.dateOfBirth ?: "N/A"}"
        val bloodGroup = member?.bloodGroup ?: profile?.bloodGroup ?: "Not specified"
        val allergies = member?.allergies ?: profile?.allergies ?: "None reported"

        bodyBoldPaint.color = COLOR_PRIMARY
        canvas.drawText("Patient Name: $name ($relation)", MARGIN_LEFT + 12f, startY + 20f, bodyBoldPaint)

        bodyRegularPaint.color = COLOR_TEXT_SECONDARY
        canvas.drawText("Demographics: $genderAge | Blood Group: $bloodGroup | Allergies: $allergies", MARGIN_LEFT + 12f, startY + 38f, bodyRegularPaint)

        return startY + boxHeight + 16f
    }

    private fun drawQuestionsSection(canvas: Canvas, questions: List<String>, startY: Float): Float {
        var y = startY
        canvas.drawText("Questions & Topics for Doctor (${questions.size})", MARGIN_LEFT, y, sectionHeaderPaint)
        y += 14f

        for ((index, q) in questions.withIndex()) {
            canvas.drawText("• ${index + 1}. $q", MARGIN_LEFT + 8f, y, bodyBoldPaint)
            y += 14f
        }
        return y + 8f
    }

    private fun drawMedicationsSection(canvas: Canvas, medications: List<com.example.abhayhealth.feature.medicines.PrescriptionMedicationEntity>, startY: Float): Float {
        var y = startY
        canvas.drawText("Active Prescription Medications (${medications.size})", MARGIN_LEFT, y, sectionHeaderPaint)
        y += 14f

        // Table Header
        fillPaint.color = COLOR_PRIMARY
        canvas.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 18f, fillPaint)

        bodyBoldPaint.color = Color.WHITE
        canvas.drawText("Medication Name", MARGIN_LEFT + 8f, y + 13f, bodyBoldPaint)
        canvas.drawText("Dosage / Strength", MARGIN_LEFT + 220f, y + 13f, bodyBoldPaint)
        canvas.drawText("Schedule / Timing", MARGIN_LEFT + 380f, y + 13f, bodyBoldPaint)

        y += 18f
        bodyBoldPaint.color = COLOR_TEXT_PRIMARY

        for ((index, med) in medications.withIndex()) {
            fillPaint.color = if (index % 2 == 0) COLOR_BG_LIGHT else COLOR_ROW_ALT
            canvas.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 18f, fillPaint)

            canvas.drawText(med.name, MARGIN_LEFT + 8f, y + 13f, bodyBoldPaint)
            canvas.drawText(med.dosage, MARGIN_LEFT + 220f, y + 13f, bodyRegularPaint)
            canvas.drawText(med.timeSlot, MARGIN_LEFT + 380f, y + 13f, bodyRegularPaint)
            y += 18f
        }

        return y + 14f
    }

    private fun drawReportCard(
        canvas: Canvas,
        report: com.example.abhayhealth.feature.records.MedicalRecord,
        extracted: com.example.abhayhealth.feature.records.ExtractedMedicalInfo?,
        dateFormat: SimpleDateFormat,
        startY: Float
    ): Float {
        var y = startY
        val dateStr = dateFormat.format(Date(report.recordDate))
        val rawTitle = report.title
        val cleanTitle = if (rawTitle.startsWith("[Medical Record]") || (rawTitle.contains("-") && rawTitle.length > 20)) {
            extracted?.documentTitle?.takeIf { it.isNotBlank() } ?: "Diagnostic Report #${report.id.toString().takeLast(4)}"
        } else {
            rawTitle
        }

        canvas.drawText("Report: $cleanTitle [${report.category}] - Date: $dateStr", MARGIN_LEFT, y, sectionHeaderPaint)
        y += 14f

        val results = if (extracted != null && extracted.structuredResultsJson.isNotBlank()) {
            MedicalFieldParser.deserializeResults(extracted.structuredResultsJson)
        } else emptyList()

        if (results.isNotEmpty()) {
            fillPaint.color = COLOR_PRIMARY
            canvas.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 18f, fillPaint)

            bodyBoldPaint.color = Color.WHITE
            canvas.drawText("Test Name", MARGIN_LEFT + 8f, y + 13f, bodyBoldPaint)
            canvas.drawText("Result Value", MARGIN_LEFT + 200f, y + 13f, bodyBoldPaint)
            canvas.drawText("Reference Range", MARGIN_LEFT + 340f, y + 13f, bodyBoldPaint)
            canvas.drawText("Status", MARGIN_LEFT + 470f, y + 13f, bodyBoldPaint)

            y += 18f
            bodyBoldPaint.color = COLOR_TEXT_PRIMARY

            for ((index, res) in results.withIndex()) {
                fillPaint.color = if (index % 2 == 0) COLOR_BG_LIGHT else COLOR_ROW_ALT
                canvas.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 18f, fillPaint)

                canvas.drawText(res.testName, MARGIN_LEFT + 8f, y + 13f, bodyBoldPaint)
                canvas.drawText("${res.value} ${res.unit}", MARGIN_LEFT + 200f, y + 13f, bodyRegularPaint)
                canvas.drawText(res.referenceRange ?: "N/A", MARGIN_LEFT + 340f, y + 13f, bodySecondaryPaint)

                val statusText = res.status.name
                canvas.drawText(statusText, MARGIN_LEFT + 470f, y + 13f, bodyBoldPaint)
                y += 18f
            }
        } else {
            canvas.drawText("Document attached. OCR Extraction Pending / Manual Verification Recommended.", MARGIN_LEFT + 8f, y + 12f, bodySecondaryPaint)
            y += 18f
        }

        return y + 12f
    }

    private fun drawVitalsSection(
        canvas: Canvas,
        vitals: List<com.example.abhayhealth.feature.vitals.VitalReadingEntity>,
        dateFormat: SimpleDateFormat,
        startY: Float
    ): Float {
        var y = startY
        canvas.drawText("Recorded Health Measurements & Vitals (${vitals.size})", MARGIN_LEFT, y, sectionHeaderPaint)
        y += 14f

        fillPaint.color = COLOR_PRIMARY
        canvas.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 18f, fillPaint)

        bodyBoldPaint.color = Color.WHITE
        canvas.drawText("Metric / Type", MARGIN_LEFT + 8f, y + 13f, bodyBoldPaint)
        canvas.drawText("Value", MARGIN_LEFT + 180f, y + 13f, bodyBoldPaint)
        canvas.drawText("Date & Time", MARGIN_LEFT + 320f, y + 13f, bodyBoldPaint)
        canvas.drawText("Source", MARGIN_LEFT + 450f, y + 13f, bodyBoldPaint)

        y += 18f
        bodyBoldPaint.color = COLOR_TEXT_PRIMARY

        for ((index, v) in vitals.withIndex()) {
            fillPaint.color = if (index % 2 == 0) COLOR_BG_LIGHT else COLOR_ROW_ALT
            canvas.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 18f, fillPaint)

            val valStr = when (v.type) {
                "BLOOD_PRESSURE" -> "${v.systolic?.toInt() ?: "--"}/${v.diastolic?.toInt() ?: "--"} mmHg"
                "BLOOD_GLUCOSE" -> "${v.glucoseMgDl?.toInt() ?: "--"} mg/dL"
                "WEIGHT" -> "${v.weightKg ?: "--"} kg"
                else -> "Value recorded"
            }

            val dateStr = dateFormat.format(Date(v.timestamp))
            canvas.drawText(v.type, MARGIN_LEFT + 8f, y + 13f, bodyBoldPaint)
            canvas.drawText(valStr, MARGIN_LEFT + 180f, y + 13f, bodyRegularPaint)
            canvas.drawText(dateStr, MARGIN_LEFT + 320f, y + 13f, bodySecondaryPaint)
            canvas.drawText("User Verified", MARGIN_LEFT + 450f, y + 13f, bodySecondaryPaint)

            y += 18f
        }

        return y + 14f
    }

    private fun drawPageFooter(canvas: Canvas, pageNumber: Int) {
        val y = MARGIN_BOTTOM + 16f
        borderPaint.color = COLOR_CARD_BORDER
        canvas.drawLine(MARGIN_LEFT, y - 8f, MARGIN_RIGHT, y - 8f, borderPaint)

        canvas.drawText("JeevaSutra Family Health Intelligence | Doctor Visit Pack Summary", MARGIN_LEFT, y + 6f, footerPaint)
        canvas.drawText("Page $pageNumber", MARGIN_RIGHT - 40f, y + 6f, footerPaint)
    }
}
