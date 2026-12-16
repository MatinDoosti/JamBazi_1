package com.example.data.local.database

import androidx.room.migration.Migration

/**
 * رجیستری مرکزی مهاجرت‌های صریح پایگاه‌داده «جمع‌بازی».
 *
 * اصول غیرقابل‌نقض:
 * - استفاده از `fallbackToDestructiveMigration()` به‌طور کامل ممنوع است.
 * - برای هر افزایش نسخه طرح (از نسخه ۲ به بعد)، باید یک آبجکت `Migration` صریح،
 *   فایل طرح صادرشده در `app/schemas/` و آزمون مهاجرت کامل به این مجموعه افزوده شود.
 * - در نسخه ۱ (طرح اولیه فاز ۲)، هیچ مهاجرت جعلی تولیدی وجود ندارد.
 */
object JamBaziDatabaseMigrations {
    const val CURRENT_SCHEMA_VERSION: Int = 1

    val ALL: Array<Migration> = emptyArray()
}
