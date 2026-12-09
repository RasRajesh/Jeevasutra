# JeevaSutra – Comprehensive Feature Gap Analysis
**Document Version:** 1.0.0  
**Date:** March 2025  

---

## 1. GAP ANALYSIS MATRIX

This document details the gaps between the required specification and the existing implementation across all 12 feature areas.

### 1.1 Signature Feature 1: Doctor Visit Pack (Highest Priority)
- **Requirement:** Allow patients to build a curated, user-approved medical summary PDF before visiting a doctor. Includes Patient Profile, Medical History, Active Medicines, Selected Lab Reports, Health Trends, Health Measurements, and Questions for Doctor.
- **Current State:** Basic PDF exporters exist (`MedicalReportPdfGenerator.kt` and `HealthMetricsPdfGenerator.kt`), but they export all records or metrics without a guided selection wizard.
- **Gaps to Address:**
  1. No step-by-step selection wizard for users to select specific reports, prescriptions, and vitals.
  2. No "Questions for Doctor" input feature.
  3. No explicit preview and patient approval step before generating the PDF.
  4. Missing explicit disclaimers distinguishing user-verified data from raw OCR data.
  5. PDF branding needs formal JeevaSutra Doctor Visit Pack formatting.

### 1.2 Signature Feature 2: Biometric Health Telemetry
- **Requirement:** Retain, audit, and improve the vital check feature without using unverified fingerprint simulation. Provide honest measurement quality states, camera PPG heart-rate optical scanning, external device integration, and clear manual entry.
- **Current State:** `FingerprintVitalsScannerDialog.kt` provides a "Vitals Measurement Hub" with `CameraHeartRateScanner.kt` (Camera PPG optical YUV frame sampling) and `ExternalDeviceIntegrationDialog.kt`.
- **Gaps to Address:**
  1. Need to ensure explicit signal quality states (Ready, Acquiring Signal, Poor Signal/No Finger, Completed).
  2. Need clear provenance tagging on `VitalReadingEntity` (`USER_ENTERED`, `DEVICE_MEASURED`, `EXPERIMENTAL_ESTIMATE`).
  3. Must prevent unvalidated biometric estimates from being treated as verified clinical values in Doctor Visit Pack summaries.

### 1.3 Signature Feature 3: AI Voice Chat
- **Requirement:** Bilingual (Telugu/English) voice assistant with natural speech recognition, TTS response, reactive orb visualizer, health record context retrieval, and action confirmations.
- **Current State:** `AiVoiceChatSheet.kt`, `AiVoiceController.kt`, `AiTextToSpeechEngine.kt`, and `AiAssistantViewModel.kt` implement an overlay dialog with waveform visualizer and Gemini integration.
- **Gaps to Address:**
  1. Voice action confirmations for sensitive actions (e.g., adding medicines, deleting records) need to be explicitly enforced.
  2. Telugu STT & TTS error handling needs robust offline fallback when voice engine fails.
  3. Ensure audio recording stops immediately when the overlay is dismissed (zero background listening).

### 1.4 Feature 1: Family Health Dashboard & Data Isolation
- **Requirement:** Family profiles with complete patient record isolation.
- **Current State:** `FamilyHealthcareScreen.kt` and `FamilyMemberRepositoryImpl.kt` support adding family members.
- **Gaps to Address:** Ensure active family member ID (`activeMemberId`) is strictly filtered in all repository queries across Records, Medicines, Trends, and AI Assistant.

### 1.5 Feature 2 & 3: Medical Document Intelligence & Timeline
- **Requirement:** ML Kit OCR document classification, extraction review screen, three-way data separation (Original Document, Machine Extracted, User Verified), multi-page PDF support.
- **Current State:** `DocumentImportManager.kt`, `MedicalFieldParser.kt`, `ExtractionReviewScreen.kt` working.
- **Gaps to Address:** Add explicit provenance fields to differentiate machine-extracted data from user-verified entries.

### 1.6 Feature 4: Medicine Management & Reminders
- **Requirement:** Active vs. stopped medicine tracking, prescription source link, custom AlarmManager reminders.
- **Current State:** `MedicinesScreen.kt`, `MedicationAlarmScheduler.kt` implemented.
- **Gaps to Address:** Clarify distinction between prescription instructions and user-confirmed active intake status.

### 1.7 Feature 6: AI Health Understanding
- **Requirement:** Educational medical explanations with strict safety disclaimers and master ON/OFF toggle.
- **Current State:** Gemini AI integration exists in `AiAssistantViewModel.kt`.
- **Gaps to Address:** Add explicit user preference toggle (`ai_enabled`) in DataStore with consent dialog before sending context to external APIs.

### 1.8 Feature 9: Health Measurements & Provenance
- **Requirement:** Blood pressure, heart rate, SpO2, weight, glucose tracking with clear source labels.
- **Current State:** `VitalReadingEntity.kt` tracks vitals.
- **Gaps to Address:** Enforce source classification (`USER_ENTERED`, `DEVICE_MEASURED`, `EXPERIMENTAL_ESTIMATE`) in UI and exports.

### 1.9 Feature 10: Privacy Centre & Security
- **Requirement:** Dedicated Privacy Centre explaining storage, external services, consent management, account deletion, DPDP Act 2023 disclosures.
- **Current State:** Security PIN setup exists in `MeScreen.kt`.
- **Gaps to Address:** Build dedicated `PrivacyCentreScreen.kt` with clear consent management and data storage breakdown.

### 1.10 Feature 11: Telugu-First Accessibility
- **Requirement:** Natural Telugu translations, large text options, high-contrast controls.
- **Current State:** Both `strings.xml` and `strings-te.xml` exist.
- **Gaps to Address:** Refine Telugu translations for medical terminology to ensure clarity for non-technical users.

### 1.11 Feature 12: Monetization Architecture
- **Requirement:** 3-tier entitlement model (Basic, Plus, Family) with non-paywalled privacy/safety features.
- **Current State:** Not implemented.
- **Gaps to Address:** Define subscription entitlement manager interface and feature flag state in `UserPreferences`.

---

## 2. SUMMARY OF PRIORITIES FOR IMPLEMENTATION
1. **Phase 1:** Core Family Health Foundation & Patient Isolation.
2. **Phase 2:** Signature Feature 1 — Doctor Visit Pack Workflow & PDF Generator.
3. **Phase 3:** Signature Feature 2 — Biometric Telemetry & Provenance Tagging.
4. **Phase 4:** Signature Feature 3 — AI Voice Chat Confirmation & Bilingual Fallbacks.
5. **Phase 5:** AI Health Understanding ON/OFF Control.
6. **Phase 6:** Dedicated Privacy Centre & Subscription Entitlements.
