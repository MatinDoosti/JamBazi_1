package com.example.game.kahroba

/**
 * گوهرهای اصیل بازی «کهربا» (Kahroba / Splendor).
 * ۵ رنگ اصلی گوهر به همراه «طلا / کهربا» به عنوان ژوکر.
 */
enum class KahrobaGem(
    val wireCode: String,
    val titleFa: String,
    val titleEn: String,
    val shortTitleFa: String,
    val isWild: Boolean = false
) {
    DIAMOND(
        wireCode = "diamond",
        titleFa = "الماس",
        titleEn = "Diamond",
        shortTitleFa = "الماس"
    ),
    SAPPHIRE(
        wireCode = "sapphire",
        titleFa = "یاقوت کبود",
        titleEn = "Sapphire",
        shortTitleFa = "کبود"
    ),
    EMERALD(
        wireCode = "emerald",
        titleFa = "زمرد",
        titleEn = "Emerald",
        shortTitleFa = "زمرد"
    ),
    RUBY(
        wireCode = "ruby",
        titleFa = "یاقوت سرخ",
        titleEn = "Ruby",
        shortTitleFa = "سرخ"
    ),
    ONYX(
        wireCode = "onyx",
        titleFa = "عقیق سیاه",
        titleEn = "Onyx",
        shortTitleFa = "عقیق"
    ),
    GOLD(
        wireCode = "gold",
        titleFa = "طلا / کهربا",
        titleEn = "Gold / Amber",
        shortTitleFa = "طلا",
        isWild = true
    );

    companion object {
        val STANDARD_GEMS: List<KahrobaGem> = listOf(DIAMOND, SAPPHIRE, EMERALD, RUBY, ONYX)
        val ALL_GEMS: List<KahrobaGem> = entries

        fun fromWireCode(code: String?): KahrobaGem? =
            entries.firstOrNull { it.wireCode == code }

        fun fromOrdinalSafe(ordinal: Int): KahrobaGem? =
            entries.getOrNull(ordinal)
    }
}

/**
 * نقوش تصویری اصیل برای طراحی روی کارت‌های سطوح ۱، ۲ و ۳.
 */
enum class KahrobaArtMotif {
    // Tier 1: Mines & raw veins
    MINE_LANTERN,
    MINE_TUNNEL,
    MINE_QUARRY,
    MINE_VEIN,
    // Tier 2: Caravans, ships & artisans
    CARAVAN_CAMEL,
    MERCHANT_SHIP,
    ARTISAN_FURNACE,
    TRADE_CART,
    // Tier 3: Palaces, treasuries & bazaars
    ROYAL_PALACE,
    GRAND_BAZAAR,
    TREASURY_DOME,
    CROWN_CITADEL,
    // Placeholder for redacted blind-reserved deck cards
    BLIND_BACK
}

/**
 * یک کارت توسعه در دسته رسمی ۹۰ کارتی «کهربا» (Splendor).
 */
data class KahrobaCard(
    val id: Int,
    val tier: Int,
    val bonusGem: KahrobaGem,
    val prestigePoints: Int,
    val cost: Map<KahrobaGem, Int>,
    val artMotif: KahrobaArtMotif,
    val isRedacted: Boolean = false
) {
    val totalCost: Int get() = cost.values.sum()

    fun costOf(gem: KahrobaGem): Int = cost[gem] ?: 0

    companion object {
        fun redactedPlaceholder(tier: Int): KahrobaCard = KahrobaCard(
            id = -tier,
            tier = tier,
            bonusGem = KahrobaGem.GOLD,
            prestigePoints = 0,
            cost = emptyMap(),
            artMotif = KahrobaArtMotif.BLIND_BACK,
            isRedacted = true
        )
    }
}

/**
 * یک کاشی اشراف‌زاده رسمی (۳ امتیاز پرستیژ).
 */
data class KahrobaNoble(
    val id: Int,
    val titleFa: String,
    val titleEn: String,
    val prestigePoints: Int,
    val requiredBonuses: Map<KahrobaGem, Int>,
    val emblemIndex: Int
)

/**
 * یک کاشی شهر باستانی برای گونه «شهرهای کهربا» (`CITIES_OF_KAHROBA`).
 */
data class KahrobaCity(
    val id: Int,
    val titleFa: String,
    val subtitleFa: String,
    val titleEn: String,
    val requiredPrestige: Int,
    val requiredBonuses: Map<KahrobaGem, Int>,
    val requiredAnySameColorCount: Int = 0,
    val emblemIndex: Int
)

/**
 * کاتالوگ رسمی و دقیق:
 * - ۹۰ کارت توسعه (۴۰ سطح ۱، ۳۰ سطح ۲، ۲۰ سطح ۳؛ دقیقاً ۸/۶/۴ کارت برای هر گوهر)
 * - ۱۰ کاشی اشراف‌زاده (۵ دوگانه ۴+۴ و ۵ سه‌گانه ۳+۳+۳، همگی ۳ امتیازی)
 * - ۶ کاشی شهر باستانی برای گونه شهرهای کهربا
 */
object KahrobaDeckCatalog {

    val allCards: List<KahrobaCard> by lazy { buildCanonical90CardDeck() }
    val tier1Cards: List<KahrobaCard> by lazy { allCards.filter { it.tier == 1 } }
    val tier2Cards: List<KahrobaCard> by lazy { allCards.filter { it.tier == 2 } }
    val tier3Cards: List<KahrobaCard> by lazy { allCards.filter { it.tier == 3 } }

    val cardsById: Map<Int, KahrobaCard> by lazy { allCards.associateBy { it.id } }

    val allNobles: List<KahrobaNoble> by lazy { buildCanonical10Nobles() }
    val noblesById: Map<Int, KahrobaNoble> by lazy { allNobles.associateBy { it.id } }

    val allCities: List<KahrobaCity> by lazy { build6Cities() }
    val citiesById: Map<Int, KahrobaCity> by lazy { allCities.associateBy { it.id } }

    private fun buildCanonical90CardDeck(): List<KahrobaCard> {
        val gems = KahrobaGem.STANDARD_GEMS
        val cards = ArrayList<KahrobaCard>(90)
        var nextId = 1

        val tier1Motifs = listOf(
            KahrobaArtMotif.MINE_LANTERN,
            KahrobaArtMotif.MINE_TUNNEL,
            KahrobaArtMotif.MINE_QUARRY,
            KahrobaArtMotif.MINE_VEIN
        )
        val tier2Motifs = listOf(
            KahrobaArtMotif.CARAVAN_CAMEL,
            KahrobaArtMotif.MERCHANT_SHIP,
            KahrobaArtMotif.ARTISAN_FURNACE,
            KahrobaArtMotif.TRADE_CART
        )
        val tier3Motifs = listOf(
            KahrobaArtMotif.ROYAL_PALACE,
            KahrobaArtMotif.GRAND_BAZAAR,
            KahrobaArtMotif.TREASURY_DOME,
            KahrobaArtMotif.CROWN_CITADEL
        )

        // --- Tier 1: 40 cards (8 per gem) ---
        // Patterns: 3, 2+1, 1+1+1+1, 2+1+1+1, 2+2+1, 3+1+1, 2+2 (all 0 pt), 4 (1 pt)
        for (i in gems.indices) {
            val d0 = gems[i]
            val d1 = gems[(i + 1) % 5]
            val d2 = gems[(i + 2) % 5]
            val d3 = gems[(i + 3) % 5]
            val d4 = gems[(i + 4) % 5]

            val specs: List<Pair<Int, Map<KahrobaGem, Int>>> = listOf(
                0 to mapOf(d1 to 3),
                0 to mapOf(d3 to 2, d4 to 1),
                0 to mapOf(d1 to 1, d2 to 1, d3 to 1, d4 to 1),
                0 to mapOf(d1 to 1, d2 to 2, d3 to 1, d4 to 1),
                0 to mapOf(d1 to 2, d2 to 2, d4 to 1),
                0 to mapOf(d0 to 3, d1 to 1, d4 to 1),
                0 to mapOf(d1 to 2, d4 to 2),
                1 to mapOf(d2 to 4)
            )
            specs.forEachIndexed { idx, (pts, cost) ->
                cards += KahrobaCard(
                    id = nextId++,
                    tier = 1,
                    bonusGem = d0,
                    prestigePoints = pts,
                    cost = cost,
                    artMotif = tier1Motifs[(i + idx) % tier1Motifs.size]
                )
            }
        }

        // --- Tier 2: 30 cards (6 per gem) ---
        // Patterns: 3+2+2 (1 pt), 3+2+3 (1 pt), 5 (2 pt), 5+3 (2 pt), 4+2+1 (2 pt), 6 (3 pt)
        for (i in gems.indices) {
            val d0 = gems[i]
            val d1 = gems[(i + 1) % 5]
            val d2 = gems[(i + 2) % 5]
            val d3 = gems[(i + 3) % 5]
            val d4 = gems[(i + 4) % 5]

            val specs: List<Pair<Int, Map<KahrobaGem, Int>>> = listOf(
                1 to mapOf(d2 to 3, d3 to 2, d4 to 2),
                1 to mapOf(d0 to 2, d2 to 3, d3 to 3),
                2 to mapOf(d3 to 5),
                2 to mapOf(d2 to 3, d3 to 5),
                2 to mapOf(d1 to 1, d3 to 2, d4 to 4),
                3 to mapOf(d0 to 6)
            )
            specs.forEachIndexed { idx, (pts, cost) ->
                cards += KahrobaCard(
                    id = nextId++,
                    tier = 2,
                    bonusGem = d0,
                    prestigePoints = pts,
                    cost = cost,
                    artMotif = tier2Motifs[(i + idx) % tier2Motifs.size]
                )
            }
        }

        // --- Tier 3: 20 cards (4 per gem) ---
        // Patterns: 5+3+3+3 (3 pt), 7 (4 pt), 6+3+3 (4 pt), 7+3 (5 pt)
        for (i in gems.indices) {
            val d0 = gems[i]
            val d1 = gems[(i + 1) % 5]
            val d2 = gems[(i + 2) % 5]
            val d3 = gems[(i + 3) % 5]
            val d4 = gems[(i + 4) % 5]

            val specs: List<Pair<Int, Map<KahrobaGem, Int>>> = listOf(
                3 to mapOf(d1 to 3, d2 to 5, d3 to 3, d4 to 3),
                4 to mapOf(d4 to 7),
                4 to mapOf(d0 to 3, d3 to 3, d4 to 6),
                5 to mapOf(d0 to 3, d4 to 7)
            )
            specs.forEachIndexed { idx, (pts, cost) ->
                cards += KahrobaCard(
                    id = nextId++,
                    tier = 3,
                    bonusGem = d0,
                    prestigePoints = pts,
                    cost = cost,
                    artMotif = tier3Motifs[(i + idx) % tier3Motifs.size]
                )
            }
        }

        return cards
    }

    private fun buildCanonical10Nobles(): List<KahrobaNoble> = listOf(
        // 5 two-gem nobles (4 + 4)
        KahrobaNoble(
            id = 1,
            titleFa = "بانو ماهرخ",
            titleEn = "Lady Mahrokh",
            prestigePoints = 3,
            requiredBonuses = mapOf(KahrobaGem.DIAMOND to 4, KahrobaGem.SAPPHIRE to 4),
            emblemIndex = 0
        ),
        KahrobaNoble(
            id = 2,
            titleFa = "شهبانو فرنگیس",
            titleEn = "Queen Farangis",
            prestigePoints = 3,
            requiredBonuses = mapOf(KahrobaGem.SAPPHIRE to 4, KahrobaGem.EMERALD to 4),
            emblemIndex = 1
        ),
        KahrobaNoble(
            id = 3,
            titleFa = "امیر کیخسرو",
            titleEn = "Emir Kaykhosrow",
            prestigePoints = 3,
            requiredBonuses = mapOf(KahrobaGem.EMERALD to 4, KahrobaGem.RUBY to 4),
            emblemIndex = 2
        ),
        KahrobaNoble(
            id = 4,
            titleFa = "سردار بهرام",
            titleEn = "General Bahram",
            prestigePoints = 3,
            requiredBonuses = mapOf(KahrobaGem.RUBY to 4, KahrobaGem.ONYX to 4),
            emblemIndex = 3
        ),
        KahrobaNoble(
            id = 5,
            titleFa = "حکیم زرین‌دست",
            titleEn = "Sage Zarrindast",
            prestigePoints = 3,
            requiredBonuses = mapOf(KahrobaGem.ONYX to 4, KahrobaGem.DIAMOND to 4),
            emblemIndex = 4
        ),
        // 5 three-gem nobles (3 + 3 + 3)
        KahrobaNoble(
            id = 6,
            titleFa = "تاجر ابریشم",
            titleEn = "Silk Merchant",
            prestigePoints = 3,
            requiredBonuses = mapOf(
                KahrobaGem.DIAMOND to 3,
                KahrobaGem.SAPPHIRE to 3,
                KahrobaGem.EMERALD to 3
            ),
            emblemIndex = 5
        ),
        KahrobaNoble(
            id = 7,
            titleFa = "بانو ناهید",
            titleEn = "Lady Nahid",
            prestigePoints = 3,
            requiredBonuses = mapOf(
                KahrobaGem.SAPPHIRE to 3,
                KahrobaGem.EMERALD to 3,
                KahrobaGem.RUBY to 3
            ),
            emblemIndex = 6
        ),
        KahrobaNoble(
            id = 8,
            titleFa = "وزیر بوذرجمهر",
            titleEn = "Vizier Bozorgmehr",
            prestigePoints = 3,
            requiredBonuses = mapOf(
                KahrobaGem.EMERALD to 3,
                KahrobaGem.RUBY to 3,
                KahrobaGem.ONYX to 3
            ),
            emblemIndex = 7
        ),
        KahrobaNoble(
            id = 9,
            titleFa = "ملکه تهمینه",
            titleEn = "Queen Tahmineh",
            prestigePoints = 3,
            requiredBonuses = mapOf(
                KahrobaGem.RUBY to 3,
                KahrobaGem.ONYX to 3,
                KahrobaGem.DIAMOND to 3
            ),
            emblemIndex = 8
        ),
        KahrobaNoble(
            id = 10,
            titleFa = "استاد فیروزه",
            titleEn = "Master Firoozeh",
            prestigePoints = 3,
            requiredBonuses = mapOf(
                KahrobaGem.ONYX to 3,
                KahrobaGem.DIAMOND to 3,
                KahrobaGem.SAPPHIRE to 3
            ),
            emblemIndex = 9
        )
    )

    private fun build6Cities(): List<KahrobaCity> = listOf(
        KahrobaCity(
            id = 1,
            titleFa = "اصفهان",
            subtitleFa = "نصف‌جهان",
            titleEn = "Isfahan",
            requiredPrestige = 13,
            requiredBonuses = mapOf(KahrobaGem.DIAMOND to 4, KahrobaGem.SAPPHIRE to 3),
            emblemIndex = 0
        ),
        KahrobaCity(
            id = 2,
            titleFa = "شیراز",
            subtitleFa = "باغ ارم",
            titleEn = "Shiraz",
            requiredPrestige = 13,
            requiredBonuses = mapOf(KahrobaGem.EMERALD to 4, KahrobaGem.RUBY to 3),
            emblemIndex = 1
        ),
        KahrobaCity(
            id = 3,
            titleFa = "یزد",
            subtitleFa = "شهر بادگیرها",
            titleEn = "Yazd",
            requiredPrestige = 14,
            requiredBonuses = mapOf(KahrobaGem.ONYX to 4, KahrobaGem.DIAMOND to 4),
            emblemIndex = 2
        ),
        KahrobaCity(
            id = 4,
            titleFa = "کاشان",
            subtitleFa = "عمارت زرین",
            titleEn = "Kashan",
            requiredPrestige = 14,
            requiredBonuses = mapOf(KahrobaGem.SAPPHIRE to 4, KahrobaGem.EMERALD to 4),
            emblemIndex = 3
        ),
        KahrobaCity(
            id = 5,
            titleFa = "نیشابور",
            subtitleFa = "فیروزه‌کوب",
            titleEn = "Neyshabur",
            requiredPrestige = 15,
            requiredBonuses = mapOf(
                KahrobaGem.RUBY to 3,
                KahrobaGem.ONYX to 3,
                KahrobaGem.SAPPHIRE to 3
            ),
            emblemIndex = 4
        ),
        KahrobaCity(
            id = 6,
            titleFa = "تخت جمشید",
            subtitleFa = "بارگاه مهر",
            titleEn = "Persepolis",
            requiredPrestige = 16,
            requiredBonuses = mapOf(
                KahrobaGem.DIAMOND to 2,
                KahrobaGem.SAPPHIRE to 2,
                KahrobaGem.EMERALD to 2,
                KahrobaGem.RUBY to 2,
                KahrobaGem.ONYX to 2
            ),
            emblemIndex = 5
        )
    )
}
