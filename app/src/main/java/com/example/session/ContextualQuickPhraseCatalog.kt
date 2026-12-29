package com.example.session

import com.example.game.battleship.BattleshipConstants
import com.example.game.bluff.BluffConstants
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chess.ChessConstants
import com.example.game.codenames.CodenamesConstants
import com.example.game.daberna.DabernaConstants
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.football.FootballConstants
import com.example.game.golyapooch.GolYaPoochConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.hokm.HokmConstants
import com.example.game.kahroba.KahrobaConstants
import com.example.game.khafashi.KhafashiConstants
import com.example.game.mafia.MafiaConstants
import com.example.game.mensch.MenschConstants
import com.example.game.pantomime.PantomimeConstants
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.spy.SpyConstants
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.trivia.TriviaConstants
import com.example.game.uno.UnoConstants
import com.example.game.yogi.YogiConstants

/**
 * دسته‌بندی لحن کل‌کل و واکنش‌های کوتاه فارسی بر اساس خانواده بازی.
 */
enum class GameBanterFamily {
    CARD_GAMES,
    BOARD_AND_STRATEGY,
    SOCIAL_AND_DEDUCTION,
    PARTY_AND_KNOWLEDGE
}

/**
 * واکنش کوتاه متنی-ایموجی‌دار ویژه بازی فعال.
 * این پیام‌ها فقط از کانال موقت اجتماعی (`RoomSocialKind.CHAT`) یا حباب محلی عبور می‌کنند
 * و هیچ‌گاه وارد لاگ Raft نمی‌شوند یا قرارداد باینری ۷ ایموت پایه را تغییر نمی‌دهند.
 */
data class ContextualQuickPhrase(
    val id: String,
    val emoji: String,
    val textFa: String
) {
    val wireTextFa: String
        get() = "$textFa $emoji".trim().take(RoomSocialLimits.MAX_CHAT_TEXT_CHARS)

    val chipLabelFa: String
        get() = "$textFa $emoji".trim()
}

object ContextualQuickPhraseCatalog {

    val CARD_PHRASES: List<ContextualQuickPhrase> = listOf(
        ContextualQuickPhrase("card_hand", "🃏", "چه دستی!"),
        ContextualQuickPhrase("card_one", "⚠️", "تک‌کارت حواست باشه!"),
        ContextualQuickPhrase("card_surprise", "😎", "این یکی رو نمی‌بینی"),
        ContextualQuickPhrase("card_move", "🔥", "ایول عجب حرکتی!"),
        ContextualQuickPhrase("card_luck", "😅", "شانس آوردی!"),
        ContextualQuickPhrase("card_gg", "👏", "دست خوش")
    )

    val BOARD_PHRASES: List<ContextualQuickPhrase> = listOf(
        ContextualQuickPhrase("board_dice", "🎲", "تاسِ شانس!"),
        ContextualQuickPhrase("board_turn", "⏳", "نوبت توئه!"),
        ContextualQuickPhrase("board_hit", "🔥", "چه ضربه‌ای!"),
        ContextualQuickPhrase("board_mine", "🏠", "این خونه مال منه!"),
        ContextualQuickPhrase("board_close", "😅", "نزدیک بود!"),
        ContextualQuickPhrase("board_gg", "👏", "خوب بازی کردی")
    )

    val SOCIAL_PHRASES: List<ContextualQuickPhrase> = listOf(
        ContextualQuickPhrase("social_sus", "👀", "به تو مشکوکم"),
        ContextualQuickPhrase("social_bluff", "🤨", "بلوف نزن!"),
        ContextualQuickPhrase("social_innocent", "😇", "من شهروندم!"),
        ContextualQuickPhrase("social_clue", "💡", "سرنخ عالی بود!"),
        ContextualQuickPhrase("social_careful", "🎯", "حواستون باشه!"),
        ContextualQuickPhrase("social_shock", "😮", "غافلگیر شدم!")
    )

    val PARTY_PHRASES: List<ContextualQuickPhrase> = listOf(
        ContextualQuickPhrase("party_know", "💡", "اینو بلدم!"),
        ContextualQuickPhrase("party_time", "⏱️", "وقت داره تموم میشه"),
        ContextualQuickPhrase("party_object", "✋", "اعتراض دارم!"),
        ContextualQuickPhrase("party_fun", "😂", "عالی بود"),
        ContextualQuickPhrase("party_close", "😅", "نزدیک بود!"),
        ContextualQuickPhrase("party_bravo", "👏", "آفرین")
    )

    fun familyForGame(gameId: String): GameBanterFamily = when (gameId) {
        UnoConstants.GAME_ID,
        HokmConstants.GAME_ID,
        ChaharBargConstants.GAME_ID,
        HaftKhabisConstants.GAME_ID,
        BluffConstants.GAME_ID,
        KahrobaConstants.GAME_ID -> GameBanterFamily.CARD_GAMES

        TajerShahrConstants.GAME_ID,
        MenschConstants.GAME_ID,
        ChessConstants.GAME_ID,
        SnakesAndLaddersConstants.GAME_ID,
        DotsAndBoxesConstants.GAME_ID,
        BattleshipConstants.GAME_ID,
        FootballConstants.GAME_ID,
        DabernaConstants.GAME_ID -> GameBanterFamily.BOARD_AND_STRATEGY

        MafiaConstants.GAME_ID,
        SpyConstants.GAME_ID,
        CodenamesConstants.GAME_ID,
        GolYaPoochConstants.GAME_ID -> GameBanterFamily.SOCIAL_AND_DEDUCTION

        EsmFamilConstants.GAME_ID,
        PantomimeConstants.GAME_ID,
        TriviaConstants.GAME_ID,
        SherYadetNareConstants.GAME_ID,
        KhafashiConstants.GAME_ID,
        YogiConstants.GAME_ID -> GameBanterFamily.PARTY_AND_KNOWLEDGE

        else -> GameBanterFamily.PARTY_AND_KNOWLEDGE
    }

    fun phrasesForGame(gameId: String): List<ContextualQuickPhrase> = when (familyForGame(gameId)) {
        GameBanterFamily.CARD_GAMES -> CARD_PHRASES
        GameBanterFamily.BOARD_AND_STRATEGY -> BOARD_PHRASES
        GameBanterFamily.SOCIAL_AND_DEDUCTION -> SOCIAL_PHRASES
        GameBanterFamily.PARTY_AND_KNOWLEDGE -> PARTY_PHRASES
    }
}
