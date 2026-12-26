package com.example.game.trivia

/**
 * ۸۰ سوال تأییدشده فارسی در دسته‌های «طبیعت و فضا» (۴۰) و «هوش و عمومی» (۴۰).
 */
internal val TRIVIA_NATURE_AND_LOGIC_QUESTIONS: List<TriviaQuestion> = listOf(
    // ==================== NATURE_SPACE (40) ====================
    TriviaQuestion(
        id = "nat_01",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "بزرگ‌ترین سیاره منظومه شمسی کدام است؟",
        options = listOf("زحل", "مشتری", "نپتون", "مریخ"),
        correctIndex = 1,
        funFact = "جرم سیاره مشتری بیش از دو برابر مجموع جرم تمام سیاره‌های دیگر منظومه شمسی است."
    ),
    TriviaQuestion(
        id = "nat_02",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام سیاره به دلیل خاک سرشار از اکسید آهن به «سیاره سرخ» معروف است؟",
        options = listOf("زهره", "عطارد", "مریخ", "اورانوس"),
        correctIndex = 2,
        funFact = "مریخ دارای بلندترین آتشفشان منظومه شمسی به نام المپوس مونس است."
    ),
    TriviaQuestion(
        id = "nat_03",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "بزرگ‌ترین جانور زنده‌ای که تاکنون روی کره زمین زیسته است کدام است؟",
        options = listOf("فیل آفریقایی", "نهنگ آبی", "کوسه سفید", "دایناسور تیرانوسوروس"),
        correctIndex = 1,
        funFact = "طول نهنگ آبی می‌تواند به حدود ۳۰ متر و وزنش به نزدیک ۲۰۰ تن برسد."
    ),
    TriviaQuestion(
        id = "nat_04",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "نزدیک‌ترین سیاره به خورشید در منظومه شمسی کدام است؟",
        options = listOf("زهره", "عطارد (تیر)", "زمین", "مریخ"),
        correctIndex = 1,
        funFact = "یک سال در سیاره عطارد تنها ۸۸ روز زمینی طول می‌کشد."
    ),
    TriviaQuestion(
        id = "nat_05",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "سریع‌ترین پستاندار خشکی‌زی در کره زمین کدام است؟",
        options = listOf("شیر", "یوزپلنگ (چیتا)", "غزال", "پلنگ"),
        correctIndex = 1,
        funFact = "یوزپلنگ در مسافت‌های کوتاه می‌تواند به سرعتی بالای ۱۱۰ کیلومتر بر ساعت برسد."
    ),
    TriviaQuestion(
        id = "nat_06",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "نام کهکشانی که منظومه شمسی در آن قرار دارد چیست؟",
        options = listOf("آندرومدا", "راه شیری", "سه تایی", "چرخ‌فلک"),
        correctIndex = 1,
        funFact = "کهکشان راه شیری یک کهکشان مارپیچی با بیش از ۱۰۰ میلیارد ستاره است."
    ),
    TriviaQuestion(
        id = "nat_07",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "درخت‌ها در فرایند فتوسنتز کدام گاز را از هوا جذب می‌کنند؟",
        options = listOf("اکسیژن", "دی‌اکسید کربن", "نیتروژن", "هلیم"),
        correctIndex = 1,
        funFact = "گیاهان با کمک نور خورشید و کلروفیل، دی‌اکسید کربن را به اکسیژن و قند تبدیل می‌کنند."
    ),
    TriviaQuestion(
        id = "nat_08",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام سیاره به خاطر حلقه‌های بسیار گسترده و درخشانش شهرت دارد؟",
        options = listOf("زحل (کیوان)", "زمین", "عطارد", "زهره"),
        correctIndex = 0,
        funFact = "حلقه‌های زحل از میلیاردها تکه یخ و سنگ با اندازه‌های مختلف تشکیل شده‌اند."
    ),
    TriviaQuestion(
        id = "nat_09",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام جانور تنها پستاندار قادر به پرواز واقعی و مداوم است؟",
        options = listOf("سنجاب پرنده", "خفاش", "شترمرغ", "پنگوئن"),
        correctIndex = 1,
        funFact = "خفاش‌ها برای یافتن مسیر و شکار در تاریکی از پژواک‌یابی صوتی استفاده می‌کنند."
    ),
    TriviaQuestion(
        id = "nat_10",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "یوزپلنگ آسیایی امروزه در حیات وحش کدام کشور تنها زیستگاه باقی‌مانده‌اش را دارد؟",
        options = listOf("هند", "ایران", "عربستان", "مغولستان"),
        correctIndex = 1,
        funFact = "زیستگاه اصلی یوزپلنگ ایرانی در پارک ملی توران و مناطق بیابانی شرق ایران است."
    ),
    TriviaQuestion(
        id = "nat_11",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.EASY,
        prompt = "بلندترین پستاندار خشکی در جهان کدام جانور است؟",
        options = listOf("فیل", "زرافه", "کرگدن", "اسب آبی"),
        correctIndex = 1,
        funFact = "زرافه با گردن بلندی که تنها ۷ مهره (مانند انسان!) دارد تا ۵.۵ متر قد می‌کشد."
    ),
    TriviaQuestion(
        id = "nat_12",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "داغ‌ترین سیاره منظومه شمسی کدام است؟",
        options = listOf("عطارد", "زهره (ناهید)", "مریخ", "مشتری"),
        correctIndex = 1,
        funFact = "به دلیل اثر گلخانه‌ای شدید جو ضخیم دی‌اکسید کربن، دمای زهره به بالای ۴۶۰ درجه می‌رسد."
    ),
    TriviaQuestion(
        id = "nat_13",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نخستین انسانی که در سال ۱۹۶۱ به فضا سفر کرد که بود؟",
        options = listOf("نیل آرمسترانگ", "یوری گاگارین", "باز آلدرین", "جان گلن"),
        correctIndex = 1,
        funFact = "یوری گاگارین با فضاپیمای وستوک-۱ به مدت ۱۰۸ دقیقه مدار زمین را دور زد."
    ),
    TriviaQuestion(
        id = "nat_14",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نخستین انسانی که در سال ۱۹۶۹ روی ماه قدم گذاشت چه کسی بود؟",
        options = listOf("یوری گاگارین", "نیل آرمسترانگ", "مایکل کالینز", "آلن شپرد"),
        correctIndex = 1,
        funFact = "مأموریت آپولو ۱۱ با موفقیت فرود آمد و آرمسترانگ جمله تاریخی «گامی کوچک برای انسان» را گفت."
    ),
    TriviaQuestion(
        id = "nat_15",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "اختاپوس (هشت‌پا) چند قلب دارد؟",
        options = listOf("۱ قلب", "۲ قلب", "۳ قلب", "۴ قلب"),
        correctIndex = 2,
        funFact = "دو قلب خون را به آبشش‌ها و قلب سوم آن را به سراسر بدن پمپ می‌کند."
    ),
    TriviaQuestion(
        id = "nat_16",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "بزرگ‌ترین قمر سیاره زحل که جو غلیظی دارد چه نام دارد؟",
        options = listOf("اروپا", "تایتان", "گانیمد", "فوبوس"),
        correctIndex = 1,
        funFact = "روی سطح تایتان دریاچه‌ها و باران‌هایی از متان مایع وجود دارد."
    ),
    TriviaQuestion(
        id = "nat_17",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام عنصر و ماده رنگ سبز برگ گیاهان را ایجاد می‌کند؟",
        options = listOf("ملانین", "کلروفیل (سبزینه)", "هموگلوبین", "کراتین"),
        correctIndex = 1,
        funFact = "کلروفیل نور قرمز و آبی را جذب کرده و نور سبز را بازتاب می‌دهد."
    ),
    TriviaQuestion(
        id = "nat_18",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نزدیک‌ترین ستاره به زمین پس از خورشید کدام است؟",
        options = listOf("شعرای یمانی", "پروکسیما قنطورس", "پولاریس (قطبی)", "وگا"),
        correctIndex = 1,
        funFact = "پروکسیما قنطورس حدود ۴.۲۴ سال نوری از ما فاصله دارد."
    ),
    TriviaQuestion(
        id = "nat_19",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "تعداد سیاره‌های اصلی منظومه شمسی از سال ۲۰۰۶ (پس از سیاره کوتوله شدن پلوتو) چند تا است؟",
        options = listOf("۷", "۸", "۹", "۱۰"),
        correctIndex = 1,
        funFact = "اتحادیه بین‌المللی اخترشناسی در ۲۰۰۶ پلوتو را به عنوان سیاره کوتوله دسته‌بندی کرد."
    ),
    TriviaQuestion(
        id = "nat_20",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام پرنده قادر است به صورت وارونه و به سمت عقب پرواز کند؟",
        options = listOf("عقاب", "مرغ مگس‌خوار (کولیبری)", "پرستو", "دارکوب"),
        correctIndex = 1,
        funFact = "مرغ مگس‌خوار بال‌هایش را بیش از ۵۰ بار در ثانیه می‌زند و در هوا معلق می‌ماند."
    ),
    TriviaQuestion(
        id = "nat_21",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کویر لوت در ایران کدام پدیده جهانی را در بخش گندم‌بریان به ثبت رسانده است؟",
        options = listOf("بیشترین بارش سالانه", "یکی از بالاترین دماهای ثبت‌شده سطح زمین", "بزرگ‌ترین جنگل نخل", "بلندترین آبشار کویری"),
        correctIndex = 1,
        funFact = "ماهواره‌ها دمای سطح زمین در لوت را بالاتر از ۷۰ درجه سانتی‌گراد ثبت کرده‌اند."
    ),
    TriviaQuestion(
        id = "nat_22",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نام بزرگ‌ترین تلسکوپ فضایی فروسرخ که در دسامبر ۲۰۲۱ به فضا پرتاب شد چیست؟",
        options = listOf("هابل", "جیمز وب (JWST)", "کپلر", "اسپیتزر"),
        correctIndex = 1,
        funFact = "آینه طلایی جیمز وب ۶.۵ متر قطر دارد و تا بیش از ۱۳ میلیارد سال نوری قبل را می‌بیند."
    ),
    TriviaQuestion(
        id = "nat_23",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "لایه اوزون (Ozone) در کدام لایه از جو زمین قرار دارد؟",
        options = listOf("تروپوسفر", "استراتوسفر", "مزوسفر", "ترموسفر"),
        correctIndex = 1,
        funFact = "لایه اوزون بخش عمده پرتو فرابنفش زیان‌بار خورشید را جذب می‌کند."
    ),
    TriviaQuestion(
        id = "nat_24",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "دوره چرخش کامل زمین به دور محور خودش که شبانه‌روز را می‌سازد تقریباً چقدر است؟",
        options = listOf("۱۲ ساعت", "۲۴ ساعت", "۳۰ روز", "۳۶۵ روز"),
        correctIndex = 1,
        funFact = "چرخش واقعی نجومی زمین ۲۳ ساعت و ۵۶ دقیقه و ۴ ثانیه طول می‌کشد."
    ),
    TriviaQuestion(
        id = "nat_25",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام عنصر و ویژگی باعث می‌شود خون خرچنگ نعل‌اسبی آبی‌رنگ باشد؟",
        options = listOf("آهن", "مس (هموسیانین)", "روی", "طلا"),
        correctIndex = 1,
        funFact = "در حالی که خون انسان به خاطر آهن قرمز است، هموسیانینِ حاوی مس خون را آبی می‌کند."
    ),
    TriviaQuestion(
        id = "nat_26",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "مشهورترین سیاه‌چاله ابرپرجرم در مرکز کهکشان راه شیری چه نام دارد؟",
        options = listOf("M87", "کمان A* (Sagittarius A*)", "سیگنوس X-1", "شکارچی"),
        correctIndex = 1,
        funFact = "در سال ۲۰۲۲ نخستین تصویر مستقیم از حلقه گازی اطراف کمان A* منتشر شد."
    ),
    TriviaQuestion(
        id = "nat_27",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "بزرگ‌ترین قمر کل منظومه شمسی کدام قمر است؟",
        options = listOf("تایتان", "گانیمد", "ماه زمین", "آیو"),
        correctIndex = 1,
        funFact = "گانیمد (قمر سیاره مشتری) حتی از سیاره عطارد هم بزرگ‌تر است."
    ),
    TriviaQuestion(
        id = "nat_28",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام سیاره منظومه شمسی به دلیل چرخش معکوس (ساعت‌گرد) تقریباً به پهلو می‌چرخد؟",
        options = listOf("نپتون", "اورانوس", "مریخ", "عطارد"),
        correctIndex = 1,
        funFact = "انحراف محوری اورانوس حدود ۹۸ درجه است؛ گویی روی مدارش غلت می‌زند."
    ),
    TriviaQuestion(
        id = "nat_29",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "یک «سال نوری» در اخترشناسی واحد اندازه‌گیری چه کمیتی است؟",
        options = listOf("زمان", "مسافت", "روشنایی", "سرعت"),
        correctIndex = 1,
        funFact = "یک سال نوری برابر مسافتی است که نور در یک سال طی می‌کند (حدود ۹.۴۶ تریلیون کیلومتر)."
    ),
    TriviaQuestion(
        id = "nat_30",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام درخت به دلیل عمر بیش از ۴ هزار سال در استان یزد ایران شهرت جهانی دارد؟",
        options = listOf("چنار نیاوران", "سرو ابرکوه", "بلوط زاگرس", "گردوی دامغان"),
        correctIndex = 1,
        funFact = "سرو ابرکوه یکی از کهن‌سال‌ترین موجودات زنده ایران و جهان با عمری حدود ۴۰۰۰ تا ۴۵۰۰ سال است."
    ),
    TriviaQuestion(
        id = "nat_31",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در اکولوژی و جانورشناسی، کدام پستاندار دریایی به خاطر دندان عاج بلند مارپیچی‌اش «تک‌شاخ دریا» نامیده می‌شود؟",
        options = listOf("دلفین", "نهنگ ناروال", "فک پلنگی", "وال قاتل"),
        correctIndex = 1,
        funFact = "شاخ ناروال در اصل یک دندان نیش رشدیافته از فک بالا تا طول ۳ متر است."
    ),
    TriviaQuestion(
        id = "nat_32",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "پدیده‌ای که در آن ماه دقیقاً بین زمین و خورشید قرار می‌گیرد و سایه‌اش روی زمین می‌افتد چه نام دارد؟",
        options = listOf("ماه‌گرفتگی (خسوف)", "خورشیدگرفتگی (کسوف)", "انقلاب تابستانی", "اعتدال بهاری"),
        correctIndex = 1,
        funFact = "خورشیدگرفتگی کامل تنها در فاز «ماه نو» رخ می‌دهد."
    ),
    TriviaQuestion(
        id = "nat_33",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام درخت و جنگل کم‌نظیر در جنوب ایران به صورت طبیعی درون آب شور دریا رشد می‌کنند؟",
        options = listOf("جنگل هیرکانی", "جنگل حرا (مانگرو)", "جنگل ارسباران", "جنگل بلوط"),
        correctIndex = 1,
        funFact = "درختان حرا در قشم و سواحل خلیج فارس نمک آب دریا را تصفیه می‌کنند."
    ),
    TriviaQuestion(
        id = "nat_34",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "ستاره معروف «قطبی» (Polaris) در انتهای دسته کدام صورت فلکی قرار دارد؟",
        options = listOf("دب اکبر", "دب اصغر", "جبار", "کاسیوپیا"),
        correctIndex = 1,
        funFact = "به دلیل نزدیکی به امتداد محور شمال زمین، ستاره قطبی در آسمان شب جابه‌جا به نظر نمی‌رسد."
    ),
    TriviaQuestion(
        id = "nat_35",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام پدیده جوی نام «بادهای صد و بیست روزه» را در جنوب شرق ایران گرفته است؟",
        options = listOf("بادهای موسمی گیلان", "بادهای سیستان", "توفان‌های هرمز", "نسیم خزر"),
        correctIndex = 1,
        funFact = "این بادهای تابستانی از خرداد تا مهر در دشت سیستان می‌وزند و الهام‌بخش آسیاب‌های بادی قدیمی بوده‌اند."
    ),
    TriviaQuestion(
        id = "nat_36",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نام بزرگ‌ترین ساختار مرجانی زنده کره زمین که از فضا هم دیده می‌شود چیست؟",
        options = listOf("صخره‌های قرمز", "دیواره بزرگ مرجانی استرالیا", "مرجان‌های باهاما", "تپه‌های کیش"),
        correctIndex = 1,
        funFact = "این دیواره در ساحل کوئینزلند استرالیا بیش از ۲۳۰۰ کیلومتر امتداد دارد."
    ),
    TriviaQuestion(
        id = "nat_37",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "چند درصد از سطح کره زمین با آب پوشیده شده است؟",
        options = listOf("حدود ۵۰٪", "حدود ۶۱٪", "حدود ۷۱٪", "حدود ۸۸٪"),
        correctIndex = 2,
        funFact = "بیش از ۹۶ درصد کل آب زمین شور و درون اقیانوس‌ها قرار دارد."
    ),
    TriviaQuestion(
        id = "nat_38",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "ستاره دنباله‌دار «هالی» تقریباً هر چند سال یک بار از نزدیکی زمین عبور می‌کند؟",
        options = listOf("هر ۲۵ سال", "هر ۵۰ سال", "هر ۷۵ تا ۷۶ سال", "هر ۱۲۰ سال"),
        correctIndex = 2,
        funFact = "دفعه بعدی که دنباله‌دار هالی با چشم غیرمسلح دیده خواهد شد در سال ۲۰۶۱ است."
    ),
    TriviaQuestion(
        id = "nat_39",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کاوشگر «ویجر ۱» (Voyager 1) ساخت ناسا در چه سالی به فضا پرتاب شد؟",
        options = listOf("۱۹۶۹", "۱۹۷۷", "۱۹۸۶", "۱۹۹۵"),
        correctIndex = 1,
        funFact = "ویجر ۱ دورترین شیء ساخت دست بشر از زمین است و از منظومه شمسی خارج شده است."
    ),
    TriviaQuestion(
        id = "nat_40",
        category = TriviaCategory.NATURE_SPACE,
        difficulty = TriviaDifficulty.HARD,
        prompt = "مشهورترین شکارچی پستاندار و درخت‌نشین شمال ایران که از خویشاوندان پلنگ است؟",
        options = listOf("پلنگ ایرانی", "ببر مازندران", "شیر ایرانی", "روباه شنی"),
        correctIndex = 0,
        funFact = "پلنگ ایرانی یکی از بزرگ‌ترین زیرگونه‌های پلنگ در جهان است و در ارتفاعات البرز و زاگرس می‌زید."
    ),

    // ==================== LOGIC_GENERAL (40) ====================
    TriviaQuestion(
        id = "log_01",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.EASY,
        prompt = "هر سال معمولی (غیرکبیسه) خورشیدی چند روز دارد؟",
        options = listOf("۳۶۰ روز", "۳۶۴ روز", "۳۶۵ روز", "۳۶۶ روز"),
        correctIndex = 2,
        funFact = "در سال کبیسه اسفندماه ۳۰ روزه می‌شود و سال ۳۶۶ روز خواهد داشت."
    ),
    TriviaQuestion(
        id = "log_02",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.EASY,
        prompt = "عدد بعدی در دنباله «۲، ۴، ۸، ۱۶، ...» کدام است؟",
        options = listOf("۲۴", "۳۰", "۳۲", "۳۶"),
        correctIndex = 2,
        funFact = "هر جمله از ضرب جمله قبلی در عدد ۲ به دست می‌آید."
    ),
    TriviaQuestion(
        id = "log_03",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.EASY,
        prompt = "اگر ساعت دیواری ۳:۰۰ باشد، زاویه بین عقربه ساعت‌شمار و دقیقه‌شمار چند درجه است؟",
        options = listOf("۶۰ درجه", "۹۰ درجه", "۱۲۰ درجه", "۱۸۰ درجه"),
        correctIndex = 1,
        funFact = "هر عدد روی صفحه ساعت معادل ۳۰ درجه است؛ پس ۳ ضربدر ۳۰ می‌شود ۹۰ درجه."
    ),
    TriviaQuestion(
        id = "log_04",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.EASY,
        prompt = "یک کیلوگرم پنبه سنگین‌تر است یا یک کیلوگرم آهن؟",
        options = listOf("آهن سنگین‌تر است", "پنبه سنگین‌تر است", "هر دو هم‌وزن هستند", "قابل مقایسه نیست"),
        correctIndex = 2,
        funFact = "هر دو دقیقاً یک کیلوگرم جرم دارند، تنها حجم پنبه بسیار بیشتر از آهن است!"
    ),
    TriviaQuestion(
        id = "log_05",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.EASY,
        prompt = "در یک مسابقه دو، اگر از نفر دوم سبقت بگیرید، شما چندم خواهید بود؟",
        options = listOf("اول", "دوم", "سوم", "چهارم"),
        correctIndex = 1,
        funFact = "با سبقت از نفر دوم دقیقاً جای او (دوم) را می‌گیرید، هنوز نفر اول جلوتر است!"
    ),
    TriviaQuestion(
        id = "log_06",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.EASY,
        prompt = "در کدام ماه‌های سال خورشیدی دقیقاً ۳۱ روز وجود دارد؟",
        options = listOf("۶ ماه اول سال", "۶ ماه دوم سال", "فقط فروردین و مرداد", "همه ماه‌ها"),
        correctIndex = 0,
        funFact = "فروردین تا شهریور ۳۱ روزه، مهر تا بهمن ۳۰ روزه و اسفند ۲۹ یا ۳۰ روزه است."
    ),
    TriviaQuestion(
        id = "log_07",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.EASY,
        prompt = "مجموع زوایای داخلی یک مثلث در هندسه اقلیدسی همیشه چند درجه است؟",
        options = listOf("۹۰ درجه", "۱۸۰ درجه", "۲۷۰ درجه", "۳۶۰ درجه"),
        correctIndex = 1,
        funFact = "صرف‌نظر از اندازه اضلاع، مجموع سه زاویه هر مثلث روی صفحه صاف ۱۸۰ درجه است."
    ),
    TriviaQuestion(
        id = "log_08",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.EASY,
        prompt = "چند هفته در طول یک سال تقریباً وجود دارد؟",
        options = listOf("۴۸ هفته", "۵۰ هفته", "۵۲ هفته", "۶۰ هفته"),
        correctIndex = 2,
        funFact = "۵۲ هفته برابر با ۳۶۴ روز است که تنها یک روز کمتر از سال عادی است."
    ),
    TriviaQuestion(
        id = "log_09",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.EASY,
        prompt = "در رسم‌الخط فارسی چند حرف در الفبای استاندارد زبان فارسی وجود دارد؟",
        options = listOf("۲۸ حرف", "۳۰ حرف", "۳۲ حرف", "۳۶ حرف"),
        correctIndex = 2,
        funFact = "الفبای فارسی چهار حرف «پ، چ، ژ، گ» بیشتر از الفبای عربی دارد."
    ),
    TriviaQuestion(
        id = "log_10",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.EASY,
        prompt = "چه چیزی هرچه بیشتر از آن برداری بزرگ‌تر می‌شود؟",
        options = listOf("سنگ", "چاله (گودال)", "پول", "کوه"),
        correctIndex = 1,
        funFact = "معمای کلاسیک فارسی: هرچه خاک بیشتری از چاله بردارید، چاله بزرگ‌تر می‌شود!"
    ),
    TriviaQuestion(
        id = "log_11",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.EASY,
        prompt = "مهره‌های سیاه و سفید در تخته استاندارد بازی شطرنج مجموعاً روی چند خانه بازی می‌شوند؟",
        options = listOf("۳۶ خانه", "۴۹ خانه", "۶۴ خانه", "۱۰۰ خانه"),
        correctIndex = 2,
        funFact = "صفحه شطرنج یک مربع ۸ در ۸ با ۳۲ خانه روشن و ۳۲ خانه تیره است."
    ),
    TriviaQuestion(
        id = "log_12",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.EASY,
        prompt = "اگر دیروز سه‌شنبه بوده، پس فردا چه روزی خواهد بود؟",
        options = listOf("چهارشنبه", "پنجشنبه", "جمعه", "شنبه"),
        correctIndex = 2,
        funFact = "دیروز سه‌شنبه → امروز چهارشنبه → فردا پنجشنبه → پس فردا جمعه!"
    ),
    TriviaQuestion(
        id = "log_13",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "عدد بعدی در دنباله فیبوناچی «۱، ۱، ۲، ۳، ۵، ۸، ۱۳، ...» کدام است؟",
        options = listOf("۱۸", "۲۰", "۲۱", "۲۵"),
        correctIndex = 2,
        funFact = "هر عدد در دنباله فیبوناچی مجموع دو عدد بلافاصله قبل از خود است (۸ + ۱۳ = ۲۱)."
    ),
    TriviaQuestion(
        id = "log_14",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کوچک‌ترین عدد اول در ریاضیات کدام عدد است؟",
        options = listOf("۰", "۱", "۲", "۳"),
        correctIndex = 2,
        funFact = "عدد ۲ کوچک‌ترین عدد اول و تنها عدد اول زوج در ریاضیات است."
    ),
    TriviaQuestion(
        id = "log_15",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "روی هر تاس استاندارد شش‌وجهی، مجموع اعداد دو وجه روبه‌روی هم همیشه چند است؟",
        options = listOf("۵", "۶", "۷", "۸"),
        correctIndex = 2,
        funFact = "۱ روبه‌روی ۶، ۲ روبه‌روی ۵، و ۳ روبه‌روی ۴ قرار می‌گیرد (همیشه مجموع ۷)."
    ),
    TriviaQuestion(
        id = "log_16",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "در نوروز ایرانیان، چند «سین» روی سفره سنتی هفت‌سین چیده می‌شود؟",
        options = listOf("۵", "۶", "۷", "۸"),
        correctIndex = 2,
        funFact = "هفت‌سین رایج شامل سبزه، سمنو، سنجد، سیر، سیب، سماق و سرکه است."
    ),
    TriviaQuestion(
        id = "log_17",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "یک دست کامل ورق استاندارد (بدون جوکر) چند کارت دارد؟",
        options = listOf("۴۸", "۵۰", "۵۲", "۵۴"),
        correctIndex = 2,
        funFact = "۴ خال در ۱۳ رتبه مساوی ۵۲ کارت می‌شود (مانند ۵۲ هفته سال)."
    ),
    TriviaQuestion(
        id = "log_18",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "اگر ۵ دستگاه در ۵ دقیقه ۵ قطعه بسازند، ۱۰۰ دستگاه در چند دقیقه ۱۰۰ قطعه می‌سازند؟",
        options = listOf("۵ دقیقه", "۲۰ دقیقه", "۱۰۰ دقیقه", "۵۰۰ دقیقه"),
        correctIndex = 0,
        funFact = "هر دستگاه هر ۵ دقیقه یک قطعه می‌سازد؛ پس ۱۰۰ دستگاه هم‌زمان در همان ۵ دقیقه ۱۰۰ قطعه می‌سازند!"
    ),
    TriviaQuestion(
        id = "log_19",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "جشن باستانی «شب یلدا» در فرهنگ ایران به کدام شب از سال اشاره دارد؟",
        options = listOf("بلندترین شب سال (آخر پاییز)", "کوتاه‌ترین شب سال (آخر بهار)", "شب اول نوروز", "شب پانزدهم مهر"),
        correctIndex = 0,
        funFact = "شب یلدا یا چله آخرین شب پاییز (۳۰ آذر) و طولانی‌ترین شب سال در نیمکره شمالی است."
    ),
    TriviaQuestion(
        id = "log_20",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "پدر مریم ۵ دختر دارد: نانا، ننه، نینی، نونو. اسم دختر پنجم چیست؟",
        options = listOf("نونو", "نونی", "مریم", "نیلو"),
        correctIndex = 2,
        funFact = "ابتدای معما خودش جواب را داده است: پدر «مریم»!"
    ),
    TriviaQuestion(
        id = "log_21",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "مقدار تقریبی عدد پی (π) تا دو رقم اعشار چند است؟",
        options = listOf("۳.۱۲", "۳.۱۴", "۳.۱۸", "۳.۲۴"),
        correctIndex = 1,
        funFact = "عدد پی نسبت محیط هر دایره به قطر آن است و عددی گنگ با بی‌نهایت رقم اعشار است."
    ),
    TriviaQuestion(
        id = "log_22",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "یک ربع ساعت معادل چند ثانیه است؟",
        options = listOf("۶۰۰ ثانیه", "۷۲۰ ثانیه", "۹۰۰ ثانیه", "۱۲۰۰ ثانیه"),
        correctIndex = 2,
        funFact = "ربع ساعت برابر ۱۵ دقیقه است و ۱۵ × ۶۰ برابر ۹۰۰ ثانیه می‌شود."
    ),
    TriviaQuestion(
        id = "log_23",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "در یک سال، چند ماه میلادی دقیقاً ۳۰ روز دارند؟",
        options = listOf("۴ ماه", "۵ ماه", "۶ ماه", "۷ ماه"),
        correctIndex = 0,
        funFact = "آوریل، ژوئن، سپتامبر و نوامبر دقیقاً ۳۰ روزه‌اند (فوریه ۲۸/۲۹ و بقیه ۳۱ روزه)."
    ),
    TriviaQuestion(
        id = "log_24",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام ضرب‌المثل فارسی به معنای «تلاش زودهنگام و برنامه‌ریزی به موقع» است؟",
        options = listOf("آشپز که دوتا شد آش یا شور می‌شود یا بی‌نمک", "دیر رسیدن بهتر از هرگز نرسیدن است", "سحرخیز باش تا کامروا شوی", "از کوزه همان برون تراود که در اوست"),
        correctIndex = 2,
        funFact = "ضرب‌المثل‌های فارسی گنجینه‌ای از تجربه و خرد روزمره مردم ایران هستند."
    ),
    TriviaQuestion(
        id = "log_25",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "اگر یک چوب و یک توپ با هم ۱۱۰ تومان باشند و چوب ۱۰۰ تومان گران‌تر از توپ باشد، قیمت توپ چند تومان است؟",
        options = listOf("۵ تومان", "۱۰ تومان", "۱۵ تومان", "۲۰ تومان"),
        correctIndex = 0,
        funFact = "اگر توپ ۵ تومان باشد، چوب ۱۰۵ تومان است (۱۰۰ تومان گران‌تر) و مجموع دقیقاً ۱۱۰ می‌شود!"
    ),
    TriviaQuestion(
        id = "log_26",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "در سیستم اعداد رومی، حرف «L» نماینده چه عددی است؟",
        options = listOf("X", "L", "C", "D"),
        correctIndex = 1,
        funFact = "در اعداد رومی: X=۱۰، L=۵۰، C=۱۰۰، D=۵۰۰ و M=۱۰۰۰ است."
    ),
    TriviaQuestion(
        id = "log_27",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.HARD,
        prompt = "اگر در یک اتاق ۲۳ نفر حضور داشته باشند، احتمال اینکه حداقل دو نفر روز تولد یکسان داشته باشند حدود چند درصد است؟",
        options = listOf("۶ درصد", "۲۵ درصد", "۵۰ درصد", "۸۵ درصد"),
        correctIndex = 2,
        funFact = "در «پارادوکس تولد»، با تنها ۲۳ نفر احتمال هم‌روز بودن دو تولد به بالای ۵۰.۷٪ می‌رسد!"
    ),
    TriviaQuestion(
        id = "log_28",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.HARD,
        prompt = "پنج‌ضلعی منتظم دارای چند قطر داخلی است؟",
        options = listOf("۳ قطر", "۵ قطر", "۷ قطر", "۹ قطر"),
        correctIndex = 1,
        funFact = "فرمول تعداد قطرها n(n-3)/2 است؛ برای پنج‌ضلعی می‌شود ۵×۲/۲ = ۵ (شکل یک ستاره!)."
    ),
    TriviaQuestion(
        id = "log_29",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.HARD,
        prompt = "مجموع اعداد صحیح از ۱ تا ۱۰۰ برابر کدام عدد است؟",
        options = listOf("۴۹۵۰", "۵۰۰۰", "۵۰۵۰", "۵۱۰۰"),
        correctIndex = 2,
        funFact = "با فرمول مشهور گاوس: ۱۰۰ × ۱۰۱ ÷ ۲ برابر ۵۰۵۰ می‌شود."
    ),
    TriviaQuestion(
        id = "log_30",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در کد مورس (Morse Code) عبارت اضطراری بین‌المللی «SOS» چگونه ارسال می‌شود؟",
        options = listOf("سه نقطه، سه خط، سه نقطه", "سه خط، سه نقطه، سه خط", "دو نقطه، دو خط، دو نقطه", "یک نقطه، سه خط، یک نقطه"),
        correctIndex = 0,
        funFact = "الگوی (... --- ...) به دلیل سادگی و تشخیص آسان در سراسر جهان استاندارد شد."
    ),
    TriviaQuestion(
        id = "log_31",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.HARD,
        prompt = "عدد بعدی در دنباله «۱، ۴، ۹، ۱۶، ۲۵، ۳۶، ...» کدام است؟",
        options = listOf("۴۲", "۴۸", "۴۹", "۶۴"),
        correctIndex = 2,
        funFact = "این دنباله مربع‌های کامل (۱²، ۲²، ۳²، ...) است؛ جمله بعدی ۷² = ۴۹ است."
    ),
    TriviaQuestion(
        id = "log_32",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در معمای سه کلید بیرون اتاق تاریک با یک لامپ، حداکثر چند بار باید وارد اتاق شد تا کلید درست پیدا شود؟",
        options = listOf("۱ بار", "۲ بار", "۳ بار", "غیرممکن است"),
        correctIndex = 0,
        funFact = "یکی را چند دقیقه روشن و سپس خاموش کنید، دومی را روشن نگه دارید؛ با دیدن و لمس گرمای لامپ هر سه مشخص می‌شوند!"
    ),
    TriviaQuestion(
        id = "log_33",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.HARD,
        prompt = "ارزش اعداد رومی «XL» معادل چه عددی است؟",
        options = listOf("۴۰", "۶۰", "۹۰", "۱۱۰"),
        correctIndex = 0,
        funFact = "چون X (۱۰) پیش از L (۵۰) آمده، از آن کم می‌شود: ۵۰ - ۱۰ = ۴۰."
    ),
    TriviaQuestion(
        id = "log_34",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.HARD,
        prompt = "مقدار عبارت «۵! (فاکتوریل پنج)» برابر چند است؟",
        options = listOf("۶۰", "۱۰۰", "۱۲۰", "۱۵۰"),
        correctIndex = 2,
        funFact = "۵! برابر است با ۵ × ۴ × ۳ × ۲ × ۱ = ۱۲۰."
    ),
    TriviaQuestion(
        id = "log_35",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.HARD,
        prompt = "در بازی استاندارد تخته نرد، هر بازیکن در ابتدای بازی چند مهره در اختیار دارد؟",
        options = listOf("۱۲ مهره", "۱۴ مهره", "۱۵ مهره", "۱۶ مهره"),
        correctIndex = 2,
        funFact = "تخته نرد ۲۴ خانه دارد و هر یک از دو بازیکن بازی را با ۱۵ مهره آغاز می‌کند."
    ),
    TriviaQuestion(
        id = "log_36",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.HARD,
        prompt = "اگر یک ساعت عقربه‌ای ساعت ۶:۳۰ را نشان دهد، زاویه بین دو عقربه چند درجه است؟",
        options = listOf("۰ درجه", "۱۵ درجه", "۳۰ درجه", "۴۵ درجه"),
        correctIndex = 1,
        funFact = "در ۶:۳۰ دقیقه‌شمار دقیقاً روی ۶ است اما ساعت‌شمار نیمه‌راه بین ۶ و ۷ (۱۵ درجه جلوتر) است!"
    ),
    TriviaQuestion(
        id = "log_37",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.HARD,
        prompt = "حاصل «۲ به توان ۱۰» در دنیای علوم کامپیوتر دقیقاً برابر چند است؟",
        options = listOf("۵۱۲", "۱۰۰۰", "۱۰۲۴", "۲۰۴۸"),
        correctIndex = 2,
        funFact = "به همین دلیل یک کیلوبایت باینری (KiB) برابر ۱۰۲۴ بایت در نظر گرفته می‌شود."
    ),
    TriviaQuestion(
        id = "log_38",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.HARD,
        prompt = "یک دوجین استاندارد چند عدد است؟",
        options = listOf("۱۰ عدد", "۱۲ عدد", "۱۵ عدد", "۲۰ عدد"),
        correctIndex = 1,
        funFact = "واژه دوجین از Dozen گرفته شده که دقیقاً معادل ۱۲ عدد است."
    ),
    TriviaQuestion(
        id = "log_39",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.HARD,
        prompt = "اگر عدد ۳۰ را بر نیم (۰.۵) تقسیم کنید و به حاصل ۱۰ اضافه کنید، جواب چند می‌شود؟",
        options = listOf("۲۵", "۴۰", "۶۰", "۷۰"),
        correctIndex = 3,
        funFact = "تقسیم بر نیم یعنی ضرب در ۲! پس ۳۰ ÷ ۰.۵ = ۶۰ و ۶۰ + ۱۰ = ۷۰ می‌شود."
    ),
    TriviaQuestion(
        id = "log_40",
        category = TriviaCategory.LOGIC_GENERAL,
        difficulty = TriviaDifficulty.HARD,
        prompt = "یک مکعب کامل دارای چند وجه، چند یال و چند رأس است؟",
        options = listOf("۶ وجه، ۱۲ یال، ۸ رأس", "۸ وجه، ۱۲ یال، ۶ رأس", "۶ وجه، ۸ یال، ۱۲ رأس", "۴ وجه، ۶ یال، ۴ رأس"),
        correctIndex = 0,
        funFact = "رابطه اویلر برای چندوجهی‌ها صدق می‌کند: رأس‌ها - یال‌ها + وجه‌ها = ۸ - ۱۲ + ۶ = ۲!"
    )
)
