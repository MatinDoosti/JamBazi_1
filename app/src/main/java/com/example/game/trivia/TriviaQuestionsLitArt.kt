package com.example.game.trivia

/**
 * ۸۰ سوال تأییدشده فارسی در دسته‌های «ادبیات و زبان فارسی» (۴۰) و «سینما، هنر و موسیقی» (۴۰).
 */
internal val TRIVIA_LITERATURE_AND_ART_QUESTIONS: List<TriviaQuestion> = listOf(
    // ==================== LITERATURE (40) ====================
    TriviaQuestion(
        id = "lit_01",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "سراینده حماسه جاودان «شاهنامه» کیست؟",
        options = listOf("حافظ", "سعدی", "ابوالقاسم فردوسی", "مولانا"),
        correctIndex = 2,
        funFact = "فردوسی سرودن شاهنامه را در حدود ۵۰ هزار بیت طی ۳۰ سال به پایان رساند."
    ),
    TriviaQuestion(
        id = "lit_02",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کتاب‌های مشهور «گلستان» و «بوستان» اثر کدام شاعر بزرگ ایرانی هستند؟",
        options = listOf("سعدی شیرازی", "حافظ شیرازی", "خیام نیشابوری", "عطار نیشابوری"),
        correctIndex = 0,
        funFact = "سعدی «بوستان» را به نظم در سال ۶۵۵ ه.ق و «گلستان» را به نثر مسجع یک سال بعد آفرید."
    ),
    TriviaQuestion(
        id = "lit_03",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "آرامگاه «حافظ» در کدام شهر ایران قرار دارد؟",
        options = listOf("نیشابور", "اصفهان", "شیراز", "توس"),
        correctIndex = 2,
        funFact = "آرامگاه حافظ (حافظیه) از محبوب‌ترین میراث فرهنگی ایران است که طرح آن توسط آندره گدار تکمیل شد."
    ),
    TriviaQuestion(
        id = "lit_04",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "نویسنده اثر جاودانه «مثنوی معنوی» چه کسی است؟",
        options = listOf("سنایی غزنوی", "جلال‌الدین محمد بلخی (مولانا)", "نظامی گنجوی", "باباطاهر"),
        correctIndex = 1,
        funFact = "مثنوی معنوی شامل ۶ دفتر و نزدیک به ۲۶ هزار بیت شعر عرفانی است."
    ),
    TriviaQuestion(
        id = "lit_05",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "شاعر بزرگ ایرانی که به «پدر شعر فارسی» شهرت دارد کیست؟",
        options = listOf("رودکی", "فردوسی", "فرخی سیستانی", "منوچهری"),
        correctIndex = 0,
        funFact = "ابوعبدالله جعفر بن محمد رودکی در سده چهارم هجری در دربار سامانیان می‌زیست."
    ),
    TriviaQuestion(
        id = "lit_06",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "رباعیات حکیمانه مشهور ایرانی اثر کدام شاعر و ریاضیدان نیشابوری است؟",
        options = listOf("عطار", "عمر خیام", "پروین اعتصامی", "شهریار"),
        correctIndex = 1,
        funFact = "خیام علاوه بر رباعیات، یکی از دقیق‌ترین تقویم‌های تاریخ (گاه‌شماری جلالی) را تدوین کرد."
    ),
    TriviaQuestion(
        id = "lit_07",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "مجموعه «هفت‌اورنگ» از آثار کیست؟",
        options = listOf("نظامی گنجوی", "عبدالرحمان جامی", "خاقانی", "انوری"),
        correctIndex = 1,
        funFact = "جامی آخرین شاعر بزرگ کلاسیک عصر تیموری بود و هفت‌اورنگ شامل هفت مثنوی مشهور اوست."
    ),
    TriviaQuestion(
        id = "lit_08",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام شاعر ایرانی منظومه «حیدربابایه سلام» را به زبان ترکی آذربایجانی سرود؟",
        options = listOf("شهریار", "صائب تبریزی", "ایرج میرزا", "نیما یوشیج"),
        correctIndex = 0,
        funFact = "محمدحسین بهجت تبریزی (شهریار) منظومه «آمدی جانم به قربانت» را نیز سروده است."
    ),
    TriviaQuestion(
        id = "lit_09",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "چه کسی به عنوان «پدر شعر نو فارسی» شناخته می‌شود؟",
        options = listOf("احمد شاملو", "سهراب سپهری", "نیما یوشیج", "اخوان ثالث"),
        correctIndex = 2,
        funFact = "علی اسفندیاری (نیما یوشیج) با شعر «افسانه» انقلابی در وزن و قالب شعر فارسی ایجاد کرد."
    ),
    TriviaQuestion(
        id = "lit_10",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "اثر مشهور «بوف کور» نوشته کدام نویسنده معاصر ایرانی است؟",
        options = listOf("بزرگ علوی", "صادق هدایت", "محمدعلی جمال‌زاده", "جلال آل‌احمد"),
        correctIndex = 1,
        funFact = "بوف کور که نخستین بار در بمبئی چاپ شد، سرشناس‌ترین رمان مدرن ایران در جهان است."
    ),
    TriviaQuestion(
        id = "lit_11",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "نمایشنامه تراژیک «رومئو و ژولیت» اثر کدام نویسنده انگلیسی است؟",
        options = listOf("چارلز دیکنز", "ویلیام شکسپیر", "جورج اورول", "اسکار وایلد"),
        correctIndex = 1,
        funFact = "شکسپیر همچنین شاهکارهایی مانند هملت، مکبث و اتللو را آفرید."
    ),
    TriviaQuestion(
        id = "lit_12",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "نویسنده رمان محبوب «شازده کوچولو» کیست؟",
        options = listOf("ویکتور هوگو", "آنتوان دو سنت‌اگزوپری", "آلبر کامو", "ژول ورن"),
        correctIndex = 1,
        funFact = "شازده کوچولو به بیش از ۵۰۰ زبان و گویش در سراسر جهان ترجمه شده است."
    ),
    TriviaQuestion(
        id = "lit_13",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نویسنده رمان مشهور «کلیدر» که یکی از بلندترین رمان‌های فارسی است؟",
        options = listOf("هوشنگ گلشیری", "محمود دولت‌آبادی", "اسماعیل فصیح", "سیمین دانشور"),
        correctIndex = 1,
        funFact = "رمان ۱۰ جلدی کلیدر بیش از پانزده سال به طول انجامید و حدود ۳۰۰۰ صفحه دارد."
    ),
    TriviaQuestion(
        id = "lit_14",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نخستین رمان‌نویس زن ایرانی و خالق رمان «سووشون» کیست؟",
        options = listOf("فروغ فرخزاد", "سیمین دانشور", "پروین اعتصامی", "زویا پیرزاد"),
        correctIndex = 1,
        funFact = "سووشون یکی از پرفروش‌ترین رمان‌های تاریخ ادبیات معاصر ایران است."
    ),
    TriviaQuestion(
        id = "lit_15",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کتاب «منطق‌الطیر» (داستان سفر پرندگان برای یافتن سیمرغ) اثر کدام عارف شاعر است؟",
        options = listOf("سنایی", "عطار نیشابوری", "مولانا", "بایزید بسطامی"),
        correctIndex = 1,
        funFact = "در پایان داستان عطار، سی مرغی که به قله قاف می‌رسند در می‌یابند خودشان «سیمرغ» هستند."
    ),
    TriviaQuestion(
        id = "lit_16",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کتاب «هشت کتاب» مجموعه اشعار کدام شاعر و نقاش معاصر ایرانی است؟",
        options = listOf("مهدی اخوان ثالث", "سهراب سپهری", "فریدون مشیری", "هوشنگ ابتهاج"),
        correctIndex = 1,
        funFact = "شعر بلند «صدای پای آب» از سروده‌های مشهور سهراب سپهری در کاشان است."
    ),
    TriviaQuestion(
        id = "lit_17",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "پنج منظومه «خمسه» (از جمله لیلی و مجنون و خسرو و شیرین) سروده کیست؟",
        options = listOf("فردوسی", "نظامی گنجوی", "اسدی طوسی", "وحشی بافقی"),
        correctIndex = 1,
        funFact = "نظامی گنجوی بزرگ‌ترین داستان‌سرای منظوم ادب فارسی در سده ششم هجری بود."
    ),
    TriviaQuestion(
        id = "lit_18",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نویسنده رمان کلاسیک «بینوایان» کیست؟",
        options = listOf("الکساندر دوما", "ویکتور هوگو", "امیل زولا", "انوره دو بالزاک"),
        correctIndex = 1,
        funFact = "داستان ژان والژان در سال ۱۸۶۲ منتشر شد و بارها به فیلم و تئاتر موزیکال تبدیل شد."
    ),
    TriviaQuestion(
        id = "lit_19",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نویسنده دو رمان معروف «۱۹۸۴» و «قلعه حیوانات» کیست؟",
        options = listOf("آلدوس هاکسلی", "جورج اورول", "ارنست همینگوی", "ری بردبری"),
        correctIndex = 1,
        funFact = "نام اصلی جورج اورول «اریک آرتور بلر» بود."
    ),
    TriviaQuestion(
        id = "lit_20",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "«دوبیتی‌های» عارفانه و عاشقانه با گویش محلی همدان منسوب به کدام شاعر است؟",
        options = listOf("فایز دشتی", "باباطاهر عریان", "کلیم کاشانی", "بیدل دهلوی"),
        correctIndex = 1,
        funFact = "آرامگاه باباطاهر بر فراز تپه‌ای سرسبز در شمال غربی شهر همدان قرار دارد."
    ),
    TriviaQuestion(
        id = "lit_21",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "بنیان‌گذار سبک «داستان کوتاه نوین فارسی» با مجموعه «یکی بود یکی نبود» کیست؟",
        options = listOf("محمدعلی جمال‌زاده", "صادق چوبک", "بهرام صادقی", "علی‌اکبر دهخدا"),
        correctIndex = 0,
        funFact = "داستان «فارسی شکر است» از مشهورترین داستان‌های این مجموعه سال ۱۹۲۱ است."
    ),
    TriviaQuestion(
        id = "lit_22",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "خالق کتاب مرجع «لغت‌نامه» فارسی و طنز «چرند و پرند» کیست؟",
        options = listOf("ملک‌الشعرای بهار", "علی‌اکبر دهخدا", "محمد معین", "عباس اقبال آشتیانی"),
        correctIndex = 1,
        funFact = "لغت‌نامه دهخدا بزرگ‌ترین فرهنگ لغت زبان فارسی با بیش از ۲۶ هزار صفحه است."
    ),
    TriviaQuestion(
        id = "lit_23",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نویسنده رمان «جنگ و صلح» کیست؟",
        options = listOf("فئودور داستایفسکی", "لئو تولستوی", "آنتون چخوف", "ماکسیم گورکی"),
        correctIndex = 1,
        funFact = "تولستوی نوشتن این رمان حماسی درباره حمله ناپلئون به روسیه را ۶ سال طول داد."
    ),
    TriviaQuestion(
        id = "lit_24",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "شعر ماندگار «کوچه» («بی تو مهتاب‌شبی باز از آن کوچه گذشتم») سروده کدام شاعر معاصر است؟",
        options = listOf("فریدون مشیری", "حمید مصدق", "نادر نادرپور", "سیاوش کسرایی"),
        correctIndex = 0,
        funFact = "فریدون مشیری شعر جاودان «کوچه» را در ۲۸ سالگی سرود."
    ),
    TriviaQuestion(
        id = "lit_25",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام شاعر زن ایرانی برای سرودن «مناظره‌ها» مانند «محتسب و مست» و «اشک یتیم» مشهور است؟",
        options = listOf("ژاله قائم‌مقامی", "پروین اعتصامی", "سیمین بهبهانی", "فروغ فرخزاد"),
        correctIndex = 1,
        funFact = "دیوان پروین اعتصامی سرشار از حکمت اخلاقی و انتقاد اجتماعی در قالب قطعه و قصیده است."
    ),
    TriviaQuestion(
        id = "lit_26",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نویسنده رمان مشهور «جنایت و مکافات» کیست؟",
        options = listOf("لئو تولستوی", "فئودور داستایفسکی", "نیکلای گوگول", "فرانتس کافکا"),
        correctIndex = 1,
        funFact = "این رمان روانشناختی داستان راسکولنیکف دانشجوی تنگدست در سن‌پترزبورگ است."
    ),
    TriviaQuestion(
        id = "lit_27",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "شخصیت «رستم» در شاهنامه فرزند کدام پهلوان و نوه کدام پهلوان بود؟",
        options = listOf("فرزند زال، نوه سام", "فرزند اسفندیار، نوه گشتاسب", "فرزند سهراب، نوه زال", "فرزند بیژن، نوه گیو"),
        correctIndex = 0,
        funFact = "مادر رستم، رودابه دختر مهراب کابلی بود و اسب افسانه‌ای او «رخش» نام داشت."
    ),
    TriviaQuestion(
        id = "lit_28",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نویسنده رمان جادویی «صد سال تنهایی» که جایزه نوبل ادبیات گرفت کیست؟",
        options = listOf("خورخه لوئیس بورخس", "گابریل گارسیا مارکز", "پابلو نرودا", "ماریو بارگاس یوسا"),
        correctIndex = 1,
        funFact = "مارکز کلمبیایی خالق شهر خیالی «ماکوندو» و نماد سبک رئالیسم جادویی بود."
    ),
    TriviaQuestion(
        id = "lit_29",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کتاب «کلیله و دمنه» در اصل از ادبیات کدام کشور سرچشمه گرفته است؟",
        options = listOf("یونان", "هند", "مصر", "چین"),
        correctIndex = 1,
        funFact = "کلیله و دمنه در زمان ساسانیان توسط برزویه طبیب از سانسکریت (پنچاتنترا) به پهلوی ترجمه شد."
    ),
    TriviaQuestion(
        id = "lit_30",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "اثر طنز «موش و گربه» سروده کدام شاعر بزرگ سده هشتم هجری است؟",
        options = listOf("عبید زاکانی", "حافظ", "سلمان ساوجی", "خواجوی کرمانی"),
        correctIndex = 0,
        funFact = "عبید زاکانی بزرگ‌ترین طنزپرداز و هجوگوی کلاسیک در تاریخ ادبیات فارسی است."
    ),
    TriviaQuestion(
        id = "lit_31",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کتاب مشهور «تاریخ بیهقی» که شاهکار نثر فارسی است روایتگر تاریخ کدام سلسله است؟",
        options = listOf("سامانیان", "غزنویان", "سلجوقیان", "صفویان"),
        correctIndex = 1,
        funFact = "ابوالفضل بیهقی با نثری دقیق، روزگار سلطان مسعود غزنوی را به تصویر کشید."
    ),
    TriviaQuestion(
        id = "lit_32",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نویسنده نمایشنامه «مسخ» (تبدیل شدن گرگور سامسا به حشره‌ای عظیم) کیست؟",
        options = listOf("آلبر کامو", "فرانتس کافکا", "ژان پل سارتر", "هرمان هسه"),
        correctIndex = 1,
        funFact = "کافکا نویسنده آلمانی‌زبان اهل پراگ در سال ۱۹۱۵ داستان «مسخ» را منتشر کرد."
    ),
    TriviaQuestion(
        id = "lit_33",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در ادبیات فارسی، آرایه «تلمیح» به چه معناست؟",
        options = listOf("تکرار یک حرف صامت", "اشاره به داستان، آیه یا واقعه مشهور", "مقایسه بدون ادات تشبیه", "هم‌معنی بودن دو کلمه"),
        correctIndex = 1,
        funFact = "اشاره شاعر به داستان یوسف و زلیخا یا کشتی نوح در یک بیت نمونه تلمیح است."
    ),
    TriviaQuestion(
        id = "lit_34",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام شاعر سده دوازدهم سرآمد سبک «هندی» و خالق هزاران تک‌بیت نغز فارسی بود؟",
        options = listOf("صائب تبریزی", "قاآنی", "هاتف اصفهانی", "سروش"),
        correctIndex = 0,
        funFact = "آرامگاه صائب تبریزی در محله لنبان اصفهان قرار دارد."
    ),
    TriviaQuestion(
        id = "lit_35",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "رمان «پیرمرد و دریا» اثر کدام نویسنده آمریکایی برنده نوبل ادبیات است؟",
        options = listOf("جان اشتاین‌بک", "ارنست همینگوی", "مارک تواین", "اسکات فیتزجرالد"),
        correctIndex = 1,
        funFact = "این داستان کوتاه نبرد سانتیاگو، ماهیگیر کوبایی با نیزه‌ماهی غول‌پیکر را روایت می‌کند."
    ),
    TriviaQuestion(
        id = "lit_36",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کتاب «زمستان» و «آخر شاهنامه» مجموعه اشعار کدام شاعر معاصر ایرانی است؟",
        options = listOf("مهدی اخوان ثالث", "احمد شاملو", "نصرت رحمانی", "فروغ فرخزاد"),
        correctIndex = 0,
        funFact = "اخوان ثالث با تخلص «م. امید» پیونددهنده‌ی شعر خراسانی با شعر نیمایی بود."
    ),
    TriviaQuestion(
        id = "lit_37",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نویسنده رمان علمی-تخیلی کلاسیک «دور دنیا در ۸۰ روز» کیست؟",
        options = listOf("هربرت جورج ولز", "ژول ورن", "آیزاک آسیموف", "آرتور سی. کلارک"),
        correctIndex = 1,
        funFact = "فیلیز فوگ و پاسپارتو در این رمان فرانسوی به صورت شگفت‌انگیز دور زمین می‌گردند."
    ),
    TriviaQuestion(
        id = "lit_38",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در شعر کلاسیک فارسی، کم‌ترین تعداد بیت برای قالب «غزل» معمولاً چند بیت است؟",
        options = listOf("۲ بیت", "۵ تا ۱۵ بیت", "۲۰ بیت", "۱۰۰ بیت"),
        correctIndex = 1,
        funFact = "غزل معمولاً بین ۵ تا ۱۵ بیت با قافیه یکسان و مضمون عاشقانه یا عارفانه است."
    ),
    TriviaQuestion(
        id = "lit_39",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام نویسنده ایتالیایی خالق کتاب حماسی «کمدی الهی» بود؟",
        options = listOf("پترارک", "دانته آلیگیری", "بوکاچیو", "ماکیاولی"),
        correctIndex = 1,
        funFact = "دانته سفر خیالی خود به دوزخ، برزخ و بهشت را با راهنمایی ویرژیل روایت می‌کند."
    ),
    TriviaQuestion(
        id = "lit_40",
        category = TriviaCategory.LITERATURE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نویسنده رمان «مدیر مدرسه» و «نون والقلم» کیست؟",
        options = listOf("صادق هدایت", "جلال آل‌احمد", "بزرگ علوی", "هوشنگ گلشیری"),
        correctIndex = 1,
        funFact = "جلال آل‌احمد به نثر کوتاه، تند و طنزآلود در داستان‌ها و مقالاتش شهرت داشت."
    ),

    // ==================== ART_CINEMA_MUSIC (40) ====================
    TriviaQuestion(
        id = "art_01",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.EASY,
        prompt = "نقاش شاهکار جهانی «مونالیزا» چه کسی است؟",
        options = listOf("میکل‌آنژ", "لئوناردو داوینچی", "رافائل", "ونسان ون‌گوگ"),
        correctIndex = 1,
        funFact = "مونالیزا در موزه لوور پاریس پشت شیشه ضدگلوله نگهداری می‌شود."
    ),
    TriviaQuestion(
        id = "art_02",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام فیلم ایرانی نخستین اسکار بهترین فیلم غیرانگلیسی‌زبان را برای ایران به ارمغان آورد؟",
        options = listOf("بچه‌های آسمان", "جدایی نادر از سیمین", "طعم گیلاس", "فروشنده"),
        correctIndex = 1,
        funFact = "فیلم «جدایی نادر از سیمین» ساخته اصغر فرهادی در سال ۲۰۱۲ برنده جایزه اسکار شد."
    ),
    TriviaQuestion(
        id = "art_03",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.EASY,
        prompt = "تابلوی مشهور «شب پرستاره» اثر کدام نقاش هلندی است؟",
        options = listOf("رامبراند", "ونسان ون‌گوگ", "پابلو پیکاسو", "کلود مونه"),
        correctIndex = 1,
        funFact = "ون‌گوگ این تابلو را در سال ۱۸۸۹ هنگام اقامت در سن‌رمی فرانسه کشید."
    ),
    TriviaQuestion(
        id = "art_04",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.EASY,
        prompt = "در یک گام استاندارد موسیقی، چند نت اصلی (دو تا سی) وجود دارد؟",
        options = listOf("۵ نت", "۶ نت", "۷ نت", "۹ نت"),
        correctIndex = 2,
        funFact = "هفت نت اصلی عبارتند از: دو، ر، می، فا، سل، لا، سی."
    ),
    TriviaQuestion(
        id = "art_05",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.EASY,
        prompt = "ساز اصیل ایرانی «تار» معمولاً چند سیم دارد؟",
        options = listOf("۴ سیم", "۵ سیم", "۶ سیم", "۸ سیم"),
        correctIndex = 2,
        funFact = "تار دارای ۶ سیم است که به صورت سه‌جفت کوک می‌شوند و با مضراب نواخته می‌شود."
    ),
    TriviaQuestion(
        id = "art_06",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام کارگردان ایرانی با فیلم «طعم گیلاس» برنده نخل طلای جشنواره کن شد؟",
        options = listOf("مجید مجیدی", "عباس کیارستمی", "بهرام بیضایی", "داریوش مهرجویی"),
        correctIndex = 1,
        funFact = "طعم گیلاس در سال ۱۹۹۷ برای نخستین بار نخل طلای کن را برای سینمای ایران آورد."
    ),
    TriviaQuestion(
        id = "art_07",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.EASY,
        prompt = "اسطوره آواز سنتی ایران که به «خسرو آواز ایران» ملقب شد که بود؟",
        options = listOf("ایرج بسطامی", "محمدرضا شجریان", "شهرام ناظری", "علیرضا افتخاری"),
        correctIndex = 1,
        funFact = "استاد محمدرضا شجریان تصنیف جاودان «مرغ سحر» و «ربنا» را با صدایی بی‌بدیل اجرا کرد."
    ),
    TriviaQuestion(
        id = "art_08",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام کارگردان آمریکایی سازنده فیلم‌های پرفروش «تایتانیک» و «آواتار» است؟",
        options = listOf("استیون اسپیلبرگ", "جیمز کامرون", "کریستوفر نولان", "مارتین اسکورسیزی"),
        correctIndex = 1,
        funFact = "جیمز کامرون یکی از معدود کارگردانانی است که چند فیلم بالای ۲ میلیارد دلار دارد."
    ),
    TriviaQuestion(
        id = "art_09",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام رنگ در ترکیب رنگ‌های اصلی نقاشی (آبی، زرد، قرمز) قرار دارد؟",
        options = listOf("سبز", "نارنجی", "آبی", "بنفش"),
        correctIndex = 2,
        funFact = "سبز، نارنجی و بنفش رنگ‌های ثانویه هستند که از ترکیب دو رنگ اصلی ساخته می‌شوند."
    ),
    TriviaQuestion(
        id = "art_10",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.EASY,
        prompt = "یک پیانوی استاندارد کنسرت معمولاً چند کلید (سفید و سیاه) دارد؟",
        options = listOf("۶۶ کلید", "۷۶ کلید", "۸۸ کلید", "۹۹ کلید"),
        correctIndex = 2,
        funFact = "پیانوی استاندارد از ۵۲ کلید سفید و ۳۶ کلید سیاه تشکیل شده است."
    ),
    TriviaQuestion(
        id = "art_11",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.EASY,
        prompt = "جشنواره مشهور فیلم ونیز در کدام کشور برگزار می‌شود؟",
        options = listOf("فرانسه", "ایتالیا", "آلمان", "اسپانیا"),
        correctIndex = 1,
        funFact = "جشنواره ونیز (تأسیس ۱۹۳۲) قدیمی‌ترین جشنواره سینمایی جهان است."
    ),
    TriviaQuestion(
        id = "art_12",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "مجسمه مرمرین «داوود» شاهکار کدام هنرمند دوره رنسانس است؟",
        options = listOf("لئوناردو داوینچی", "میکل‌آنژ", "دوناتلو", "برنینی"),
        correctIndex = 1,
        funFact = "میکل‌آنژ این مجسمه ۵ متری را از یک بلوک سنگ مرمر واحد در فلورانس تراشید."
    ),
    TriviaQuestion(
        id = "art_13",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کارگردان فیلم‌های «تلقین» (Inception)، «میان‌ستاره‌ای» و «اوپنهایمر» کیست؟",
        options = listOf("کوئنتین تارانتینو", "کریستوفر نولان", "دنی ویلنوو", "دیوید فینچر"),
        correctIndex = 1,
        funFact = "نولان در سال ۲۰۲۴ برای کارگردانی «اوپنهایمر» نخستین اسکار خود را دریافت کرد."
    ),
    TriviaQuestion(
        id = "art_14",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "سقف کلیسای سیستین در واتیکان توسط کدام هنرمند نقاشی شده است؟",
        options = listOf("رافائل", "میکل‌آنژ", "کاراواجو", "تیتیان"),
        correctIndex = 1,
        funFact = "نقاشی «آفرینش آدم» معروف‌ترین بخش از فرسکوهای سقف کلیسای سیستین است."
    ),
    TriviaQuestion(
        id = "art_15",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کارگردان فیلم محبوب «بچه‌های آسمان» که نامزد اسکار شد که بود؟",
        options = listOf("مجید مجیدی", "ابراهیم حاتمی‌کیا", "رخشان بنی‌اعتماد", "مسعود کیمیایی"),
        correctIndex = 0,
        funFact = "بچه‌های آسمان در سال ۱۹۹۸ نخستین فیلم ایرانی نامزد اسکار بهترین فیلم خارجی شد."
    ),
    TriviaQuestion(
        id = "art_16",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "ساز کوبه‌ای «تمبک» در موسیقی ایرانی در کدام گروه سازها قرار می‌گیرد؟",
        options = listOf("بادی", "زخمه ای", "کوبه‌ای", "آرشه‌ای"),
        correctIndex = 2,
        funFact = "تمبک معمولاً از چوب گردو یا توت ساخته می‌شود و دهانه آن با پوست بز پوشیده است."
    ),
    TriviaQuestion(
        id = "art_17",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "بنیان‌گذار سبک هنری «کوبیسم» همراه با ژرژ براک چه کسی بود؟",
        options = listOf("سالوادور دالی", "پابلو پیکاسو", "هنری ماتیس", "اندی وارهول"),
        correctIndex = 1,
        funFact = "پیکاسو در تابلوی ضدجنگ «گرنیکا» یکی از شاهکارهای قرن بیستم را خلق کرد."
    ),
    TriviaQuestion(
        id = "art_18",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام آهنگساز نابغه‌ی آلمانی سمفونی نهم خود را در حالی که کاملاً ناشنوا شده بود نوشت؟",
        options = listOf("موتسارت", "لودویگ فان بتهوون", "باخ", "شوپن"),
        correctIndex = 1,
        funFact = "قطعه «سرود شادی» در بخش پایانی سمفونی نهم بتهوون امروز سرود رسمی اتحادیه اروپاست."
    ),
    TriviaQuestion(
        id = "art_19",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام ساز از خانواده زهی-آرشه‌ای بزرگ‌ترین اندازه و بم‌ترین صدا را دارد؟",
        options = listOf("ویولن", "ویولن‌سل", "کنتراباس", "ویولا"),
        correctIndex = 2,
        funFact = "نوازنده کنتراباس معمولاً به دلیل ارتفاع زیاد ساز ایستاده یا روی چهارپایه بلند می‌نوازد."
    ),
    TriviaQuestion(
        id = "art_20",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نگارگر (مینیاتوریست) بزرگ ایرانی که خالق تابلوی «عصر عاشورا» است؟",
        options = listOf("کمال‌الملک", "محمود فرشچیان", "رضا عباسی", "کمال‌الدین بهزاد"),
        correctIndex = 1,
        funFact = "موزه آثار استاد محمود فرشچیان در مجموعه کاخ سعدآباد تهران قرار دارد."
    ),
    TriviaQuestion(
        id = "art_21",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کارگردان مجموعه سه‌گانه فیلم‌های «پدرخوانده» (The Godfather) کیست؟",
        options = listOf("مارتین اسکورسیزی", "فرانسیس فورد کوپولا", "آلفرد هیچکاک", "برایان دی‌پالما"),
        correctIndex = 1,
        funFact = "پدرخوانده با بازی مارلون براندو و آل پاچینو از برترین فیلم‌های تاریخ سینماست."
    ),
    TriviaQuestion(
        id = "art_22",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نقاش ایرانی پایه‌گذار نقاشی واقع‌گرای مدرن در ایران و خالق «تالار آینه»؟",
        options = listOf("سهراب سپهری", "کمال‌الملک", "حسین بهزاد", "منصور قندریز"),
        correctIndex = 1,
        funFact = "نام اصلی کمال‌الملک «محمد غفاری» بود و مدرسه صنایع مستظرفه را تأسیس کرد."
    ),
    TriviaQuestion(
        id = "art_23",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "در انیمیشن‌سازی ژاپنی، استودیو مشهور «جیبلی» (سازنده شهر اشباح) به دست چه کسی شناخته می‌شود؟",
        options = listOf("ماکوتو شینکای", "هایائو میازاکی", "آکیرا کوروساوا", "ساتوشی کن"),
        correctIndex = 1,
        funFact = "انیمیشن «شهر اشباح» میازاکی در سال ۲۰۰۳ برنده اسکار بهترین انیمیشن شد."
    ),
    TriviaQuestion(
        id = "art_24",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام فیلم ایرانی با بازی سعید کنگرانی و کارگردانی داریوش مهرجویی درباره گاو مشهور است؟",
        options = listOf("گاو", "هامون", "اجاره‌نشین‌ها", "سنتوری"),
        correctIndex = 0,
        funFact = "فیلم «گاو» (۱۳۴۸) با بازی عزت‌الله انتظامی نقطه عطف موج نوی سینمای ایران بود."
    ),
    TriviaQuestion(
        id = "art_25",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "در موسیقی، تندای یا سرعت اجرای یک قطعه با چه دستگاهی سنجیده می‌شود؟",
        options = listOf("تیونر", "مترونوم", "دیس‌کانت", "اسیلوسکوپ"),
        correctIndex = 1,
        funFact = "مترونوم سرعت ضرب‌ها را بر اساس ضرب در دقیقه (BPM) مشخص می‌کند."
    ),
    TriviaQuestion(
        id = "art_26",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "موزه مشهور «لوور» که آثار ایرانی متعددی مانند سرستون‌های شوش در آن هست در کدام شهر است؟",
        options = listOf("لندن", "پاریس", "رم", "برلین"),
        correctIndex = 1,
        funFact = "لوور پربازدیدترین موزه جهان است و هرم شیشه‌ای آن در حیاط اصلی نمادین است."
    ),
    TriviaQuestion(
        id = "art_27",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نقاش تابلوی سورئال «تداوم حافظه» (ساعت‌های ذوب‌شده) کیست؟",
        options = listOf("رنه ماگریت", "سالوادور دالی", "فریدا کالو", "ادوارد مونک"),
        correctIndex = 1,
        funFact = "دالی اسپانیایی یکی از مشهورترین چهره‌های جنبش هنری سورئالیسم بود."
    ),
    TriviaQuestion(
        id = "art_28",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.HARD,
        prompt = "فیلم «سگ‌کشی» و «باشو غریبه کوچک» اثر کدام کارگردان و پژوهشگر بزرگ تئاتر و سینمای ایران است؟",
        options = listOf("مسعود کیمیایی", "بهرام بیضایی", "علی حاتمی", "کیانوش عیاری"),
        correctIndex = 1,
        funFact = "بهرام بیضایی با آثاری چون «مرگ یزدگرد» جایگاهی بی‌نظیر در نمایشنامه‌نویسی ایران دارد."
    ),
    TriviaQuestion(
        id = "art_29",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در موسیقی دستگاهی ایران، چند «دستگاه» اصلی رسمی وجود دارد؟",
        options = listOf("۵ دستگاه", "۷ دستگاه", "۹ دستگاه", "۱۲ دستگاه"),
        correctIndex = 1,
        funFact = "هفت دستگاه شامل شور، ماهور، همایون، سه‌گاه، چهارگاه، نوا و راست‌پنجگاه هستند."
    ),
    TriviaQuestion(
        id = "art_30",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کارگردان نامدار ژاپنی که شاهکار «هفت سامورایی» و «راشومون» را ساخت کیست؟",
        options = listOf("یاسوجیرو ازو", "آکیرا کوروساوا", "تاکشی کیتانو", "کنجی میزوگوچی"),
        correctIndex = 1,
        funFact = "اثر «راشومون» تکنیک روایت یک واقعه از چند زاویه دید متفاوت را در سینما مشهور کرد."
    ),
    TriviaQuestion(
        id = "art_31",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.HARD,
        prompt = "تابلوی «جیغ» اثر کدام نقاش اکسپرسیونیست نروژی است؟",
        options = listOf("گوستاو کلیمت", "ادوارد مونک", "واسیلی کاندینسکی", "پل گوگن"),
        correctIndex = 1,
        funFact = "مونک در سال ۱۸۹۳ چند نسخه از «جیغ» با رنگ‌روغن و پاستل خلق کرد."
    ),
    TriviaQuestion(
        id = "art_32",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کارگردان فیلم کلاسیک «مادر» و سریال ماندگار «هزاردستان» که به شاعر سینمای ایران معروف است؟",
        options = listOf("علی حاتمی", "عباس کیارستمی", "داریوش مهرجویی", "ناصر تقوایی"),
        correctIndex = 0,
        funFact = "علی حاتمی برای ساخت «هزاردستان» شهرک سینمایی غزالی را در غرب تهران طراحی کرد."
    ),
    TriviaQuestion(
        id = "art_33",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.HARD,
        prompt = "مشهورترین آهنگساز ایتالیایی موسیقی فیلم که آثار فیلم‌های «خوب بد زشت» و «سینما پارادیزو» را ساخت؟",
        options = listOf("هانس زیمر", "انیو موریکونه", "جان ویلیامز", "نینو روتا"),
        correctIndex = 1,
        funFact = "موریکونه موسیقی بیش از ۴۰۰ فیلم و سریال سینمایی را در کارنامه دارد."
    ),
    TriviaQuestion(
        id = "art_34",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در عکاسی، کدام اصطلاح به میزان بازشدگی لنز برای ورود نور و عمق میدان اشاره دارد؟",
        options = listOf("ایزو (ISO)", "دیافراگم (Aperture)", "سرعت شاتر", "تعادل سفیدی"),
        correctIndex = 1,
        funFact = "عدد f کوچک‌تر به معنای دیافراگم بازتر و پس‌زمینه مات‌تر (بوکه) است."
    ),
    TriviaQuestion(
        id = "art_35",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.HARD,
        prompt = "استاد ایرانی نقاش و نگارگر مکتب هرات در دوران تیموری و صفوی که به «مانی ثانی» شهرت داشت؟",
        options = listOf("کمال‌الدین بهزاد", "سلطان محمد", "آقامیرک", "میرعماد"),
        correctIndex = 0,
        funFact = "بهزاد ظرافت، رنگ‌پردازی و جان‌بخشی به چهره‌ها را در نگارگری ایرانی به اوج رساند."
    ),
    TriviaQuestion(
        id = "art_36",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نخستین فیلم سینمای صامت که اسکار بهترین فیلم را در سال ۱۹۲۹ برد چه نام داشت؟",
        options = listOf("روشنایی‌های شهر", "بال‌ها (Wings)", "متروپلیس", "طلوع"),
        correctIndex = 1,
        funFact = "بال‌ها تنها فیلم تمام‌صامت تاریخ است که برنده اسکار بهترین فیلم سال شده است."
    ),
    TriviaQuestion(
        id = "art_37",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام کارگردان و استاد دلهره سازنده فیلم‌های «سرگیجه» و «روانی» (Psycho) است؟",
        options = listOf("آلفرد هیچکاک", "اورسن ولز", "استنلی کوبریک", "بیلی وایلدر"),
        correctIndex = 0,
        funFact = "هیچکاک با صحنه‌های تعلیق دقیق و حضور کوتاه خود (کامئو) در فیلم‌هایش شهرت داشت."
    ),
    TriviaQuestion(
        id = "art_38",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.HARD,
        prompt = "بنا به روایت موسیقی کلاسیک، ساز «قانون» چند سیم دارد که روی یک جعبه ذوزنقه‌ای کشیده شده‌اند؟",
        options = listOf("۳۰ تا ۳۵ سیم", "۵۰ تا ۶۰ سیم", "۷۲ تا ۷۸ سیم", "۱۲۰ سیم"),
        correctIndex = 2,
        funFact = "در ساز قانون هر نت معمولاً از ۳ سیم هم‌کوک تشکیل می‌شود که با انگشتان هر دو دست نواخته می‌شود."
    ),
    TriviaQuestion(
        id = "art_39",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.HARD,
        prompt = "معروف‌ترین معمار مدرن که طراحی خانه مشهور «آبشار» (Fallingwater) را انجام داد؟",
        options = listOf("فرانک لوید رایت", "لو کوربوزیه", "زها حدید", "نورمن فاستر"),
        correctIndex = 0,
        funFact = "خانه آبشار در پنسیلوانیا به شکل شگفت‌انگیزی روی یک آبشار واقعی ساخته شده است."
    ),
    TriviaQuestion(
        id = "art_40",
        category = TriviaCategory.ART_CINEMA_MUSIC,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام فیلم ایرانی کارگردانی‌شده توسط اصغر فرهادی دومین اسکار را در سال ۲۰۱۷ دریافت کرد؟",
        options = listOf("درباره الی", "فروشنده", "گذشته", "چهارشنبه‌سوری"),
        correctIndex = 1,
        funFact = "«فروشنده» با بازی شهاب حسینی و ترانه علیدوستی همچنین برنده بهترین فیلمنامه و بازیگر در کن شد."
    )
)
