# JeevaSutra – AI Voice Chat Error Analysis & Upgrade Strategy
**Document Version:** 1.0.0  
**Date:** March 2025  

---

## 1. ROOT CAUSE ANALYSIS

### Error Symptoms
As shown in the application screenshot, opening the AI Voice Chat screen displays:
> *"Gemini 1.5 models are retired as of September 24, 2025. Update to a newer model version. [Learn more.](https://firebase.google.com/docs/ai-logic/faq-and-troubleshooting#discontinued-models)"*

### Code Location
In `AiAssistantViewModel.kt` line 53:
```kotlin
private const val GEMINI_MODEL_NAME = "gemini-1.5-flash"
```
And line 223:
```kotlin
Firebase.ai.generativeModel(GEMINI_MODEL_NAME)
```

### Cause
Google retired the `gemini-1.5-flash` model endpoint on September 24, 2025 in favor of `gemini-2.5-flash` (and `gemini-2.0-flash`). Additionally, when `Firebase.ai.generativeModel()` throws a model deprecation/retirement exception, `AiAssistantViewModel` captures `e.localizedMessage` and sets `_voiceChatState = VoiceChatState.ERROR`, which displays raw technical Markdown in the UI.

---

## 2. UPGRADE & SANITIZATION PLAN

### 2.1 Model Upgrade
Update `GEMINI_MODEL_NAME` to `gemini-2.5-flash`:
```kotlin
private const val GEMINI_MODEL_NAME = "gemini-2.5-flash"
private const val GEMINI_FALLBACK_MODEL_NAME = "gemini-2.0-flash"
```

### 2.2 Exception Sanitizer Function
Create a dedicated error sanitizer `sanitizeAiError(e: Throwable): String` in `AiAssistantViewModel.kt`:
- Map model deprecation, network offline, API timeout, and quota exceptions to clean, localized user messages.
- Hide raw stack traces, URLs, and model identifiers from the UI.
- Log full technical details to Logcat for developer diagnostics.

### 2.3 Friendly Error UI State
Provide explicit UI controls in `AiVoiceChatSheet.kt`:
- Friendly error card: *"AI Assistant is temporarily unavailable. Please try again."*
- **"Retry Connection"** button calling `viewModel.retryVoiceChat()`.
- **"Switch to Text Input"** fallback option.
