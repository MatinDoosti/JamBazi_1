package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.AppRoot
import com.example.core.gameapi.DefaultGameRegistry
import com.example.domain.model.SavedTableSummaryBuilder
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiConstants
import com.example.game.khafashi.KhafashiDifficulty
import com.example.game.khafashi.KhafashiScoringMode
import com.example.game.pantomime.PantomimeConstants
import com.example.game.pantomime.PantomimeRulesConfig
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNareRulesConfig
import com.example.game.trivia.TriviaConstants
import com.example.game.trivia.TriviaRulesConfig
import com.example.game.yogi.YogiConfig
import com.example.game.yogi.YogiConstants
import com.example.game.yogi.YogiMode
import com.example.ui.home.HomeViewModel
import com.example.ui.khafashi.KhafashiSettingsSheet
import com.example.ui.sheryadetnare.SoloSherYadetNareSetupDialog
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JamBaziTheme
import com.example.ui.trivia.SoloTriviaSetupDialog
import com.example.ui.yogi.YogiSettingsSheet
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * تست‌های رگرسیون فاز ۱۱۳ (Wave 3C Finale — تکمیل ۲۴/۲۴ بازی):
 * - اعتبارسنجی ابعاد و کانال آلفای تمام ۱۱ دارایی WebP جدید
 * - نام جدید «ابزار دورهمی» و زیرنویس ارتقایافته در صفحه خانه
 * - خلاصه‌ساز چیپ‌های فارسی میز ذخیره‌شده برای ۵ بازی پایانی
 * - چیدمان‌های محبوب تک‌لمسی و تطبیق‌پذیری دو نمای ۳۲۰×۴۷۰ و ۸۴۴×۳۹۰
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase113Wave3CFinaleTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun readWebpHeader(file: File): Triple<Int, Int, Boolean> {
        val bytes = file.readBytes()
        assertTrue("${file.name} must be RIFF/WEBP", bytes.size >= 30)
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val webp = String(bytes, 8, 4, Charsets.US_ASCII)
        assertEquals("RIFF", riff)
        assertEquals("WEBP", webp)
        val chunk = String(bytes, 12, 4, Charsets.US_ASCII)
        return when (chunk) {
            "VP8X" -> {
                val flags = bytes[20].toInt() and 0xFF
                val hasAlpha = (flags and 0x10) != 0
                val w = 1 + (bytes[24].toInt() and 0xFF) +
                    ((bytes[25].toInt() and 0xFF) shl 8) +
                    ((bytes[26].toInt() and 0xFF) shl 16)
                val h = 1 + (bytes[27].toInt() and 0xFF) +
                    ((bytes[28].toInt() and 0xFF) shl 8) +
                    ((bytes[29].toInt() and 0xFF) shl 16)
                Triple(w, h, hasAlpha)
            }
            "VP8 " -> {
                val w = ((bytes[26].toInt() and 0xFF) or ((bytes[27].toInt() and 0xFF) shl 8)) and 0x3FFF
                val h = ((bytes[28].toInt() and 0xFF) or ((bytes[29].toInt() and 0xFF) shl 8)) and 0x3FFF
                Triple(w, h, false)
            }
            else -> throw AssertionError("Unexpected WebP chunk $chunk in ${file.name}")
        }
    }

    @Test
    fun phase113WebpAssets_existWithExpectedDimensionsAndTrueAlphaOnSprites() {
        val dir = File("src/main/res/drawable-nodpi").takeIf { it.isDirectory }
            ?: File("app/src/main/res/drawable-nodpi")
        assertTrue("drawable-nodpi dir must exist: ${dir.absolutePath}", dir.isDirectory)

        val backdrops = listOf(
            "bg_quiz_stage_studio.webp",
            "bg_poetry_persian_salon.webp",
            "bg_party_circle_table.webp"
        )
        backdrops.forEach { name ->
            val f = File(dir, name)
            assertTrue("Missing backdrop: $name", f.isFile && f.length() > 1000L)
            val (w, h, _) = readWebpHeader(f)
            assertTrue("Backdrop $name too wide: $w", w in 1..960)
            assertTrue("Backdrop $name too tall: $h", h in 1..540)
        }

        val sprites = listOf(
            "ic_trivia_spotlight_trophy.webp",
            "ic_trivia_lifeline_orb.webp",
            "ic_poetry_divan_feather.webp",
            "ic_song_vinyl_note.webp",
            "ic_pantomime_stage_mask.webp",
            "ic_pantomime_clap_burst.webp",
            "ic_khafashi_bat_crest.webp",
            "ic_yogi_balance_lotus.webp"
        )
        sprites.forEach { name ->
            val f = File(dir, name)
            assertTrue("Missing sprite: $name", f.isFile && f.length() > 500L)
            val (w, h, hasAlpha) = readWebpHeader(f)
            assertEquals("Sprite $name width", 144, w)
            assertEquals("Sprite $name height", 144, h)
            assertTrue("Sprite $name must have VP8X alpha", hasAlpha)
        }
    }

    @Test
    fun savedTableSummaryBuilder_emitsConcisePersianChipsForAllWave3CGames() {
        val triviaChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = TriviaConstants.GAME_ID,
            rawEntries = TriviaRulesConfig().toRawConfigMap()
        )
        assertTrue(triviaChips.size in 3..4)
        assertTrue(triviaChips.any { it.contains("سؤال") })

        val sherChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = SherYadetNareConstants.GAME_ID,
            rawEntries = SherYadetNareRulesConfig().toRawConfigMap()
        )
        assertEquals(4, sherChips.size)
        assertTrue(sherChips.any { it.contains("راهنما") })

        val pantoChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = PantomimeConstants.GAME_ID,
            rawEntries = PantomimeRulesConfig().toRawConfigMap()
        )
        assertEquals(4, pantoChips.size)
        assertTrue(pantoChips.any { it.contains("تیم") })

        val khafashiChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = KhafashiConstants.GAME_ID,
            rawEntries = KhafashiConfig().toRawConfigMap()
        )
        assertEquals(4, khafashiChips.size)
        assertTrue(khafashiChips.any { it.contains("خطا") })

        val yogiChips = SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = YogiConstants.GAME_ID,
            rawEntries = YogiConfig().toRawConfigMap()
        )
        assertEquals(4, yogiChips.size)
        assertTrue(yogiChips.any { it.contains("جان") })
    }

    @Test
    fun homeScreen_displaysPartyToolsRenamedLabelAndUpgradedSubtitle() {
        val registry = DefaultGameRegistry.create()
        val viewModel = HomeViewModel(registry)

        composeRule.setContent {
            AppRoot(gameRegistry = registry, homeViewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_party_organizer_button")
            .assertIsDisplayed()
            .assertTextContains("ابزار دورهمی", substring = true)
            .assertTextContains("پیشنهاد بازی، قرعه‌کشی و تیم‌بندی", substring = true)

        val partyBounds = composeRule.onNodeWithTag("home_party_organizer_button").getUnclippedBoundsInRoot()
        val cupBounds = composeRule.onNodeWithTag("home_tournament_tile").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected Party Tools card to have zero overlap with Party Cup card",
            partyBounds.right <= cupBounds.left + 1.dp || cupBounds.right <= partyBounds.left + 1.dp
        )
    }

    @Test
    fun khafashiSettingsSheet_appliesOneTapPresetInCompactLightViewport() {
        var savedKhafashi: KhafashiConfig? = null

        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.LIGHT) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(modifier = Modifier.size(320.dp, 470.dp)) {
                        KhafashiSettingsSheet(
                            initialConfig = KhafashiConfig(),
                            playerCountForValidation = 4,
                            onSave = { savedKhafashi = it },
                            onDismiss = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("khafashi_presets_row").assertIsDisplayed()
        composeRule.onNodeWithTag("kh_preset_hardcore").performClick()
        composeRule.onNodeWithTag("khafashi_settings_list")
            .performScrollToNode(hasTestTag("khafashi_settings_save_button"))
        composeRule.onNodeWithTag("khafashi_settings_save_button").performClick()
        composeRule.waitForIdle()
        assertEquals(KhafashiDifficulty.MARD_AFKAN, savedKhafashi?.difficulty)
        assertEquals(KhafashiScoringMode.COMPETITIVE, savedKhafashi?.scoringMode)
    }

    @Test
    fun yogiSettingsSheet_appliesOneTapPresetInLandscapeDarkViewport() {
        var savedYogi: YogiConfig? = null

        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.DARK) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(modifier = Modifier.size(844.dp, 390.dp)) {
                        YogiSettingsSheet(
                            initialConfig = YogiConfig(),
                            playerCountForValidation = 4,
                            onSave = { savedYogi = it },
                            onDismiss = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("yogi_presets_row").assertIsDisplayed()
        composeRule.onNodeWithTag("yg_preset_speed").performClick()
        composeRule.onNodeWithTag("yogi_settings_list")
            .performScrollToNode(hasTestTag("yogi_settings_save_button"))
        composeRule.onNodeWithTag("yogi_settings_save_button").performClick()
        composeRule.waitForIdle()
        assertEquals(YogiMode.GURU_DOUBLE, savedYogi?.mode)
        assertEquals(1, savedYogi?.livesPerPlayer)
    }

    @Test
    fun soloTriviaSetupDialog_rendersLightModeAndOneTapPresets() {
        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.LIGHT) {
                MaterialTheme {
                    SoloTriviaSetupDialog(
                        onStartSoloMatch = { _, _, _ -> },
                        onDismiss = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("solo_trivia_presets_row").assertIsDisplayed()
        composeRule.onNodeWithTag("solo_trivia_preset_blitz").assertIsDisplayed().performClick()
    }

    @Test
    fun soloSherYadetNareSetupDialog_rendersLightModeAndOneTapPresets() {
        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.LIGHT) {
                MaterialTheme {
                    SoloSherYadetNareSetupDialog(
                        onStartSoloMatch = { _, _, _ -> },
                        onDismiss = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("solo_sher_presets_row").assertIsDisplayed()
        composeRule.onNodeWithTag("solo_sher_preset_quick").assertIsDisplayed().performClick()
    }
}
