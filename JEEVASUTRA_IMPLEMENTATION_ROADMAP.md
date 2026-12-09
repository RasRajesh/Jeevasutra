# JeevaSutra – Phased Implementation Roadmap
**Document Version:** 1.0.0  
**Date:** March 2025  

---

## 1. PHASED DEVELOPMENT STRATEGY

This roadmap defines the step-by-step implementation plan for JeevaSutra, ensuring zero regressions to existing functionality.

```
┌─────────────────────────────────────────────────────────┐
│ Phase 0: System & Architecture Audit (COMPLETED)         │
└────────────────────────────┬────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────┐
│ Phase 1: Core Family Health Foundation & Isolation      │
└────────────────────────────┬────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────┐
│ Phase 2: Signature #1 — Doctor Visit Pack (HIGHEST PRIO)│
└────────────────────────────┬────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────┐
│ Phase 3: Signature #2 — Biometric Health Telemetry      │
└────────────────────────────┬────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────┐
│ Phase 4: Signature #3 — AI Voice Chat Enhancements      │
└────────────────────────────┬────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────┐
│ Phase 5: AI Health Understanding & Master ON/OFF Switch │
└────────────────────────────┬────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────┐
│ Phase 6: Privacy Centre & Monetization Entitlements     │
└────────────────────────────┬────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────┐
│ Phase 7: Automated Testing, Verification & Final Audit  │
└─────────────────────────────────────────────────────────┘
```

---

## 2. PHASE DETAILS & DELIVERABLES

### Phase 0: System & Architecture Audit (Completed)
- Source code, database schema, repository, and ViewModel audit.
- Inspection of Biometric Telemetry (`CameraHeartRateScanner.kt`, `FingerprintVitalsScannerDialog.kt`).
- Inspection of AI Voice Chat (`AiVoiceChatSheet.kt`, `AiAssistantViewModel.kt`).
- Delivery of 6 mandatory audit & planning documents.

### Phase 1: Core Family Health Foundation & Data Isolation
- Enforce strict `activeMemberId` filtering in database queries.
- Validate profile CRUD in `FamilyHealthcareViewModel.kt`.
- Ensure isolation between accounts and family member profiles.

### Phase 2: Signature Feature 1 — Doctor Visit Pack (Highest Priority)
- Build dedicated Doctor Visit Pack selection wizard UI (`DoctorVisitPackScreen.kt` / `DoctorVisitPackViewModel.kt`).
- Support step-by-step selection:
  1. Select Family Member.
  2. Select Lab Reports & Biomarkers.
  3. Select Active Medications.
  4. Select Recent Vitals.
  5. Add Questions for Doctor.
- Generate formatted, patient-approved A4 PDF (`DoctorVisitPackPdfGenerator.kt`) with explicit disclaimers and JeevaSutra branding.
- Add explicit user approval flow before PDF generation/sharing.

### Phase 3: Signature Feature 2 — Biometric Health Telemetry Improvement
- Refine `CameraHeartRateScanner.kt` signal processing and optical redness checks.
- Add clear signal quality state handling (`NO_FINGER`, `POOR_ILLUMINATION`, `TOO_MUCH_MOVEMENT`, `GOOD`, `COMPLETED`).
- Introduce explicit provenance fields on `VitalReadingEntity` (`USER_ENTERED`, `DEVICE_MEASURED`, `EXPERIMENTAL_ESTIMATE`).
- Ensure experimental estimates are never passed as verified readings to the Doctor Visit Pack.

### Phase 4: Signature Feature 3 — AI Voice Chat Improvement
- Enhance `AiVoiceChatSheet.kt` and `AiVoiceController.kt`.
- Improve Telugu STT / TTS fallback handling.
- Expand health-record context retrieval for active family members.
- Enforce confirmation dialogs for high-impact voice actions (e.g. adding medication, deleting data).
- Ensure recording stops immediately when session ends.

### Phase 5: AI Health Understanding & Master Switch
- Add `ai_enabled` toggle to `UserPreferences`.
- Enforce consent dialog before making external Gemini AI requests.
- Add medical disclaimers to AI educational summaries.

### Phase 6: Privacy Centre & Monetization Entitlements
- Create `PrivacyCentreScreen.kt` explaining storage, external services, consent withdrawal, and DPDP Act compliance.
- Implement subscription entitlement data structures (`Basic`, `Plus`, `Family`).

### Phase 7: Automated Testing & Verification
- Unit & integration tests for Doctor Visit Pack generation, Biometric Telemetry signal states, Voice Chat action confirmations, and Privacy controls.
- Execute full test suite (`./gradlew :app:testDebugUnitTest`).
