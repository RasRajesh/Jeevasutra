# JeevaSutra – Current Application State Audit
**Document Version:** 2.0.0  
**Date:** March 2025  

---

## 1. EXECUTIVE SUMMARY & AUDIT FINDINGS

This audit details the current state of **JeevaSutra** following the initial implementation of Doctor Visit Pack and family data isolation, focusing on the newly identified Gemini AI Model retirement issue and senior-friendly usability enhancements.

### Active Tech Stack & Configurations
- **Application ID:** `in.jeevasutra.app`
- **AGP Version:** `9.4.1` (`gradle/libs.versions.toml`)
- **Android SDK:** `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`
- **Firebase AI SDK:** `com.google.firebase:firebase-ai` (Firebase BoM `34.17.0`)
- **Generative AI Model Reference:** Currently set to `gemini-1.5-flash` in `AiAssistantViewModel.kt` (RETIRED on September 24, 2025).

---

## 2. KEY ISSUES IDENTIFIED

1. **AI Voice Chat Discontinued Model Error:**
   - Error string: `"Gemini 1.5 models are retired as of September 24, 2025. Update to a newer model version. [Learn more.](https://firebase.google.com/docs/ai-logic/faq-and-troubleshooting#discontinued-models)"`
   - Cause: Hardcoded `GEMINI_MODEL_NAME = "gemini-1.5-flash"` in `AiAssistantViewModel.kt` line 53.
   - Impact: Voice assistant attempts fail upon model initialization; raw exception Markdown text is displayed directly on the screen.

2. **Error Message Formatting & User Experience:**
   - Raw technical exceptions and URLs are rendered inside the Compose UI.
   - Target audience (users aged 45–70) requires sanitized, friendly messaging (*"AI Assistant is temporarily unavailable. Please try again."*) with clear Retry buttons.

3. **Medication Reminder Visual Hierarchy:**
   - Reminder schedules rely heavily on text labels.
   - Senior-friendly design requires icon-first visual representations (Sunrise for Morning, Sun for Afternoon, Sunset for Evening, Moon for Night).

4. **Typography & Touch Target Sizing:**
   - Interactive buttons and text labels require size scaling (26–30sp for main titles, 18–20sp for cards, 48–60dp touch targets).
