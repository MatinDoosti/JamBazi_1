package com.example.game.tajershahr

/**
 * صفحه استاندارد ۴۰‌خانه‌ای «مونوپولی» ایرانی (۰..۳۹ ساعتگرد از گوشه شروع):
 * ۴ گوشه + ۲۲ شهر ایرانی در ۸ گروه رنگی + ۴ ایستگاه راه‌آهن + ۲ شرکت خدماتی + ۳ شانس + ۳ خزانه + ۲ مالیات
 * به‌همراه ۱۶ کارت شانس و ۱۶ کارت خزانه کامل.
 */
object TajerShahrBoardAndDecks {

    val boardTiles: List<TajerBoardTile> = listOf(
        // Bottom side (0..10): Right (GO) -> Left (Jail)
        TajerBoardTile(index = 0, nameFa = "شروع", type = TajerTileType.START),
        TajerBoardTile(index = 1, nameFa = "خزانه", type = TajerTileType.TREASURY),
        TajerBoardTile(
            index = 2,
            nameFa = "رشت",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.ROYAL_BLUE,
            price = 50,
            houseCost = 50,
            rentLevels = listOf(2, 10, 30, 90, 160, 250)
        ),
        TajerBoardTile(
            index = 3,
            nameFa = "ساری",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.ROYAL_BLUE,
            price = 60,
            houseCost = 50,
            rentLevels = listOf(4, 20, 60, 180, 320, 450)
        ),
        TajerBoardTile(
            index = 4,
            nameFa = "مالیات بر درآمد",
            type = TajerTileType.TAX,
            taxAmount = 200
        ),
        TajerBoardTile(
            index = 5,
            nameFa = "ایستگاه جنوب",
            type = TajerTileType.STATION,
            price = 200,
            rentLevels = listOf(25, 50, 100, 200)
        ),
        TajerBoardTile(index = 6, nameFa = "شانس", type = TajerTileType.CHANCE),
        TajerBoardTile(
            index = 7,
            nameFa = "زاهدان",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.BROWN,
            price = 100,
            houseCost = 50,
            rentLevels = listOf(6, 30, 90, 270, 400, 550)
        ),
        TajerBoardTile(
            index = 8,
            nameFa = "گرگان",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.BROWN,
            price = 100,
            houseCost = 50,
            rentLevels = listOf(6, 30, 90, 270, 400, 550)
        ),
        TajerBoardTile(
            index = 9,
            nameFa = "بیرجند",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.BROWN,
            price = 120,
            houseCost = 50,
            rentLevels = listOf(8, 40, 100, 300, 450, 600)
        ),
        TajerBoardTile(index = 10, nameFa = "زندان", type = TajerTileType.JAIL),

        // Left side (11..19): Bottom -> Top
        TajerBoardTile(
            index = 11,
            nameFa = "نیشابور",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.SKY,
            price = 150,
            houseCost = 100,
            rentLevels = listOf(10, 50, 150, 450, 625, 750)
        ),
        TajerBoardTile(
            index = 12,
            nameFa = "سنندج",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.SKY,
            price = 150,
            houseCost = 100,
            rentLevels = listOf(10, 50, 150, 450, 625, 750)
        ),
        TajerBoardTile(
            index = 13,
            nameFa = "کاشان",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.SKY,
            price = 180,
            houseCost = 100,
            rentLevels = listOf(12, 60, 180, 500, 700, 900)
        ),
        TajerBoardTile(
            index = 14,
            nameFa = "شرکت برق",
            type = TajerTileType.UTILITY,
            price = 150
        ),
        TajerBoardTile(
            index = 15,
            nameFa = "ایستگاه غرب",
            type = TajerTileType.STATION,
            price = 200,
            rentLevels = listOf(25, 50, 100, 200)
        ),
        TajerBoardTile(index = 16, nameFa = "خزانه", type = TajerTileType.TREASURY),
        TajerBoardTile(
            index = 17,
            nameFa = "همدان",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.EMERALD,
            price = 200,
            houseCost = 100,
            rentLevels = listOf(14, 70, 200, 550, 750, 950)
        ),
        TajerBoardTile(
            index = 18,
            nameFa = "یزد",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.EMERALD,
            price = 200,
            houseCost = 100,
            rentLevels = listOf(14, 70, 200, 550, 750, 950)
        ),
        TajerBoardTile(
            index = 19,
            nameFa = "قزوین",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.EMERALD,
            price = 220,
            houseCost = 100,
            rentLevels = listOf(16, 80, 220, 600, 800, 1000)
        ),

        // Top side (20..30): Left (Free Parking) -> Right (Go to Jail)
        TajerBoardTile(index = 20, nameFa = "پارکینگ رایگان", type = TajerTileType.FREE_PARKING),
        TajerBoardTile(
            index = 21,
            nameFa = "کرمان",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.YELLOW,
            price = 220,
            houseCost = 150,
            rentLevels = listOf(18, 90, 250, 700, 875, 1050)
        ),
        TajerBoardTile(
            index = 22,
            nameFa = "بندرعباس",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.YELLOW,
            price = 220,
            houseCost = 150,
            rentLevels = listOf(18, 90, 250, 700, 875, 1050)
        ),
        TajerBoardTile(
            index = 23,
            nameFa = "ارومیه",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.YELLOW,
            price = 240,
            houseCost = 150,
            rentLevels = listOf(20, 100, 300, 750, 925, 1100)
        ),
        TajerBoardTile(index = 24, nameFa = "شانس", type = TajerTileType.CHANCE),
        TajerBoardTile(
            index = 25,
            nameFa = "ایستگاه شمال",
            type = TajerTileType.STATION,
            price = 200,
            rentLevels = listOf(25, 50, 100, 200)
        ),
        TajerBoardTile(
            index = 26,
            nameFa = "اداره آب",
            type = TajerTileType.UTILITY,
            price = 150
        ),
        TajerBoardTile(
            index = 27,
            nameFa = "اردبیل",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.MAGENTA,
            price = 280,
            houseCost = 150,
            rentLevels = listOf(22, 110, 330, 800, 975, 1150)
        ),
        TajerBoardTile(
            index = 28,
            nameFa = "تبریز",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.MAGENTA,
            price = 280,
            houseCost = 150,
            rentLevels = listOf(22, 110, 330, 800, 975, 1150)
        ),
        TajerBoardTile(
            index = 29,
            nameFa = "مشهد",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.MAGENTA,
            price = 300,
            houseCost = 150,
            rentLevels = listOf(24, 120, 360, 850, 1025, 1200)
        ),
        TajerBoardTile(index = 30, nameFa = "برو به زندان", type = TajerTileType.GO_TO_JAIL),

        // Right side (31..39): Top -> Bottom
        TajerBoardTile(
            index = 31,
            nameFa = "شیراز",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.ORANGE,
            price = 300,
            houseCost = 200,
            rentLevels = listOf(26, 130, 390, 900, 1100, 1275)
        ),
        TajerBoardTile(
            index = 32,
            nameFa = "اهواز",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.ORANGE,
            price = 300,
            houseCost = 200,
            rentLevels = listOf(26, 130, 390, 900, 1100, 1275)
        ),
        TajerBoardTile(
            index = 33,
            nameFa = "اصفهان",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.ORANGE,
            price = 320,
            houseCost = 200,
            rentLevels = listOf(28, 150, 450, 1000, 1200, 1400)
        ),
        TajerBoardTile(index = 34, nameFa = "خزانه", type = TajerTileType.TREASURY),
        TajerBoardTile(
            index = 35,
            nameFa = "ایستگاه شرق",
            type = TajerTileType.STATION,
            price = 200,
            rentLevels = listOf(25, 50, 100, 200)
        ),
        TajerBoardTile(index = 36, nameFa = "شانس", type = TajerTileType.CHANCE),
        TajerBoardTile(
            index = 37,
            nameFa = "کیش",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.RED,
            price = 360,
            houseCost = 200,
            rentLevels = listOf(35, 175, 500, 1100, 1300, 1500)
        ),
        TajerBoardTile(
            index = 38,
            nameFa = "تهران",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.RED,
            price = 400,
            houseCost = 200,
            rentLevels = listOf(50, 200, 600, 1400, 1700, 2000)
        ),
        TajerBoardTile(
            index = 39,
            nameFa = "مالیات ویژه",
            type = TajerTileType.TAX,
            taxAmount = 100
        )
    )

    private val tilesByGroup: Map<TajerColorGroup, List<TajerBoardTile>> =
        boardTiles
            .filter { it.type == TajerTileType.PROPERTY && it.colorGroup != null }
            .groupBy { requireNotNull(it.colorGroup) }

    val stationIndices: List<Int> = boardTiles
        .filter { it.type == TajerTileType.STATION }
        .map { it.index }

    val utilityIndices: List<Int> = boardTiles
        .filter { it.type == TajerTileType.UTILITY }
        .map { it.index }

    val chanceCards: List<TajerCard> = listOf(
        TajerCard(
            id = "chance_01",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "پرواز مستقیم به تهران",
            descriptionFa = "مستقیم به تهران بروید؛ اگر از خانه شروع عبور کردید حقوق بگیرید.",
            effect = TajerCardEffect.AdvanceToTile(tileIndex = 38, collectGoIfPassed = true)
        ),
        TajerCard(
            id = "chance_02",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "بازگشت به خانه شروع",
            descriptionFa = "مستقیم به خانه شروع بروید و پاداش \u2066\$۲۰۰\u2069 دریافت کنید.",
            effect = TajerCardEffect.AdvanceToTile(tileIndex = 0, collectGoIfPassed = true)
        ),
        TajerCard(
            id = "chance_03",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "سفر تجاری به اصفهان",
            descriptionFa = "به اصفهان بروید؛ در صورت عبور از شروع حقوق دریافت می‌کنید.",
            effect = TajerCardEffect.AdvanceToTile(tileIndex = 33, collectGoIfPassed = true)
        ),
        TajerCard(
            id = "chance_04",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "سفر به مشهد",
            descriptionFa = "به مشهد بروید؛ در صورت عبور از خانه شروع حقوق دریافت می‌کنید.",
            effect = TajerCardEffect.AdvanceToTile(tileIndex = 29, collectGoIfPassed = true)
        ),
        TajerCard(
            id = "chance_05",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "نزدیک‌ترین ایستگاه قطار",
            descriptionFa = "به نزدیک‌ترین ایستگاه راه‌آهن بروید؛ اگر مالک دارد دو برابر اجاره بپردازید.",
            effect = TajerCardEffect.AdvanceToNearestStation(payDoubleRent = true)
        ),
        TajerCard(
            id = "chance_06",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "نزدیک‌ترین ایستگاه قطار (۲)",
            descriptionFa = "به نزدیک‌ترین ایستگاه راه‌آهن بروید؛ اگر مالک دارد دو برابر اجاره بپردازید.",
            effect = TajerCardEffect.AdvanceToNearestStation(payDoubleRent = true)
        ),
        TajerCard(
            id = "chance_07",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "نزدیک‌ترین شرکت خدماتی",
            descriptionFa = "به نزدیک‌ترین شرکت برق یا آب بروید؛ اگر مالک دارد ۱۰ برابر جمع تاس بپردازید.",
            effect = TajerCardEffect.AdvanceToNearestUtility(diceMultiplier = 10)
        ),
        TajerCard(
            id = "chance_08",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "قرارداد پرسود زعفران",
            descriptionFa = "محموله صادراتی شما با سود عالی به فروش رفت؛ \u2066\$۱۵۰\u2069 دریافت کنید.",
            effect = TajerCardEffect.GainCash(150)
        ),
        TajerCard(
            id = "chance_09",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "سود اوراق بانک",
            descriptionFa = "سود بانکی دوره جدید به حساب شما واریز شد؛ \u2066\$۵۰\u2069 دریافت کنید.",
            effect = TajerCardEffect.GainCash(50)
        ),
        TajerCard(
            id = "chance_10",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "تضمین‌نامه آزادی",
            descriptionFa = "یک کارت آزادی رایگان از زندان دریافت کنید.",
            effect = TajerCardEffect.GetOutOfJailFree
        ),
        TajerCard(
            id = "chance_11",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "بازگشت ۳ خانه به عقب",
            descriptionFa = "برای بررسی قرارداد قبلی خود ۳ خانه به عقب برگردید.",
            effect = TajerCardEffect.MoveRelative(-3)
        ),
        TajerCard(
            id = "chance_12",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "بازرسی مالیاتی",
            descriptionFa = "مستقیم به زندان بروید؛ از خانه شروع عبور نمی‌کنید و پاداشی نمی‌گیرید.",
            effect = TajerCardEffect.GoToJail
        ),
        TajerCard(
            id = "chance_13",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "تعمیرات خیابان و ساختمان‌ها",
            descriptionFa = "برای هر خانه \u2066\$۲۵\u2069 و برای هر هتل \u2066\$۱۰۰\u2069 هزینه تعمیر بپردازید.",
            effect = TajerCardEffect.PropertyRepairs(perHouse = 25, perHotel = 100)
        ),
        TajerCard(
            id = "chance_14",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "جریمه سرعت غیرمجاز",
            descriptionFa = "بابت تخلف رانندگی \u2066\$۱۵\u2069 به بانک بپردازید.",
            effect = TajerCardEffect.PayCash(15)
        ),
        TajerCard(
            id = "chance_15",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "ریاست اتاق بازرگانی",
            descriptionFa = "رئیس دوره جدید شدید؛ به هر بازیکن دیگر \u2066\$۵۰\u2069 بپردازید.",
            effect = TajerCardEffect.PayToAll(50)
        ),
        TajerCard(
            id = "chance_16",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "تور گردشگری کیش",
            descriptionFa = "به جزیره کیش سفر کنید؛ اگر از خانه شروع عبور کردید حقوق بگیرید.",
            effect = TajerCardEffect.AdvanceToTile(tileIndex = 37, collectGoIfPassed = true)
        )
    )

    val treasuryCards: List<TajerCard> = listOf(
        TajerCard(
            id = "treasury_01",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "بازگشت به خانه شروع",
            descriptionFa = "به خانه شروع بروید و پاداش عبور (\u2066\$۲۰۰\u2069) را دریافت کنید.",
            effect = TajerCardEffect.AdvanceToTile(tileIndex = 0, collectGoIfPassed = true)
        ),
        TajerCard(
            id = "treasury_02",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "اشتباه بانکی به نفع شما",
            descriptionFa = "ترازنامه بانکی اصلاح شد؛ \u2066\$۲۰۰\u2069 دریافت کنید.",
            effect = TajerCardEffect.GainCash(200)
        ),
        TajerCard(
            id = "treasury_03",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "فروش فرش دستباف تبریز",
            descriptionFa = "معامله پرسود در تیمچه بازار؛ \u2066\$۱۰۰\u2069 دریافت کنید.",
            effect = TajerCardEffect.GainCash(100)
        ),
        TajerCard(
            id = "treasury_04",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "بازپرداخت مالیات",
            descriptionFa = "اضافه‌پرداخت مالیات شما برگشت داده شد؛ \u2066\$۲۰\u2069 دریافت کنید.",
            effect = TajerCardEffect.GainCash(20)
        ),
        TajerCard(
            id = "treasury_05",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "سود صادرات پسته کرمان",
            descriptionFa = "درآمد ارزی برداشت پسته واریز شد؛ \u2066\$۱۰۰\u2069 دریافت کنید.",
            effect = TajerCardEffect.GainCash(100)
        ),
        TajerCard(
            id = "treasury_06",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "جایزه جشنواره صنایع دستی",
            descriptionFa = "غرفه شما برگزیده شد؛ \u2066\$۱۰\u2069 دریافت کنید.",
            effect = TajerCardEffect.GainCash(10)
        ),
        TajerCard(
            id = "treasury_07",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "ارثیه خانوادگی",
            descriptionFa = "بابت سهم ارث تجاری خود \u2066\$۱۰۰\u2069 دریافت کنید.",
            effect = TajerCardEffect.GainCash(100)
        ),
        TajerCard(
            id = "treasury_08",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "پاداش مشاوره بازاری",
            descriptionFa = "بابت مشاوره اقتصادی \u2066\$۲۵\u2069 دریافت کنید.",
            effect = TajerCardEffect.GainCash(25)
        ),
        TajerCard(
            id = "treasury_09",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "فروش سهام بازار",
            descriptionFa = "از فروش سهام خود \u2066\$۵۰\u2069 به دست آوردید.",
            effect = TajerCardEffect.GainCash(50)
        ),
        TajerCard(
            id = "treasury_10",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "هدیه تولد",
            descriptionFa = "تولدت مبارک! از هر بازیکن دیگر \u2066\$۱۰\u2069 دریافت کنید.",
            effect = TajerCardEffect.CollectFromAll(10)
        ),
        TajerCard(
            id = "treasury_11",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "بخشش‌نامه دیوان",
            descriptionFa = "یک کارت آزادی رایگان از زندان دریافت کنید.",
            effect = TajerCardEffect.GetOutOfJailFree
        ),
        TajerCard(
            id = "treasury_12",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "اختلاف در حساب دفتری",
            descriptionFa = "مستقیم به زندان بروید؛ هیچ پاداش عبوری تعلق نمی‌گیرد.",
            effect = TajerCardEffect.GoToJail
        ),
        TajerCard(
            id = "treasury_13",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "هزینه درمانگاه",
            descriptionFa = "بابت ویزیت و درمان \u2066\$۵۰\u2069 به بانک بپردازید.",
            effect = TajerCardEffect.PayCash(50)
        ),
        TajerCard(
            id = "treasury_14",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "بیمه آتش‌سوزی انبار",
            descriptionFa = "حق بیمه سالانه انبارهای کالا را بپردازید (\u2066\$۱۰۰\u2069).",
            effect = TajerCardEffect.PayCash(100)
        ),
        TajerCard(
            id = "treasury_15",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "شهریه آموزشگاه بازرگانی",
            descriptionFa = "\u2066\$۵۰\u2069 بابت هزینه آموزش کارکنان بپردازید.",
            effect = TajerCardEffect.PayCash(50)
        ),
        TajerCard(
            id = "treasury_16",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "عوارض نوسازی شهری",
            descriptionFa = "برای هر خانه \u2066\$۴۰\u2069 و برای هر هتل \u2066\$۱۱۵\u2069 به بانک بپردازید.",
            effect = TajerCardEffect.PropertyRepairs(perHouse = 40, perHotel = 115)
        )
    )

    private val cardsById: Map<String, TajerCard> =
        (chanceCards + treasuryCards).associateBy { it.id }

    fun tileAt(index: Int): TajerBoardTile {
        require(index in 0 until TajerShahrConstants.BOARD_SIZE) {
            "Tile index out of bounds: $index"
        }
        return boardTiles[index]
    }

    fun tilesInGroup(group: TajerColorGroup): List<TajerBoardTile> =
        tilesByGroup[group].orEmpty()

    fun partnerTileIndices(tileIndex: Int): List<Int> {
        val tile = boardTiles.getOrNull(tileIndex) ?: return emptyList()
        val group = tile.colorGroup ?: return emptyList()
        return tilesInGroup(group).filter { it.index != tileIndex }.map { it.index }
    }

    fun partnerTileIndex(tileIndex: Int): Int? =
        partnerTileIndices(tileIndex).firstOrNull()

    fun nearestStationFrom(position: Int): Int =
        nearestFrom(position, stationIndices)

    fun nearestUtilityFrom(position: Int): Int =
        nearestFrom(position, utilityIndices)

    private fun nearestFrom(position: Int, targets: List<Int>): Int {
        val n = TajerShahrConstants.BOARD_SIZE
        val safePos = position.mod(n)
        return targets.minByOrNull { target ->
            val diff = (target - safePos).mod(n)
            if (diff == 0) n else diff
        } ?: targets.first()
    }

    fun cardById(id: String): TajerCard? = cardsById[id]
}
