# JeevaSutra – Biometric Health Telemetry Technical Audit
**Document Version:** 1.0.0  
**Date:** March 2025  

---

## 1. FEATURE OVERVIEW & ARCHITECTURAL AUDIT

**JeevaSutra** provides a transparent, multi-source **Biometric Health Telemetry Hub** (`FingerprintVitalsScannerDialog.kt`, `CameraHeartRateScanner.kt`, `ExternalDeviceIntegrationDialog.kt`).

---

## 2. COMPONENT AUDIT

### 2.1 Camera Optical PPG Pulse Scanner (`CameraHeartRateScanner.kt`)
- **Mechanism:** Direct camera YUV420_888 frame sampling with LED torch enabled.
- **Sampling Strategy:** Measures red-channel average intensity (`extractAvgRedGreenFast`) across raw YUV byte planes without Bitmap/JPEG allocation overhead.
- **Pulse Calculation:** Moving-average smoothing filter + peak detection with minimum peak interval checking (350 ms).
- **Redness / Coverage Validation:** Validates that `redAvg > 85.0` and `redAvg / greenAvg > 1.35` to ensure fingertip is genuinely covering rear camera lens & flash.
- **Signal States:**
  - `NO_FINGER`: "Cover rear camera lens & LED flash with fingertip"
  - `POOR_ILLUMINATION`: "Keep flash LED on and finger pressed gently on camera"
  - `TOO_MUCH_MOVEMENT`: "Hold finger steady on camera lens"
  - `GOOD`: "Valid pulse signal detected - measuring..."
  - `COMPLETED`: "Pulse measurement complete"

### 2.2 External Device Hub (`ExternalDeviceIntegrationDialog.kt`)
- Supports manual record entry & pairing UI for Omron Blood Pressure Monitors, Contec Pulse Oximeters, and standard BLE health devices.

### 2.3 Medical Credibility Disclaimer (`FingerprintVitalsScannerDialog.kt`)
- Includes explicit notification:
  > *"Touchscreen glass cannot measure blood pressure or oxygen levels natively. To ensure medical accuracy, JeevaSutra supports camera PPG pulse scanning and medical-grade external devices."*

---

## 3. PROVENANCE & DATA INTEGRITY CLASSIFICATION

All measurements captured through the Vitals Hub are tagged with explicit provenance:
1. `USER_ENTERED`: Manually entered by user.
2. `DEVICE_MEASURED`: Recorded via BLE / external medical device.
3. `EXPERIMENTAL_ESTIMATE`: Derived from optical camera PPG scanner.

Experimental estimates are explicitly flagged in the UI and are **never** included as verified clinical readings in Doctor Visit Pack exports.
