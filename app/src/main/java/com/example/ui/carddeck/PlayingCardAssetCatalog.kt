package com.example.ui.carddeck

import androidx.annotation.DrawableRes
import com.example.R
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard

/**
 * نگاشت قطعی ۵۲ کارت استاندارد فرانسوی و پشت کارت قرمز کلاسیک به منابع WebP.
 *
 * منبع دارایی‌های گرافیکی کارت‌ها:
 * `AustinGabriel/Public-Domain-and-CC0-Playing-Cards`
 * مجوز: **CC0 1.0 Universal (Public Domain)** — آزاد برای استفاده تجاری و غیرتجاری بدون نیاز به انتساب.
 */
object PlayingCardAssetCatalog {

    @DrawableRes
    val classicRedBackDrawableRes: Int = R.drawable.card_back_classic_red

    @DrawableRes
    val emeraldFeltBgDrawableRes: Int = R.drawable.bg_card_emerald_felt

    @DrawableRes
    val persianRoyalBackDrawableRes: Int = R.drawable.card_back_persian_royal

    @DrawableRes
    val hakemCrownDrawableRes: Int = R.drawable.ic_hokm_hakem_crown

    @DrawableRes
    val soorBurstDrawableRes: Int = R.drawable.ic_chaharbarg_soor_burst

    @DrawableRes
    fun suitEmblemDrawableRes(suit: PlayingSuit): Int = when (suit) {
        PlayingSuit.HEARTS -> R.drawable.ic_suit_hearts
        PlayingSuit.SPADES -> R.drawable.ic_suit_spades
        PlayingSuit.DIAMONDS -> R.drawable.ic_suit_diamonds
        PlayingSuit.CLUBS -> R.drawable.ic_suit_clubs
    }

    @DrawableRes
    fun faceDrawableRes(card: StandardPlayingCard): Int =
        faceDrawableRes(card.suit, card.rank)

    @DrawableRes
    fun faceDrawableRes(suit: PlayingSuit, rank: PlayingRank): Int = when (suit) {
        PlayingSuit.CLUBS -> when (rank) {
            PlayingRank.ACE -> R.drawable.card_clubs_a
            PlayingRank.TWO -> R.drawable.card_clubs_2
            PlayingRank.THREE -> R.drawable.card_clubs_3
            PlayingRank.FOUR -> R.drawable.card_clubs_4
            PlayingRank.FIVE -> R.drawable.card_clubs_5
            PlayingRank.SIX -> R.drawable.card_clubs_6
            PlayingRank.SEVEN -> R.drawable.card_clubs_7
            PlayingRank.EIGHT -> R.drawable.card_clubs_8
            PlayingRank.NINE -> R.drawable.card_clubs_9
            PlayingRank.TEN -> R.drawable.card_clubs_10
            PlayingRank.JACK -> R.drawable.card_clubs_j
            PlayingRank.QUEEN -> R.drawable.card_clubs_q
            PlayingRank.KING -> R.drawable.card_clubs_k
        }
        PlayingSuit.DIAMONDS -> when (rank) {
            PlayingRank.ACE -> R.drawable.card_diamonds_a
            PlayingRank.TWO -> R.drawable.card_diamonds_2
            PlayingRank.THREE -> R.drawable.card_diamonds_3
            PlayingRank.FOUR -> R.drawable.card_diamonds_4
            PlayingRank.FIVE -> R.drawable.card_diamonds_5
            PlayingRank.SIX -> R.drawable.card_diamonds_6
            PlayingRank.SEVEN -> R.drawable.card_diamonds_7
            PlayingRank.EIGHT -> R.drawable.card_diamonds_8
            PlayingRank.NINE -> R.drawable.card_diamonds_9
            PlayingRank.TEN -> R.drawable.card_diamonds_10
            PlayingRank.JACK -> R.drawable.card_diamonds_j
            PlayingRank.QUEEN -> R.drawable.card_diamonds_q
            PlayingRank.KING -> R.drawable.card_diamonds_k
        }
        PlayingSuit.HEARTS -> when (rank) {
            PlayingRank.ACE -> R.drawable.card_hearts_a
            PlayingRank.TWO -> R.drawable.card_hearts_2
            PlayingRank.THREE -> R.drawable.card_hearts_3
            PlayingRank.FOUR -> R.drawable.card_hearts_4
            PlayingRank.FIVE -> R.drawable.card_hearts_5
            PlayingRank.SIX -> R.drawable.card_hearts_6
            PlayingRank.SEVEN -> R.drawable.card_hearts_7
            PlayingRank.EIGHT -> R.drawable.card_hearts_8
            PlayingRank.NINE -> R.drawable.card_hearts_9
            PlayingRank.TEN -> R.drawable.card_hearts_10
            PlayingRank.JACK -> R.drawable.card_hearts_j
            PlayingRank.QUEEN -> R.drawable.card_hearts_q
            PlayingRank.KING -> R.drawable.card_hearts_k
        }
        PlayingSuit.SPADES -> when (rank) {
            PlayingRank.ACE -> R.drawable.card_spades_a
            PlayingRank.TWO -> R.drawable.card_spades_2
            PlayingRank.THREE -> R.drawable.card_spades_3
            PlayingRank.FOUR -> R.drawable.card_spades_4
            PlayingRank.FIVE -> R.drawable.card_spades_5
            PlayingRank.SIX -> R.drawable.card_spades_6
            PlayingRank.SEVEN -> R.drawable.card_spades_7
            PlayingRank.EIGHT -> R.drawable.card_spades_8
            PlayingRank.NINE -> R.drawable.card_spades_9
            PlayingRank.TEN -> R.drawable.card_spades_10
            PlayingRank.JACK -> R.drawable.card_spades_j
            PlayingRank.QUEEN -> R.drawable.card_spades_q
            PlayingRank.KING -> R.drawable.card_spades_k
        }
    }
}
