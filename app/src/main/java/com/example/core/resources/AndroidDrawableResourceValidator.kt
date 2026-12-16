package com.example.core.resources

import android.content.Context
import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.core.content.res.ResourcesCompat
import com.example.core.gameapi.DrawableResourceValidator

/**
 * پیاده‌سازی اندرویدی [DrawableResourceValidator] که وجود واقعی و قابل بارگذاری بودن
 * منبع drawable را بدون کرش کردن برنامه بررسی می‌کند.
 */
class AndroidDrawableResourceValidator(
    private val resources: Resources,
    private val theme: Resources.Theme? = null
) : DrawableResourceValidator {

    constructor(context: Context) : this(
        resources = context.resources,
        theme = context.theme
    )

    override fun isValidDrawable(@DrawableRes resId: Int): Boolean {
        if (resId == 0) return false
        return try {
            val typeName = resources.getResourceTypeName(resId)
            if (typeName != "drawable") {
                false
            } else {
                ResourcesCompat.getDrawable(resources, resId, theme) != null
            }
        } catch (_: Resources.NotFoundException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }
}
