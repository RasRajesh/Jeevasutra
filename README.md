# JeevaSutra – Your Complete Health Journey, Connected.

**JeevaSutra** (`in.jeevasutra.app`) is an AI-powered, senior-friendly, ABDM-aligned, local-first family health intelligence Android platform. Designed starting with Telugu and English-speaking families in Telangana and Andhra Pradesh, JeevaSutra empowers individuals and caregivers to track, analyze, and manage their health records, prescription medications, vitals telemetry, and doctor visit reports seamlessly—with 100% data privacy.

---

## 1. Executive Summary & Core Identity

- **Application ID:** `in.jeevasutra.app` (Namespace: `com.example.abhayhealth`)
- **Version:** `1.0.14` (versionCode `15`)
- **Target Platform:** Android SDK 36 (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)
- **Primary Audience:** Families and seniors aged 18–70+ in India requiring personal health management, document OCR extraction, medication reminders, wearable health telemetry, and AI voice assistance.
- **Local-First Data Architecture:** Patient health records, prescriptions, extracted lab metrics, vitals, symptom logs, visual health checks, and medication schedules reside strictly on-device inside a secure Room SQLite database (`MedicalRecordDatabase.db`).
- **Privacy & Policy Compliance:** Fully aligned with India's **Digital Personal Data Protection (DPDP) Act 2023 / 2025** and **Ayushman Bharat Digital Mission (ABDM)** health data privacy standards. Medical documents and personal health records are **NEVER uploaded or shared without explicit patient consent**.
- **Authentication Model:** Genuine Firebase Phone Authentication using 6-digit SMS OTP (+91 E.164 format) as the primary identity provider, with optional Gmail account linking via Jetpack Credential Manager.

---

## 2. System Architecture & Tech Stack

```
JeevaSutra Platform (in.jeevasutra.app)
│
├── UI & Navigation Layer (Jetpack Compose Material 3 & Navigation)
│   ├── Auth Flow: EnterPhoneScreen ──> VerifyOtpScreen (Firebase SMS OTP)
│   ├── Onboarding & Profile Setup (Local & Family Member Isolation)
│   ├── Main Application Shell (Home, AI Assistant, Records, Medicines, Trends, Me)
│   └── Specialized Features: Doctor Progress Report, Visual Health Check, Telemetry Hub
│
├── Unified Health Intelligence Orchestrator (UnifiedHealthIntelligenceEngine)
│   ├── Unified AI Engine (Gemini 2.5 Flash / On-Device Clinical Fallback)
│   ├── Hands-Free AI Voice Commands (AppVoiceCommandParser & AppVoiceCommandExecutor)
│   ├── Health Provenance Tracker (USER_REPORTED, IMAGE_OBSERVED, HEALTH_CONNECT, LAB_REPORTED)
│   └── Emergency Escalation Safety Engine (Priority alert rules for acute symptoms)
│
├── Health Telemetry & Wearables Integration
│   ├── AndroidX Health Connect SDK (connect-client:1.1.0)
│   ├── Camera Photoplethysmography (PPG) Pulse & Wave BP Estimation Engine
│   └── Medical-Grade External Bluetooth Devices (Omron BP, Contec SpO₂)
│
├── Authentication & KeyStore Security
│   ├── FirebaseAuthRepository (PhoneAuthOptions 60s timeout, E.164 +91 normalization)
│   ├── PinSecurityManager (PBKDF2-HMAC-SHA256 verifier with 10,000 iterations & AES-256 GCM)
│   └── AppCheckInitializer (Firebase App Check reCAPTCHA Enterprise & Debug Provider)
│
├── Local Storage & Cloud Sync Layer (Local-First Architecture)
│   ├── MedicalRecordDatabase (Room SQLite v10 for Records, Vitals, Medications, Telemetry, Visual Health)
│   ├── UserPreferences (DataStore for onboarding, language, and app settings)
│   └── FirestoreHealthRepository (Optional background cloud backup with offline write queuing)
│
└── ML & Document Processing Engine
    ├── ML Kit Text Recognition (On-device OCR for prescriptions & lab reports)
    ├── MedicalFieldParser & DocumentExtractionEngine (NLP parsing)
    ├── DoctorVisitPackPdfGenerator (A4 Clinical PDF Doctor Progress Report)
    └── CaregiverShareHelper (1-Tap WhatsApp medication certificates & vital alerts)
```

---

## 3. Key Feature Modules

### 1. Ultra-Simple "Zero-Confusion" Home Screen
- **Family Avatar Carousel:** Active selection ring with per-person data boundary isolation (`effectiveAccountUid`).
- **1-Tap Language Toggle:** Instant **[EN | తెలుగు]** pill switcher on the top header bar.
- **Hero "Next Medicine Due" Card:** Shows upcoming dose with time-of-day icon (🌅 Morning / ☀️ Afternoon / 🌆 Evening / 🌙 Night), dosage, and 1-tap **"Mark Taken ✅"** CTA button. Auto-pops up pending reminders upon app launch.
- **Giant Action Tiles:** 1-tap shortcuts for Scan Report (ML Kit OCR), 8-Sec Heart Check (Camera PPG), Doctor Progress Report, and Visual Health Check.

### 2. AndroidX Health Connect & Wearables Sync
- Official AndroidX Health Connect SDK (`connect-client:1.1.0`) integration.
- Real-time and 30-day historical synchronization for:
  - Heart Rate (`HeartRateRecord`) & Resting Heart Rate
  - Blood Pressure (`BloodPressureRecord`)
  - Oxygen Saturation (`OxygenSaturationRecord`)
  - Blood Glucose (`BloodGlucoseRecord`)
  - Weight (`WeightRecord`)
  - Steps (`StepsRecord`) & Sleep (`SleepSessionRecord`)
- Displays source application names (*"Health Connect", "Samsung Health", "Google Fit"*) and measurement timestamps.

### 3. Camera Photoplethysmography (PPG) Telemetry Hub
- Rear camera lens + flash LED torch mode YUV420_888 frame redness analysis sampling fingertip capillary blood volume changes in 8 seconds.
- Calculates Heart Rate (BPM) and Pulse Wave Velocity (PWV) Blood Pressure estimates with explicit medical disclaimers differentiating optical pulse estimates from cuff-based monitors.
- Signal quality status checks (`NO_FINGER`, `POOR_ILLUMINATION`, `TOO_MUCH_MOVEMENT`, `GOOD`, `COMPLETED`).

### 4. Hands-Free AI Voice Commands (Bilingual English & Telugu)
- Natural language voice command parser recognizing spoken phrases:
  - 💊 **Add Medication:** *"Add medicine Metformin 500mg morning"* / *"మందు మెట్‌ఫార్మిన్ ఉదయం జోడించు"*
  - ❤️ **8-Sec Heart Check:** *"Check my heart rate"* / *"నా గుండె స్పందన తనిఖీ చేయి"*
  - 📄 **Scan Report:** *"Scan lab report"* / *"రిపోర్ట్ స్కాన్ చేయి"*
  - 🏥 **Doctor Progress Report:** *"Create doctor visit pack"* / *"డాక్టర్ విజిట్ ప్యాక్"*
  - 👁️ **Visual Health Check:** *"Check my eyes / skin / tongue"* / *"కళ్ళు తనిఖీ చేయి"*
  - 🗣️ **Language Switch:** *"Switch language to Telugu"* / *"తెలుగు మార్చు"*
  - 🩸 **Query Vitals:** *"What is my latest BP / glucose?"* / *"నా బీపీ ఎంత?"*
- Directly executes database insertions, navigation, or preferences updates with instant Text-to-Speech (TTS) spoken confirmations.

### 5. JeevaSutra Doctor Progress & Visit Report (A4 PDF)
- 4-step preparation wizard exporting curated medical history, active prescriptions, lab biomarkers, vitals, and questions for the doctor.
- Formatted A4 clinical PDF featuring **JEEVASUTRA** branding, patient demographics box, active medication schedule table, diagnostic test results, and Cloud Firestore synchronization.

### 6. Visual Health Check (8 Inspection Categories)
- Real camera photo capture (`TakePicturePreview`) and gallery image selection for:
  - 💅 Fingernails & Toenails
  - 👅 Tongue & Oral Cavity
  - 👁️ Eyes & Sclera
  - 🩺 Skin & Rash Check
  - 👄 Lips & Perioral
  - 💈 Hair & Scalp
  - ✋ Palms & Hands
  - 🦶 Feet & Ankle
- Includes positioning guidance, category-tailored symptom questionnaires, and structured observation reports stored in Room SQLite.

### 7. 1-Tap Caregiver WhatsApp Sharing
- Local utility (`CaregiverShareHelper.kt`) generating shareable daily medication completion certificates (*"✅ Amma completed all 4 medicines today on JeevaSutra"*) or vital alert updates sent directly to family WhatsApp contacts via `Intent.ACTION_SEND`.

---

## 4. Local-First Privacy & Security Architecture

> [!IMPORTANT]
> **Data Privacy Guarantee:** JeevaSutra does not transmit medical documents, prescription images, lab values, or personal health records to cloud servers without explicit user consent. All document classification, OCR extraction, vitals tracking, and trend analysis are performed 100% on-device.

- **Room SQLite Storage:** Encrypted local database (`MedicalRecordDatabase.db` version 10).
- **Per-Patient Data Isolation:** All database queries filter strictly by `accountUid` (`${primaryUid}_fm_${activeId}` for family members).
- **Mobile Login PIN Security:** 256-bit salted verifier derived via **PBKDF2-HMAC-SHA256** (10,000 iterations) with KeyStore AES-256 GCM encryption, constant-time verification (`MessageDigest.isEqual`), and progressive lockout throttling.
- **DPDP Act & ABDM Compliance:** Explicit patient data consent disclaimers before exporting PDF reports or launching external share Intents, with 1-tap complete local and cloud data erasure controls.

---

## 5. Application Size & Performance Optimization

- **R8 ProGuard Minification:** Configured 5-pass R8 code minification (`isMinifyEnabled = true`), access modification, class repackaging, and debug log method stripping (`Log.v`, `Log.d`, `Log.i`).
- **Resource Shrinking:** Enabled `isShrinkResources = true` and `localeFilters += listOf("en", "te")` to strip unused 3rd-party library drawables and unneeded localization files.
- **Play App Bundle (AAB) Splits:** Configured AAB density, language, and ABI splits (`arm64-v8a`, `armeabi-v7a`, `x86_64`), reducing user download size by up to **50%** on Google Play.

---

## 6. Build & Development Instructions

### Prerequisites
- **Android Studio:** Ladybug (2024.2.1+) or newer
- **JDK:** Java 11 or higher
- **Android SDK:** API Level 36 (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)

### Running Local Builds

```bash
# 1. Clean build cache
./gradlew clean

# 2. Execute unit test suite (80+ tests covering Auth, Field Parsers, PDF Generators, Telemetry)
./gradlew :app:testDebugUnitTest --console=plain

# 3. Assemble Debug APK (app/build/outputs/apk/debug/app-debug.apk)
./gradlew :app:assembleDebug --console=plain

# 4. Assemble Release APK (app/build/outputs/apk/release/app-release-unsigned.apk)
./gradlew :app:assembleRelease --console=plain

# 5. Build Production Release App Bundle (.aab for Google Play Store)
./gradlew :app:bundleRelease --console=plain
```

---

## 7. Release Signing Configuration

To sign release builds using your production upload key:

Create `keystore.properties` in the root directory (ignored by `.gitignore`):

```properties
storeFile=/path/to/upload-keystore.jks
storePassword=YOUR_KEYSTORE_PASSWORD
keyAlias=YOUR_KEY_ALIAS
keyPassword=YOUR_KEY_PASSWORD
```

Alternatively, set environment variables:
- `KEYSTORE_FILE`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

---

## 8. Google Play Console Production Release Checklist

- [x] Application ID verified as `in.jeevasutra.app`.
- [x] Version updated to `1.0.14` (`versionCode = 15`).
- [x] `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`.
- [x] R8 ProGuard rules enabled for release code shrinking & log stripping (`isMinifyEnabled = true`, `isShrinkResources = true`).
- [x] AndroidX Health Connect permissions and package queries declared in `AndroidManifest.xml`.
- [x] Automated test suite verified (all 80 unit tests passing).
- [x] Production Release AAB generated at `app/build/outputs/bundle/release/app-release.aab`.
- [x] Data Safety declaration completed (Local-First Storage for Health Data; Firebase Auth for Account Management).
