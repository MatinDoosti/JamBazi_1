package com.example.game.trivia

/**
 * ۸۰ سوال تأییدشده فارسی در دسته‌های «علم و فناوری» (۴۰) و «ورزش و فوتبال» (۴۰).
 */
internal val TRIVIA_SCIENCE_AND_SPORTS_QUESTIONS: List<TriviaQuestion> = listOf(
    // ==================== SCIENCE_TECH (40) ====================
    TriviaQuestion(
        id = "sci_01",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.EASY,
        prompt = "نماد شیمیایی عنصر طلا چیست؟",
        options = listOf("Ag", "Au", "Fe", "Gd"),
        correctIndex = 1,
        funFact = "Au از واژه لاتین Aurum به معنای «درخشش سپیده‌دم» گرفته شده است."
    ),
    TriviaQuestion(
        id = "sci_02",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.EASY,
        prompt = "واحد اندازه‌گیری مقاومت الکتریکی در فیزیک چیست؟",
        options = listOf("ولت", "آمپر", "اهم", "وات"),
        correctIndex = 2,
        funFact = "واحد اهم به افتخار فیزیکدان آلمانی، گئورگ سیمون اهم نام‌گذاری شده است."
    ),
    TriviaQuestion(
        id = "sci_03",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام گاز بیشترین سهم (حدود ۷۸٪) از هوای کره زمین را تشکیل می‌دهد؟",
        options = listOf("اکسیژن", "نیتروژن", "دی‌اکسید کربن", "آرگون"),
        correctIndex = 1,
        funFact = "حدود ۷۸ درصد جو زمین نیتروژن و نزدیک به ۲۱ درصد آن اکسیژن است."
    ),
    TriviaQuestion(
        id = "sci_04",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.EASY,
        prompt = "فرمول شیمیایی آب چیست؟",
        options = listOf("CO2", "H2O", "NaCl", "O2"),
        correctIndex = 1,
        funFact = "هر مولکول آب از دو اتم هیدروژن و یک اتم اکسیژن تشکیل می‌شود."
    ),
    TriviaQuestion(
        id = "sci_05",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام عضو بدن وظیفه پمپاژ خون را بر عهده دارد؟",
        options = listOf("ریه", "کبد", "قلب", "کلیه"),
        correctIndex = 2,
        funFact = "قلب انسان به طور میانگین روزانه حدود ۱۰۰ هزار بار می‌تپد."
    ),
    TriviaQuestion(
        id = "sci_06",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.EASY,
        prompt = "سخت‌ترین کانی طبیعی شناخته شده روی زمین کدام است؟",
        options = listOf("کوارتز", "الماس", "یاقوت", "توپاز"),
        correctIndex = 1,
        funFact = "الماس در مقیاس سختی موس عدد کامل ۱۰ را دارد و از اتم‌های کربن ساخته شده است."
    ),
    TriviaQuestion(
        id = "sci_07",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.EASY,
        prompt = "آب خالص در فشار یک اتمسفر (سطح دریا) در چه دمایی می‌جوشد؟",
        options = listOf("۸۰ درجه سانتی‌گراد", "۹۰ درجه سانتی‌گراد", "۱۰۰ درجه سانتی‌گراد", "۱۲۰ درجه سانتی‌گراد"),
        correctIndex = 2,
        funFact = "در ارتفاعات بالا به دلیل کمتر شدن فشار هوا، آب در دمای پایین‌تر از ۱۰۰ درجه می‌جوشد."
    ),
    TriviaQuestion(
        id = "sci_08",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام ویتامین با قرار گرفتن پوست در برابر نور خورشید در بدن تولید می‌شود؟",
        options = listOf("ویتامین A", "ویتامین C", "ویتامین D", "ویتامین K"),
        correctIndex = 2,
        funFact = "ویتامین D برای جذب کلسیم و استحکام استخوان‌ها بسیار ضروری است."
    ),
    TriviaQuestion(
        id = "sci_09",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.EASY,
        prompt = "مخترع لامپ رشته‌ای تجاری و کاربردی چه کسی بود؟",
        options = listOf("آلبرت انیشتین", "توماس ادیسون", "گالیله", "اسحاق نیوتن"),
        correctIndex = 1,
        funFact = "ادیسون بیش از هزار اختراع ثبت‌شده از جمله گرامافون و لامپ کاربردی داشت."
    ),
    TriviaQuestion(
        id = "sci_10",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.EASY,
        prompt = "CPU در کامپیوتر مخفف چه عبارتی است؟",
        options = listOf("واحد حافظه مرکزی", "واحد پردازش مرکزی", "واحد نمایش تصویری", "واحد ذخیره دائم"),
        correctIndex = 1,
        funFact = "CPU یا Central Processing Unit به عنوان مغز محاسباتی رایانه شناخته می‌شود."
    ),
    TriviaQuestion(
        id = "sci_11",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام گروه خونی به عنوان «دهنده همگانی» گلبول قرمز شناخته می‌شود؟",
        options = listOf("AB مثبت", "O منفی", "A مثبت", "B منفی"),
        correctIndex = 1,
        funFact = "گلبول‌های قرمز O منفی فاقد آنتی‌ژن‌های A، B و Rh هستند."
    ),
    TriviaQuestion(
        id = "sci_12",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام فلز در دمای معمولی اتاق به حالت مایع است؟",
        options = listOf("سرب", "جیوه", "قلع", "آلومینیوم"),
        correctIndex = 1,
        funFact = "جیوه (Hg) در دمای منفی ۳۹ درجه سانتی‌گراد منجمد می‌شود."
    ),
    TriviaQuestion(
        id = "sci_13",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام بخش از سلول به «نیروگاه سلول» مشهور است؟",
        options = listOf("ریبوزوم", "میتوکندری", "دستگاه گلژی", "هستک"),
        correctIndex = 1,
        funFact = "میتوکندری با تنفس سلولی، مولکول انرژی ATP را تولید می‌کند."
    ),
    TriviaQuestion(
        id = "sci_14",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "چند کروموزوم در یک سلول بدنی سالم انسان وجود دارد؟",
        options = listOf("۲۳", "۴۴", "۴۶", "۴۸"),
        correctIndex = 2,
        funFact = "انسان ۲۳ جفت کروموزوم (۴۶ تا) دارد که نیمی از پدر و نیمی از مادر به ارث می‌رسد."
    ),
    TriviaQuestion(
        id = "sci_15",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "پدیدآورنده وب جهان‌گستر (World Wide Web) چه کسی بود؟",
        options = listOf("بیل گیتس", "تیم برنرز-لی", "استیو جابز", "لری پیج"),
        correctIndex = 1,
        funFact = "تیم برنرز-لی در سال ۱۹۸۹ در آزمایشگاه سرن پیشنهاد ساخت وب را مطرح کرد."
    ),
    TriviaQuestion(
        id = "sci_16",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "سرعت نور در خلأ تقریباً چقدر است؟",
        options = listOf("۱۵۰ هزار کیلومتر بر ثانیه", "۳۰۰ هزار کیلومتر بر ثانیه", "۵۰۰ هزار کیلومتر بر ثانیه", "۱ میلیون کیلومتر بر ثانیه"),
        correctIndex = 1,
        funFact = "نور خورشید حدود ۸ دقیقه و ۲۰ ثانیه طول می‌کشد تا به زمین برسد."
    ),
    TriviaQuestion(
        id = "sci_17",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نماد شیمیایی عنصر نقره چیست؟",
        options = listOf("Ag", "Si", "Sr", "Ar"),
        correctIndex = 0,
        funFact = "Ag برگرفته از واژه لاتین Argentum به معنای نقره است."
    ),
    TriviaQuestion(
        id = "sci_18",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کاشف پنی‌سیلین (نخستین آنتی‌بیوتیک مشهور) که بود؟",
        options = listOf("لویی پاستور", "الکساندر فلمینگ", "رابرت کخ", "ماری کوری"),
        correctIndex = 1,
        funFact = "فلمینگ در سال ۱۹۲۸ به طور اتفاقی اثر ضدباکتریایی کپک پنی‌سیلیوم را دید."
    ),
    TriviaQuestion(
        id = "sci_19",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "واحد اندازه‌گیری بسامد (فرکانس) چیست؟",
        options = listOf("ژول", "هرتز", "نیوتن", "پاسکال"),
        correctIndex = 1,
        funFact = "یک هرتز برابر است با یک چرخه یا نوسان کامل در هر ثانیه."
    ),
    TriviaQuestion(
        id = "sci_20",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "زبان برنامه‌نویسی اندروید که گوگل آن را به عنوان زبان اصلی معرفی کرد کدام است؟",
        options = listOf("Swift", "Kotlin", "Ruby", "PHP"),
        correctIndex = 1,
        funFact = "زبان Kotlin توسط شرکت JetBrains ساخته شد و کاملاً با جاوا سازگار است."
    ),
    TriviaQuestion(
        id = "sci_21",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام استخوان بلندترین و قوی‌ترین استخوان بدن انسان است؟",
        options = listOf("بازو", "درشت‌نی", "ران (فمور)", "لگن"),
        correctIndex = 2,
        funFact = "استخوان ران می‌تواند نیرویی بیش از چندین برابر وزن بدن را تحمل کند."
    ),
    TriviaQuestion(
        id = "sci_22",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "هر بایت (Byte) استاندارد از چند بیت (Bit) تشکیل شده است؟",
        options = listOf("۴ بیت", "۸ بیت", "۱۶ بیت", "۳۲ بیت"),
        correctIndex = 1,
        funFact = "یک بایت ۸ بیتی می‌تواند ۲۵۶ مقدار متفاوت از ۰ تا ۲۵۵ را نمایش دهد."
    ),
    TriviaQuestion(
        id = "sci_23",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام دانشمند جدول تناوبی عناصر را بر اساس جرم اتمی تنظیم کرد؟",
        options = listOf("دمیتری مندلیف", "مایکل فارادی", "نیلز بور", "آنتوان لاوازیه"),
        correctIndex = 0,
        funFact = "مندلیف حتی خواص چند عنصر کشف‌نشده را از روی خانه‌های خالی جدول پیش‌بینی کرد."
    ),
    TriviaQuestion(
        id = "sci_24",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نام هورمونی که قند خون را کاهش می‌دهد چیست؟",
        options = listOf("آدرنالین", "انسولین", "تیروکسین", "دوپامین"),
        correctIndex = 1,
        funFact = "انسولین توسط سلول‌های بتای لوزالمعده (پانکراس) ترشح می‌شود."
    ),
    TriviaQuestion(
        id = "sci_25",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "پروتکل امن انتقال صفحات وب در مرورگر کدام است؟",
        options = listOf("HTTP", "HTTPS", "FTP", "SMTP"),
        correctIndex = 1,
        funFact = "حرف S در HTTPS نشان‌دهنده ارتباط رمزنگاری‌شده با TLS/SSL است."
    ),
    TriviaQuestion(
        id = "sci_26",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام دانشمند تنها کسی است که دو جایزه نوبل در دو رشته علمی متفاوت (فیزیک و شیمی) گرفت؟",
        options = listOf("آلبرت انیشتین", "ماری کوری", "جان باردین", "ریچارد فاینمن"),
        correctIndex = 1,
        funFact = "ماری کوری در سال ۱۹۰۳ نوبل فیزیک و در ۱۹۱۱ نوبل شیمی را دریافت کرد."
    ),
    TriviaQuestion(
        id = "sci_27",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "بزرگ‌ترین غده در بدن انسان کدام است؟",
        options = listOf("تیروئید", "کبد", "لوزالمعده", "هیپوفیز"),
        correctIndex = 1,
        funFact = "کبد حدود ۱.۵ کیلوگرم وزن دارد و بیش از ۵۰۰ عملکرد حیاتی در بدن انجام می‌دهد."
    ),
    TriviaQuestion(
        id = "sci_28",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.HARD,
        prompt = "پائین‌ترین دمای ممکن در طبیعت (صفر مطلق) تقریباً چند درجه سانتی‌گراد است؟",
        options = listOf("منفی ۱۷۳", "منفی ۲۷۳.۱۵", "منفی ۳۰۰", "منفی ۳۷۳"),
        correctIndex = 1,
        funFact = "صفر کلوین برابر منفی ۲۷۳.۱۵ سانتی‌گراد است که در آن حرکت گرمایی ذرات به حداقل می‌رسد."
    ),
    TriviaQuestion(
        id = "sci_29",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام عنصر شیمیایی بالاترین نقطه ذوب را در میان همه فلزات دارد؟",
        options = listOf("آهن", "تنگستن", "پلاتین", "تیتانیوم"),
        correctIndex = 1,
        funFact = "تنگستن در دمای ۳۴۲۲ درجه سانتی‌گراد ذوب می‌شود و به همین دلیل در رشته لامپ استفاده می‌شد."
    ),
    TriviaQuestion(
        id = "sci_30",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.HARD,
        prompt = "واژه «الگوریتم» از نام کدام دانشمند بزرگ ایرانی گرفته شده است؟",
        options = listOf("ابوریحان بیرونی", "محمد بن موسی خوارزمی", "ابن‌هیثم", "نصیرالدین طوسی"),
        correctIndex = 1,
        funFact = "نام لاتین خوارزمی (Algoritmi) به واژه بین‌المللی Algorithm تبدیل شد."
    ),
    TriviaQuestion(
        id = "sci_31",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.HARD,
        prompt = "بانی سیستم‌عامل هسته لینوکس (Linux) در سال ۱۹۹۱ چه کسی بود؟",
        options = listOf("دنیس ریچی", "لینوس توروالدز", "ریچارد استالمن", "کن تامپسون"),
        correctIndex = 1,
        funFact = "توروالدز در ۲۱ سالگی وقتی دانشجو بود هسته لینوکس را به عنوان یک پروژه سرگرمی نوشت."
    ),
    TriviaQuestion(
        id = "sci_32",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام ذره زیراتمی بار الکتریکی منفی دارد؟",
        options = listOf("پروتون", "نوترون", "الکترون", "پوزیترون"),
        correctIndex = 2,
        funFact = "الکترون در سال ۱۸۹۷ توسط جوزف جان تامسون کشف شد."
    ),
    TriviaQuestion(
        id = "sci_33",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام دانشمند ایرانی به عنوان «پدر نورشناسی (اپتیک) نوین» شناخته می‌شود؟",
        options = listOf("ابن‌هیثم", "زکریای رازی", "عمر خیام", "جابر بن حیان"),
        correctIndex = 0,
        funFact = "کتاب المناظر ابن‌هیثم اساس عملکرد دوربین تاریک‌خانه و علم اپتیک را پایه‌گذاری کرد."
    ),
    TriviaQuestion(
        id = "sci_34",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نماد شیمیایی عنصر پتاسیم در جدول تناوبی چیست؟",
        options = listOf("P", "Pt", "K", "Po"),
        correctIndex = 2,
        funFact = "نماد K از واژه لاتین جدید Kalium (برگرفته از «القلی» عربی) گرفته شده است."
    ),
    TriviaQuestion(
        id = "sci_35",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام قانون ترمودینامیک بیان می‌کند که آنتروپی یک سیستم ایزوله کاهش نمی‌یابد؟",
        options = listOf("قانون صفرم", "قانون اول", "قانون دوم", "قانون سوم"),
        correctIndex = 2,
        funFact = "قانون دوم جهت طبیعی فرآیندها و گذر گرما از جسم گرم به سرد را تعیین می‌کند."
    ),
    TriviaQuestion(
        id = "sci_36",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.HARD,
        prompt = "پدر هوش مصنوعی و طراح آزمون مشهور تشخیص انسان از ماشین کیست؟",
        options = listOf("آلن تورینگ", "کلود شانون", "جان فون نویمان", "آدا لاولیس"),
        correctIndex = 0,
        funFact = "آلن تورینگ در سال ۱۹۵۰ مقاله مشهور «ماشین‌های محاسباتی و هوش» را منتشر کرد."
    ),
    TriviaQuestion(
        id = "sci_37",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نام کوچک‌ترین استخوان بدن انسان که در گوش میانی است چیست؟",
        options = listOf("چکشی", "سندانی", "رکابی", "لاله‌ای"),
        correctIndex = 2,
        funFact = "استخوان رکابی تنها حدود ۳ میلی‌متر طول دارد و ارتعاشات صوت را منتقل می‌کند."
    ),
    TriviaQuestion(
        id = "sci_38",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در کدام سال نخستین آیفون توسط شرکت اپل معرفی شد؟",
        options = listOf("۲۰۰۵", "۲۰۰۶", "۲۰۰۷", "۲۰۰۸"),
        correctIndex = 2,
        funFact = "استیو جابز نخستین آیفون را در ۹ ژانویه ۲۰۰۷ روی صحنه معرفی کرد."
    ),
    TriviaQuestion(
        id = "sci_39",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.HARD,
        prompt = "پی‌اچ (pH) آب خالص در دمای ۲۵ درجه سانتی‌گراد برابر چند است؟",
        options = listOf("۵", "۷", "۹", "۱۴"),
        correctIndex = 1,
        funFact = "عدد ۷ خنثی است؛ کمتر از ۷ اسیدی و بیشتر از ۷ بازی (قلیایی) محسوب می‌شود."
    ),
    TriviaQuestion(
        id = "sci_40",
        category = TriviaCategory.SCIENCE_TECH,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام عنصر پس از هیدروژن فراوان‌ترین عنصر در کل جهان هستی است؟",
        options = listOf("اکسیژن", "کربن", "هلیم", "آهن"),
        correctIndex = 2,
        funFact = "هیدروژن و هلیم با هم نزدیک به ۹۸ درصد ماده معمولی کیهان را تشکیل می‌دهند."
    ),

    // ==================== SPORTS (40) ====================
    TriviaQuestion(
        id = "spt_01",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.EASY,
        prompt = "هر تیم فوتبال در زمین به طور استاندارد چند بازیکن (با دروازه‌بان) دارد؟",
        options = listOf("۹", "۱۰", "۱۱", "۱۲"),
        correctIndex = 2,
        funFact = "قانون ۱۱ بازیکن از سال ۱۸۷۰ در فوتبال مدرن تثبیت شد."
    ),
    TriviaQuestion(
        id = "spt_02",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام کشور بیشترین قهرمانی در تاریخ جام جهانی فوتبال را دارد؟",
        options = listOf("آلمان", "ایتالیا", "برزیل", "آرژانتین"),
        correctIndex = 2,
        funFact = "برزیل ۵ بار (۱۹۵۸، ۱۹۶۲، ۱۹۷۰، ۱۹۹۴ و ۲۰۰۲) قهرمان جهان شده است."
    ),
    TriviaQuestion(
        id = "spt_03",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام کشور قهرمان جام جهانی فوتبال ۲۰۲۲ قطر شد؟",
        options = listOf("فرانسه", "برزیل", "آرژانتین", "کرواسی"),
        correctIndex = 2,
        funFact = "آرژانتین در فینال هیجان‌انگیز با شکست فرانسه در ضربات پنالتی سومین ستاره‌اش را گرفت."
    ),
    TriviaQuestion(
        id = "spt_04",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.EASY,
        prompt = "حلقه‌های پرچم المپیک چند عدد هستند؟",
        options = listOf("۴", "۵", "۶", "۷"),
        correctIndex = 1,
        funFact = "پنج حلقه در هم تنیده نماینده پیوند پنج قاره مسکونی جهان در ورزش است."
    ),
    TriviaQuestion(
        id = "spt_05",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.EASY,
        prompt = "هر تیم بسکتبال در داخل زمین هم‌زمان چند بازیکن دارد؟",
        options = listOf("۴", "۵", "۶", "۷"),
        correctIndex = 1,
        funFact = "مسابقات رسمی بسکتبال با حضور ۵ بازیکن از هر تیم در ۴ کوارتر برگزار می‌شود."
    ),
    TriviaQuestion(
        id = "spt_06",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.EASY,
        prompt = "در والیبال هر تیم هم‌زمان چند بازیکن در زمین دارد؟",
        options = listOf("۵", "۶", "۷", "۴"),
        correctIndex = 1,
        funFact = "بازیکنان والیبال با چرخش ساعت‌گرد پس از گرفتن امتیاز سرویس جای خود را عوض می‌کنند."
    ),
    TriviaQuestion(
        id = "spt_07",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.EASY,
        prompt = "تیم ملی فوتبال ایران نخستین بار در چه سالی به جام جهانی صعود کرد؟",
        options = listOf("۱۹۷۴", "۱۹۷۸", "۱۹۹۸", "۱۹۸۶"),
        correctIndex = 1,
        funFact = "ایران در جام جهانی ۱۹۷۸ آرژانتین برای نخستین بار به میدان رفت."
    ),
    TriviaQuestion(
        id = "spt_08",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام اسطوره فوتبال ایران نخستین بازیکنی بود که در بازی‌های ملی به رکورد بالای ۱۰۰ گل رسید؟",
        options = listOf("خداداد عزیزی", "علی دایی", "کریم باقری", "مهدی مهدوی‌کیا"),
        correctIndex = 1,
        funFact = "علی دایی با ۱۰۹ گل ملی رسمی سال‌ها رکورددار گلزنی تاریخ فوتبال جهان بود."
    ),
    TriviaQuestion(
        id = "spt_09",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.EASY,
        prompt = "مدت زمان قانونی یک مسابقه فوتبال (بدون وقت‌های اضافه) چند دقیقه است؟",
        options = listOf("۶۰ دقیقه", "۸۰ دقیقه", "۹۰ دقیقه", "۱۰۰ دقیقه"),
        correctIndex = 2,
        funFact = "بازی در دو نیمه ۴۵ دقیقه‌ای با ۱۵ دقیقه استراحت بین دو نیمه برگزار می‌شود."
    ),
    TriviaQuestion(
        id = "spt_10",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.EASY,
        prompt = "نقطه پنالتی در فوتبال در فاصله چند متری خط دروازه قرار دارد؟",
        options = listOf("۹ متر", "۱۱ متر", "۱۵ متر", "۱۶.۵ متر"),
        correctIndex = 1,
        funFact = "فاصله پنالتی دقیقاً ۱۲ یارد است که معادل ۱۰.۹۷ متر (تقریباً ۱۱ متر) می‌شود."
    ),
    TriviaQuestion(
        id = "spt_11",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام کشور میزبان المپیک تابستانی ۲۰۲۴ بود؟",
        options = listOf("ژاپن", "فرانسه", "آمریکا", "انگلستان"),
        correctIndex = 1,
        funFact = "المپیک ۲۰۲۴ پاریس دقیقاً صد سال پس از میزبانی ۱۹۲۴ این شهر برگزار شد."
    ),
    TriviaQuestion(
        id = "spt_12",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام باشگاه بیشترین قهرمانی در تاریخ لیگ قهرمانان اروپا را دارد؟",
        options = listOf("بارسلونا", "رئال مادرید", "آث میلان", "بایرن مونیخ"),
        correctIndex = 1,
        funFact = "رئال مادرید با اختلاف زیاد پرافتخارترین تیم تاریخ لیگ قهرمانان اروپاست."
    ),
    TriviaQuestion(
        id = "spt_13",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "فاصله دویدن در مسابقه دوی ماراتن تقریباً چند کیلومتر است؟",
        options = listOf("۲۱ کیلومتر", "۳۲ کیلومتر", "۴۲.۱۹۵ کیلومتر", "۵۰ کیلومتر"),
        correctIndex = 2,
        funFact = "این مسافت دقیق در المپیک ۱۹۰۸ لندن از کاخ ویندزور تا ورزشگاه المپیک تثبیت شد."
    ),
    TriviaQuestion(
        id = "spt_14",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "در کدام سال نخستین جام جهانی فوتبال برگزار شد و میزبان چه کشوری بود؟",
        options = listOf("۱۹۲۸ - فرانسه", "۱۹۳۰ - اروگوئه", "۱۹۳۴ - ایتالیا", "۱۹۵۰ - برزیل"),
        correctIndex = 1,
        funFact = "اروگوئه علاوه بر میزبانی، با شکست آرژانتین در فینال نخستین قهرمان هم شد."
    ),
    TriviaQuestion(
        id = "spt_15",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام بازیکن بیشترین توپ طلای فوتبال جهان را کسب کرده است؟",
        options = listOf("کریستیانو رونالدو", "لیونل مسی", "میشل پلاتینی", "یوهان کرایف"),
        correctIndex = 1,
        funFact = "لیونل مسی با کسب ۸ توپ طلا رکورددار تاریخی این جایزه است."
    ),
    TriviaQuestion(
        id = "spt_16",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "تیم ملی فوتبال ایران در چه سالی نخستین بار قهرمان جام ملت‌های آسیا شد؟",
        options = listOf("۱۹۶۸", "۱۹۷۲", "۱۹۷۶", "۱۹۸۰"),
        correctIndex = 0,
        funFact = "ایران سه دوره پیاپی در سال‌های ۱۹۶۸، ۱۹۷۲ و ۱۹۷۶ قهرمان جام ملت‌های آسیا شد."
    ),
    TriviaQuestion(
        id = "spt_17",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نام باستانی ورزشگاه محل برگزاری المپیک‌های عصر باستان در کدام کشور بود؟",
        options = listOf("ایتالیا", "یونان", "مصر", "ترکیه"),
        correctIndex = 1,
        funFact = "بازی‌های المپیک باستان از ۷۷۶ پیش از میلاد در شهر المپیا در یونان آغاز شد."
    ),
    TriviaQuestion(
        id = "spt_18",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام دونده جامائیکایی رکورددار دوی ۱۰۰ متر جهان با زمان ۹.۵۸ ثانیه است؟",
        options = listOf("تایسون گی", "یوسین بولت", "کارل لوئیس", "آسافا پاول"),
        correctIndex = 1,
        funFact = "یوسین بولت این رکورد شگفت‌انگیز را در مسابقات جهانی ۲۰۰۹ برلین ثبت کرد."
    ),
    TriviaQuestion(
        id = "spt_19",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "مسابقه گرنداسلم «ویمبلدون» در تنیس روی چه نوع زمینی برگزار می‌شود؟",
        options = listOf("خاکی", "چمن", "سخت (هارد کورت)", "موکت"),
        correctIndex = 1,
        funFact = "ویمبلدون قدیمی‌ترین تورنمنت تنیس جهان است و بازیکنان باید لباس سفید بپوشند."
    ),
    TriviaQuestion(
        id = "spt_20",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام بازیکن فوتبال ایران لقب «موشک» و «فوتبالیست سریع بوندس‌لیگا» را داشت؟",
        options = listOf("مهدی مهدوی‌کیا", "جواد نکونام", "علی کریمی", "فرهاد مجیدی"),
        correctIndex = 0,
        funFact = "مهدوی‌کیا در هامبورگ دو بار به عنوان بهترین بازیکن فصل تیمش انتخاب شد."
    ),
    TriviaQuestion(
        id = "spt_21",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "در بوکس حرفه‌ای، هر راند استاندارد چند دقیقه طول می‌کشد؟",
        options = listOf("۲ دقیقه", "۳ دقیقه", "۴ دقیقه", "۵ دقیقه"),
        correctIndex = 1,
        funFact = "در بوکس حرفه‌ای مردان هر راند ۳ دقیقه و استراحت بین دو راند ۱ دقیقه است."
    ),
    TriviaQuestion(
        id = "spt_22",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام کشتی‌گیر افسانه‌ای ایران به لقب ماندگار «جهان‌پهلوان» شهرت دارد؟",
        options = listOf("امامعلی حبیبی", "غلامرضا تختی", "عبدالله موحد", "منصور برزگر"),
        correctIndex = 1,
        funFact = "غلامرضا تختی علاوه بر طلای المپیک ۱۹۵۶ ملبورن، به خاطر جوانمردی و منش پهلوانی محبوبیت جاودان یافت."
    ),
    TriviaQuestion(
        id = "spt_23",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نام ستاره بسکتبال NBA که به «پادشاه» (King) معروف است چیست؟",
        options = listOf("استفن کری", "لبرون جیمز", "کوین دورانت", "شکیل اونیل"),
        correctIndex = 1,
        funFact = "لبرون جیمز نخستین بازیکن تاریخ NBA شد که از مرز ۴۰ هزار امتیاز عبور کرد."
    ),
    TriviaQuestion(
        id = "spt_24",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "در فوتسال هر تیم هم‌زمان چند بازیکن در زمین دارد؟",
        options = listOf("۴", "۵", "۶", "۷"),
        correctIndex = 1,
        funFact = "فوتسال با یک دروازه‌بان و چهار بازیکن زمین در دو نیمه ۲۰ دقیقه‌ای مفید برگزار می‌شود."
    ),
    TriviaQuestion(
        id = "spt_25",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام ورزشکار ایرانی نخستین مدال طلای المپیک تاریخ ایران را کسب کرد؟",
        options = listOf("غلامرضا تختی", "امامعلی حبیبی", "حسین رضازاده", "هادی ساعی"),
        correctIndex = 1,
        funFact = "امامعلی حبیبی در المپیک ۱۹۵۶ ملبورن در کشتی آزاد نخستین طلای المپیک ایران را گرفت."
    ),
    TriviaQuestion(
        id = "spt_26",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "پرتاب از پشت قوس سه‌امتیازی در بسکتبال چند امتیاز دارد؟",
        options = listOf("۲ امتیاز", "۳ امتیاز", "۴ امتیاز", "۱ امتیاز"),
        correctIndex = 1,
        funFact = "خط سه‌امتیازی در NBA حدود ۷.۲۴ متر از سبد فاصله دارد."
    ),
    TriviaQuestion(
        id = "spt_27",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در شطرنج اگر هیچ مهره‌ای جابه‌جا نشود و تنها اسب‌ها حرکت داده شوند، کدام مهره می‌تواند از روی مهره‌های دیگر بپرد؟",
        options = listOf("رخ", "فیل", "اسب", "وزیر"),
        correctIndex = 2,
        funFact = "اسب تنها مهره شطرنج است که قابلیت پرش از روی مهره‌های خودی و حریف را دارد."
    ),
    TriviaQuestion(
        id = "spt_28",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام تیم ملی تنها تیمی است که در تمام ادوار جام جهانی فوتبال حضور داشته؟",
        options = listOf("آلمان", "ایتالیا", "برزیل", "آرژانتین"),
        correctIndex = 2,
        funFact = "برزیل از سال ۱۹۳۰ تا امروز حتی یک جام جهانی را هم از دست نداده است."
    ),
    TriviaQuestion(
        id = "spt_29",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در کدام سال جام جهانی فوتبال برای نخستین بار با حضور ۴۸ تیم برگزار می‌شود؟",
        options = listOf("۲۰۲۲", "۲۰۲۶", "۲۰۳۰", "۲۰۳۴"),
        correctIndex = 1,
        funFact = "جام جهانی ۲۰۲۶ به میزبانی مشترک آمریکا، کانادا و مکزیک برگزار می‌شود."
    ),
    TriviaQuestion(
        id = "spt_30",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.HARD,
        prompt = "ورزشگاه خانگی باشگاه فوتبال بایرن مونیخ در آلمان چیست؟",
        options = listOf("سیگنال ایدونا پارک", "آلیانتس آرنا", "برنابئو", "سن‌سیرو"),
        correctIndex = 1,
        funFact = "نمای بیرونی آلیانتس آرنا می‌تواند با رنگ‌های قرمز، سفید و آبی نورپردازی شود."
    ),
    TriviaQuestion(
        id = "spt_31",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در بازی بدمینتون نام توپ پردار چیست؟",
        options = listOf("پاک", "شاتل‌کاک", "کیوبال", "پین‌بام"),
        correctIndex = 1,
        funFact = "شاتل‌کاک در ضربه اسمش حرفه‌ای می‌تواند به سرعتی بیش از ۴۰۰ کیلومتر بر ساعت برسد."
    ),
    TriviaQuestion(
        id = "spt_32",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام ورزشکار ایرانی با ۳ مدال المپیک (دو طلا و یک برنز) پرافتخارترین تکواندوکار ایران است؟",
        options = listOf("یوسف کرمی", "هادی ساعی", "مهدی بیباک", "مسعود حجی‌زواره"),
        correctIndex = 1,
        funFact = "هادی ساعی در سیدنی برنز و در آتن و پکن طلای المپیک را به دست آورد."
    ),
    TriviaQuestion(
        id = "spt_33",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در گلف اصطلاح «ایگل» (Eagle) به چه معناست؟",
        options = listOf("یک ضربه کمتر از پار", "دو ضربه کمتر از پار", "سه ضربه بیشتر از پار", "سوراخ در یک ضربه"),
        correctIndex = 1,
        funFact = "در گلف یک ضربه زیر پار «بردی» و دو ضربه زیر پار «ایگل» نام دارد."
    ),
    TriviaQuestion(
        id = "spt_34",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.HARD,
        prompt = "دو رقیب دیرینه آث میلان و اینتر میلان بازی‌های خانگی خود را در کدام ورزشگاه مشترک برگزار می‌کنند؟",
        options = listOf("سن‌سیرو (جوزپه مه‌آتزا)", "اولدترافورد", "نیوکمپ", "آنفیلد"),
        correctIndex = 0,
        funFact = "دو رقیب دیرینه آث میلان و اینتر میلان به طور مشترک در سن‌سیرو بازی می‌کنند."
    ),
    TriviaQuestion(
        id = "spt_35",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام دروازه‌بان ایتالیایی بیشترین بازی ملی تاریخ تیم ملی ایتالیا را در کارنامه دارد؟",
        options = listOf("دینو زوف", "جانلوئیجی بوفون", "دوناروما", "والتر زنگا"),
        correctIndex = 1,
        funFact = "بوفون ۱۷۶ بازی ملی برای ایتالیا انجام داد و در سال ۲۰۰۶ قهرمان جهان شد."
    ),
    TriviaQuestion(
        id = "spt_36",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.HARD,
        prompt = "باشگاه فوتبال استقلال تهران در تاریخ جام باشگاه‌های آسیا چند بار قهرمان شده است؟",
        options = listOf("۱ بار", "۲ بار", "۳ بار", "۴ بار"),
        correctIndex = 1,
        funFact = "استقلال در سال‌های ۱۹۷۰ (با نام تاج) و ۱۹۹۱ دو ستاره قهرمانی آسیا را کسب کرد."
    ),
    TriviaQuestion(
        id = "spt_37",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نخستین ورزشکاری که در جام جهانی فوتبال هم به عنوان بازیکن و هم مربی قهرمان شد که بود؟",
        options = listOf("فرانتس بکن‌باوئر", "ماریو زاگالو", "دیدیه دشان", "پله"),
        correctIndex = 1,
        funFact = "ماریو زاگالوی برزیلی پیش از بکن‌باوئر و دشان این افتخار تاریخی را کسب کرد."
    ),
    TriviaQuestion(
        id = "spt_38",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.HARD,
        prompt = "تنیس‌باز صرب که بیشترین قهرمانی گرنداسلم انفرادی مردان را دارد کیست؟",
        options = listOf("راجر فدرر", "رافائل نادال", "نواک جوکوویچ", "اندی ماری"),
        correctIndex = 2,
        funFact = "نواک جوکوویچ با عبور از رکورد نادال و فدرر به ۲۴ قهرمانی گرنداسلم رسید."
    ),
    TriviaQuestion(
        id = "spt_39",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در مسابقات فرمول یک، پیست مشهور «مونزا» در کدام کشور قرار دارد؟",
        options = listOf("اسپانیا", "ایتالیا", "فرانسه", "آلمان"),
        correctIndex = 1,
        funFact = "مونزا به «معبد سرعت» مشهور است و خانه تیم افسانه‌ای فراری محسوب می‌شود."
    ),
    TriviaQuestion(
        id = "spt_40",
        category = TriviaCategory.SPORTS,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در المپیک تابستانی، کدام شناگر آمریکایی با ۲۳ مدال طلا رکورددار تاریخ است؟",
        options = listOf("مارک اسپیتز", "مایکل فلپس", "کالب درسل", "رایان لاکتی"),
        correctIndex = 1,
        funFact = "مایکل فلپس مجموعاً ۲۸ مدال المپیکی (۲۳ طلا، ۳ نقره، ۲ برنز) در کارنامه دارد."
    )
)
