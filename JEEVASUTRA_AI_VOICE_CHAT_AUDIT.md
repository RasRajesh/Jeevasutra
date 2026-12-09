# JeevaSutra – AI Voice Chat Technical Audit
**Document Version:** 1.0.0  
**Date:** March 2025  

---

## 1. FEATURE OVERVIEW & ARCHITECTURAL AUDIT

**JeevaSutra** includes a bilingual (Telugu/English) AI Voice Assistant overlay (`AiVoiceChatSheet.kt`, `AiVoiceController.kt`, `AiTextToSpeechEngine.kt`, `AiAssistantViewModel.kt`).

---

## 2. COMPONENT AUDIT

### 2.1 UI & Visual Feedback (`AiVoiceChatSheet.kt`)
- **Reactive Voice Orb:** Canvas-based radial pulse animation driven by audio amplitude state (`VoiceReactiveOrb`).
- **Live Waveform:** Real-time amplitude history visualizer (`LiveVoiceWaveformCanvas`).
- **Scope & Language Selector:** Pill selectors for switching report scope and toggling between English ("EN") and Telugu ("తెలుగు").
- **Voice States:** `IDLE`, `LISTENING`, `RECORDING_AUDIO`, `THINKING`, `SPEAKING`, `ERROR`.

### 2.2 Speech Recognition & Synthesis Engine
- **Speech-to-Text (STT):** Android `SpeechRecognizer` managed via `AiVoiceController.kt`.
- **Text-to-Speech (TTS):** `AiTextToSpeechEngine.kt` wrapping Android `TextToSpeech` engine.
- **Language Handling:** Configures locale to `te_IN` for Telugu and `en_IN` for English.

### 2.3 Generative AI Engine (`AiAssistantViewModel.kt`)
- Powered by Firebase AI SDK using `gemini-1.5-flash`.
- Formats lab report summaries via `LabSummaryDataBuilder.kt`.

---

## 3. PRIVACY & SAFETY RULES

1. **Microphone Lifecycle:** Audio recording starts only when explicitly initiated by the user. Dismissing the dialog calls `stopListening()` immediately to prevent background recording.
2. **Action Confirmation:** Voice-driven actions that alter health records (e.g., adding medications, deleting records) require explicit user confirmation.
3. **Medical Safety:** AI responses include non-diagnostic disclaimers and recommend professional clinical consultation for urgent medical matters.
