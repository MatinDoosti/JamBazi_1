package com.example.core.resources

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.core.gameapi.PluginVerificationErrorCode
import com.example.core.gameapi.PluginVerificationResult
import com.example.core.gameapi.PluginVerifier
import com.example.core.gameapi.TestOnlySampleGamePlugin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidDrawableResourceValidatorTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun isValidDrawable_acceptsExistingDrawableAndRejectsInvalidOrNonDrawableIds() {
        val validator = AndroidDrawableResourceValidator(context)

        assertTrue(validator.isValidDrawable(R.drawable.img_hub_hero))
        assertFalse(validator.isValidDrawable(0))
        assertFalse(validator.isValidDrawable(0x7f089999))
        assertFalse(validator.isValidDrawable(R.string.app_name))
    }

    @Test
    fun pluginVerifierWithAndroidValidator_acceptsValidDrawableAndRejectsBogusNonZeroResId() {
        val verifier = PluginVerifier(
            drawableResourceValidator = AndroidDrawableResourceValidator(context)
        )

        val validPlugin = TestOnlySampleGamePlugin(cardImageRes = R.drawable.img_hub_hero)
        val invalidDrawablePlugin = TestOnlySampleGamePlugin(cardImageRes = 0x7f089999)
        val wrongTypePlugin = TestOnlySampleGamePlugin(cardImageRes = R.string.app_name)

        assertEquals(PluginVerificationResult.Valid, verifier.verify(validPlugin))

        val invalidResult = verifier.verify(invalidDrawablePlugin) as PluginVerificationResult.Invalid
        assertTrue(invalidResult.errors.any { it.code == PluginVerificationErrorCode.INVALID_CARD_IMAGE_RESOURCE })

        val wrongTypeResult = verifier.verify(wrongTypePlugin) as PluginVerificationResult.Invalid
        assertTrue(wrongTypeResult.errors.any { it.code == PluginVerificationErrorCode.INVALID_CARD_IMAGE_RESOURCE })
    }
}
