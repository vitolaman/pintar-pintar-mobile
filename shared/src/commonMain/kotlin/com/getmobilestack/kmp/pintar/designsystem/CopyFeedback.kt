package com.getmobilestack.kmp.pintar.designsystem

/**
 * Whether the system itself confirms a copy to the clipboard. Android 13 and later show a clipboard preview, and
 * Android's guidance is to drop in-app copy messages there so people are not told twice ("Provide feedback to users
 * when copying", https://developer.android.com/develop/ui/views/touch-and-input/copy-paste).
 */
expect val systemConfirmsCopy: Boolean
