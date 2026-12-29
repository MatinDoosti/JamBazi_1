package com.example.session

import com.example.game.bluff.BluffConstants
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chess.ChessConstants
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.football.FootballConstants
import com.example.game.hokm.HokmConstants
import com.example.game.kahroba.KahrobaConstants
import com.example.game.mafia.MafiaConstants
import com.example.game.mensch.MenschConstants
import com.example.game.spy.SpyConstants
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.trivia.TriviaConstants
import com.example.game.uno.UnoConstants
import com.example.governance.PlayerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchAwardResolverTest {

    @Test
    fun championAwardFor_mapsAllFlagshipCategoriesToPlayfulPersianTitles() {
        assertEquals("امپراتور املاک", MatchAwardResolver.championAwardFor(TajerShahrConstants.GAME_ID).first)
        assertEquals("حاکم بلامنازع", MatchAwardResolver.championAwardFor(HokmConstants.GAME_ID).first)
        assertEquals("سلاطین سور", MatchAwardResolver.championAwardFor(ChaharBargConstants.GAME_ID).first)
        assertEquals("تک‌تیرانداز تخته", MatchAwardResolver.championAwardFor(MenschConstants.GAME_ID).first)
        assertEquals("مغز متفکر", MatchAwardResolver.championAwardFor(ChessConstants.GAME_ID).first)
        assertEquals("مغز متفکر", MatchAwardResolver.championAwardFor(KahrobaConstants.GAME_ID).first)
        assertEquals("بلوف‌زن بزرگ", MatchAwardResolver.championAwardFor(BluffConstants.GAME_ID).first)
        assertEquals("بلوف‌زن بزرگ", MatchAwardResolver.championAwardFor(MafiaConstants.GAME_ID).first)
        assertEquals("بلوف‌زن بزرگ", MatchAwardResolver.championAwardFor(SpyConstants.GAME_ID).first)
        assertEquals("برق‌آسا", MatchAwardResolver.championAwardFor(TriviaConstants.GAME_ID).first)
        assertEquals("برق‌آسا", MatchAwardResolver.championAwardFor(EsmFamilConstants.GAME_ID).first)
        assertEquals("برق‌آسا", MatchAwardResolver.championAwardFor(UnoConstants.GAME_ID).first)
    }

    @Test
    fun resolveAwards_twoPlayerCloseDuel_awardsChampionAndClosestRivalry() {
        val entries = listOf(
            PodiumPlayerEntry(PlayerId("p1"), "علی", score = 7, rank = 1),
            PodiumPlayerEntry(PlayerId("p2"), "سارا", score = 6, rank = 2)
        )
        val awards = MatchAwardResolver.resolveAwards(HokmConstants.GAME_ID, entries)
        assertEquals(2, awards.size)
        assertEquals("حاکم بلامنازع", awards[0].titleFa)
        assertEquals("علی", awards[0].recipientNameFa)
        assertEquals("نزدیک‌ترین رقابت", awards[1].titleFa)
        assertEquals("سارا", awards[1].recipientNameFa)
    }

    @Test
    fun resolveAwards_sharedFirstPlaceTie_emitsSharedChampionTitle() {
        val entries = listOf(
            PodiumPlayerEntry(PlayerId("p1"), "مریم", score = 50, rank = 1),
            PodiumPlayerEntry(PlayerId("p2"), "رضا", score = 50, rank = 1),
            PodiumPlayerEntry(PlayerId("p3"), "نیما", score = 20, rank = 3)
        )
        val awards = MatchAwardResolver.resolveAwards(TriviaConstants.GAME_ID, entries)
        assertEquals(2, awards.size)
        assertEquals("shared_champion", awards[0].id)
        assertEquals("قهرمان مشترک", awards[0].titleFa)
        assertTrue(awards[0].recipientNameFa.contains("مریم"))
        assertTrue(awards[0].recipientNameFa.contains("رضا"))
        assertEquals("برق‌آسا", awards[1].titleFa)
    }

    @Test
    fun resolveAwards_decisiveThreePlayerMatch_emitsSecondaryBadgeAndFormatsUnits() {
        val entries = listOf(
            PodiumPlayerEntry(PlayerId("p1"), "نگار", score = 2400, rank = 1),
            PodiumPlayerEntry(PlayerId("p2"), "آرش", score = 1100, rank = 2),
            PodiumPlayerEntry(PlayerId("p3"), "کیان", score = 600, rank = 3)
        )
        val awards = MatchAwardResolver.resolveAwards(TajerShahrConstants.GAME_ID, entries)
        assertEquals(2, awards.size)
        assertEquals("امپراتور املاک", awards[0].titleFa)
        assertEquals("بازگشت تماشایی", awards[1].titleFa)
        assertFalse(awards.any { it.titleFa == "قهرمان مشترک" })
        assertTrue(MatchAwardResolver.formatScoreLabel(TajerShahrConstants.GAME_ID, 1500).contains("سکه"))
        assertTrue(MatchAwardResolver.formatScoreLabel(FootballConstants.GAME_ID, 3).contains("گل"))
        assertTrue(MatchAwardResolver.formatScoreLabel(HokmConstants.GAME_ID, 7).contains("دست"))
    }
}
