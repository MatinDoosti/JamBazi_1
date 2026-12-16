package com.example.ui

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.ui.theme.VazirmatnFontFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeAndBackupPolicyRobolectricTest {

    @Test
    fun vazirmatnFontFamily_registersOnlyGenuineSingleRegularWeightFile() {
        val fontListFamily = VazirmatnFontFamily as FontListFontFamily
        assertEquals(
            "Only the genuine bundled weight-400 TTF should be registered",
            1,
            fontListFamily.fonts.size
        )
        assertEquals(FontWeight.Normal, fontListFamily.fonts.single().weight)
    }

    @Test
    fun manifest_disablesAutoBackupByDefault() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val allowBackupFlag = context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP
        assertEquals(0, allowBackupFlag)
    }

    @Test
    fun backupRulesXml_excludesAllSensitiveDomainsForLegacyApiLevels() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val excludedDomains = mutableSetOf<String>()

        context.resources.getXml(R.xml.backup_rules).use { parser ->
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "exclude") {
                    parser.getAttributeValue(null, "domain")?.let { excludedDomains += it }
                }
                event = parser.next()
            }
        }

        assertEquals(
            setOf("root", "file", "database", "sharedpref", "external"),
            excludedDomains
        )
    }

    @Test
    fun dataExtractionRulesXml_excludesAllSensitiveDomainsFromCloudBackupAndDeviceTransfer() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cloudBackupExcludes = mutableSetOf<String>()
        val deviceTransferExcludes = mutableSetOf<String>()
        var currentSection: String? = null

        context.resources.getXml(R.xml.data_extraction_rules).use { parser ->
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> when (parser.name) {
                        "cloud-backup", "device-transfer" -> currentSection = parser.name
                        "exclude" -> {
                            val domain = parser.getAttributeValue(null, "domain")
                            if (domain != null) {
                                when (currentSection) {
                                    "cloud-backup" -> cloudBackupExcludes += domain
                                    "device-transfer" -> deviceTransferExcludes += domain
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "cloud-backup" || parser.name == "device-transfer") {
                            currentSection = null
                        }
                    }
                }
                event = parser.next()
            }
        }

        val expected = setOf("root", "file", "database", "sharedpref", "external")
        assertEquals(expected, cloudBackupExcludes)
        assertEquals(expected, deviceTransferExcludes)
        assertTrue(cloudBackupExcludes.contains("database"))
        assertTrue(deviceTransferExcludes.contains("database"))
    }
}
