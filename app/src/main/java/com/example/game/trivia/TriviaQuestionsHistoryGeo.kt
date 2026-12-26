package com.example.game.trivia

/**
 * ۸۰ سوال تأییدشده فارسی در دسته‌های «تاریخ و ایران‌شناسی» (۴۰) و «جغرافیا و جهان» (۴۰).
 */
internal val TRIVIA_HISTORY_AND_GEOGRAPHY_QUESTIONS: List<TriviaQuestion> = listOf(
    // ==================== HISTORY_IRAN (40) ====================
    TriviaQuestion(
        id = "hist_01",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.EASY,
        prompt = "بنیان‌گذار سلسله هخامنشی چه کسی بود؟",
        options = listOf("کوروش بزرگ", "داریوش بزرگ", "خشایارشا", "کمبوجیه"),
        correctIndex = 0,
        funFact = "کوروش بزرگ در سال ۵۵۰ پیش از میلاد امپراتوری هخامنشی را بنیان گذاشت."
    ),
    TriviaQuestion(
        id = "hist_02",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.EASY,
        prompt = "مجموعه باستانی تخت جمشید در نزدیکی کدام شهر قرار دارد؟",
        options = listOf("اصفهان", "همدان", "مرودشت (شیراز)", "کرمانشاه"),
        correctIndex = 2,
        funFact = "تخت جمشید در استان فارس و در نزدیکی شهر مرودشت در ۶۰ کیلومتری شمال شیراز واقع شده است."
    ),
    TriviaQuestion(
        id = "hist_03",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.EASY,
        prompt = "بنیان‌گذار سلسله صفویه در ایران کدام شاه بود؟",
        options = listOf("شاه عباس اول", "شاه اسماعیل اول", "شاه طهماسب", "شاه سلطان حسین"),
        correctIndex = 1,
        funFact = "شاه اسماعیل اول در سال ۹۰۷ هجری قمری (۱۵۰۱ میلادی) در تبریز تاج‌گذاری کرد."
    ),
    TriviaQuestion(
        id = "hist_04",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.EASY,
        prompt = "پایتخت ایران در دوران کریم‌خان زند کدام شهر بود؟",
        options = listOf("تبریز", "تهران", "شیراز", "قزوین"),
        correctIndex = 2,
        funFact = "کریم‌خان زند شیراز را به پایتختی برگزید و آثاری مثل ارگ کریم‌خان و حمام وکیل را ساخت."
    ),
    TriviaQuestion(
        id = "hist_05",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.EASY,
        prompt = "پادشاه مشهور هخامنشی که سنگ‌نبشته بیستون به دستور او حکاکی شد که بود؟",
        options = listOf("کوروش دوم", "داریوش اول", "اردشیر اول", "خشایارشا"),
        correctIndex = 1,
        funFact = "سنگ‌نبشته بیستون به سه خط میخی پارسی باستان، عیلامی و اکدی نوشته شده است."
    ),
    TriviaQuestion(
        id = "hist_06",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.EASY,
        prompt = "بنیان‌گذار سلسله ساسانی چه کسی بود؟",
        options = listOf("شاپور اول", "انوشیروان", "اردشیر بابکان", "خسرو پرویز"),
        correctIndex = 2,
        funFact = "اردشیر بابکان در سال ۲۲۴ میلادی پس از شکست اردوان پنجم، سلسله ساسانی را تأسیس کرد."
    ),
    TriviaQuestion(
        id = "hist_07",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام پادشاه صفوی پایتخت را از قزوین به اصفهان منتقل کرد؟",
        options = listOf("شاه اسماعیل دوم", "شاه عباس بزرگ", "شاه صفی", "شاه عباس دوم"),
        correctIndex = 1,
        funFact = "شاه عباس اول اصفهان را به مرکز معماری و هنر ایران تبدیل کرد و میدان نقش جهان را ساخت."
    ),
    TriviaQuestion(
        id = "hist_08",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.EASY,
        prompt = "پادشاه هخامنشی که در نبرد ترموپیل با سپاه اسپارتی‌ها روبه‌رو شد که بود؟",
        options = listOf("داریوش بزرگ", "خشایارشا", "کمبوجیه", "داریوش سوم"),
        correctIndex = 1,
        funFact = "نبرد ترموپیل در سال ۴۸۰ پیش از میلاد در زمان لشکرکشی خشایارشا به یونان رخ داد."
    ),
    TriviaQuestion(
        id = "hist_09",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.EASY,
        prompt = "منشور حقوق بشر کوروش امروز در کدام موزه نگهداری می‌شود؟",
        options = listOf("موزه لوور پاریس", "موزه بریتانیا در لندن", "موزه ملی ایران", "موزه متروپولیتن"),
        correctIndex = 1,
        funFact = "این استوانه گلی در سال ۱۸۷۹ در بابل کشف شد و در موزه بریتانیا نگهداری می‌شود."
    ),
    TriviaQuestion(
        id = "hist_10",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.EASY,
        prompt = "بانی سلسله قاجار که تهران را به پایتختی برگزید که بود؟",
        options = listOf("فتحعلی‌شاه", "آقامحمدخان قاجار", "ناصرالدین‌شاه", "مظفرالدین‌شاه"),
        correctIndex = 1,
        funFact = "آقامحمدخان قاجار در نوروز ۱۱۶۵ خورشیدی تهران را رسماً پایتخت اعلام کرد."
    ),
    TriviaQuestion(
        id = "hist_11",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "فرمان مشروطیت در ایران به امضای کدام پادشاه قاجار رسید؟",
        options = listOf("ناصرالدین‌شاه", "محمدعلی‌شاه", "مظفرالدین‌شاه", "احمدشاه"),
        correctIndex = 2,
        funFact = "مظفرالدین‌شاه فرمان مشروطیت را در ۱۴ مرداد ۱۲۸۵ خورشیدی امضا کرد."
    ),
    TriviaQuestion(
        id = "hist_12",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نام باستانی شهر همدان در دوره مادها چه بود؟",
        options = listOf("شوش", "هگمتانه", "پاسارگاد", "استخر"),
        correctIndex = 1,
        funFact = "هگمتانه به معنای «محل اجتماع» نخستین پایتخت حکومت ماد در ایران بود."
    ),
    TriviaQuestion(
        id = "hist_13",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "بنیان‌گذار مدرسه دارالفنون در تهران چه کسی بود؟",
        options = listOf("قائم‌مقام فراهانی", "امیرکبیر", "سپهسالار", "ملک‌الشعرای بهار"),
        correctIndex = 1,
        funFact = "دارالفنون نخستین مؤسسه آموزش عالی نوین ایران بود که در دی ۱۲۳۰ خورشیدی گشایش یافت."
    ),
    TriviaQuestion(
        id = "hist_14",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "سردار ایرانی که در نبرد حران امپراتوری روم را شکست داد که بود؟",
        options = listOf("سورنا", "آریوبرزن", "بابک خرمدین", "بهرام چوبین"),
        correctIndex = 0,
        funFact = "سورنا سردار اشکانی با تاکتیک «تیراندازی پارتی» سپاه کراسوس رومی را در ۵۳ پ.م شکست داد."
    ),
    TriviaQuestion(
        id = "hist_15",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "پاسارگاد آرامگاه کدام پادشاه بزرگ ایران باستان است؟",
        options = listOf("داریوش بزرگ", "کوروش بزرگ", "شاپور اول", "مهرداد دوم"),
        correctIndex = 1,
        funFact = "پاسارگاد در استان فارس قرار دارد و آرامگاه سنگی کوروش بزرگ در میان دشت آن می‌درخشد."
    ),
    TriviaQuestion(
        id = "hist_16",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "چغازنبیل در استان خوزستان یادگار کدام تمدن کهن ایرانی است؟",
        options = listOf("ماد", "عیلام", "اشکانی", "سلوکی"),
        correctIndex = 1,
        funFact = "زیگورات چغازنبیل حدود ۱۲۵۰ پ.م به فرمان اونتاش‌ناپیریشا پادشاه عیلام ساخته شد."
    ),
    TriviaQuestion(
        id = "hist_17",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "نادرشاه افشار در کدام نبرد مشهور هند را فتح کرد؟",
        options = listOf("نبرد چالدران", "نبرد کرنال", "نبرد نهاوند", "نبرد گاملا"),
        correctIndex = 1,
        funFact = "نادرشاه در سال ۱۷۳۹ در نبرد کرنال سپاه محمدشاه گورکانی را شکست داد."
    ),
    TriviaQuestion(
        id = "hist_18",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "در کدام سال دیوار برلین فرو ریخت؟",
        options = listOf("۱۹۸۵", "۱۹۸۷", "۱۹۸۹", "۱۹۹۱"),
        correctIndex = 2,
        funFact = "دیوار برلین در ۹ نوامبر ۱۹۸۹ فرو ریخت و نماد پایان جنگ سرد شد."
    ),
    TriviaQuestion(
        id = "hist_19",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام شهر باستان زمانی پایتخت تمدن مینویی بود؟",
        options = listOf("آتن", "کنوسوس", "اسپارت", "رم"),
        correctIndex = 1,
        funFact = "کاخ کنوسوس در جزیره کرت یونان مرکز افسانه‌ای لابیرنت و مینوتور بوده است."
    ),
    TriviaQuestion(
        id = "hist_20",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "امپراتوری اینکاها در کدام بخش از جهان شکل گرفت؟",
        options = listOf("مکزیک مرکزی", "رشته‌کوه آند در آمریکای جنوبی", "شمال آفریقا", "جنوب شرقی آسیا"),
        correctIndex = 1,
        funFact = "پایتخت اینکاها شهر کوسکو در پرو بود و ماچوپیچو از معروف‌ترین یادگارهای آن‌هاست."
    ),
    TriviaQuestion(
        id = "hist_21",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام خاندان ایرانی در بخارا حکومت کردند و نقش بزرگی در احیای زبان فارسی داشتند؟",
        options = listOf("صفاریان", "سامانیان", "غزنویان", "طاهریان"),
        correctIndex = 1,
        funFact = "در روزگار سامانیان شاعرانی چون رودکی و فردوسی در بخارا و توس درخشیدند."
    ),
    TriviaQuestion(
        id = "hist_22",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "جنگ جهانی اول در چه سالی آغاز شد؟",
        options = listOf("۱۹۱۲", "۱۹۱۴", "۱۹۱۶", "۱۹۱۸"),
        correctIndex = 1,
        funFact = "ترور آرشیدوک فرانتس فردیناند در سارایوو در ژوئن ۱۹۱۴ جرقه جنگ جهانی اول بود."
    ),
    TriviaQuestion(
        id = "hist_23",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام سلسله ایرانی بیش از ۴۰۰ سال (طولانی‌ترین دوران) حکومت کرد؟",
        options = listOf("هخامنشیان", "اشکانیان (پارتیان)", "ساسانیان", "صفویان"),
        correctIndex = 1,
        funFact = "اشکانیان از حدود ۲۴۷ پیش از میلاد تا ۲۲۴ میلادی نزدیک به ۴۷۱ سال فرمانروایی کردند."
    ),
    TriviaQuestion(
        id = "hist_24",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "در کدام سال قانون ملی شدن صنعت نفت در ایران تصویب شد؟",
        options = listOf("۱۳۲۸", "۱۳۲۹", "۱۳۳۲", "۱۳۳۵"),
        correctIndex = 1,
        funFact = "این قانون در ۲۹ اسفند ۱۳۲۹ خورشیدی به تصویب مجلس شورای ملی و سنا رسید."
    ),
    TriviaQuestion(
        id = "hist_25",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "جنگ جهانی دوم در کدام سال به پایان رسید؟",
        options = listOf("۱۹۴۳", "۱۹۴۴", "۱۹۴۵", "۱۹۴۶"),
        correctIndex = 2,
        funFact = "با تسلیم ژاپن در سپتامبر ۱۹۴۵ مرگبارترین جنگ تاریخ بشریت پایان یافت."
    ),
    TriviaQuestion(
        id = "hist_26",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "بنیان‌گذار شهر باستانی بغداد چه کسی بود؟",
        options = listOf("هارون‌الرشید", "ابوجعفر منصور", "مأمون عباسی", "خلیفه عمر"),
        correctIndex = 1,
        funFact = "منصور عباسی بغداد را با طرح دایره‌ای در سال ۷۶۲ میلادی نزدیکی تیسفون بنا کرد."
    ),
    TriviaQuestion(
        id = "hist_27",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نخستین پایتخت حکومت ساسانی پس از تاج‌گذاری اردشیر کدام شهر بود؟",
        options = listOf("ری", "گور (فیروزآباد)", "هگمتانه", "نیشابور"),
        correctIndex = 1,
        funFact = "شهر دایره‌ای «اردشیرخوره» یا گور در نزدیکی فیروزآباد فارس قرار دارد."
    ),
    TriviaQuestion(
        id = "hist_28",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.HARD,
        prompt = "عهدنامه ترکمانچای میان ایران و روسیه در چه سالی خورشیدی بسته شد؟",
        options = listOf("۱۱۹۲", "۱۲۰۶", "۱۲۲۰", "۱۲۳۵"),
        correctIndex = 1,
        funFact = "عهدنامه ترکمانچای در اسفند ۱۲۰۶ (فوریه ۱۸۲۸) پس از جنگ دوم ایران و روس امضا شد."
    ),
    TriviaQuestion(
        id = "hist_29",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.HARD,
        prompt = "دانشگاه باستانی جندی‌شاپور که مرکز طب و فلسفه بود در کدام استان قرار داشت؟",
        options = listOf("فارس", "خوزستان", "اصفهان", "خراسان"),
        correctIndex = 1,
        funFact = "جندی‌شاپور در نزدیکی دزفول و شوشتر امروزی، بزرگ‌ترین مرکز علمی جهان ساسانی بود."
    ),
    TriviaQuestion(
        id = "hist_30",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.HARD,
        prompt = "یعقوب لیث صفاری از چه شغلی پیش از رسیدن به فرمانروایی نام خود را گرفت؟",
        options = listOf("آهنگری", "رویگری (مسگری)", "کشاورزی", "بازرگانی"),
        correctIndex = 1,
        funFact = "صفار در زبان عربی به معنای رویگر یا مسگر است و یعقوب از سیستان برخاست."
    ),
    TriviaQuestion(
        id = "hist_31",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نام پزشک و فیلسوف بزرگ ایرانی که نویسنده کتاب «قانون در طب» است؟",
        options = listOf("زکریای رازی", "ابوعلی سینا", "ابوریحان بیرونی", "جابر بن حیان"),
        correctIndex = 1,
        funFact = "کتاب قانون ابن‌سینا تا قرن هفدهم میلادی در دانشگاه‌های اروپا تدریس می‌شد."
    ),
    TriviaQuestion(
        id = "hist_32",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کاخ تیسفون (طاق کسری) بزرگ‌ترین طاق ضربی آجری جهان در نزدیکی کدام شهر است؟",
        options = listOf("تهران", "بغداد", "دمشق", "موصل"),
        correctIndex = 1,
        funFact = "طاق کسری در ۳۰ کیلومتری جنوب شرقی بغداد پایتخت زمستانی ساسانیان بود."
    ),
    TriviaQuestion(
        id = "hist_33",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نخستین زن ایرانی که به مقام سلطنت رسمی در دوره ساسانی رسید که بود؟",
        options = listOf("آتوسا", "پوران‌دخت", "شیرین", "کاساندان"),
        correctIndex = 1,
        funFact = "پوران‌دخت دختر خسرو پرویز در سال ۶۳۰ میلادی به عنوان ملکه ایران تاج‌گذاری کرد."
    ),
    TriviaQuestion(
        id = "hist_34",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کتاب «آثارالباقیه عن القرون الخالیه» اثر کدام دانشمند ایرانی است؟",
        options = listOf("خواجه نصیرالدین طوسی", "ابوریحان بیرونی", "خیام", "فارابی"),
        correctIndex = 1,
        funFact = "ابوریحان بیرونی در این کتاب گاه‌شماری‌ها و آیین‌های اقوام گوناگون جهان را گرد آورد."
    ),
    TriviaQuestion(
        id = "hist_35",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.HARD,
        prompt = "پیمان مشهور «ماگنا کارتا» (منشور کبیر) در کدام کشور و سال امضا شد؟",
        options = listOf("فرانسه، ۱۳۰۲", "انگلستان، ۱۲۱۵", "اسپانیا، ۱۴۹۲", "آلمان، ۱۵۱۷"),
        correctIndex = 1,
        funFact = "پادشاه جان انگلستان در سال ۱۲۱۵ زیر فشار بارون‌ها نخستین محدودیت قدرت شاه را پذیرفت."
    ),
    TriviaQuestion(
        id = "hist_36",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.HARD,
        prompt = "رصدخانه مراغه با حمایت هولاکوخان به سرپرستی کدام دانشمند ایرانی ساخته شد؟",
        options = listOf("غیاث‌الدین جمشید کاشانی", "خواجه نصیرالدین طوسی", "عمر خیام", "قطب‌الدین شیرازی"),
        correctIndex = 1,
        funFact = "رصدخانه مراغه زیج ایلخانی را تدوین کرد و دانشمندانی از چین تا اندلس را گرد هم آورد."
    ),
    TriviaQuestion(
        id = "hist_37",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.HARD,
        prompt = "«سفرنامه ناصرخسرو» شرح سفر هفت‌ساله این نویسنده ایرانی تا کدام شهر است؟",
        options = listOf("پکن", "قاهره و مکه", "پاریس", "دهلی"),
        correctIndex = 1,
        funFact = "ناصرخسرو در قرن پنجم هجری از بلخ تا شام، مصر، بیت‌المقدس و حجاز سفر کرد."
    ),
    TriviaQuestion(
        id = "hist_38",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.HARD,
        prompt = "اولین سلسله ایرانی پس از ورود اسلام که به طور نیمه‌مستقل شکل گرفت؟",
        options = listOf("آل بویه", "طاهریان", "سربداران", "غوریان"),
        correctIndex = 1,
        funFact = "طاهر بن حسین ملقب به ذوالیمینین در سال ۲۰۵ ه.ق حکومت طاهریان را در خراسان پایه گذاشت."
    ),
    TriviaQuestion(
        id = "hist_39",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام جهانگرد ونیزی در قرن سیزدهم میلادی از ایران و چین دیدن کرد و سفرنامه نوشت؟",
        options = listOf("کریستف کلمب", "مارکو پولو", "واسکو دا گاما", "ابن بطوطه"),
        correctIndex = 1,
        funFact = "مارکو پولو از طریق جاده ابریشم و شهرهایی مانند تبریز و یزد به دربار قوبیلای خان رسید."
    ),
    TriviaQuestion(
        id = "hist_40",
        category = TriviaCategory.HISTORY_IRAN,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نبرد چالدران بین ایران صفوی و امپراتوری عثمانی در چه سال میلادی رخ داد؟",
        options = listOf("۱۴۹۸", "۱۵۱۴", "۱۵۵۵", "۱۵۸۸"),
        correctIndex = 1,
        funFact = "نبرد چالدران در اوت ۱۵۱۴ بین شاه اسماعیل اول و سلطان سلیم اول روی داد."
    ),

    // ==================== GEOGRAPHY (40) ====================
    TriviaQuestion(
        id = "geo_01",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.EASY,
        prompt = "پایتخت کشور کانادا کدام شهر است؟",
        options = listOf("تورنتو", "ونکوور", "اتاوا", "مونترآل"),
        correctIndex = 2,
        funFact = "بسیاری تورنتو را پایتخت می‌پندارند، اما اتاوا از سال ۱۸۵۷ پایتخت رسمی کاناداست."
    ),
    TriviaQuestion(
        id = "geo_02",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.EASY,
        prompt = "بلندترین قله ایران کدام است؟",
        options = listOf("سبلان", "دماوند", "علم‌کوه", "دنا"),
        correctIndex = 1,
        funFact = "قله آتشفشانی دماوند با ارتفاع ۵۶۱۰ متر بلندترین قله ایران و خاورمیانه است."
    ),
    TriviaQuestion(
        id = "geo_03",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.EASY,
        prompt = "بزرگ‌ترین اقیانوس کره زمین کدام است؟",
        options = listOf("اقیانوس اطلس", "اقیانوس هند", "اقیانوس آرام", "اقیانوس منجمد شمالی"),
        correctIndex = 2,
        funFact = "اقیانوس آرام نزدیک به یک‌سوم کل مساحت سطح زمین را می‌پوشاند."
    ),
    TriviaQuestion(
        id = "geo_04",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.EASY,
        prompt = "پایتخت کشور استرالیا کدام شهر است؟",
        options = listOf("سیدنی", "ملبورن", "کانبرا", "پرت"),
        correctIndex = 2,
        funFact = "کانبرا به عنوان سازش میان رقابت دو شهر بزرگ سیدنی و ملبورن ساخته شد."
    ),
    TriviaQuestion(
        id = "geo_05",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام کشور به «سرزمین آفتاب تابان» معروف است؟",
        options = listOf("چین", "ژاپن", "کره جنوبی", "تایلند"),
        correctIndex = 1,
        funFact = "نام ژاپنی «نیپون» یا «نیهون» به معنای خاستگاه خورشید است."
    ),
    TriviaQuestion(
        id = "geo_06",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.EASY,
        prompt = "طولانی‌ترین رود ایران کدام است؟",
        options = listOf("زاینده‌رود", "سفیدرود", "کارون", "ارس"),
        correctIndex = 2,
        funFact = "کارون با حدود ۹۵۰ کیلومتر طول، پرآب‌ترین و تنها رود قابل کشتی‌رانی ایران است."
    ),
    TriviaQuestion(
        id = "geo_07",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.EASY,
        prompt = "پایتخت کشور برزیل کدام شهر است؟",
        options = listOf("ریو دو ژانیرو", "سائوپائولو", "برازیلیا", "سالوادور"),
        correctIndex = 2,
        funFact = "برازیلیا در سال ۱۹۶۰ با معماری مدرن اسکار نیمایر به شکل یک هواپیما ساخته شد."
    ),
    TriviaQuestion(
        id = "geo_08",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.EASY,
        prompt = "بزرگ‌ترین قاره جهان از نظر مساحت کدام است؟",
        options = listOf("آفریقا", "آسیا", "آمریکای شمالی", "اروپا"),
        correctIndex = 1,
        funFact = "آسیا حدود ۳۰ درصد از خشکی‌های زمین و نزدیک به ۶۰ درصد جمعیت جهان را در خود دارد."
    ),
    TriviaQuestion(
        id = "geo_09",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.EASY,
        prompt = "پایتخت کشور مصر کدام شهر است؟",
        options = listOf("اسکندریه", "قاهره", "لوکسور", "اسوان"),
        correctIndex = 1,
        funFact = "قاهره بزرگ‌ترین شهر جهان عرب و در کنار دلتای رود نیل واقع شده است."
    ),
    TriviaQuestion(
        id = "geo_10",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.EASY,
        prompt = "کدام شهر ایران به «نصف جهان» شهرت دارد؟",
        options = listOf("شیراز", "یزد", "اصفهان", "تبریز"),
        correctIndex = 2,
        funFact = "به دلیل شکوه و آبادانی بی‌نظیر اصفهان در دوره صفویه به آن لقب نصف جهان دادند."
    ),
    TriviaQuestion(
        id = "geo_11",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.EASY,
        prompt = "پهناورترین کشور جهان از نظر مساحت کدام است؟",
        options = listOf("کانادا", "چین", "روسیه", "آمریکا"),
        correctIndex = 2,
        funFact = "روسیه ۱۱ منطقه زمانی دارد و از شرق اروپا تا اقیانوس آرام گسترده است."
    ),
    TriviaQuestion(
        id = "geo_12",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.EASY,
        prompt = "پایتخت کشور اسپانیا کدام شهر است؟",
        options = listOf("بارسلونا", "مادرید", "سویل", "والنسیا"),
        correctIndex = 1,
        funFact = "مادرید در مرکز شبه‌جزیره ایبری و بلندترین پایتخت اروپا از نظر ارتفاع از دریاست."
    ),
    TriviaQuestion(
        id = "geo_13",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "بزرگ‌ترین جزیره خلیج فارس که به «جزیره عجایب هفت‌گانه» هم مشهور است؟",
        options = listOf("کیش", "قشم", "هرمز", "لارک"),
        correctIndex = 1,
        funFact = "جزیره قشم با مساحت حدود ۱۴۹۱ کیلومتر مربع بزرگ‌ترین جزیره خلیج فارس است."
    ),
    TriviaQuestion(
        id = "geo_14",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام رود از میان بیشترین تعداد کشور در جهان عبور می‌کند؟",
        options = listOf("نیل", "آمازون", "دانوب", "مکونگ"),
        correctIndex = 2,
        funFact = "رود دانوب در اروپا از ۱۰ کشور می‌گذرد که رکورد بیشترین کشور برای یک رود است."
    ),
    TriviaQuestion(
        id = "geo_15",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "پایتخت کشور سوئیس کدام شهر است؟",
        options = listOf("زوریخ", "ژنو", "برن", "بازل"),
        correctIndex = 2,
        funFact = "زوریخ و ژنو مشهورترند اما برن پایتخت بالفعل (شهر فدرال) سوئیس است."
    ),
    TriviaQuestion(
        id = "geo_16",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "خشک‌ترین بیابان غیرقطبی جهان کدام است؟",
        options = listOf("صحرای بزرگ آفریقا", "آتاکاما", "لوت", "گوبی"),
        correctIndex = 1,
        funFact = "بیابان آتاکاما در شمال شیلی است و بخش‌هایی از آن دهه‌ها باران ندیده‌اند."
    ),
    TriviaQuestion(
        id = "geo_17",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "بزرگ‌ترین دریاچه (دریاچه بسته) جهان کدام است؟",
        options = listOf("سوپریور", "ویکتوریا", "دریای خزر", "بایکال"),
        correctIndex = 2,
        funFact = "دریای خزر به دلیل گستردگی‌اش دریا نامیده می‌شود اما در اصل بزرگ‌ترین دریاچه زمین است."
    ),
    TriviaQuestion(
        id = "geo_18",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کوچک‌ترین کشور مستقل جهان کدام است؟",
        options = listOf("موناکو", "واتیکان", "سان‌مارینو", "لیختن‌اشتاین"),
        correctIndex = 1,
        funFact = "واتیکان در قلب شهر رم تنها حدود ۰.۴۴ کیلومتر مربع مساحت دارد."
    ),
    TriviaQuestion(
        id = "geo_19",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام تنگه خلیج فارس را به دریای عمان متصل می‌کند؟",
        options = listOf("باب‌المندب", "جبل‌الطارق", "تنگه هرمز", "بسفر"),
        correctIndex = 2,
        funFact = "تنگه هرمز یکی از مهم‌ترین آبراه‌های راهبردی و انتقال انرژی در جهان است."
    ),
    TriviaQuestion(
        id = "geo_20",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "پایتخت کشور ترکیه کدام شهر است؟",
        options = listOf("استانبول", "آنکارا", "ازمیر", "آنتالیا"),
        correctIndex = 1,
        funFact = "آنکارا در سال ۱۹۲۳ با تأسیس جمهوری ترکیه جایگزین استانبول به عنوان پایتخت شد."
    ),
    TriviaQuestion(
        id = "geo_21",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "پایتخت کشور نیوزیلند کدام شهر است؟",
        options = listOf("آوکلند", "ولینگتون", "کرایست‌چرچ", "همیلتون"),
        correctIndex = 1,
        funFact = "ولینگتون جنوبی‌ترین پایتخت یک کشور مستقل در کل جهان است."
    ),
    TriviaQuestion(
        id = "geo_22",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "بیشترین تعداد دریاچه طبیعی در جهان در کدام کشور قرار دارد؟",
        options = listOf("فنلاند", "کانادا", "روسیه", "نروژ"),
        correctIndex = 1,
        funFact = "بیش از ۶۰ درصد کل دریاچه‌های جهان (بیش از ۸۷۹ هزار دریاچه) در کاناداست."
    ),
    TriviaQuestion(
        id = "geo_23",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام استان ایران به عنوان «شهر بادگیرها» و بافت تاریخی گلی شناخته می‌شود؟",
        options = listOf("کرمان", "یزد", "سمنان", "قم"),
        correctIndex = 1,
        funFact = "بافت تاریخی شهر یزد در فهرست میراث جهانی یونسکو به ثبت رسیده است."
    ),
    TriviaQuestion(
        id = "geo_24",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کدام رشته‌کوه مرز طبیعی میان اروپا و آسیا را تشکیل می‌دهد؟",
        options = listOf("آلپ", "اورال", "پیرنه", "آپنین"),
        correctIndex = 1,
        funFact = "رشته‌کوه اورال در روسیه از اقیانوس منجمد شمالی تا دشت‌های قزاقستان کشیده شده است."
    ),
    TriviaQuestion(
        id = "geo_25",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "عمیق‌ترین نقطه شناخته شده در اقیانوس‌های زمین کجاست؟",
        options = listOf("درازگودال تونگا", "درازگودال ماریانا", "درازگودال جاوه", "درازگودال پورتوریکو"),
        correctIndex = 1,
        funFact = "گودال چلنجر در ماریانا نزدیک به ۱۱ کیلومتر پایین‌تر از سطح دریا قرار دارد."
    ),
    TriviaQuestion(
        id = "geo_26",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "کانال سوئز کدام دو دریا را به هم وصل می‌کند؟",
        options = listOf("مدیترانه و سرخ", "سیاه و اژه", "سرخ و خلیج فارس", "اطلس و آرام"),
        correctIndex = 0,
        funFact = "کانال سوئز در مصر مسیر کشتی‌رانی بین اروپا و آسیا را بسیار کوتاه‌تر کرد."
    ),
    TriviaQuestion(
        id = "geo_27",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.MEDIUM,
        prompt = "بلندترین آبشار پیوسته جهان (آبشار آنجل) در کدام کشور واقع شده است؟",
        options = listOf("برزیل", "ونزوئلا", "آرژانتین", "پرو"),
        correctIndex = 1,
        funFact = "آبشار آنجل در ونزوئلا حدود ۹۷۹ متر ارتفاع دارد."
    ),
    TriviaQuestion(
        id = "geo_28",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.HARD,
        prompt = "پایتخت کشور قزاقستان در حال حاضر کدام شهر است؟",
        options = listOf("آلماتی", "آستانه", "سمرقند", "بیشکک"),
        correctIndex = 1,
        funFact = "نام این شهر مدتی نورسلطان بود اما دوباره به آستانه بازگردانده شد."
    ),
    TriviaQuestion(
        id = "geo_29",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.HARD,
        prompt = "تنها کشوری که پرچم آن شکل مستطیل یا مربع ندارد کدام است؟",
        options = listOf("بوتان", "نپال", "سوئیس", "سری‌لانکا"),
        correctIndex = 1,
        funFact = "پرچم نپال از دو مثلث روی هم تشکیل شده که نماد قله‌های هیمالیا است."
    ),
    TriviaQuestion(
        id = "geo_30",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کدام شهر هلند به خاطر بیش از ۱۶۵ کانال آبی تاریخی و بیش از ۱۲۰۰ پل مشهور است؟",
        options = listOf("رتردام", "آمستردام", "اوترخت", "لاهه"),
        correctIndex = 1,
        funFact = "آمستردام بیش از ۱۶۵ کانال و بیش از ۱۲۰۰ پل دارد."
    ),
    TriviaQuestion(
        id = "geo_31",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.HARD,
        prompt = "عمیق‌ترین دریاچه آب شیرین جهان کدام است؟",
        options = listOf("دریاچه تانگانیکا", "دریاچه بایکال", "دریاچه سوپریور", "دریاچه هورون"),
        correctIndex = 1,
        funFact = "دریاچه بایکال در سیبری روسیه حدود ۱۶۴۲ متر عمق دارد و ۲۰ درصد آب شیرین زمین را شامل می‌شود."
    ),
    TriviaQuestion(
        id = "geo_32",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.HARD,
        prompt = "نام کدام کشور آمریکای جنوبی در زبان اسپانیایی دقیقاً به معنای «استوا» است؟",
        options = listOf("اکوادور", "کنیا", "کلمبیا", "گابن"),
        correctIndex = 0,
        funFact = "اکوادور در زبان اسپانیایی به معنای «استوا» است و بنای خط استوا در نزدیکی کیتو قرار دارد."
    ),
    TriviaQuestion(
        id = "geo_33",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.HARD,
        prompt = "بزرگ‌ترین جزیره جهان کدام است؟",
        options = listOf("گینه نو", "بورنئو", "گرینلند", "ماداگاسکار"),
        correctIndex = 2,
        funFact = "گرینلند بیش از ۲.۱ میلیون کیلومتر مربع مساحت دارد و قلمرو خودمختار دانمارک است."
    ),
    TriviaQuestion(
        id = "geo_34",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.HARD,
        prompt = "کشور لیسوتو به طور کامل در داخل خاک کدام کشور محصور است؟",
        options = listOf("کنیا", "آفریقای جنوبی", "اتیوپی", "مراکش"),
        correctIndex = 1,
        funFact = "لیسوتو یکی از تنها ۳ کشور محصور در یک کشور واحد (همراه واتیکان و سان‌مارینو) است."
    ),
    TriviaQuestion(
        id = "geo_35",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.HARD,
        prompt = "پایتخت کشور مراکش کدام شهر است؟",
        options = listOf("کازابلانکا", "مراکش", "رباط", "طنجه"),
        correctIndex = 2,
        funFact = "کازابلانکا بزرگ‌ترین شهر است، اما رباط در ساحل اقیانوس اطلس پایتخت مراکش است."
    ),
    TriviaQuestion(
        id = "geo_36",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.HARD,
        prompt = "پهناورترین استان ایران از نظر مساحت کدام استان است؟",
        options = listOf("سیستان و بلوچستان", "کرمان", "خراسان جنوبی", "فارس"),
        correctIndex = 1,
        funFact = "استان کرمان با بیش از ۱۸۳ هزار کیلومتر مربع پهناورترین استان ایران است."
    ),
    TriviaQuestion(
        id = "geo_37",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.HARD,
        prompt = "طولانی‌ترین رشته‌کوه روی خشکی در زمین کدام است؟",
        options = listOf("هیمالیا", "آند", "راکی", "زاگرس"),
        correctIndex = 1,
        funFact = "رشته‌کوه آند در آمریکای جنوبی بیش از ۷۰۰۰ کیلومتر امتداد دارد."
    ),
    TriviaQuestion(
        id = "geo_38",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.HARD,
        prompt = "قله «سبلان» در کدام استان ایران واقع شده است؟",
        options = listOf("آذربایجان شرقی", "اردبیل", "آذربایجان غربی", "زنجان"),
        correctIndex = 1,
        funFact = "سبلان با ۴۸۱۱ متر ارتفاع سومین قله بلند ایران است و دریاچه‌ای بر دهانه‌اش دارد."
    ),
    TriviaQuestion(
        id = "geo_39",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.HARD,
        prompt = "پایتخت کشور ایسلند کدام شهر است؟",
        options = listOf("اسلو", "ریکیاویک", "هلسینکی", "کپنهاگ"),
        correctIndex = 1,
        funFact = "ریکیاویک شمالی‌ترین پایتخت یک کشور مستقل در کره زمین است."
    ),
    TriviaQuestion(
        id = "geo_40",
        category = TriviaCategory.GEOGRAPHY,
        difficulty = TriviaDifficulty.HARD,
        prompt = "تنگه جبل‌الطارق کدام دو پهنه آبی را به هم متصل می‌کند؟",
        options = listOf("مدیترانه و اطلس", "آرام و هند", "بالتیک و شمال", "مدیترانه و سیاه"),
        correctIndex = 0,
        funFact = "این تنگه در باریک‌ترین نقطه تنها ۱۴ کیلومتر فاصله بین اسپانیا و مراکش دارد."
    )
)
