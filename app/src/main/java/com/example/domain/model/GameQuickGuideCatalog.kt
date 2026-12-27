package com.example.domain.model

/**
 * دسته‌بندی تصویرسازی برداری کوچک (`Compose Canvas`) برای هر مرحله از آموزش سریع بازی.
 */
enum class GuideVisualKind {
    TRICK_CARDS,
    CARD_PAIR_ELEVEN,
    ACTION_CARD_STACK,
    SUIT_POWER_CARDS,
    BOARD_PAWN_PATH,
    DOTS_BOX_CLOSE,
    NIGHT_ROLE_SHIELD,
    SPY_LOCATION_CARD,
    NOTEBOOK_GRID,
    CODENAMES_KEYCARD,
    MEMORY_NUMBER_RING,
    YOGI_POSE_CARDS,
    THEATER_SPOTLIGHT_MASKS,
    SNAKES_AND_LADDERS_BOARD,
    ILLUMINATED_POETRY_DIVAN,
    PERSIAN_BAZAAR_BOARD,
    CHESS_BOARD_ROYAL,
    BATTLESHIP_NAVAL_RADAR,
    FOOTBALL_CAP_PITCH,
    BLUFF_DECK_REVEAL,
    TRIVIA_QUIZ_STAGE,
    GOL_YA_POOCH_HANDS,
    DABERNA_LOTTO_BOARD,
    KAHROBA_GEM_MARKET
}

/**
 * یک گام کوتاه، ملموس و قابل‌فهم در آموزش سریع بازی.
 */
data class GameGuideStep(
    val stepNumber: Int,
    val badgeFa: String,
    val titleFa: String,
    val summaryFa: String,
    val concreteExampleFa: String,
    val visualKind: GuideVisualKind
)

/**
 * آزمونک اختیاری تک‌سؤالی در پایان آموزش سریع برای تثبیت قانون کلیدی بازی.
 */
data class GameGuideQuickCheck(
    val questionFa: String,
    val optionsFa: List<String>,
    val correctOptionIndex: Int,
    val explanationFa: String
)

/**
 * محتوای کامل آموزش سریع برای یک بازی ثبت‌شده در کاتالوگ «جمع‌بازی».
 */
data class GameQuickGuide(
    val gameId: String,
    val titleFa: String,
    val estimatedReadSeconds: Int,
    val goalFa: String,
    val steps: List<GameGuideStep>,
    val proTipFa: String,
    val quickCheck: GameGuideQuickCheck
)

/**
 * مرجع خالص Kotlin (بدون وابستگی به Android) برای آموزش سریع تمام ۱۲ بازی ثبت‌شده در `DefaultGameRegistry`.
 */
object GameQuickGuideCatalog {

    private val guidesList: List<GameQuickGuide> = listOf(
        GameQuickGuide(
            gameId = "hokm",
            titleFa = "حکم",
            estimatedReadSeconds = 35,
            goalFa = "با تیم یا خودتان زودتر ۷ دست (در ۴ و ۲ نفره) یا امتیاز هدف میز را ببرید.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "شروع",
                    titleFa = "تعیین حاکم و خال حکم",
                    summaryFa = "کسی که اولین آس را بگیرد حاکم می‌شود، ۵ کارت اول را می‌بیند و خال حکم را انتخاب می‌کند؛ سپس بقیه کارت‌ها پخش می‌شوند.",
                    concreteExampleFa = "اگر حاکم ۳ کارت دل و یک آس دل در ۵ برگ اول داشته باشد، معمولاً «دل» را به‌عنوان حکم اعلام می‌کند.",
                    visualKind = GuideVisualKind.TRICK_CARDS
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "الزام خال",
                    titleFa = "پیروی از خال زمینه",
                    summaryFa = "در هر دور باید هم‌خال اولین کارت بازی‌شده روی میز بیندازید. ارزش کارت‌ها از آس تا دو نزولی است.",
                    concreteExampleFa = "اگر نفر اول «۷ پیک» بیندازد و شما پیک داشته باشید، مجاز نیستید خال دیگری بازی کنید حتی اگر حکم داشته باشید.",
                    visualKind = GuideVisualKind.TRICK_CARDS
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "بُریدن",
                    titleFa = "بریدن با خال حکم",
                    summaryFa = "فقط وقتی خال زمینه را ندارید می‌توانید با کارت حکم ببرید یا کارت بی‌ارزش رد کنید. بالاترین حکم دور را جمع می‌کند.",
                    concreteExampleFa = "اگر حکم «خشت» باشد و روی زمین آس پیک بیاید، شما بدون داشتن پیک با «۲ خشت» کل دست را می‌برید.",
                    visualKind = GuideVisualKind.SUIT_POWER_CARDS
                ),
                GameGuideStep(
                    stepNumber = 4,
                    badgeFa = "امتیاز",
                    titleFa = "برد ۷ دست، کُت و حاکم‌کُت",
                    summaryFa = "اولین تیمی که ۷ دست ببرد برنده راند است (۱ امتیاز). برد ۷–۰ توسط حاکم «کُت» (+۲) و علیه حاکم «حاکم‌کُت» (+۳) است.",
                    concreteExampleFa = "در حالت ۳ نفره کارت ۲ گشنیز حذف می‌شود، هر نفر ۱۷ برگ می‌گیرد و رسیدن به ۹ دست پیروزی کُت محسوب می‌شود.",
                    visualKind = GuideVisualKind.TRICK_CARDS
                )
            ),
            proTipFa = "در ۴ نفره اگر یار روبه‌رویتان با آس یا حکم دست را گرفته، به جای سوزاندن کارت بزرگ، کارت کوچک‌تر بیندازید تا کارت‌های ارزشمندتان بماند.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "زمینه «پیک» است، شما پیک دارید اما «دل» حکم است. آیا می‌توانید دل ببرید؟",
                optionsFa = listOf(
                    "بله، حکم همیشه مجاز است",
                    "خیر، تا وقتی پیک دارید باید پیک بازی کنید"
                ),
                correctOptionIndex = 1,
                explanationFa = "قانون پیروی از خال زمینه اجباری است؛ تنها زمانی مجاز به بریدن با حکم هستید که هیچ کارتی از خال زمینه در دست نداشته باشید."
            )
        ),
        GameQuickGuide(
            gameId = "mafia",
            titleFa = "مافیا بدون راوی",
            estimatedReadSeconds = 40,
            goalFa = "شهروندان تمام مافیاها را حذف کنند یا مافیا به برابری تعداد با شهروندان برسد.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "نقش مخفی",
                    titleFa = "مشاهده امن کارت نقش",
                    summaryFa = "نقش‌ها با رمزنگاری HPKE مهروموم می‌شوند. در صفحه نقش، انگشتتان را روی کارت نگه دارید تا فقط خودتان نقشتان را ببینید.",
                    concreteExampleFa = "روی یک گوشی مشترک (Pass-and-Play) هم بین نوبت‌ها پرده حریم خصوصی باز می‌شود تا کسی نقش نفر قبل را نبیند.",
                    visualKind = GuideVisualKind.NIGHT_ROLE_SHIELD
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "روز",
                    titleFa = "بحث، رأی‌گیری و دفاعیه",
                    summaryFa = "در روز همه درباره مظنونان گفتگو می‌کنند، سپس رأی‌گیری علنی انجام می‌شود و در صورت فعال بودن دفاعیه، متهم دفاع می‌کند.",
                    concreteExampleFa = "اگر اکثریت به خروج «سارا» رأی دهند، او کوتاه دفاع می‌کند و سپس رأی نهایی برای ماندن یا حذف ثبت می‌شود.",
                    visualKind = GuideVisualKind.NIGHT_ROLE_SHIELD
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "شب",
                    titleFa = "اقدام مخفی نقش‌های ویژه",
                    summaryFa = "هر شب همه بازیکنان زنده هم‌زمان بسته رمزنگاری‌شده می‌فرستند: مافیا شلیک می‌کند، دکتر نجات می‌دهد و کارآگاه استعلام می‌گیرد.",
                    concreteExampleFa = "پدرخوانده در استعلام کارآگاه «شهروند» دیده می‌شود؛ تک‌تیرانداز هم اگر اشتباهی به شهروند شلیک کند خودش حذف می‌شود.",
                    visualKind = GuideVisualKind.NIGHT_ROLE_SHIELD
                ),
                GameGuideStep(
                    stepNumber = 4,
                    badgeFa = "گزارش",
                    titleFa = "گزارش صبح و امتیاز",
                    summaryFa = "بازی به‌صورت خودکار نتیجه شب را در صبح اعلام می‌کند. تیم برنده ۳ امتیاز و هر بازیکن زنده از تیم برنده ۱ امتیاز بقا می‌گیرد.",
                    concreteExampleFa = "اگر دکتر همان کسی را که مافیا هدف گرفته نجات داده باشد، صبح بدون کشته آغاز می‌شود!",
                    visualKind = GuideVisualKind.NIGHT_ROLE_SHIELD
                )
            ),
            proTipFa = "اگر کارآگاه یا دکتر هستید، بدون داشتن دلیل محکم در روز اول نقشتان را فاش نکنید تا هدف مستقیم شلیک مافیا نشوید. در حالت تک‌گوشی می‌توانید از گزینه «با راوی (دستیار گاد)» برای مدیریت کلاسیک شب و روز توسط یک نفر هم استفاده کنید.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "اگر کارآگاه استعلام «پدرخوانده» را بگیرد، نتیجه محرمانه چه نمایش می‌دهد؟",
                optionsFa = listOf(
                    "شهروند (منفی)",
                    "مافیا (مثبت)"
                ),
                correctOptionIndex = 0,
                explanationFa = "در مافیا بدون راوی فقط مافیای ساده در استعلام کارآگاه مثبت می‌شود؛ پدرخوانده به‌عنوان شهروند نشان داده می‌شود."
            )
        ),
        GameQuickGuide(
            gameId = "chahar_barg",
            titleFa = "چهاربرگ / پاسور",
            estimatedReadSeconds = 35,
            goalFa = "با جمع کردن ورق‌های ارزشمند و گرفتن سور به سقف امتیاز بازی (۶۲ یا ۱۰۴) برسید.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "جمع ۱۱",
                    titleFa = "جمع کردن کارت‌های عددی تا ۱۱",
                    summaryFa = "هر کارت عددی (آس=۱ تا ۱۰) می‌تواند یک یا چند کارت از زمین را که جمعشان با آن دقیقاً ۱۱ می‌شود بردارد.",
                    concreteExampleFa = "با «۴ دل» می‌توانید «۷ پیک» یا هم‌زمان «۵ و ۲» روی میز را بردارید چون ۴ + ۷ = ۱۱ می‌شود.",
                    visualKind = GuideVisualKind.CARD_PAIR_ELEVEN
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "تصاویر",
                    titleFa = "سرباز، بی‌بی و شاه",
                    summaryFa = "سرباز (J) تمام کارت‌های عددی و آس زمین را جمع می‌کند اما بی‌بی (Q) و شاه (K) فقط هم‌جنس خودشان را برمی‌دارند.",
                    concreteExampleFa = "اگر روی میز یک «شاه» و دو کارت عددی باشد، بازی کردن «سرباز» دو کارت عددی را می‌برد و شاه روی زمین می‌ماند.",
                    visualKind = GuideVisualKind.SUIT_POWER_CARDS
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "سور",
                    titleFa = "خالی کردن میز و امتیاز سور",
                    summaryFa = "اگر تمام کارت‌های زمین را بردارید، یک «سور» (+۵ امتیاز) می‌گیرید. جمع کردن تک‌سرباز با سرباز در صورت فعال بودن ۱۰ امتیاز دارد.",
                    concreteExampleFa = "در حالت کلاسیک ۶۲، از امتیاز ۵۰ به بعد و همچنین در موج آخر، سور جدید دیگر ثبت نمی‌شود.",
                    visualKind = GuideVisualKind.CARD_PAIR_ELEVEN
                ),
                GameGuideStep(
                    stepNumber = 4,
                    badgeFa = "امتیاز",
                    titleFa = "جدول ۲۰ امتیاز هر دست",
                    summaryFa = "اکثریت خاج (۷ یا بیشتر کارت ♣) = ۷ امتیاز، ده خشت (۱۰♦) = ۳، دو گشنیز (۲♣) = ۲، هر آس = ۱ و هر سرباز = ۱ امتیاز.",
                    concreteExampleFa = "اگر در پایان دست ۸ کارت خاج و ده خشت داشته باشید، فقط از این دو مورد ۱۰ امتیاز پایه به دست آورده‌اید.",
                    visualKind = GuideVisualKind.SUIT_POWER_CARDS
                )
            ),
            proTipFa = "سرباز را تا جای ممکن برای جمع کردن کارت‌های «خاج»، «ده خشت» یا «دو گشنیز» نگه دارید، نه برای برداشتن یک تک‌کارت کم‌ارزش.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "روی میز فقط «۴♠»، «۳♣» و «شاه♥» قرار دارد. با «سرباز♦» کدام کارت‌ها جمع می‌شوند؟",
                optionsFa = listOf(
                    "هر سه کارت روی میز و یک سور ثبت می‌شود",
                    "فقط ۴♠ و ۳♣ جمع می‌شوند و شاه♥ روی میز می‌ماند"
                ),
                correctOptionIndex = 1,
                explanationFa = "سرباز تمام کارت‌های عددی و آس را جمع می‌کند، اما بی‌بی (Q) و شاه (K) را برنمی‌دارد؛ بنابراین شاه باقی می‌ماند و سور نمی‌شود."
            )
        ),
        GameQuickGuide(
            gameId = "mensch",
            titleFa = "منچ",
            estimatedReadSeconds = 30,
            goalFa = "اولین نفری باشید که هر ۴ مهره خود را به خانه‌های پایان هم‌رنگ می‌رساند.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "شروع",
                    titleFa = "ورود به زمین با تاس ۶",
                    summaryFa = "برای بیرون آوردن مهره از خانه مبدأ به خانه شروع حتماً باید ۶ بیاورید. وقتی زمینتان خالی است می‌توانید ۳ بار تاس بریزید.",
                    concreteExampleFa = "اگر هیچ مهره‌ای روی مسیر ندارید و ۴ و ۲ بیاورید، فرصت بعدی هم دارید تا بالاخره با ۶ وارد بازی شوید.",
                    visualKind = GuideVisualKind.BOARD_PAWN_PATH
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "جایزه",
                    titleFa = "حرکت ساعت‌گرد و تاس جایزه",
                    summaryFa = "با آوردن ۶ و انجام حرکت، یک تاس جایزه می‌گیرید. اگر قانون سوختن سه تا ۶ پیاپی فعال باشد، ۶ سوم نوبت را می‌سوزاند.",
                    concreteExampleFa = "با یک ۶ مهره جدید بیرون می‌آورید و بلافاصله دوباره تاس می‌ریزید تا فاصله بگیرید.",
                    visualKind = GuideVisualKind.BOARD_PAWN_PATH
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "زدن",
                    titleFa = "زدن حریف و خانه‌های امن",
                    summaryFa = "فرود دقیق روی خانه مهره حریف آن را به مبدأ برمی‌گرداند. اگر «خانه شروع امن» فعال باشد، مهره حریف روی نقطه شروع زده نمی‌شود.",
                    concreteExampleFa = "اگر حریف ۳ خانه جلوتر است و شما تاس ۳ بیاورید، مهره‌اش را می‌زنید و جلو می‌افتید.",
                    visualKind = GuideVisualKind.BOARD_PAWN_PATH
                ),
                GameGuideStep(
                    stepNumber = 4,
                    badgeFa = "پایان",
                    titleFa = "عدد دقیق برای ورود به خانه پایان",
                    summaryFa = "پس از طی ۴۰ خانه اصلی، هر مهره باید با عدد دقیق وارد ۴ خانه پایان شود. دو مهره هم‌رنگ نمی‌توانند روی یک خانه بایستند.",
                    concreteExampleFa = "اگر ۲ خانه تا خانه خالی پایان مانده باشد و تاس ۴ بیاورید، آن مهره فعلاً مجاز به حرکت نیست.",
                    visualKind = GuideVisualKind.BOARD_PAWN_PATH
                )
            ),
            proTipFa = "داشتن حداقل ۲ مهره فعال روی صفحه باعث می‌شود در هر تاس انتخاب‌های ایمن‌تری داشته باشید و با یک زدن عقب نیفتید.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "آیا می‌توانید دو مهره هم‌رنگ خودتان را روی یک خانه مشترک قرار دهید؟",
                optionsFa = listOf(
                    "خیر، دو مهره هم‌رنگ روی یک خانه قرار نمی‌گیرند",
                    "بله، باهم یک دیوار دفاعی می‌سازند"
                ),
                correctOptionIndex = 0,
                explanationFa = "در قوانین کلاسیک منچ جمع‌بازی، هر خانه فقط جای یک مهره است و روی هم گذاشتن دو مهره هم‌رنگ مجاز نیست."
            )
        ),
        GameQuickGuide(
            gameId = "uno",
            titleFa = "اونو",
            estimatedReadSeconds = 30,
            goalFa = "قبل از دیگران تمام کارت‌های دستتان را بازی کنید و امتیاز دست را ببرید.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "تطابق",
                    titleFa = "هم‌رنگ، هم‌عدد یا کارت وحشی",
                    summaryFa = "در هر نوبت کارتی بیندازید که هم‌رنگ یا هم‌عدد/هم‌نماد کارت وسط باشد. اگر حرکت مجاز ندارید، یک کارت از دسته بکشید.",
                    concreteExampleFa = "روی «۵ آبی» می‌توانید «۸ آبی»، «۵ قرمز» یا هر کارت وحشی (تغییر رنگ / +۴) بازی کنید.",
                    visualKind = GuideVisualKind.ACTION_CARD_STACK
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "کارت‌های کنشی",
                    titleFa = "کارت‌های +۲، +۴، برعکس و مسدود",
                    summaryFa = "+۲ و +۴ جریمه کشیدن می‌دهند، «پرش» نوبت نفر بعد را می‌سوزاند و «برعکس» جهت میز را عوض می‌کند (در ۲ نفره مثل پرش).",
                    concreteExampleFa = "در حالت‌های مهمانی و بی‌رحم می‌توانید روی +۲ یک +۲ دیگر بیندازید تا جریمه جمع شود و به نفر بعدی منتقل گردد!",
                    visualKind = GuideVisualKind.ACTION_CARD_STACK
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "تک کارت!",
                    titleFa = "فریاد «اونو!» روی آخرین کارت",
                    summaryFa = "وقتی فقط ۲ کارت دارید و می‌خواهید به ۱ کارت برسید، حتماً دکمه «تک کارت!» را بزنید تا حریفان نتوانند مچتان را بگیرند.",
                    concreteExampleFa = "اگر دکمه «اونو!» را فراموش کنید و حریف مچتان را بگیرد، کارت جریمه به دستتان اضافه می‌شود.",
                    visualKind = GuideVisualKind.ACTION_CARD_STACK
                )
            ),
            proTipFa = "در بازی کلاسیک فقط وقتی کارت +۴ را بی‌خطر بازی کنید که واقعاً هیچ کارت هم‌رنگ زمینه در دست نداشته باشید، وگرنه بلوفتان لو می‌رود!",
            quickCheck = GameGuideQuickCheck(
                questionFa = "در بازی ۲ نفره اونو، کارت «برعکس» (Reverse) چه اثری دارد؟",
                optionsFa = listOf(
                    "نوبت را به حریف می‌دهد و جهت فقط عوض می‌شود",
                    "مثل کارت پرش (Skip) عمل می‌کند و نوبت دوباره به خودتان می‌رسد"
                ),
                correctOptionIndex = 1,
                explanationFa = "در بازی‌های ۲ نفره، با معکوس شدن جهت نوبت از نفر مقابل پریده و دوباره نوبت خودتان می‌شود."
            )
        ),
        GameQuickGuide(
            gameId = "esm_famil",
            titleFa = "اسم و فامیل",
            estimatedReadSeconds = 30,
            goalFa = "با حرف مشترک هر راند سریع‌ترین و خاص‌ترین پاسخ‌ها را بنویسید و بیشترین امتیاز را بگیرید.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "حرف راند",
                    titleFa = "شروع با یک حرف مشترک",
                    summaryFa = "در آغاز هر راند یک حرف فارسی به‌صورت تصادفی و یکسان برای همه بازیکنان انتخاب می‌شود.",
                    concreteExampleFa = "مثلاً با حرف «ش»، باید ستون‌هایی مثل اسم (شهاب)، فامیل (شریفی) و شهر (شیراز) را پر کنید.",
                    visualKind = GuideVisualKind.NOTEBOOK_GRID
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "استاپ",
                    titleFa = "نوشتن سریع و دکمه استاپ",
                    summaryFa = "هرکس ستون‌ها را زودتر تمام کند دکمه «استاپ» را می‌زند تا با رسیدن به حد نصاب یا پایان تایمر، نوشتن برای همه متوقف شود.",
                    concreteExampleFa = "پاسخ‌هایی که با حرف راند شروع نشوند یا نامرتبط باشند در مرحله داوری امتیاز صفر می‌گیرند.",
                    visualKind = GuideVisualKind.NOTEBOOK_GRID
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "امتیاز",
                    titleFa = "۱۰ یکتا، ۵ تکراری، ۰ خالی",
                    summaryFa = "پاسخ درست و یکتا ۱۰ امتیاز، تکراری با بقیه ۵ امتیاز، خالی یا غلط ۰ امتیاز و پاسخ درستِ تنها بازیکن (تک‌نویس) ۲۰ امتیاز دارد.",
                    concreteExampleFa = "اگر فقط شما و علی «شهر: شیراز» بنویسید ۵ امتیاز، اما اگر فقط شما «شهر: شوشتر» بنویسید ۱۰ (یا در صورت خالی بودن بقیه ۲۰) می‌گیرید.",
                    visualKind = GuideVisualKind.NOTEBOOK_GRID
                )
            ),
            proTipFa = "به جای کلمات خیلی مشهور، پاسخ‌های کمتر استفاده‌شده ولی کاملاً درست بنویسید تا به جای ۵ امتیاز، ۱۰ امتیاز کامل بگیرید.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "اگر پاسخ یک ستون شما درست باشد اما دقیقاً یکی دیگر از دوستان همان کلمه را نوشته باشد، چند امتیاز می‌گیرید؟",
                optionsFa = listOf(
                    "۵ امتیاز",
                    "۱۰ امتیاز"
                ),
                correctOptionIndex = 0,
                explanationFa = "پاسخ درست اما تکراری ۵ امتیاز، پاسخ درست و یکتا ۱۰ امتیاز، و پاسخ خالی یا نامعتبر ۰ امتیاز دارد."
            )
        ),
        GameQuickGuide(
            gameId = "spy",
            titleFa = "جاسوس",
            estimatedReadSeconds = 30,
            goalFa = "شهروندان جاسوس را پیدا کنند؛ جاسوس هم تا پایان مخفی بماند یا مکان مخفی را حدس بزند.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "کلمه مخفی",
                    titleFa = "دیدن مکان یا کارت جاسوس",
                    summaryFa = "همه شهروندان یک مکان مشترک فارسی می‌بینند، اما جاسوس فقط می‌داند که «جاسوس» است و باید از گفتگوها سر در بیاورد.",
                    concreteExampleFa = "در حالت‌های کلانتر، جاسوس کور یا مستر وایت، نقش‌های جانبی هیجان‌انگیزتری هم اضافه می‌شود.",
                    visualKind = GuideVisualKind.SPY_LOCATION_CARD
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "گفتگو",
                    titleFa = "پرسش و پاسخ بدون لو دادن کلمه",
                    summaryFa = "بازیکنان از هم سؤال‌هایی درباره آن مکان می‌پرسند. سؤال و جواب باید آن‌قدر دقیق باشد که به شهروند بودن شک نکنید و آن‌قدر مبهم که جاسوس نفهمد!",
                    concreteExampleFa = "برای مکان «هواپیما»، پرسش «آیا صندلی‌ها شماره‌دارند؟» بهتر از «از باند پرواز خوشَت میاد؟» است.",
                    visualKind = GuideVisualKind.SPY_LOCATION_CARD
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "رأی و حدس",
                    titleFa = "رأی‌گیری و شانس آخر جاسوس",
                    summaryFa = "هر زمان می‌توانید رأی‌گیری اتهام را شروع کنید. اگر جاسوس شناسایی شود، هنوز یک شانس پایانی برای حدس مکان (۴ امتیاز) دارد.",
                    concreteExampleFa = "اگر شهروندان جاسوس را بگیرند و حدسش غلط باشد، هر شهروند ۲ امتیاز (و پیشنهاددهنده درست +۱ جایزه) می‌گیرد.",
                    visualKind = GuideVisualKind.SPY_LOCATION_CARD
                )
            ),
            proTipFa = "اگر جاسوس هستید، به جای پاسخ‌های عجیب، روی جواب‌های قبلی دیگران تکیه کنید و سؤال‌هایی بپرسید که درباره بیشتر مکان‌ها صادق باشد.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "اگر شهروندان با رأی‌گیری جاسوس را درست شناسایی کنند، بازی بلافاصله تمام می‌شود؟",
                optionsFa = listOf(
                    "بله، شهروندان بدون شرط می‌برند",
                    "خیر، جاسوس یک شانس نهایی برای حدس زدن مکان مخفی دارد"
                ),
                correctOptionIndex = 1,
                explanationFa = "حتی پس از لو رفتن در رأی‌گیری، جاسوس یک فرصت طلایی برای حدس درست مکان دارد تا پیروزی راند را از آن خود کند."
            )
        ),
        GameQuickGuide(
            gameId = "haft_khabis",
            titleFa = "هفت خبیث",
            estimatedReadSeconds = 35,
            goalFa = "زودتر از بقیه کارت‌های دستتان را خالی کنید و در پایان راند کمترین امتیاز منفی را بگیرید.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "اصول",
                    titleFa = "بازی هم‌خال یا هم‌عدد",
                    summaryFa = "در هر نوبت باید کارتی هم‌خال یا هم‌عدد با کارت وسط بیندازید. کارت «سرباز (J)» وحشی است و خال فعال را تغییر می‌دهد.",
                    concreteExampleFa = "روی «۵ دل» می‌توانید «۹ دل»، «۵ پیک» یا یک «سرباز» بازی کنید و خال دلخواهتان را اعلام نمایید.",
                    visualKind = GuideVisualKind.ACTION_CARD_STACK
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "کارت ویژه",
                    titleFa = "قدرت‌های ۷، ۸، ۱۰، آس و سرباز",
                    summaryFa = "۷ (+۲ جریمه قابل انباشت)، ۸ (نوبت اضافه)، ۱۰ (تغییر جهت)، آس (پرش نفر بعد)، سرباز (تغییر خال) و ۲ (جریمه ۱ کارت هدفمند در صورت فعال بودن).",
                    concreteExampleFa = "اگر حریف «۷ خشت» بیندازد و شما «۷ دل» داشته باشید، می‌توانید جریمه را روی هم بیندازید تا نفر بعدی ۴ کارت بکشد!",
                    visualKind = GuideVisualKind.SUIT_POWER_CARDS
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "تک کارت!",
                    titleFa = "فراموشی تک کارت و جریمه پایانی",
                    summaryFa = "پیش از رسیدن به ۱ کارت دکمه «تک کارت!» را بزنید. در پایان راند، داشتن سرباز در دست امتیاز منفی را ۲ برابر می‌کند!",
                    concreteExampleFa = "هرگز سرباز را بی‌دلیل تا لحظه آخر نگه ندارید؛ چون اگر دیگری دست را ببندد جریمه‌تان دوبرابر می‌شود.",
                    visualKind = GuideVisualKind.ACTION_CARD_STACK
                )
            ),
            proTipFa = "ترکیب «۸» با یک کارت هم‌خال دیگر به شما اجازه می‌دهد دو کارت را در یک نوبت خالی کنید و سرعتتان را دو برابر کنید.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "در قوانین استاندارد هفت خبیث، بازی کردن کارت «۸» چه اثری دارد؟",
                optionsFa = listOf(
                    "نفر بعدی ۲ کارت جریمه می‌کشد",
                    "نوبت اضافه می‌گیرید و دوباره بازی می‌کنید"
                ),
                correctOptionIndex = 1,
                explanationFa = "کارت ۸ به شما نوبت جایزه می‌دهد تا بلافاصله یک کارت هم‌خال یا هم‌عدد دیگر (یا هر کارتی روی ۸ آخر) بیندازید."
            )
        ),
        GameQuickGuide(
            gameId = "codenames",
            titleFa = "کدنیمز",
            estimatedReadSeconds = 35,
            goalFa = "قبل از تیم حریف تمام مأموران رنگی تیم خود را پیدا کنید و از کارت سیاه قاتل دور بمانید.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "کلید رنگی",
                    titleFa = "صفحه ۵×۵ و نقش سرگروه",
                    summaryFa = "روی میز ۲۵ واژه فارسی چیده می‌شود. فقط سرگروه‌ها نقشه کلید رنگی (مأموران قرمز/آبی، ۷ شهروند خنثی و ۱ قاتل سیاه) را می‌بینند.",
                    concreteExampleFa = "در حالت دوتایی همکاری (Duet)، دو بازیکن با دو نقشه کلید نامتقارن مشترکاً ۱۵ مأمور سبز را پیدا می‌کنند.",
                    visualKind = GuideVisualKind.CODENAMES_KEYCARD
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "سرنخ",
                    titleFa = "دادن سرنخ ۱ کلمه‌ای + عدد",
                    summaryFa = "سرگروه فقط یک کلمه فارسی به‌همراه یک عدد می‌دهد تا نشان دهد آن سرنخ به چند واژه از تیمش مربوط است.",
                    concreteExampleFa = "سرنخ «آشپزخانه: ۲» می‌تواند هم‌زمان به «قابلمه» و «چاقو» اشاره کند.",
                    visualKind = GuideVisualKind.CODENAMES_KEYCARD
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "حدس",
                    titleFa = "حدس هم‌تیمی‌ها و کارت قاتل",
                    summaryFa = "تیم حداکثر به اندازه «عدد سرنخ + ۱» فرصت حدس دارد. انتخاب کارت اشتباه نوبت را می‌سوزاند و لمس «کارت سیاه قاتل» باعث باخت فوری می‌شود!",
                    concreteExampleFa = "اگر روی کلمه «شیر» مطمئن نیستید و احتمال می‌دهید قاتل باشد، نوبت را با دکمه پایان حدس ببندید.",
                    visualKind = GuideVisualKind.CODENAMES_KEYCARD
                )
            ),
            proTipFa = "سرگروه‌های حرفه‌ای قبل از ارسال سرنخ، آن را با کارت سیاه قاتل چک می‌کنند تا کوچک‌ترین ارتباط معنایی با قاتل نداشته باشد.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "اگر یک تیم هنگام حدس زدن روی «کارت سیاه قاتل» کلیک کند چه اتفاقی می‌افتد؟",
                optionsFa = listOf(
                    "فقط نوبت آن تیم پایان می‌یابد",
                    "آن تیم بلافاصله بازی را می‌بازد"
                ),
                correctOptionIndex = 1,
                explanationFa = "برخورد با کارت قاتل در حالت کلاسیک تیمی باعث شکست فوری تیم حدس‌زننده و پیروزی تیم مقابل می‌شود."
            )
        ),
        GameQuickGuide(
            gameId = "dots_and_boxes",
            titleFa = "نقطه و خط",
            estimatedReadSeconds = 25,
            goalFa = "با بستن ضلع چهارم مربع‌ها بیشترین تعداد خانه را روی صفحه تصاحب کنید.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "کشیدن خط",
                    titleFa = "اتصال دو نقطه مجاور",
                    summaryFa = "در هر نوبت یک خط افقی یا عمودی خالی بین دو نقطه کنار هم روی صفحه می‌کشید.",
                    concreteExampleFa = "صفحه‌ها در اندازه‌های ۴×۴ تا ۸×۸ قابل انتخاب هستند؛ هرچه صفحه بزرگ‌تر باشد، زنجیره‌ها جذاب‌تر می‌شوند.",
                    visualKind = GuideVisualKind.DOTS_BOX_CLOSE
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "جایزه",
                    titleFa = "بستن ضلع چهارم = امتیاز + نوبت اضافه",
                    summaryFa = "اگر خط شما ضلع چهارم یک مربع را کامل کند، آن خانه به نامتان ثبت می‌شود (۱ امتیاز) و فوراً یک نوبت اضافه می‌گیرید.",
                    concreteExampleFa = "اگر ۵ خانه پشت‌سرهم سه ضلع پر شده داشته باشند، با یک حرکت درست هر ۵ خانه را یکجا می‌بندید!",
                    visualKind = GuideVisualKind.DOTS_BOX_CLOSE
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "تاکتیک",
                    titleFa = "پرهیز از هدیه دادن ضلع سوم",
                    summaryFa = "تا زمانی که خط امن (ضلع اول یا دوم) باقی مانده، هرگز ضلع سوم یک مربع را نکشید تا خانه مفت به حریف ندهید.",
                    concreteExampleFa = "وقتی مجبور به قربانی کردن شدید، کوتاه‌ترین زنجیره ۲ یا ۳ خانه‌ای را به حریف بدهید تا کنترل زنجیره بزرگ‌تر دست شما بماند.",
                    visualKind = GuideVisualKind.DOTS_BOX_CLOSE
                )
            ),
            proTipFa = "در اواخر بازی با تکنیک فداکاری دوخانه آخر یک زنجیره، می‌توانید زنجیره بعدی حریف را مال خود کنید!",
            quickCheck = GameGuideQuickCheck(
                questionFa = "وقتی ضلع چهارم یک مربع را می‌بندید چه اتفاقی می‌افتد؟",
                optionsFa = listOf(
                    "۱ امتیاز می‌گیرید و نوبت بلافاصله به حریف می‌رسد",
                    "۱ امتیاز می‌گیرید و یک نوبت جایزه دیگر هم بازی می‌کنید"
                ),
                correctOptionIndex = 1,
                explanationFa = "هر بار که مربع تازه‌ای بسته شود، علاوه بر ثبت امتیاز، نوبت همچنان نزد شما باقی می‌ماند."
            )
        ),
        GameQuickGuide(
            gameId = "khafashi",
            titleFa = "خفاشی",
            estimatedReadSeconds = 30,
            goalFa = "از ۱ تا ۲۰ را بدون اشتباه بشمارید و همه جابه‌جایی‌ها و مأموریت‌های جنگولک را از حفظ اجرا کنید!",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "جابه‌جایی",
                    titleFa = "دو عدد جابه‌جاشده اولیه",
                    summaryFa = "در شروع بازی دو عدد از ۱ تا ۲۰ با هم جابه‌جا می‌شوند. هر زمان به هر کدام رسیدید باید عدد جفت آن را بگویید!",
                    concreteExampleFa = "مثلاً اگر ۷ و ۱۲ جابه‌جا شوند، در نوبت ۷ باید بگویید «۱۲» و در نوبت ۱۲ باید بگویید «۷».",
                    visualKind = GuideVisualKind.MEMORY_NUMBER_RING
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "شمارش",
                    titleFa = "شمارش سریع ۱ تا ۲۰ با تایمر",
                    summaryFa = "بازیکنان به ترتیب از ۱ تا ۲۰ می‌شمارند (با تایمر کوتاه ۳ یا ۵ ثانیه‌ای). با هر اشتباه یا پایان زمان، دکمه گزارش خطا زده می‌شود.",
                    concreteExampleFa = "در مرحله داوری، پاسخ دقیق مورد انتظار نشان داده می‌شود تا گروه با شفافیت خطا را تأیید یا رد کند.",
                    visualKind = GuideVisualKind.MEMORY_NUMBER_RING
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "حافظه",
                    titleFa = "مأموریت جدید و مخفی‌شدن قوانین قبلی",
                    summaryFa = "هر بار شمارش تا ۲۰ کامل شود، یک مأموریت خنده‌دار («جنگولک») روی عددی اضافه می‌شود و تمام قوانین قبلی رو به پایین (مخفی) برمی‌گردند!",
                    concreteExampleFa = "از دور دوم به بعد هم باید مأموریت تازه را اجرا کنید و هم جابه‌جایی و مأموریت‌های قبلی را از حفظ به یاد داشته باشید.",
                    visualKind = GuideVisualKind.MEMORY_NUMBER_RING
                )
            ),
            proTipFa = "در فاز پیش‌نمایش هر قانون تازه، عدد و حرکت را به‌صورت یک تصویر ذهنی بامزه کنار هم بسازید تا در فشار تایمر ۳ ثانیه‌ای یادتان نرود.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "پس از تمام شدن هر دور شمارش ۱ تا ۲۰، چه اتفاقی برای قوانین قبلی می‌افتد؟",
                optionsFa = listOf(
                    "قوانین قبلی پاک می‌شوند و فقط قانون جدید می‌ماند",
                    "یک مأموریت جدید اضافه می‌شود و قوانین قبلی مخفی (از حفظ) باقی می‌مانند"
                ),
                correctOptionIndex = 1,
                explanationFa = "قوانین روی هم انباشته می‌شوند و برای تقویت هیجان و حافظه، قوانین قبلی رو به پایین برگردانده می‌شوند."
            )
        ),
        GameQuickGuide(
            gameId = "yogi",
            titleFa = "یوگی",
            estimatedReadSeconds = 30,
            goalFa = "تمام کارت‌های حرکتی فعال را هم‌زمان روی بدنتان حفظ کنید و آخرین بازمانده بمانید!",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "کارت",
                    titleFa = "کشیدن کارت حرکتی در هر نوبت",
                    summaryFa = "در نوبتتان یک کارت (در حالت گورو ۲ کارت هم‌زمان) می‌کشید. کارت‌های سبز وضعیت ثابت و نارنجی‌ها تماس بدنی با گوشی یا کارت واقعی هستند.",
                    concreteExampleFa = "ممکن است از شما بخواهد یک انگشتتان را روی گوش بگذارید و هم‌زمان دست دیگرتان را نزدیک شانه نگه دارید.",
                    visualKind = GuideVisualKind.YOGI_POSE_CARDS
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "تثبیت",
                    titleFa = "اجرای حرکت داخل مهلت تایمر",
                    summaryFa = "پیش از اتمام تایمر حرکت (۱۰، ۱۵ یا ۲۰ ثانیه) وضعیت جدید را کنار تمام کارت‌های قبلی خود بگیرید و دکمه تأیید را بزنید.",
                    concreteExampleFa = "کارت‌های قدیمی پاک نمی‌شوند؛ هر نوبت یک محدودیت تازه به حالت‌های قبلی‌تان اضافه می‌شود!",
                    visualKind = GuideVisualKind.YOGI_POSE_CARDS
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "حذف یا جان",
                    titleFa = "گزارش خطا، حالت چندجانه و پیروزی مشترک",
                    summaryFa = "اگر حرکتی بشکند یا تایمر تمام شود، خطا ثبت می‌شود. در کلاسیک بلافاصله حذف می‌شوید؛ در دورهمی چندجانه یک جان کم و جدیدترین کارت حذف می‌شود.",
                    concreteExampleFa = "اگر همه بازماندگان در چالش پایداری مشترک (Sudden Death) دوام بیاورند، پیروزی مشترک ثبت می‌گردد.",
                    visualKind = GuideVisualKind.YOGI_POSE_CARDS
                )
            ),
            proTipFa = "در حالت‌های چندکارته‌تر ابتدا کارت‌های جدید را طوری تنظیم کنید که به کمترین حرکت شانه و دست‌های درگیر قبلی نیاز داشته باشید.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "در حالت «دورهمی چندجانه» (Party Lives) وقتی یک بازیکن خطا می‌کند چه می‌شود؟",
                optionsFa = listOf(
                    "یک جان از دست می‌دهد و فقط جدیدترین کارت او حذف می‌شود تا ادامه دهد",
                    "بلافاصله از کل بازی حذف می‌شود"
                ),
                correctOptionIndex = 0,
                explanationFa = "در حالت دورهمی چندجانه بازیکنان ۲ یا ۳ جان دارند و با هر خطای تأییدشده تنها جدیدترین محدودیتشان برداشته می‌شود."
            )
        ),
        GameQuickGuide(
            gameId = "pantomime",
            titleFa = "پانتومیم",
            estimatedReadSeconds = 35,
            goalFa = "با اجرای بی‌کلام و خلاقانه واژگان فارسی در ۲ تا ۴ تیم، امتیاز بیشتری نسبت به رقیبان کسب کنید.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "انتخاب",
                    titleFa = "انتخاب دسته‌بندی و سطح امتیاز",
                    summaryFa = "در شروع هر نوبت، تیم فعال یکی از دسته‌های فعال و سختی کلمه را برمی‌گزیند: ساده (۱ امتیاز)، متوسط (۲ امتیاز) یا سخت (۳ امتیاز).",
                    concreteExampleFa = "اگر روی «ضرب‌المثل و اصطلاحات» سخت بزنید، با حدس درست ۳ امتیاز می‌گیرید و تایمر بیشتری هم خواهید داشت.",
                    visualKind = GuideVisualKind.THEATER_SPOTLIGHT_MASKS
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "اجرا",
                    titleFa = "دیدن مخفی واژه و شروع تایمر",
                    summaryFa = "ابتدا فقط اجراکننده واژه را می‌بیند و در صورت فعال بودن قانون می‌تواند یک بار آن را عوض کند؛ سپس تایمر شروع می‌شود و باید بدون صحبت اجرا کند.",
                    concreteExampleFa = "در حالت گوشی‌گردانی، واژه هنگام اجرا پشت دکمه نمایش پنهان می‌ماند تا تیم حریف آن را نبیند.",
                    visualKind = GuideVisualKind.THEATER_SPOTLIGHT_MASKS
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "ثبت امتیاز",
                    titleFa = "حدس درست، خطا یا پایان زمان",
                    summaryFa = "صحبت‌کردن یا نوشتن خطا محسوب می‌شود و پرشدن سقف خطا نوبت را می‌سوزاند. پس از پایان دورها، تیم برتر و بهترین اجراکننده (MVP) مشخص می‌شوند.",
                    concreteExampleFa = "هم‌تیمی‌ها هر چقدر سریع‌تر «حدس درست!» را ثبت کنند، امتیاز واژه بی‌دردسر به حساب تیم می‌آید.",
                    visualKind = GuideVisualKind.THEATER_SPOTLIGHT_MASKS
                )
            ),
            proTipFa = "ابتدا با اشاره تعداد کلمات را نشان دهید و سپس با کلیدواژه اصلی شروع کنید تا زمانتان روی جزئیات هدر نرود!",
            quickCheck = GameGuideQuickCheck(
                questionFa = "اجراکننده چه زمانی می‌تواند از تعویض یک‌باره واژه استفاده کند؟",
                optionsFa = listOf(
                    "فقط پیش از شروع تایمر و حداکثر یک بار در هر نوبت",
                    "هر چند بار که خواست در وسط اجرا"
                ),
                correctOptionIndex = 0,
                explanationFa = "تعویض واژه فقط در مرحله پیش‌نمایش اجراکننده (پیش از شروع تایمر) و حداکثر یک بار در هر نوبت مجاز است."
            )
        ),
        GameQuickGuide(
            gameId = "snakes_and_ladders",
            titleFa = "مار و پله",
            estimatedReadSeconds = 30,
            goalFa = "با تاس‌ریختن روی صفحه مارپیچی ۱۰×۱۰ زودتر از همه مهره خود را به خانه ۱۰۰ برسانید.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "حرکت",
                    titleFa = "مسیر مارپیچی ۱ تا ۱۰۰ و تاس ۶",
                    summaryFa = "مسیر از گوشه پایین-چپ (خانه ۱) به صورت مارپیچی تا گوشه بالا-چپ (خانه ۱۰۰) بالا می‌رود. پله‌ها شما را به بالا می‌برند و مارها به پایین سر می‌خورند.",
                    concreteExampleFa = "اگر روی خانه ۲۸ بایستید، پله بزرگ شما را یک‌باره تا خانه ۸۴ بالا می‌برد! آوردن سه ۶ پیاپی هم نوبت را می‌سوزاند.",
                    visualKind = GuideVisualKind.SNAKES_AND_LADDERS_BOARD
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "چالشی",
                    titleFa = "۸ خانه ویژه حالت چالشی دورهمی",
                    summaryFa = "در حالت «چالشی دورهمی» چهار نوع خانه ویژه فعال می‌شوند: سپر ضد مار (حداکثر ۲ سپر)، تاس جایزه، جابه‌جایی تاکتیکی با یک حریف و توقف یک نوبت.",
                    concreteExampleFa = "اگر سپر داشته باشید و روی سر مار فرود بیایید، سپر به‌صورت خودکار مصرف می‌شود و در همان خانه می‌مانید!",
                    visualKind = GuideVisualKind.SNAKES_AND_LADDERS_BOARD
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "پایان",
                    titleFa = "رسیدن دقیق به خانه ۱۰۰",
                    summaryFa = "در قانون «برگشت از ۱۰۰» عدد اضافی تاس مهره را به عقب برمی‌گرداند؛ در «توقف برای عدد دقیق» تا آوردن عدد دقیق در جای خود می‌مانید.",
                    concreteExampleFa = "روی خانه ۹۸ اگر تاس ۵ بیاورید، در قانون برگشت به خانه ۹۷ می‌روید.",
                    visualKind = GuideVisualKind.SNAKES_AND_LADDERS_BOARD
                )
            ),
            proTipFa = "در حالت چالشی دورهمی، خانه «جابه‌جایی تاکتیکی» را وقتی عقب هستید با نفر اول استفاده کنید تا نتیجه بازی زیر و رو شود!",
            quickCheck = GameGuideQuickCheck(
                questionFa = "اگر در حالت چالشی دورهمی سپر ضد مار داشته باشید و روی سر یک مار فرود بیایید چه می‌شود؟",
                optionsFa = listOf(
                    "سپر مصرف می‌شود و از سر خوردن روی مار در امان می‌مانید",
                    "هم به دم مار می‌روید و هم سپرتان از بین می‌رود"
                ),
                correctOptionIndex = 0,
                explanationFa = "سپر ضد مار به‌صورت خودکار یک نیش مار را خنثی می‌کند و مهره شما را روی همان خانه نگه می‌دارد."
            )
        ),
        GameQuickGuide(
            gameId = "sher_yadet_nare",
            titleFa = "شعر یادت نره",
            estimatedReadSeconds = 30,
            goalFa = "ابیات کلاسیک ادب فارسی را با دقت و پشتکار کامل کنید تا بیشترین امتیاز را بگیرید.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "دو حالت",
                    titleFa = "۴گزینه‌ای رقابتی یا خواندن شفاهی",
                    summaryFa = "در حالت ۴گزینه‌ای رقابتی عبارت جاافتاده را از میان ۴ گزینه می‌یابید. در حالت دورهمی و خواندن شفاهی ادامه بیت را در جمع می‌خوانید و گروه داوری می‌کند.",
                    concreteExampleFa = "«بنی‌آدم اعضای یکدیگرند / که در آفرینش ز یک «......» » — گزینه درست: گوهرند.",
                    visualKind = GuideVisualKind.ILLUMINATED_POETRY_DIVAN
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "راهنما",
                    titleFa = "راهنمای ۵۰/۵۰ و سرنخ ادبی",
                    summaryFa = "هر بازیکن در شروع ۲ راهنما دارد. در حالت ۴گزینه‌ای ۲ گزینه نادرست حذف می‌شوند و در حالت شفاهی سرنخ ادبی و حرف نخست آشکار می‌شود (با ۷۰٪ امتیاز بیت).",
                    concreteExampleFa = "در بیت ۲۰ امتیازی اگر با راهنما درست پاسخ دهید، ۱۴ امتیاز پایه به جای ۲۰ امتیاز می‌گیرید.",
                    visualKind = GuideVisualKind.ILLUMINATED_POETRY_DIVAN
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "امتیاز",
                    titleFa = "سختی پلکانی و پاداش زنجیره",
                    summaryFa = "دور اول ابیات آشنا (۱۰ امتیاز)، دور دوم متوسط (۲۰ امتیاز) و از دور سوم چالشی (۳۰ امتیاز) نمایش داده می‌شوند. از دومین پاسخ درست پیاپی +۵ امتیاز زنجیره می‌گیرید.",
                    concreteExampleFa = "سه پاسخ درست پیاپی روی ابیات آشنا، متوسط و چالشی بدون راهنما ۷۰ امتیاز می‌سازد!",
                    visualKind = GuideVisualKind.ILLUMINATED_POETRY_DIVAN
                )
            ),
            proTipFa = "راهنمای ۵۰/۵۰ را برای دورهای سوم به بعد (ابیات چالشی ۳۰ امتیازی) نگه دارید تا بیشترین سود امتیازی را ببرید.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "اگر روی یک بیت ۲۰ امتیازی از راهنمای ۵۰/۵۰ استفاده کنید و درست پاسخ دهید، چند امتیاز پایه می‌گیرید؟",
                optionsFa = listOf(
                    "۱۴ امتیاز (۷۰٪ امتیاز بیت)",
                    "۲۰ امتیاز کامل"
                ),
                correctOptionIndex = 0,
                explanationFa = "استفاده از راهنما در «شعر یادت نره» باعث دریافت ۷۰٪ امتیاز پایه بیت می‌شود (۷ از ۱۰، ۱۴ از ۲۰، و ۲۱ از ۳۰)."
            )
        ),
        GameQuickGuide(
            gameId = "tajer_shahr",
            titleFa = "مونوپولی",
            estimatedReadSeconds = 35,
            goalFa = "با خرید شهرهای ایران، تکمیل انحصارهای رنگی و ساخت کاروانسرا، آخرین تاجر باقی‌مانده یا ثروتمندترین بازیکن شوید.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "حرکت",
                    titleFa = "تخته ۴۰‌خانه‌ای و قانون جفت‌آوردن",
                    summaryFa = "در هر نوبت ۲ تاس می‌ریزید و با عبور از خانه شروع پاداش ۲۰۰ سکه می‌گیرید. آوردن جفت یک تاس جایزه می‌دهد اما ۳ جفت پیاپی شما را به زندان می‌فرستد.",
                    concreteExampleFa = "روی تخته ۴ گوشه ویژه، ۲۲ شهر ایرانی، ۴ ایستگاه قطار و ۲ شرکت خدماتی قرار دارد.",
                    visualKind = GuideVisualKind.PERSIAN_BAZAAR_BOARD
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "انحصار",
                    titleFa = "اجاره ۲ برابری و ساخت متوازن",
                    summaryFa = "وقتی هر دو شهر یک گروه رنگی را داشته باشید و هیچ‌کدام در رهن نباشند، اجاره پایه ۲ برابر می‌شود و می‌توانید به‌صورت متوازن تا ۴ خانه و سپس ۱ کاروانسرا بسازید.",
                    concreteExampleFa = "رشت و ساری هر دو در گروه قهوه‌ای هستند؛ با خرید هر دو، اجاره رشت از ۶ به ۱۲ سکه می‌رسد.",
                    visualKind = GuideVisualKind.PERSIAN_BAZAAR_BOARD
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "بدهی",
                    titleFa = "رهن، پرداخت بدهی و پایان بازی",
                    summaryFa = "در کمبود نقدینگی می‌توانید خانه‌ها را به نصف قیمت بفروشید یا املاک بدون ساختمان را رهن بگذارید (فک رهن با ۱۱۰٪). در پایان سقف دورها، دارایی خالص برنده را تعیین می‌کند.",
                    concreteExampleFa = "فک رهن ملک ۱۰۰ سکه‌ای (مبلغ رهن ۵۰ سکه) برابر ۵۵ سکه است.",
                    visualKind = GuideVisualKind.PERSIAN_BAZAAR_BOARD
                )
            ),
            proTipFa = "همیشه کمی نقدینگی ذخیره نگه دارید تا با فرود روی شهرهای گران (مثل شیراز، اصفهان و تهران) مجبور به رهن یا فروش خانه نشوید.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "اگر هر دو شهر یک گروه رنگی را داشته باشید اما هنوز خانه‌ای نساخته باشید، اجاره پایه چند برابر می‌شود؟",
                optionsFa = listOf(
                    "۲ برابر می‌شود (اگر هیچ‌کدام در رهن نباشد)",
                    "تغییری نمی‌کند"
                ),
                correctOptionIndex = 0,
                explanationFa = "مالکیت کامل یک جفت هم‌رنگ بدون ملک رهنی، اجاره پایه هر دو شهر را ۲ برابر می‌کند و امکان ساخت خانه و کاروانسرا را باز می‌کند."
            )
        ),
        GameQuickGuide(
            gameId = "chess",
            titleFa = "شطرنج",
            estimatedReadSeconds = 35,
            goalFa = "شاه حریف را کیش و مات کنید یا در گونه‌های ساعت‌دار با مدیریت زمان برنده شوید.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "حرکت",
                    titleFa = "صفحه ۸×۸ و راهنمای حرکات مجاز",
                    summaryFa = "سفید بازی را شروع می‌کند. با لمس هر مهره خود، نقاط طلایی تمام خانه‌های مجاز و حلقه‌های رنگی مهره‌های قابل‌زدن را نشان می‌دهند.",
                    concreteExampleFa = "مهره آچمز (پین‌شده) تنها مجاز به حرکت‌هایی است که شاه را در معرض کیش قرار ندهد.",
                    visualKind = GuideVisualKind.CHESS_BOARD_ROYAL
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "ویژه",
                    titleFa = "قلعه‌رفتن، آن‌پاسان و ترفیع",
                    summaryFa = "قلعه‌رفتن کوتاه و بلند (در کلاسیک و شطرنج ۹۶۰)، گرفتن در عبور (آن‌پاسان) و ترفیع سرباز به وزیر، رخ، فیل یا اسب کاملاً پشتیبانی می‌شوند.",
                    concreteExampleFa = "وقتی سرباز سفید به ردیف ۸ برسد، پنجره انتخاب مهره ترفیع نمایش داده می‌شود.",
                    visualKind = GuideVisualKind.CHESS_BOARD_ROYAL
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "گونه‌ها",
                    titleFa = "۴ گونه بازی و ساعت زنده",
                    summaryFa = "بین کلاسیک (بدون زمان)، بلیتس سریع (۳ دقیقه + ۲ ثانیه)، رپید (۱۰ دقیقه) و شطرنج ۹۶۰ / فیشر انتخاب کنید.",
                    concreteExampleFa = "در شطرنج ۹۶۰ چیدمان ردیف اول به‌صورت تصادفی و قانونی تولید می‌شود اما دو فیل همیشه ناهم‌رنگ و شاه بین دو رخ است.",
                    visualKind = GuideVisualKind.CHESS_BOARD_ROYAL
                ),
                GameGuideStep(
                    stepNumber = 4,
                    badgeFa = "پایان",
                    titleFa = "کیش و مات و قوانین تساوی",
                    summaryFa = "علاوه بر مات، تمام حالات تساوی شامل پات، کمبود مهره، قانون ۵۰ حرکت، تکرار سه‌باره وضعیت و توافق دو طرف اعمال می‌شوند.",
                    concreteExampleFa = "در وضعیت K+B مقابل K یا دو فیل هم‌رنگ، بازی به‌طور خودکار مساوی اعلام می‌شود.",
                    visualKind = GuideVisualKind.CHESS_BOARD_ROYAL
                )
            ),
            proTipFa = "در آغاز بازی روی کنترل مرکز صفحه (خانه‌های d4، e4، d5 و e5)، توسعه سریع اسب و فیل و قلعه‌رفتن برای ایمنی شاه تمرکز کنید.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "آیا هنگام عبور شاه از خانه تحت حمله حریف می‌توان قلعه‌رفت؟",
                optionsFa = listOf(
                    "بله، فقط خانه مقصد نباید کیش باشد",
                    "خیر، شاه نباید در کیش باشد و از خانه تحت حمله هم عبور نکند"
                ),
                correctOptionIndex = 1,
                explanationFa = "طبق قوانین رسمی فیده، در قلعه‌رفتن نه خانه شروع، نه خانه‌های عبوری و نه خانه مقصد شاه نباید توسط حریف تهدید شوند."
            )
        ),
        GameQuickGuide(
            gameId = "battleship",
            titleFa = "نبرد دریایی",
            estimatedReadSeconds = 30,
            goalFa = "پیش از آنکه حریف ناوگان شما را غرق کند، تمام کشتی‌های دشمن را کشف و منهدم کنید.",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "چیدمان",
                    titleFa = "ناوگان خود را مخفیانه بچینید",
                    summaryFa = "کشتی‌ها را افقی یا عمودی روی صفحه دریا بگذارید یا از دکمه «تصادفی» استفاده کنید. در بازی دو نفره روی یک گوشی، پرده حریم خصوصی از لو رفتن ناوگان جلوگیری می‌کند.",
                    concreteExampleFa = "در حالت «بدون چسبیدن کشتی‌ها»، هیچ دو کشتی حتی از گوشه هم تماس ندارند.",
                    visualKind = GuideVisualKind.BATTLESHIP_NAVAL_RADAR
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "شلیک",
                    titleFa = "اصابت برابر است با شلیک جایزه!",
                    summaryFa = "با لمس یک خانه روی دریای دشمن شلیک کنید. هر اصابت یک نوبت جایزه می‌دهد و غرق شدن هر کشتی تمام بدنه آن را آشکار می‌کند.",
                    concreteExampleFa = "در حالت بدون چسبیدن، آب‌های اطراف کشتی غرق‌شده به‌طور خودکار پاک‌سازی می‌شوند.",
                    visualKind = GuideVisualKind.BATTLESHIP_NAVAL_RADAR
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "گونه‌ها",
                    titleFa = "۴ گونه تاکتیکی و جذاب",
                    summaryFa = "بین کلاسیک ۱۰×۱۰، سریع ۸×۸، رگباری (شلیک هم‌زمان به تعداد کشتی‌های سالم) و رادار سونار (۲ اسکن ۳×۳) انتخاب کنید.",
                    concreteExampleFa = "اسکن سونار فقط تعداد خانه‌های دارای کشتی در ناحیه ۳×۳ را نشان می‌دهد و مکان دقیق را لو نمی‌دهد.",
                    visualKind = GuideVisualKind.BATTLESHIP_NAVAL_RADAR
                )
            ),
            proTipFa = "کشتی‌ها را کنار هم نگذار و الگوی شطرنجی (یک‌درمیان) را برای پیدا کردن سریع‌تر کشتی‌های بزرگ حریف امتحان کن.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "در گونه کلاسیک، اگر شلیک شما به یک کشتی دشمن اصابت کند چه می‌شود؟",
                optionsFa = listOf(
                    "بلافاصله یک شلیک جایزه می‌گیرید",
                    "نوبت فوراً به حریف منتقل می‌شود"
                ),
                correctOptionIndex = 0,
                explanationFa = "در نبرد دریایی کلاسیک، سریع و رادار سونار هر اصابت یک شلیک جایزه می‌دهد؛ فقط در گونه رگباری (Salvo) پس از پرتاب کل رگبار نوبت عوض می‌شود."
            )
        ),
        GameQuickGuide(
            gameId = "football",
            titleFa = "فوتبال انگشتی",
            estimatedReadSeconds = 25,
            goalFa = "با کشیدن و پرتاب مهره‌های تیم خود، توپ را از خط دروازه حریف عبور دهید و قهرمان استادیوم شوید!",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "نشانه",
                    titleFa = "به عقب بکشید، نشانه بگیرید و شوت کنید",
                    summaryFa = "روی هر مهره تیم خود لمس کنید، به سمت مخالف مسیر دلخواه بکشید و رها کنید. اگر پشیمان شدید، انگشت را روی مرکز مهره برگردانید.",
                    concreteExampleFa = "حلقه قدرت از سبز (ضربه آرام) به زرد و قرمز (شوت پرقدرت) تغییر رنگ می‌دهد.",
                    visualKind = GuideVisualKind.FOOTBALL_CAP_PITCH
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "قانون کلیدی",
                    titleFa = "خطای گل مستقیم از ضربه شروع",
                    summaryFa = "در ضربه شروع مسابقه و پس از هر گل، نمی‌توانید مستقیماً توپ را وارد دروازه حریف کنید! همچنین کل بدنه توپ باید از خط دروازه عبور کند.",
                    concreteExampleFa = "اگر در ضربه شروع مستقیماً گل بزنید، گل مردود شده، چیدمان ریست می‌شود و نوبت به حریف می‌رسد.",
                    visualKind = GuideVisualKind.FOOTBALL_CAP_PITCH
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "گونه‌ها",
                    titleFa = "۴ گونه پرهیجان و ۳ آرایش",
                    summaryFa = "کلاسیک (۴ مهره، ۲ گل)، حرفه‌ای (۵ مهره، ۳ گل)، مسابقه ۲ دقیقه‌ای با گل طلایی، و زمین یخی لیز با آرایش‌های ۱-۲-۱، ۱-۱-۲ و ۲-۱-۱.",
                    concreteExampleFa = "در گونه زمین یخی اصطکاک بسیار کمتر است و توپ و مهره‌ها برای شوت‌های بانکی جذاب سر می‌خورند!",
                    visualKind = GuideVisualKind.FOOTBALL_CAP_PITCH
                )
            ),
            proTipFa = "روی ضربه شروع به‌جای شوت مستقیم به دروازه، توپ را با زاویه به کناره‌های زمین حریف بفرستید تا هم خطا ندهید و هم حمله بعدی خود را بسازید.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "اگر در ضربه شروع مسابقه توپ مستقیماً وارد دروازه حریف شود چه اتفاقی می‌افتد؟",
                optionsFa = listOf(
                    "گل حساب می‌شود و یک امتیاز می‌گیرید",
                    "خطای ضربه شروع اعلام شده، گل حساب نمی‌شود و نوبت به حریف می‌رسد"
                ),
                correctOptionIndex = 1,
                explanationFa = "در فوتبال انگشتی، گل مستقیم از ضربه شروع خطاست؛ زمین به چیدمان شروع بازمی‌گردد و حریف بازی را آغاز می‌کند."
            )
        ),
        GameQuickGuide(
            gameId = "bluff",
            titleFa = "بلوف",
            estimatedReadSeconds = 25,
            goalFa = "با زیرکی و فریب به‌موقع، زودتر از همه تمام کارت‌های دستتان را خالی کنید و مچ حریفان دروغگو را بگیرید!",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "ادعا",
                    titleFa = "۱ تا ۴ کارت رو‌به‌پایین بگذارید",
                    summaryFa = "در کلاسیک ایرانی، شروع‌کننده دور هر رتبه‌ای (آس تا شاه) را انتخاب می‌کند. نفرات بعدی باید همان رتبه را ادعا کنند، «پاس» بدهند یا «بلوف!» بزنند.",
                    concreteExampleFa = "می‌توانید ۲ کارت بگذارید و بگویید «۲ تا سرباز» — حتی اگر فقط یکی یا هیچ‌کدام سرباز نباشند!",
                    visualKind = GuideVisualKind.BLUFF_DECK_REVEAL
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "بلوف!",
                    titleFa = "رو شدن آخرین دسته",
                    summaryFa = "با زدن دکمه «بلوف!» فقط آخرین دسته گذاشته‌شده برگردانده می‌شود. اگر حتی ۱ کارت ناهماهنگ باشد، دروغگو کل دسته وسط را برمی‌دارد؛ اگر همه درست باشند، خود شما کل دسته را برمی‌دارید!",
                    concreteExampleFa = "اگر خودتان ۳ سرباز در دست دارید و حریف ادعای «۲ تا سرباز» کند، چون بیش از ۴ سرباز در دسته‌کارت نیست، حتماً بلوف زده است!",
                    visualKind = GuideVisualKind.BLUFF_DECK_REVEAL
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "قوانین ویژه",
                    titleFa = "سوختن دسته و محافظت دست آخر",
                    summaryFa = "اگر همه بازیکنان دیگر پاس بدهند، دسته وسط می‌سوزد و آخرین بازی‌کننده دور جدید را شروع می‌کند. همچنین در آخرین دست هر بازیکن، نفر بعدی یک فرصت نهایی برای «بلوف!» زدن دارد.",
                    concreteExampleFa = "در گونه «صعودی پشت‌سرهم» رتبه به‌صورت خودکار A → 2 → ... → K پیش می‌رود و در گونه «سریع ۳۲ کارتی» فقط کارت‌های ۷ تا آس استفاده می‌شوند.",
                    visualKind = GuideVisualKind.BLUFF_DECK_REVEAL
                )
            ),
            proTipFa = "شمارش کارت‌ها طلایی‌ترین مهارت در بلوف است! اگر تعداد کارت‌های یک رتبه در دست شما + ادعای حریف بیش از ۴ شود، بدون تردید دکمه «بلوف!» را بزنید.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "اگر روی آخرین دسته «بلوف!» بزنید و همه کارت‌های آن دسته با ادعا مطابقت داشته باشند چه می‌شود؟",
                optionsFa = listOf(
                    "دسته وسط می‌سوزد و بازی ادامه می‌یابد",
                    "شما (چالش‌کننده) کل دسته وسط را برمی‌دارید و حریف دور جدید را شروع می‌کند"
                ),
                correctOptionIndex = 1,
                explanationFa = "وقتی بازیکن متهم راست گفته باشد، جریمه اشتباه به عهده چالش‌کننده است و کل دسته وسط به دست او اضافه می‌شود."
            )
        ),
        GameQuickGuide(
            gameId = "trivia",
            titleFa = "اطلاعات عمومی",
            estimatedReadSeconds = 20,
            goalFa = "در استیج طلایی مسابقه به سوالات ۴ گزینه‌ای فارسی در ۸ موضوع پاسخ دهید، از ۳ راهنمای کلاسیک بهره ببرید و صدرنشین جدول شوید!",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "سرعت و زنجیره",
                    titleFa = "پاسخ درست، سریع و پیاپی!",
                    summaryFa = "هر پاسخ درست ۱۰۰ امتیاز پایه + تا +۵۰ پاداش سرعت + پاداش زنجیره (Streak Bonus) می‌گیرد. در ۵ سوال آخر گونه سرعتی امتیازها دوبرابر می‌شوند!",
                    concreteExampleFa = "۳ پاسخ درست پیاپی در ۴ ثانیه اول از یک سوال کلاسیک نزدیک ۱۸۵ امتیاز به شما می‌دهد.",
                    visualKind = GuideVisualKind.TRIVIA_QUIZ_STAGE
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "۳ راهنما",
                    titleFa = "۵۰/۵۰، زمان اضافه و تعویض",
                    summaryFa = "در طول هر مسابقه، یک بار می‌توانید دو گزینه غلط را خط بزنید (۵۰/۵۰)، ۱۰ ثانیه زمان اضافه بگیرید (+۱۰ ثانیه)، یا سوال را عوض کنید.",
                    concreteExampleFa = "در سوال‌های سخت‌تر، ترکیب ۵۰/۵۰ و +۱۰ ثانیه شانس زنجیره پاسخ درستتان را حفظ می‌کند.",
                    visualKind = GuideVisualKind.TRIVIA_QUIZ_STAGE
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "۴ گونه",
                    titleFa = "کلاسیک، بقا، سرعتی و موضوعی",
                    summaryFa = "در حالت بقا با ۳ جان هر اشتباه یک قلب کم می‌کند و در حالت انتخاب موضوعی، هر دور موضوع سوال بعدی از ۳ کارت انتخاب می‌شود.",
                    concreteExampleFa = "در شبکه محلی پاسخ همه بازیکنان هم‌زمان ثبت و تا پایان تایمر یا پاسخ همه پنهان می‌ماند!",
                    visualKind = GuideVisualKind.TRIVIA_QUIZ_STAGE
                )
            ),
            proTipFa = "راهنمای ۵۰/۵۰ را برای سوال‌های ۳ ستاره (سخت) و به‌ویژه ۵ سوال آخر دوبرابر گونه سرعتی نگه دارید!",
            quickCheck = GameGuideQuickCheck(
                questionFa = "در گونه «سرعتی ۸ ثانیه‌ای» امتیاز ۵ سوال آخر چند برابر است؟",
                optionsFa = listOf(
                    "همان ۱ برابر عادی",
                    "۲ برابر (امتیاز دوبرابر!)"
                ),
                correctOptionIndex = 1,
                explanationFa = "در ۵ سوال پایانی گونه سرعتی، تمام امتیاز پایه، سرعت و زنجیره ۲ برابر محاسبه می‌شوند!"
            )
        ),
        GameQuickGuide(
            gameId = "gol_ya_pooch",
            titleFa = "گل یا پوچ",
            estimatedReadSeconds = 20,
            goalFa = "گُل طلایی را در یکی از مشت‌ها پنهان کنید و ذهن حریف را بخوانید تا زودتر به ۴ امتیاز (دوئل کلاسیک) یا ۷ امتیاز (دوئل حرفه‌ای و تیمی اصیل) برسید!",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "پنهان کردن",
                    titleFa = "انتخاب مخفیانه مشت",
                    summaryFa = "پنهان‌کننده گُل طلایی را مخفیانه در یکی از مشت‌هایش قرار می‌دهد؛ هیچ‌کس جز او و هم‌تیمی‌هایش تا لحظه باز شدن دست جای گُل را نمی‌بیند.",
                    concreteExampleFa = "در دوئل ۲ نفره بین دست چپ و راست، و در حالت تیمی اصیل بین ۴ یا ۶ دست تیم پنهان‌کننده انتخاب می‌کنید.",
                    visualKind = GuideVisualKind.GOL_YA_POOCH_HANDS
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "حدس و امتیاز",
                    titleFa = "درست یا اشتباه؟",
                    summaryFa = "در دوئل کلاسیک ۴ امتیازی: حدس درست (+۱ برای حدس‌زننده)، حدس اشتباه (+۱ برای پنهان‌کننده). بعد از هر حدس جای پنهان‌کننده و حدس‌زننده عوض می‌شود!",
                    concreteExampleFa = "در دوئل حرفه‌ای ۷ امتیازی هر بازیکن ۱ «تک‌ضرب طلایی ×۲» دارد که برد یا باخت آن حدس را ۲ امتیازی می‌کند.",
                    visualKind = GuideVisualKind.GOL_YA_POOCH_HANDS
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "تیمی ایرانی",
                    titleFa = "پوچ‌کنی و قانون شاه‌گُل",
                    summaryFa = "در حالت تیمی اصیل (۲×۲ و ۳×۳) می‌توانید دست‌های خالی را «پوچ‌کنی» کنید؛ اگر تصادفاً دستِ گُل را بزنید حریف +۱ می‌گیرد. امتیاز آخر (شاه‌گُل) فقط با حدس یا دفاع مستقیم ثبت می‌شود.",
                    concreteExampleFa = "وقتی حریف ۶ امتیاز دارد، اگر در پوچ‌کنی اشتباه کنید حریف به امتیاز ۷ نمی‌رسد تا زمانی که مستقیماً اعلام گُل یا دفاع کند!",
                    visualKind = GuideVisualKind.GOL_YA_POOCH_HANDS
                )
            ),
            proTipFa = "اگر گل دست توست، با حدس اشتباه حریف یک امتیاز می‌گیری.",
            quickCheck = GameGuideQuickCheck(
                questionFa = "در دوئل کلاسیک ۴ امتیازی، بعد از هر حدس چه اتفاقی می‌افتد؟",
                optionsFa = listOf(
                    "هر کس امتیاز گرفته پنهان‌کننده می‌ماند",
                    "جای پنهان‌کننده و حدس‌زننده عوض می‌شود"
                ),
                correctOptionIndex = 1,
                explanationFa = "در دوئل کلاسیک، پس از هر حدس (درست یا اشتباه) نقش پنهان‌کننده و حدس‌زننده جابه‌جا می‌شود!"
            )
        ),
        GameQuickGuide(
            gameId = "daberna",
            titleFa = "دبرنا",
            estimatedReadSeconds = 20,
            goalFa = "اعداد خارج‌شده از کیسه مهره‌های چوبی ۱ تا ۹۰ را روی کارت اصیل ۳×۹ خود مهره بگذارید و زودتر از همه تک‌خط، دوخط و دبرنا بگیرید!",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "کارت ۳×۹",
                    titleFa = "آشنایی با کارت اصیل ایرانی",
                    summaryFa = "هر کارت ۳ ردیف و ۹ ستون دارد: ستون اول ۱ تا ۹، ستون‌های بعدی ده‌دهی و ستون آخر ۸۰ تا ۹۰. هر ردیف دقیقاً ۵ عدد و ۴ خانه خالی تزیینی دارد.",
                    concreteExampleFa = "در گونه سریع ۶۰ مهره‌ای، کارت فشرده ۳×۶ با ۱۲ عدد برای دست‌های کوتاه و پرهیجان دارید.",
                    visualKind = GuideVisualKind.DABERNA_LOTTO_BOARD
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "مهره‌گذاری",
                    titleFa = "دستی یا خودکار!",
                    summaryFa = "با خروج هر مهره چوبی، در حالت دستی خودتان روی عدد بزنید تا مهره یاقوتی روی آن بنشیند؛ در حالت خودکار اعداد منطبق خودشان علامت می‌خورند.",
                    concreteExampleFa = "در حالت چندکارته حرفه‌ای می‌توانید هم‌زمان ۲ یا ۳ کارت را با تب‌های بالای کارت مدیریت کنید.",
                    visualKind = GuideVisualKind.DABERNA_LOTTO_BOARD
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "جوایز",
                    titleFa = "تک‌خط، دوخط و دبرنا",
                    summaryFa = "۱ ردیف کامل = تک‌خط (+۱ امتیاز)، ۲ ردیف کامل روی یک کارت = دوخط (+۲ امتیاز)، و تمام ۱۵ عدد یک کارت = دبرنا (+۵ امتیاز و برد بازی!).",
                    concreteExampleFa = "در «حالت کیسه مهره‌کشی دورهمی»، گوشی تبدیل به کیسه مهره ۱ تا ۹۰ و جدول مرجع برای بازی با کارت‌های کاغذی خانواده می‌شود!",
                    visualKind = GuideVisualKind.DABERNA_LOTTO_BOARD
                )
            ),
            proTipFa = "مهره را قبل از پایان نوبت علامت بزن و به‌محض کامل شدن ردیف دکمه «تک‌خط!» یا «دبرنا!» را بزن!",
            quickCheck = GameGuideQuickCheck(
                questionFa = "در یک کارت دبرنای اصیل ۳×۹ چند عدد وجود دارد؟",
                optionsFa = listOf(
                    "۱۵ عدد (۵ عدد در هر ردیف)",
                    "۲۷ عدد (۹ عدد در هر ردیف)"
                ),
                correctOptionIndex = 0,
                explanationFa = "هر کارت اصیل ایرانی دقیقاً ۱۵ عدد یکتا (۵ عدد در هر یک از ۳ ردیف و ۴ خانه خالی تزیینی) دارد!"
            )
        ),
        GameQuickGuide(
            gameId = "kahroba",
            titleFa = "کهربا",
            estimatedReadSeconds = 30,
            goalFa = "در حالت پیش‌فرض «تخلیه کامل میز» با جمع‌آوری ژتون‌های گوهر، خرید کارت‌های معدن/کاروان/کاخ و جذب حداکثر 1 اشراف‌زاده، بیشترین امتیاز خالص را تا تمام شدن کل کارت‌های بازار کسب کنید!",
            steps = listOf(
                GameGuideStep(
                    stepNumber = 1,
                    badgeFa = "4 حرکت",
                    titleFa = "در هر نوبت یک انتخاب هوشمند",
                    summaryFa = "برداشت 3 گوهر متفاوت، برداشت 2 گوهر هم‌رنگ (فقط اگر حداقل 4 عدد در بانک باشد)، رزرو یکی از کارت‌های روباز بازار (\u2066+1\u2069 طلا در صورت موجودی)، یا خرید کارت.",
                    concreteExampleFa = "رزرو کور از دسته کارت‌ها مجاز نیست! ژتون طلا/کهربا نقش ژوکر دارد و سقف ژتون‌ها 10 عدد است.",
                    visualKind = GuideVisualKind.KAHROBA_GEM_MARKET
                ),
                GameGuideStep(
                    stepNumber = 2,
                    badgeFa = "کارت رزرو",
                    titleFa = "تخفیف دائمی فقط برای بازار است",
                    summaryFa = "کارت‌های خریداری‌شده تخفیف دائمی روی کارت‌های بازار می‌دهند، اما خرید کارت رزروشده هیچ تخفیف کارت دائمی ندارد و باید کل هزینه چاپی آن را با ژتون (+ طلا) بپردازید!",
                    concreteExampleFa = "هر کارت رزروشده که تا پایان بازی خریده نشود، امتیاز چاپی خودش را از امتیاز نهایی شما کم می‌کند.",
                    visualKind = GuideVisualKind.KAHROBA_GEM_MARKET
                ),
                GameGuideStep(
                    stepNumber = 3,
                    badgeFa = "اشراف‌زاده",
                    titleFa = "دریافت دستی و حداکثر 1 اشراف‌زاده",
                    summaryFa = "فقط کارت‌های دائمی (نه ژتون‌ها!) اشراف‌زادگان (\u2066+3\u2069 امتیاز) یا شهرهای باستانی را جذب می‌کنند. هر بازیکن در کل بازی فقط 1 اشراف‌زاده می‌تواند بگیرد و هر زمان (حتی خارج از نوبت!) می‌تواند روی کاشی درخشان آن بزند.",
                    concreteExampleFa = "در پایان بازی جریمه کارت‌های رزرو نخریده کسر می‌شود؛ در تساوی، کارت خریداری‌شده کمتر برنده است!",
                    visualKind = GuideVisualKind.KAHROBA_GEM_MARKET
                )
            ),
            proTipFa = "کارتی با هزینه کل بیش از 10 را رزرو نکنید چون خرید آن فقط با ژتون غیرممکن است؛ و کارت‌های رزرو امتیازدار را پیش از پایان بازی بخرید!",
            quickCheck = GameGuideQuickCheck(
                questionFa = "خرید کارت رزروشده در کهربا چگونه انجام می‌شود؟",
                optionsFa = listOf(
                    "فقط با ژتون‌های رنگی و طلا (بدون تخفیف کارت‌های دائمی)",
                    "مثل کارت بازار با تخفیف کارت‌های دائمی"
                ),
                correctOptionIndex = 0,
                explanationFa = "طبق قوانین کهربا در جم‌بازی، کارت‌های رزروشده هیچ تخفیف کارت دائمی ندارند و اگر تا پایان بازی خریده نشوند، امتیاز چاپی آن‌ها از امتیاز شما کسر می‌شود!"
            )
        )
    )

    private val guidesById: Map<String, GameQuickGuide> =
        guidesList.associateBy { it.gameId }

    fun guideFor(gameId: String): GameQuickGuide? = guidesById[gameId]

    fun allGuides(): List<GameQuickGuide> = guidesList
}
