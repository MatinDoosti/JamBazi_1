package com.example.core.gameapi

import androidx.annotation.DrawableRes

/**
 * رابط مستقل از رابط کاربری برای اعتبارسنجی وجود واقعی منبع تصویر کارت بازی در لایه اندروید.
 * [PluginVerifier] در لایه خالص Kotlin می‌تواند بدون این رابط یا همراه با پیاده‌سازی اندرویدی آن اجرا شود.
 */
fun interface DrawableResourceValidator {
    fun isValidDrawable(@DrawableRes resId: Int): Boolean
}
