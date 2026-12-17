package com.getmobilestack.kmp.pintar.designsystem

import android.os.Build

actual val systemConfirmsCopy: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
