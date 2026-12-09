# JeevaSutra – Architecture Change Plan
**Document Version:** 1.0.0  
**Date:** March 2025  

---

## 1. ARCHITECTURAL OBJECTIVES

1. Maintain Clean Architecture separation across UI, ViewModel, Domain, Repository, and Data layers.
2. Enforce strict account UID and family member ID isolation.
3. Add provenance metadata to extracted document data and vital measurements.
4. Integrate the new Doctor Visit Pack workflow without breaking existing PDF export logic.
5. Enhance Biometric Health Telemetry and AI Voice Chat with clear state management.

---

## 2. LAYER RESPONSIBILITIES & DATA FLOW

```
┌─────────────────────────────────────────────────────────────┐
│                         UI LAYER                            │
│ Compose Screens, Dialogs, Voice Overlay, Doctor Pack Wizard │
└──────────────────────────────┬──────────────────────────────┘
                               │ StateFlow / Events
                               ▼
┌─────────────────────────────────────────────────────────────┐
│                      VIEWMODEL LAYER                        │
│ HomeViewModel, RecordsViewModel, DoctorVisitPackViewModel,  │
│ AiAssistantViewModel, FamilyHealthcareViewModel             │
└──────────────────────────────┬──────────────────────────────┘
                               │ Domain Calls
                               ▼
┌─────────────────────────────────────────────────────────────┐
│                     REPOSITORY LAYER                        │
│ MedicalRecordRepository, VitalReadingRepository,            │
│ FamilyMemberRepository, PatientProfileRepository            │
└──────────────────────────────┬──────────────────────────────┘
                               │ Local SQL / DataStore
                               ▼
┌─────────────────────────────────────────────────────────────┐
│                    LOCAL DATA SOURCES                       │
│ Room SQLite Database (MedicalRecordDatabase) & DataStore    │
└─────────────────────────────────────────────────────────────┘
```

---

## 3. DOMAIN MODEL & ROOM SCHEMA EXTENSIONS

### 3.1 Measurement Provenance Enum
```kotlin
enum class MeasurementSource {
    USER_ENTERED,
    DEVICE_MEASURED,
    EXPERIMENTAL_ESTIMATE,
    IMPORTED_REPORT
}
```

### 3.2 Doctor Visit Pack Summary Model
```kotlin
data class DoctorVisitPackData(
    val patientProfile: PatientProfile,
    val familyMember: FamilyMember?,
    val activeMedications: List<PrescriptionMedicationEntity>,
    val selectedReports: List<MedicalRecord>,
    val selectedVitals: List<VitalReadingEntity>,
    val doctorQuestions: List<String>,
    val userNotes: String = "",
    val generatedAt: Long = System.currentTimeMillis()
)
```

### 3.3 DataStore Key Additions
- `KEY_AI_ENABLED`: Boolean (default: true, toggleable by user).
- `KEY_AI_CONSENT_GIVEN`: Boolean.
- `KEY_SUBSCRIPTION_PLAN`: String ("BASIC", "PLUS", "FAMILY").

---

## 4. DATABASE MIGRATION STRATEGY

Room database version compatibility will be preserved using fallback handling or explicit `Migration` paths as needed when updating entity models.

All database queries must enforce:
- `accountUid` matching the authenticated user.
- `familyMemberId` matching the currently selected family profile.
- Explicit non-null default values for backward compatibility.
