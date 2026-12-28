package com.example.core.resources

import android.content.Context
import android.content.res.Resources
import android.util.TypedValue
import androidx.annotation.DrawableRes
import com.example.core.gameapi.DrawableResourceValidator

/**
 * پیاده‌سازی اندرویدی [DrawableResourceValidator] که وجود واقعی و قابل بارگذاری بودن
 * منبع drawable را بدون decode کامل تصویر روی Main Thread بررسی می‌کند.
 */
class AndroidDrawableResourceValidator(
    private val resources: Resources,
    @Suppress("unused")
    private val theme: Resources.Theme? = null
) : DrawableResourceValidator {

    constructor(context: Context) : this(
        resources = context.resources,
        theme = context.theme
    )

    override fun isValidDrawable(@DrawableRes resId: Int): Boolean {
        if (resId == 0) return false
        return try {
            if (resources.getResourceTypeName(resId) != "drawable") {
                return false
            }
            val value = TypedValue()
            resources.getValue(resId, value, true)
            when (value.type) {
                TypedValue.TYPE_NULL -> false
                TypedValue.TYPE_STRING -> !value.string.isNullOrEmpty()
                else -> true
            }
        } catch (_: Resources.NotFoundException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }
}
