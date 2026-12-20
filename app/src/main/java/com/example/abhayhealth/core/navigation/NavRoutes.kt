package com.example.abhayhealth.core.navigation

/**
 * Route definitions for JeevaSutra navigation.
 */
object NavRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val WELCOME = "welcome"
    const val ENTER_PHONE = "enter_phone"
    const val VERIFY_OTP = "verify_otp"
    const val PROFILE_SETUP = "profile_setup"
    const val PROFILE_EDIT = "profile_edit"
    const val PIN_SETUP = "pin_setup"
    const val PIN_LOGIN = "pin_login"
    const val CHANGE_PIN = "change_pin"
    const val EXTRACTION_REVIEW = "extraction_review/{recordId}"
    const val DOCTOR_VISIT_PACK = "doctor_visit_pack"
    const val VISUAL_HEALTH = "visual_health"
    const val CONNECTED_HEALTH = "connected_health"
    const val MAIN = "main"

    fun extractionReview(recordId: Long) = "extraction_review/$recordId"

    // Bottom Navigation destinations inside Main Shell
    object MainTab {
        const val HOME = "home_tab"
        const val AI_ASSISTANT = "ai_assistant_tab"
        const val RECORDS = "records_tab"
        const val TRENDS = "trends_tab"
        const val MEDICINES = "medicines_tab"
        const val ME = "me_tab"
    }
}
