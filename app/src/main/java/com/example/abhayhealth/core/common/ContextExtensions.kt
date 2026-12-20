package com.example.abhayhealth.core.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/**
 * Traverses the Context wrapper hierarchy to find the enclosing Activity.
 * Null-safe receiver handles ContextWrappers with null baseContext without NPE.
 */
tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
