# JeevaSutra – Medication Reminder Icon-First Design Audit
**Document Version:** 1.0.0  
**Date:** March 2025  

---

## 1. ICON-FIRST DESIGN REQUIREMENT

Medication reminders must be visually identifiable primarily through clear, recognizable time-of-day and status icons, while preserving all underlying prescription instructions and AlarmManager background schedules.

---

## 2. TIME-OF-DAY ICON MAPPING

| Time Slot | Primary Visual Icon | Accent Color | Visual Representation |
| :--- | :--- | :--- | :--- |
| **Morning (08:30)** | `Icons.Default.WbSunny` / Sunrise | `#D97706` (Amber/Golden) | Rising Sun over Horizon |
| **Afternoon (13:30)** | `Icons.Default.LightMode` / Sun | `#F59E0B` (Bright Sun) | Overhead Sun |
| **Evening (19:00)** | `Icons.Default.WbTwilight` / Sunset | `#EA580C` (Sunset Orange) | Setting Sun |
| **Night (21:30)** | `Icons.Default.Bedtime` / Moon | `#4F46E5` (Indigo/Night) | Crescent Moon & Stars |
| **Medicine Status** | `Icons.Default.Medication` / Pill | `#14B8A6` (Emerald Teal) | Tablet / Pill |
| **Taken Status** | `Icons.Default.CheckCircle` | `#16A34A` (Green) | Green Checked Circle |

---

## 3. ACCESSIBILITY GUARANTEE
Each icon-first card retains full text details in TalkBack content descriptions (`"Morning medicine: Metformin 500mg at 8:30 AM. Status: Taken"`) to satisfy accessibility standards.
