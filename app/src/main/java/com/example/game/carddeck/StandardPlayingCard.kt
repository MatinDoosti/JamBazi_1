package com.example.game.carddeck

/**
 * خال‌های چهارگانه دسته‌کارت استاندارد ۵۲ برگی (مشترک میان «هفت خبیث» و «چهاربرگ»).
 */
enum class PlayingSuit(
    val wireCode: String,
    val symbol: String,
    val titleFa: String,
    val isRed: Boolean
) {
    HEARTS("H", "♥", "دل", true),
    DIAMONDS("D", "♦", "خشت", true),
    SPADES("S", "♠", "پیک", false),
    CLUBS("C", "♣", "گشنیز", false);

    companion object {
        fun fromWireCode(code: String): PlayingSuit =
            entries.firstOrNull { it.wireCode == code }
                ?: throw IllegalArgumentException("Unknown PlayingSuit wireCode: $code")
    }
}

/**
 * رتبه‌های ۱۳گانه هر خال در دسته‌کارت استاندارد ۵۲ برگی.
 */
enum class PlayingRank(
    val wireCode: String,
    val faceBadge: String,
    val titleFa: String,
    val numericOrder: Int
) {
    ACE("A", "A", "آس", 1),
    TWO("2", "۲", "دو", 2),
    THREE("3", "۳", "سه", 3),
    FOUR("4", "۴", "چهار", 4),
    FIVE("5", "۵", "پنج", 5),
    SIX("6", "۶", "شش", 6),
    SEVEN("7", "۷", "هفت", 7),
    EIGHT("8", "۸", "هشت", 8),
    NINE("9", "۹", "نه", 9),
    TEN("10", "۱۰", "ده", 10),
    JACK("J", "J", "سرباز", 11),
    QUEEN("Q", "Q", "بی‌بی", 12),
    KING("K", "K", "شاه", 13);

    companion object {
        fun fromWireCode(code: String): PlayingRank =
            entries.firstOrNull { it.wireCode == code }
                ?: throw IllegalArgumentException("Unknown PlayingRank wireCode: $code")
    }
}

/**
 * کارت استاندارد ۵۲ برگی سازگار با موتور تعهد اسلات‌به‌اسلات [CardDeckHpkeEngine].
 * کد کانونیکال سیم: مانند `H_A`، `D_10`، `S_J`، `C_7`.
 */
data class StandardPlayingCard(
    val suit: PlayingSuit,
    val rank: PlayingRank
) {
    fun toCode(): String = "${suit.wireCode}_${rank.wireCode}"

    fun displayTitleFa(): String = "${rank.titleFa} ${suit.titleFa}"

    fun shortBadge(): String = "${rank.faceBadge}${suit.symbol}"

    companion object {
        fun fromCode(code: String): StandardPlayingCard {
            val sep = code.indexOf('_')
            require(sep > 0 && sep < code.lastIndex) { "Invalid StandardPlayingCard code: $code" }
            val suitCode = code.substring(0, sep)
            val rankCode = code.substring(sep + 1)
            return StandardPlayingCard(
                suit = PlayingSuit.fromWireCode(suitCode),
                rank = PlayingRank.fromWireCode(rankCode)
            )
        }

        fun standardDeck52(): List<StandardPlayingCard> = buildList(52) {
            for (suit in PlayingSuit.entries) {
                for (rank in PlayingRank.entries) {
                    add(StandardPlayingCard(suit = suit, rank = rank))
                }
            }
        }

        fun doubleDeck104(): List<StandardPlayingCard> = buildList(104) {
            val single = standardDeck52()
            addAll(single)
            addAll(single)
        }

        fun standardDeck52Codes(): List<String> = standardDeck52().map { it.toCode() }

        fun doubleDeck104Codes(): List<String> = doubleDeck104().map { it.toCode() }
    }
}
