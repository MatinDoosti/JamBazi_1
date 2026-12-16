package com.example.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

const val APP_PREFERENCES_STORE_NAME: String = "jambazi_app_preferences"

/**
 * نمونه یکتای (singleton) DataStore برای فایل `jambazi_app_preferences` در سطح فرایند برنامه.
 */
val Context.jamBaziPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = APP_PREFERENCES_STORE_NAME
)
