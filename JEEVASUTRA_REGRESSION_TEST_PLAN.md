# JeevaSutra – Regression Test Plan
**Document Version:** 1.0.0  
**Date:** March 2025  

---

## 1. SCOPE OF REGRESSION TESTING

To guarantee that zero existing working functionality is broken while fixing the Gemini model error and updating UI components:

1. **Authentication & PIN Security:** Verify Firebase Phone OTP and 6-digit Mobile PIN login.
2. **Family Member Isolation:** Verify `effectiveAccountUid` isolation across DAOs.
3. **Medical Document OCR & Parser:** Verify ML Kit text extraction and review screen.
4. **Doctor Visit Pack PDF Generator:** Verify A4 PDF creation and patient consent.
5. **AI Voice Chat Model Upgrade:** Verify `gemini-2.5-flash` responses and error sanitization.
6. **Medication Reminders:** Verify AlarmManager scheduling and icon-first cards.
7. **Automated Unit Tests:** Execute `./gradlew :app:testDebugUnitTest`.
