package com.example.core.resources

import android.content.Context
import android.content.res.Resources
import android.util.TypedValue
import androidx.annotation.DrawableRes
import com.example.core.gameapi.DrawableResourceValidator
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap

/**
 * پیاده‌سازی اندرویدی [DrawableResourceValidator] که وجود واقعی و قابل بارگذاری بودن
 * منبع drawable را بدون decode کامل تصویر روی Main Thread بررسی و به ازای هر [Resources] کش می‌کند.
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
        val cache = cacheFor(resources)
        cache[resId]?.let { return it }
        val isValid = try {
            if (resources.getResourceTypeName(resId) != "drawable") {
                false
            } else {
                val value = TypedValue()
                resources.getValue(resId, value, true)
                when (value.type) {
                    TypedValue.TYPE_NULL -> false
                    TypedValue.TYPE_STRING -> !value.string.isNullOrEmpty()
                    else -> true
                }
            }
        } catch (_: Resources.NotFoundException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
        cache[resId] = isValid
        return isValid
    }

    companion object {
        private val cacheByResources = WeakHashMap<Resources, ConcurrentHashMap<Int, Boolean>>()

        private fun cacheFor(resources: Resources): ConcurrentHashMap<Int, Boolean> =
            synchronized(cacheByResources) {
                cacheByResources.getOrPut(resources) { ConcurrentHashMap() }
            }
    }
}
