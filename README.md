# جمع‌بازی (JamBazi) — v1.5.0

**جمع‌بازی** یک اپلیکیشن تمام‌فارسی (RTL) برای بازی‌های دورهمی و گروهی روی اندروید است. بدون نیاز به حساب کاربری، دوستان می‌توانند به‌صورت **۱۰۰٪ آفلاین** از طریق **Wi-Fi محلی، هات‌اسپات موبایل** یا **بلوتوث RFCOMM**، یا به‌صورت **اتاق آنلاین اینترنتی (کد ۶رقمی)** از طریق سرور رله بدون دانش (`JBRL` با رمزنگاری سرتاسری `HPKE / AEAD JBS1`) اتاق بسازند (۲ تا ۱۲ بازیکن)، یا در **۱۷ بازی دارای هوش مصنوعی** به‌صورت تک‌نفره با ربات آفلاین رقابت کنند.

> شناسه نهایی بسته انتشار: `com.jambazi.app` (`versionCode = 6`, `versionName = "1.5.0"`, `minSdk = 24`, `targetSdk = 36`, R8 + Resource Shrinking فعال).  
> برای راهنمای امضای انتشار، ساخت APK/AAB بهینه‌شده با R8 و چک‌لیست آزمون میدانی به [docs/RELEASE_CHECKLIST.md](docs/RELEASE_CHECKLIST.md) و تاریخچه تغییرات به [CHANGELOG.md](CHANGELOG.md) مراجعه کنید.

---

## کاتالوگ ۲۴ بازی ثبت‌شده (`DefaultGameRegistry`)

- **۲۴ بازی ثبت‌شده** در `DefaultGameRegistry`
- **۱۷ بازی تک‌نفره با هوش مصنوعی آفلاین** (`SOLO_AI_GAME_OPTIONS`)
- **۲۲ بازی دورهمی تک‌گوشی آفلاین — Pass-and-Play** (`PASS_AND_PLAY_GAME_SPECS`)
- **۲۴ راهنمای سریع تصویری** (`GameQuickGuideCatalog`)

### کاتالوگ بازی‌های دارای هوش مصنوعی آفلاین (۱۷ بازی در `SOLO_AI_GAME_OPTIONS`)
1. **حکم** (`hokm`) — ۲ تا ۴ نفره (تیمی یا تک‌نفره، انتخاب حکم با تاج حاکم، میز مخمل زمردی گردویی فاز ۱۰۵، پیش‌تنظیم‌های آماده و هوش مصنوعی حرفه‌ای با شمارش کارت و تشخیص خال خالی)
2. **منچ** (`mensch`) — ۲ تا ۴ نفره (تاس‌ریختن و حرکت مهره‌ها روی تخته با ربات)
3. **چهاربرگ / پاسور** (`chahar_barg`) — ۲، ۳ یا ۴ نفره (کلاسیک ۶۲/۶۴، رقابتی ۱۰۴ و روباز، میز مخمل زمردی و مدالیون سور فاز ۱۰۵، پیش‌تنظیم‌های یک‌تپ، قفل سور از امتیاز ۵۰ و جمع ۱۱)
4. **هفت خبیث** (`haft_khabis`) — ۲ تا ۱۰ نفره (تک‌نفره ۲ تا ۴ نفره با ربات؛ آرنای مخمل نیلی نیمه‌شب فاز ۱۰۶، پیش‌تنظیم‌های ایرانی، انیمیشن ضربه‌ای کارت‌های ویژه و هوش مصنوعی حرفه‌ای با زنجیره نوبت اضافه هم‌خال)
5. **اونو** (`uno`) — ۲ تا ۱۰ نفره (تک‌نفره ۲ تا ۴ نفره با ربات؛ آرنای مخمل نیلی نیمه‌شب فاز ۱۰۶، ۵ حالت کلاسیک، پارتی، Flip، No Mercy و All Wild، انیمیشن فلیپ/۷-۰/انباشت و پیش‌تنظیم‌های ایرانی)
6. **نقطه و خط** (`dots_and_boxes`) — ۲ تا ۶ نفره (تک‌نفره ۲ تا ۴ نفره با ربات، میز معمار برنج و جوهر فاز ۱۱۲، مهر موم خانه، جرقه زنجیره نوبت اضافه، صفحات ۴×۴ تا ۸×۸ و پیش‌تنظیم‌های یک‌تپ)
7. **مار و پله** (`snakes_and_ladders`) — ۲ تا ۴ نفره (صفحه ۱۰×۱۰ سه‌بعدی باغ ایرانی فاز ۱۱۲، نشان‌های پله/مار/سپر/تاج، لرزش نیش مار، حالت‌های کلاسیک و چالشی دورهمی، پیش‌تنظیم‌های یک‌تپ و ربات ۳ سطحی)
8. **شعر یادت نره** (`sher_yadet_nare`) — ۲ تا ۱۰ نفره (تک‌نفره با ۱ تا ۳ ربات ۳ سطحی؛ ۱۵۰ بیت و ضرب‌المثل منظوم کلاسیک فارسی، ۲ حالت چندگزینه‌ای و خوانش دورهمی)
9. **تاجرشهر** (`tajer_shahr`) — ۲ تا ۶ نفره (تک‌نفره با ۱ تا ۳ ربات ۳ سطحی؛ مونوپولی ایرانی **۴۰‌خانه‌ای** با شهرهای ایران، ایستگاه‌ها، شرکت آب/برق، ساخت خانه/هتل، رهن، مزایده، معامله و کارت‌های شانس/خزانه)
10. به همراه ۸ بازی دیگر مجهز به هوش مصنوعی آفلاین (**شطرنج** `chess` با ظاهر سلطنتی چوب گردو و مهره‌های مجسمه‌ای استانتون، انیمیشن پرش کمانی اسب/قلعه، و موتور `HARD` مجهز به Zobrist Transposition Table، **نبرد دریایی** `battleship` با میز فرماندهی رادار دریایی فاز ۱۰۹، نشان‌های انفجار/پاشش/مدال غرق‌شدن و پیش‌تنظیم‌های یک‌تپ، **فوتبال انگشتی** `football` با ورزشگاه شبانه فاز ۱۰۹، مهره‌های سه‌بعدی، لرزش ظریف ضربه و پیش‌تنظیم‌های یک‌تپ، **بلوف** `bluff` با سالن مخمل زرشکی فاز ۱۱۱، مهر ماسک و مهر «بلوف لو رفت!» با لرزش افشا و پیش‌تنظیم‌های یک‌تپ، **دانستنی‌ها** `trivia`، **گل یا پوچ** `golyapooch` با سالن فرش سنتی ایرانی فاز ۱۱۱، نشان‌های سه‌بعدی گل/پوچ/شاه‌گل پس از افشا و پیش‌تنظیم‌های یک‌تپ، **دبرنا** `daberna` با سالن چوبی سنتی ایرانی فاز ۱۱۲، کیسه مخملی مهره‌کشی، روبان جایزه، بنرهای تک‌خط/دوخط/دبرنا و پیش‌تنظیم‌های یک‌تپ، و **کهربا** `kahroba` با آتلیه سلطنتی جواهرات فاز ۱۱۱، تاج اشراف‌زاده و پیش‌تنظیم‌های یک‌تپ).

### سایر بازی‌های دورهمی و گروهی (۷ بازی — مجموعاً ۲۴ بازی ثبت‌شده)
18. **اسم فامیل** (`esm_famil`) — میز تحریر ایرانی و دفترچه خط‌دار فاز ۱۱۰، زنگ استپ و مهر موم حروف سه‌بعدی، پیش‌تنظیم‌های یک‌تپ، تایمر منطقی و داوری امتیاز (با محافظت عدم افشای پیش از قفل)
19. **جاسوس** (`spy`) — ۳۲ مکان فارسی + ۵ حالت (کلاسیک، جاسوس سیاه، کلانتر/جوکر، جاسوس کور و مستر وایت)، میز پرونده نوآر فاز ۱۰۷، پاکت موم‌مهرشده سه‌بعدی و پیش‌تنظیم‌های ایرانی
20. **کدنیمز** (`codenames`) — حالت تیمی کلاسیک و همکاری دوئت با بیش از ۲۲۰ واژه فارسی، میز عملیات مخفی فاز ۱۱۰، نشان‌های سه‌بعدی مأمور/قاتل پس از افشا، پیش‌تنظیم‌های یک‌تپ و رمزنگاری کامل نقشه سرگروه
21. **خفاشی / Biss 20** (`khafashi`) — بازی حافظه و تمرکز با قوانین انباشته‌شونده
22. **یوگی** (`yogi`) — ۵۴ کارت حرکتی مصور با طراحی برداری اختصاصی و داوری خطا
23. **مافیا بدون راوی** (`mafia`) — ۵ تا ۱۲ نفره با نقش‌ها و اقدامات شبانه هم‌اندازه مهروموم‌شده با HPKE، گزارش‌های محرمانه کارآگاه، میز نوآر روز/شب فاز ۱۰۷، نشان‌های سه‌بعدی نقش و پیش‌تنظیم‌های ایرانی
24. **پانتومیم** (`pantomime`) — ۴ تا ۱۲ نفره تیمی (۲ تا ۴ تیم)، ۲۴۰ عبارت فارسی یکتا در ۸ دسته و ۳ سطح امتیازی (۱/۲/۳ امتیاز با تایمر هوشمند ۶۰/۹۰/۱۲۰ ثانیه)

---

## تجربه تک‌نفره، دورهمی تک‌گوشی و رابط کاربری

- **صفحه اصلی و لابی بازطراحی‌شده (فاز ۲۸):** شبکه ۲×۲ بالای صفحه (`HomeScreen`)، کاتالوگ ۲×۲ به ترتیب محبوبیت **۲۴ بازی**، لابی ارتقایافته (`RoomLobbyScreen` با تفکیک کارت انتخاب بازی از کارت خلاصه بازی و شبکه `chunked(4)`) و **کد QR دعوت آفلاین ISO/IEC 18004** (نسخه‌های ۱ تا ۱۰، EC-M) بدون هیچ وابستگی خارجی (`RoomInviteQrCode`).
- **دورهمی تک‌گوشی آفلاین — Pass-and-Play:** بازی روی یک گوشی برای **۲۲ بازی** (`PASS_AND_PLAY_GAME_SPECS`) با بازاستفاده از ماشین‌های وضعیت و صفحات واقعی، سپر حفظ حریم خصوصی فوری مبتنی بر HPKE درون‌حافظه‌ای (پاک‌سازی کلید/نمک هنگام خروج) و محدودیت دقیق ۲ یا ۴ نفره برای چهاربرگ.
- **هوش مصنوعی با ۳ سطح دشواری و شخصی‌سازی زنده:** انتخاب قطعی `BotDifficulty` (`آسان` / `متوسط` / `حرفه‌ای`) روی هر **۱۷ موتور هوش مصنوعی آفلاین**، همراه با شیت سریع `InGameQuickSettingsSheet` (سرعت پیوسته ۱۵٪ تا ۲۰۰٪ با پیش‌فرض ۵۰٪ آرام، سطح هوش مصنوعی، `TableThemeOverride`، `GlobalCardBackTheme`، `largeCardMode`، صدا و لرزش) در گیم‌پلی، Pass-and-Play، انتخابگر تک‌نفره (`SoloAiGamePickerDialog`) و لابی.
- **بازطراحی بصری Canvas و بهبود تجربه بازی (فازهای ۲۷ و ۳۰):** رفع تراز لمس RTL در منچ، وسط‌چین LTR کارت‌های میز حکم، ریتم خوانای ربات‌های کارتی و نگهداشت کارت آخر (`PostMatchFinalCardHoldOverlay`)، به همراه طراحی برداری `Compose Canvas` برای اونو، منچ، اسم فامیل، کدنیمز، یوگی و خفاشی.

- **پروفایل آفلاین بازیکن، آمار و دستاوردها (فاز ۳۴A):** نگهداری تاریخچه یکپارچه (تک‌نفره با ربات، شبکه محلی و Pass-and-Play) تا ۲۰۰ رکورد اخیر به‌همراه شمارنده‌های مادام‌العمر در DataStore (`PlayerStatsAndAchievements.kt` و `PlayerProfileAndStatsScreen.kt`) بدون هیچ تغییر در طرح Room.
- **ممیزی آماری و تنظیم هوش مصنوعی (فاز ۳۴B):** رفع انتقال زنجیره برد در مرز حذف رکورد ۲۰۰ام، رفع باگ قطعیت میان-JVM در `UnoBotAi`، تنظیم تاکتیکی موتورهای ربات و افزودن آزمون آماری `BotDifficultyStatisticalBenchmarkTest` (**۲٬۱۶۰ مسابقه واقعی** جابه‌جایی صندلی، **۰ حرکت غیرقانونی**).
- **آموزش سریع تصویری ۲۴ بازی:** شیت تعاملی و گام‌به‌گام «آموزش سریع بازی» (`GameQuickGuideCatalog.kt` و `GameQuickGuideSheet.kt`) برای هر ۲۴ بازی با نمودار برداری `Compose Canvas`، مثال واقعی، نکته حرفه‌ای و آزمونک تک‌سؤالی — قابل دسترسی در لابی، صفحه جزئیات بازی، Pass-and-Play و داخل مسابقه بدون خروج از بازی.
- **ابزار هوشمند دورهمی (فاز ۳۵B):** مدیریت جمع‌های ذخیره‌شده (تا ۱۲ جمع در DataStore JSON بدون تغییر Room)، پیشنهاد تصادفی «چه بازی‌ای بکنیم؟» بر اساس تعداد نفرات و حالت اجرا، قرعه‌کشی شروع‌کننده، بُر زدن ترتیب نوبت و تیم‌بندی متوازن ۲ تا ۴ تیم (`PartyOrganizerModels.kt` و `PartyOrganizerSheet.kt`) متصل به صفحه خانه و `PassAndPlaySetupSheet`.
- **ممیزی امنیت، ضدنشت و سخت‌سازی فریم‌بندی شبکه (فاز ۳۶A):** اعتبارسنجی دقیق کلیدهای بسته‌بندی نقش و پاکت خالی در مافیا و جاسوس، صفرسازی بایت‌های `salt` پس از پاک‌سازی رازها، قفل فوری سپر حریم خصوصی در Pass-and-Play و گاردهای طول/UTF-8 سخت‌گیرانه روی کدگذارهای `RaftRpcBinaryCodec`، `TransportWirePacketCodec`، `SecureFrameCodec`، `EncryptedSessionMessageCodec`، `LanDiscoveryPacketCodec`، `CompactJoinCode`، `RoomInviteQrPayload` و `GameBinaryReader`.
- **راستی‌آزمایی واقعی R8 (`jambazi.enableMinify`):** پرچم `-Pjambazi.enableMinify` با پیش‌فرض **`true`** در `app/build.gradle.kts` (`isMinifyEnabled` و `isShrinkResources` به‌صورت پیش‌فرض فعال روی بیلد انتشار)، حذف `-dontwarn com.google.crypto.tink.**` غیرضروری و تکمیل قواعد `enum` (شامل `RaftLogEntryType`) در `app/proguard-rules.pro` با اجرای موفق `:app:minifyReleaseWithR8` (بدون `missing_rules.txt`).
- **اصلاحات بصری و تجربی دستگاه واقعی (فاز ۳۷A و ۳۷B):** رفع کدر شدن رنگ کارت‌ها و بازطراحی کلاسیک متل در **اونو** (بیضی مورب ۲۶- درجه، میز شعاعی بدون کادر، بادبزن تک‌ردیفه با `key(slotRef)` و اصلاح نمایش RTL)، انتقال **هفت خبیث** به فرش قرمز ایرانی، جایگزینی اسکرول افقی **حکم** با بادبزن تک‌ردیفه بدون هم‌پوشانی مرکز لمس کارت‌ها و فرش قرمز در حالت خودکار، رفع پرش عمودی تخته **منچ** با بنر شناور `zIndex(8f)`، اصلاح BiDi/سور/تضاد دکمه/رنگ «آخرین حرکت» **چهاربرگ**، رفع برخورد هلال ماه **خفاشی**، افزودن `navigationBarsPadding()` به `InGameQuickSettingsSheet` و دکمه مستقیم **«بازی روی یک گوشی»** در `GameDetailScreen`.
- **گسترش Pass-and-Play به ۱۰ بازی (فاز ۳۷C):** افزودن **کدنیمز** (۴ تا ۱۰ نفر، قفل نقشه فقط در فاز سرگروه و `null` کامل در فاز حدس)، **اونو** (۲ تا ۸ نفر)، **هفت خبیث** (۲ تا ۶ نفر) و **چهاربرگ** (دقیقاً ۲ یا ۴ نفر) از طریق رانرهای ماژولار `PassAndPlayCardAndCodenamesRunners.kt` و اتصال مستقیم به صفحات واقعی فاز ۳۷A/37B، پرده حریم خصوصی آنی و ثبت خودکار آمار مسابقه.
- **ممیزی آمار تک‌گوشی، بذر تصادفی و سخت‌سازی KeyStore / QR (فازهای ۳۸A و ۳۸B):** تفکیک آمار شخصی از دورهمی (`MatchOutcomeAttribution.GROUP_SHARED`)، حذف `collectLatest` در ثبت آمار مسابقه با `Mutex` و `NonCancellable`، هم‌ترازسازی دقیق ظرفیت بازیکنان به تفکیک حالت اجرا (`chahar_barg` تک‌نفره/تک‌گوشی فقط ۲ و ۴ نفره) و بذر `SecureRandom` در ابزار دورهمی؛ تفکیک نبود ارائه‌دهنده `AndroidKeyStore` از خطای واقعی حذف یا alias یتیم (`KeyDeletionResult`) به‌همراه متدهای `suspend` خارج از رشته UI (`*OffMain`) در `AndroidKeyStoreIdentityStore`؛ شفاف‌سازی مرز صفرسازی آرایه بایت خام در برابر پاک‌کردن مرجع `KeysetHandle` کتابخانه Tink؛ و راستی‌آزمایی مستقل کدگذار QR بدون وابستگی تولیدی با `ZXing 3.5.3` (فقط در `testImplementation`).
- **«جام دورهمی» — تورنمنت چندبازی آفلاین (فازهای ۳۹A و ۳۹B):** ساخت و مدیریت تورنمنت چندمرحله‌ای روی یک گوشی (`PartyTournamentModels`، `PartyTournamentEngine`، `TournamentSetup` و `TournamentHub`) با سازگاری دقیق ظرفیت بازیکنان (`PASS_AND_PLAY_GAME_SPECS`)، چیدمان تصادفی مبتنی بر `SecureRandom`، جدول امتیازدهی و سکوی قهرمانی، ذخیره/بازیابی دوام‌پذیر در DataStore بدون تغییر Room، بنر ورود اختصاصی در `HomeScreen` و پل رفت‌وبرگشت یکپارچه با `PassAndPlayHostScreen` برای ثبت خودکار یا دستی نتایج هر مرحله.
- **بازی سیزدهم «پانتومیم» (فازهای ۴۰A، ۴۰B و ۴۰C):**
  - **فاز ۴۰A:** موتور خالص کاتلین (`PantomimeStateMachine`، `PantomimeGamePlugin`)، **۲۴۰ عبارت فارسی یکتا و قابل اجرا** در ۸ دسته‌بندی × ۳ سطح دشواری (۱/۲/۳ امتیاز با تایمر هوشمند ۶۰/۹۰/۱۲۰ ثانیه) و کدگذار باینری سخت‌گیرانه `JBPM`.
  - **فاز ۴۰B:** تصویر اختصاصی تئاتر (`bg_card_pantomime.xml`)، پس‌زمینه مخملی و نورافکن، راهنمای سریع، رابط کاربری ۶ مرحله‌ای تمام‌فارسی RTL (`PantomimeVisuals`، `PantomimeGameplayScreen`)، رانر `PassAndPlayPantomimeRunner` با پرده حریم خصوصی و دکمه مخفی پیش‌فرض مشاهده واژه توسط مجری، به‌همراه اتصال به «جام دورهمی» و ثبت آمار.
  - **فاز ۴۰C:** اتصال کامل LAN (`LiveSessionRuntimeController`، `SessionSnapshotBuilder`، `SessionTimerCoordinator`، `SessionGameCommandHandler`، `JamBaziSessionManager`، `SessionViewModel` و استخراج `LiveSessionScreenRoute` در `AppRoot.kt`) با تایمر همگام `SyncedTimerKeys.PANTOMIME_TURN` و آزمون یکپارچه ۴ گره‌ای TCP واقعی (`PantomimeLanSessionTest`).
- **بازی چهاردهم «مار و پله» (`snakes_and_ladders` — فازهای ۴۱A، ۴۱B و ۴۱C):**
  - **فاز ۴۱A:** موتور خالص کاتلین (`SnakesAndLaddersStateMachine`، `SnakesAndLaddersBoard` با هندسه مارپیچی ۱۰×۱۰، ۸ پله، ۸ مار و ۸ خانه ویژه مجزا در حالت چالشی دورهمی: سپر ضد مار، تاس جایزه، جابه‌جایی تاکتیکی، توقف یک نوبت)، حالت‌های `CLASSIC` و `PARTY_CHALLENGE`، قوانین پایان `BOUNCE_BACK` / `EXACT_STAY`، سوختن نوبت با سه ۶ پیاپی، ربات ۳ سطحی قطعی `SnakesAndLaddersBot` و کدک باینری سخت‌گیرانه `JBSL`.
  - **فاز ۴۱B:** کارت برداری اختصاصی `bg_card_snakes_and_ladders.xml`، پس‌زمینه رومیزی، راهنمای سریع، صفحه تخته ۱۰×۱۰ قفل‌شده LTR با `Compose Canvas` (`SnakesAndLaddersVisuals`، `SnakesAndLaddersGameplayScreen` با بنر شناور `zIndex(8f)` و پنجره جابه‌جایی تاکتیکی)، `SoloSnakesAndLaddersSetupDialog`، `PassAndPlaySnakesAndLaddersRunner` و اتصال به «جام دورهمی» و ثبت آمار.
  - **فاز ۴۱C:** اتصال کامل LAN (`LiveSessionRuntimeController`، `SessionSnapshotBuilder`، `JamBaziSessionManager`، `SessionViewModel`، `AppRoot` و خلاصه فارسی `RoomLobbyScreen`) به‌همراه آزمون یکپارچه TCP واقعی (`SnakesAndLaddersLanSessionTest`).
- **حالت راوی اختیاری مافیا — God-Mode (فازهای ۴۲A و ۴۲B):**
  - **فاز ۴۲A:** موتور خالص کاتلین `MafiaNarratorModels` و `MafiaNarratorEngine` (۵ تا ۱۲ نفر، توزیع متوازن پدرخوانده/مافیا/دکتر/کارآگاه/تک‌تیرانداز اختیاری/شهروند، بذر پیش‌فرض `SecureRandom` و بذر قطعی آزمون، عبور خودکار نقش‌های شبانه حذف‌شده، سقف خودنجاتی دکتر، استعلام منفی پدرخوانده برای کارآگاه، قانون خطای شلیک تک‌تیرانداز، تفکیک گزارش صبح عمومی و یادداشت محرمانه راوی، رأی‌گیری روز و تشخیص برنده).
  - **فاز ۴۲B:** داشبورد ۹ مرحله‌ای Noir-Crimson (`MafiaNarratorVisuals`، `MafiaNarratorScreen`) با کشوی نقش‌ها و یادداشت‌های محرمانه صبح پنهان به‌صورت پیش‌فرض، رانر `PassAndPlayMafiaNarratorRunner` (پرده حریم خصوصی هر صندلی در پخش نقش + یک پرده تحویل یک‌باره به راوی + تایمر منطقی گفتگو/دفاعیه)، انتخابگر حالت در `PassAndPlaySetupSheet` (پیش‌فرض «بدون راوی (خودکار)»)، به‌روزرسانی نکته راهنمای سریع و پل آمار/«جام دورهمی» در `CompletedMatchRecordExtractor`.
- **بازی پانزدهم «شعر یادت نره» (`sher_yadet_nare` — فازهای ۴۳A، ۴۳B و ۴۳C):**
  - **فاز ۴۳A:** موتور خالص کاتلین (`SherYadetNareStateMachine`، `SherYadetNareGamePlugin`)، **۱۵۰ بیت و ضرب‌المثل منظوم کلاسیک فارسی بدون کپی‌رایت** (`PersianPoetryBank`: ۵ مجموعه × ۳ سطح دشواری × ۱۰ بیت)، دو حالت `MISSING_WORD_CHOICE` (۳۰ ثانیه، راهنمای حذف دو گزینه، پاداش +۵ رگه برد) و `PARTY_RECITE` (۴۵ ثانیه، راهنمای سرنخ و امتیازدهی داور)، ربات ۳ سطحی `SherYadetNareBot` و کدک باینری سخت‌گیرانه `JBSY`.
  - **فاز ۴۳B:** کارت برداری `bg_card_sher_yadet_nare.xml`، پس‌زمینه تذهیب `ILLUMINATED_POETRY_DIVAN`، راهنمای سریع ۱۵ بازی، رابط گیم‌پلی فارسی RTL (`SherYadetNareVisuals`، `SherYadetNareGameplayScreen`)، `SoloSherYadetNareSetupDialog`، `PassAndPlaySherYadetNareRunner` و ثبت بازی #۱۵ در `DefaultGameRegistry`، #۸ در `SOLO_AI_GAME_OPTIONS` و #۱۳ در `PASS_AND_PLAY_GAME_SPECS` همراه با اتصال به «جام دورهمی» و ثبت آمار.
  - **فاز ۴۳C:** اتصال کامل LAN و تایمر همگام (`LiveSessionRuntimeController`، `SessionSnapshotBuilder`، `SessionTimerCoordinator` با `SyncedTimerKeys.SHER_YADET_NARE_TURN` و انقضای رهبرمحور `SherYadetNareCommand.ExpireTurnTimer`، `JamBaziSessionManager`، `SessionViewModel`، `AppRoot` و `RoomLobbyScreen` با خلاصه `lobby_sher_yadet_nare_summary` و شبکه `chunked(4)`) به‌همراه آزمون TCP دو گره‌ای `SherYadetNareLanSessionTest`.

---

## معماری فنی و امنیت آفلاین

- **اجماع توزیع‌شده Raft (`com.example.raft.*`):** تحمل خروج/قطع اتصال بازیکنان، عضویت پویا (§4.1)، انتقال رهبری (§3.10) و ذخیره‌سازی دوام‌پذیر SQLite WAL (`PRAGMA synchronous = FULL`).
- **امنیت سرتاسری (`com.example.security.*`, Google Tink 1.16.0):**
  - دست‌دادن احرازشده `X25519` + امضای هویت (`Ed25519` / `ECDSA P-256` در `AndroidKeyStore`) + کد تأیید ۶ رقمی SAS
  - کانال `AES-256-GCM` با پنجره لغزان ضدبازپخش (`JBS1`)
  - مهروموم کردن کارت‌ها و نقش‌های مخفی با **HPKE (RFC 9180)** بدون افشای متن ساده در لاگ Raft یا شبکه
- **ساختار کنترلر نشست (`com.example.session.*` — کاهش `LiveSessionRuntimeController.kt` از ~۶٬۵۰۳ به ۲٬۹۰۰ خط):**
  - `snapshot/SessionSnapshotBuilder.kt`: ساخت خالص و بدون اثر جانبی `LiveSessionUiSnapshot`
  - `social/SessionSocialManager.kt`: مدیریت actor-confined چت، واکنش‌ها، کل‌کل‌های رومیزی و انقضای TTL
  - `games/SessionBotCoordinator.kt`: زمان‌بندی نوبت ربات، کول‌داون ایموت ربات و حذف قدیمی‌ترین کلیدهای تکراری با سقف FIFO ۱۲۸
  - `games/SessionGameCommandHandler.kt`: اعتبارسنجی، تولید `ActionId` و رمزگذاری باینری فرمان‌های ۱۵ بازی (شامل ۷ فرمان اختصاصی «مافیا بدون راوی» و فرمان‌های `sher_yadet_nare`)
  - `runtime/SessionTimerCoordinator.kt`: محاسبه تایمرهای همگام‌شده (از جمله `SyncedTimerKeys.MAFIA_PHASE`، `SyncedTimerKeys.PANTOMIME_TURN` و `SyncedTimerKeys.SHER_YADET_NARE_TURN`) و انقضای تایمرهای منطقی رهبر
  - `games/lifecycle/CardGameBotPacing.kt` و **۹ درایور چرخه حیات بازی** (`DotsAndBoxes`, `Mensch`, `Uno`, `HaftKhabis`, `ChaharBarg`, `Hokm`, `Spy`, `Codenames`, `Mafia`)
  - سخت‌سازی هم‌زمانی `shutdown()` / `onActor()`، سقف FIFO ۲۵۶ برای `seenSocialEventIds` و مدیریت ایمن `CancellationException` در `leaveRoomGracefully()`
- **ارتقای بصری مشترک میز بازی (فاز ۲۶ — `ui/components/GameTableVisuals.kt`):**
  - اجزای مشترک `GameTableAtmosphere`، `GameAtmosphericBackdrop`، `GameAtmosphereOverlay`، `GamePhaseTimerPill`، `CompactGamePhaseTimerPill`، `GameMomentBanner`، `HoldToRevealSecretCard`، `MatchVictoryHeader` و `Modifier.playableCardLift` روی **مافیا بدون راوی** و **۸ بازی اصلی** (`حکم`، `چهاربرگ`، `اونو`، `هفت خبیث`، `منچ`، `نقطه و خط`، `جاسوس` و `کدنیمز`) بدون استفاده از `rememberInfiniteTransition`.
- **امکانات اجتماعی و دورهمی (v1.2.0):**
  - آواتارهای برداری و قاب پروفایل قابل انتخاب و همگام‌سازی در اتاق
  - چت فشرده، واکنش‌های ایموجی و کل‌کل‌های رومیزی لحظه‌ای با Rate-Limit روی کانال امن `JBS1`
  - افکت‌های صوتی (`SoundPool`) و بازخورد لمسی متصل به تنظیمات برنامه
  - ذخیره و فراخوانی پیش‌تنظیم‌های هر بازی (`RoomGameConfigPresetRepository`)
  - **جام دورهمی و آمار** با پایگاه‌داده Room v2 (جدول «برترین‌های امشب»، آمار به تفکیک بازی و تاریخچه مسابقات)

---

## وضعیت آزمون‌ها، ساخت و انتشار (v1.5.0 — فازهای ۷۱ تا ۱۰۳)

- **کاتالوگ و طراحی یکپارچه:** هر **۲۴ بازی** ثبت‌شده به همراه تمام صفحات پوسته اصلی و فرعی (خانه، لابی LAN، پرده تحویل گوشی Pass-and-Play، تنظیمات، ساخت/ورود به اتاق، پروفایل، آمار دورهمی و دیالوگ راه‌اندازی تک‌نفره) به استاندارد **میز فیزیکی ایرانی** (چوب گردو، زه برنجی دوبل، لایه‌های `drawWithCache`، اعداد هم‌عرض فارسی با ایزوله BiDi، اهداف لمسی `>= 48.dp` و تطبیق کامل `844×390dp` افقی و `320×470dp` عمودی فشرده) و آیکون تک‌رنگ تطبیق‌پذیر اندروید ۱۳+ (`ic_launcher_monochrome.xml`) ارتقا یافته‌اند.
- **ممیزی عمیق و سخت‌سازی ۲۴ بازی (فاز ۱۰۲ — A/B/C):** رفع خطاهای ماشین وضعیت، خروج/قطع اتصال بازیکن (`LEFT`/`KICKED` در برابر `DISCONNECTED` موقت)، جلوگیری از تکرار فرمان (`appliedActionIds`)، تقویت مجوز میزبان/داور و عدم خودداوری متهم، رفع نشت اطلاعات محرمانه در اسنپ‌شات‌های LAN و Pass-and-Play (`redactedForViewer` روی `bluff`، `battleship`، `kahroba`، `esm_famil`، `pantomime`، `trivia` و `sher_yadet_nare`)، سخت‌سازی `SongAudioPlaybackManager` (اعتبارسنجی `http`/`https` ریدایرکت و لغو ایمن هنگام `release()`) و رفع race هم‌زمانی `JamBaziRelayServer.stop()`.
- **تجربه اجتماعی و لابی میز زنده (فاز ۱۰۳ — A/B):** سکوی قهرمانی یکپارچه (`UnifiedVictoryPodium`) همراه با جوایز سرگرم‌کننده مسابقه (`MatchAwardResolver`)، عبارت‌های سریع متناسب با هر بازی و حباب کل‌کل ربات (`ContextualQuickPhraseCatalog`، `BotReactionTrigger`، `LocalTabletopBanterBubble`)، کارت ویژه بازی فعال و شبکه ۲ ستونه صندلی‌های میز لابی با دعوت مستقیم QR (`LobbyActiveGameSpotlightCard`، `LobbyOccupiedSeatCard`، `LobbyEmptySeatCard`) و بخش **«میزهای آماده من»** (`SavedTablesHomeSection` با ۳ قالب پیشنهادی، اجرا و ذخیره تک‌لمسی در ۵ دیالوگ تک‌نفره اصلی بدون هیچ مهاجرتی در اسکیمای Room).
- **تکمیل موج اول بازطراحی بصری پرچم‌داران (فازهای ۹۸ تا ۱۰۷):** ارتقای بصری کامل مونوپولی، منچ، حکم، چهاربرگ، اونو، هفت خبیث، مافیا (به‌همراه نشان‌های مشترک راوی) و جاسوس (هر ۵ حالت) با دارایی‌های اختصاصی `.webp` سبک و شفاف، انیمیشن‌های تابع سرعت، حذف کامل `shadowElevation` سنگین نرم‌افزاری، حفظ کامل محرمانگی HPKE و بی‌طرفی جاسوس کور (**۹۱/۹۱** تست هدفمند فاز ۱۰۷ در **۱۹ suite** سبز، ۰ هشدار کامپایلر Kotlin).
- **مجموعه آزمون مخزن:** **۱٬۰۲۳/۱٬۰۲۳ موفق** در **۲۰۱ suite XML** (`failures=0, errors=0, skipped=0`) با پوشش کامل تست‌های دو-ویوپورت، پایداری هم‌زمانی، بازشروع تک‌نفره و امنیت/حریم خصوصی.
- **کیفیت کد و Lint:** کامپایل Kotlin بدون هشدار (**۰ خطا، ۰ هشدار**)؛ Android Lint دیباگ: **۰ خطا**، **۶۹ هشدار غیربحرانی** (عمدتاً مربوط به ارتقای نسخه وابستگی‌ها و دارایی‌های برداری/آیکون).
- **سخت‌سازی R8 و خروجی APK (`applicationId = "com.jambazi.app"`):**
  - `app-debug.apk`: **۳۴ MB**
  - `app-release-unsigned.apk` (بهینه‌شده با R8 و Resource Shrinking): **۱۱ MB** (~۶۸٪ کاهش حجم)

دستورات راستی‌آزمایی و ساخت محلی (در صورت نبود `debug.keystore` در ریشه پروژه، ابتدا کلید دیباگ بسازید):

```bash
keytool -genkeypair -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
./gradlew :app:testDebugUnitTest --console=plain
./gradlew :app:lintDebug :app:assembleDebug --console=plain
./gradlew :app:assembleRelease --console=plain
```

خروجی APK دیباگ: `app/build/outputs/apk/debug/app-debug.apk`  
خروجی APK انتشار بدون امضا (R8): `app/build/outputs/apk/release/app-release-unsigned.apk`

جزئیات تاریخچه تغییرات در [`CHANGELOG.md`](CHANGELOG.md) و چک‌لیست انتشار در [`docs/RELEASE_CHECKLIST.md`](docs/RELEASE_CHECKLIST.md) ثبت شده است.
