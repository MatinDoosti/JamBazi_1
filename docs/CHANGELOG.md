# تاریخچه تغییرات (CHANGELOG)

## [0.14.0-phase14] — فاز ۱۴: پلاگین بازی هشتم («خفاشی» / Biss 20 — ۴ سطح، ۳۵ جنگولک و تایمر منطقی ۳ ثانیه)

### افزوده‌شده و متصل‌شده
- **پلاگین و موتور کامل بازی هشتم — «خفاشی / Biss 20» (`com.example.game.khafashi.*`):**
  - `KhafashiMissionCatalog.kt` (۳۵ مأموریت جنگولک یکتای فارسی + پشتیبانی تا ۱۵ مأموریت سفارشی تا ۶۴ نویسه)، `KhafashiModels.kt`، `KhafashiCommandsAndCodec.kt` (`JBKH` = `0x4A424B48` با ۷ فرمان باینری Big-Endian)، `KhafashiStateMachine.kt` و `KhafashiGamePlugin.kt` ثبت‌شده در `DefaultGameRegistry.create()` با تصویر اختصاصی `res/drawable/img_khafashi_game_1797509033334.jpg`.
  - پشتیبانی کامل از `۲..۱۲` بازیکن و ۴ سطح دشواری (`BACHE_SHODI` ۶، `NAGHI_MAMOOLI` ۱۰، `DARE_DARDAM_MIGIRE` ۱۴ و `MARD_AFKAN` ۱۸ مأموریتی با درگیری کامل هر ۲۰ عدد بدون هیچ هم‌پوشانی)، قرعه قطعی `SHA-256`، مخفی‌شدن حافظه‌ای قوانین قبلی پس از هر دور `۱..۲۰`، تایمر کوتاه منطقی هر شماره (`۳` ثانیه پیش‌فرض، `۵` ثانیه یا خاموش)، داوری شفاف (`MISTAKE_REVIEW` با نمایش پاسخ دقیق و فهرست بازشونده قوانین پیشین) و دو حالت پایان `COMPETITIVE` و `FRIENDLY` با سقف خطای `۳ / ۴ / ۵`.
- **اتصال کنترلر نشست زنده و رابط کاربری فارسی RTL (`LiveSessionRuntimeController.kt`, `JamBaziSessionManager.kt`, `SessionViewModel.kt`, `RoomLobbyScreen.kt`, `LiveSessionScreen.kt`, `AppRoot.kt`, `Color.kt`, `com.example.ui.khafashi.*`):**
  - افزودن انقضای خودکار تایمر منطقی نوبت در رهبر (`autoExpireKhafashiTimerIfNeeded`)، ۷ اکشن بازیکن در `JamBaziSessionManager` و `SessionViewModel`، خلاصه تنظیمات زنده در شبکه ۳ ستونی لابی، و صفحات `KhafashiSettingsSheet`، `KhafashiGameplayScreen` و `KhafashiResultsAndDialogs`.
- **۱۳ آزمون جدید در ۴ مجموعه (مجموع ۲۸۶ آزمون موفق در ۷۲ مجموعه، ۰ هشدار کامپایل، حجم APK دیباگ `29,041,799` بایت):**
  - `KhafashiStateMachineAndCodecTest` (۶ آزمون)، `KhafashiSqliteCrashRecoveryRobolectricTest` (۲ آزمون شامل تأیید رجیستری ۸ بازی و بازیابی کرش WAL)، `KhafashiLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۳ گره‌ای روی TCP واقعی `127.0.0.1` با شلیک واقعی تایمر ۳ ثانیه توسط `OffsettableSessionClock`) و `KhafashiUiRobolectricTest` (۴ آزمون Compose Robolectric).
- **مستندات:** به‌روزرسانی `GAMES.md`، `SECURITY.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۵+)
- بازی نهم (**یوگی**) و تغییر در ماژول‌های `CardDeckHpkeEngine`، Raft، امنیت، انتقال یا ۷ بازی پیشین.

## [0.13.0-phase13] — فاز ۱۳: پلاگین بازی هفتم («چهاربرگ / پاسور» — کلاسیک ۶۲، رقابتی ۱۰۴ و روباز)

### افزوده‌شده و متصل‌شده
- **پلاگین و موتور کامل بازی هفتم — «چهاربرگ / پاسور» (`com.example.game.chaharbarg.*`):**
  - بازاستفاده مستقیم از `StandardPlayingCard` و `CardDeckHpkeEngine` (`JBCD`) در کنار `ChaharBargModels.kt`، `ChaharBargCommandsAndCodec.kt` (`JBCB` = `0x4A424342` برای ۷ فرمان باینری Big-Endian)، `ChaharBargDealGenerator.kt`، `ChaharBargStateMachine.kt` و `ChaharBargGamePlugin.kt` ثبت‌شده در `DefaultGameRegistry.create()` با تصویر اختصاصی `res/drawable/img_chahar_barg_1797504497974.jpg`.
  - پشتیبانی کامل از `۲، ۳ یا ۴` بازیکن (حالت تیمی ۲ به ۲ ضربدری برای صندلی‌های ۱ و ۳ در برابر ۲ و ۴)، پخش ۴ کارت اولیه میز **بدون سرباز**، پخش موج‌به‌موج ۴کارتی با `HPKE (RFC 9180)` (`۶` موج دو نفره / `۴` موج سه نفره / `۳` موج چهار نفره)، سه حالت `CLASSIC_62` (توقف سور از امتیاز ۵۰+)، `COMPETITIVE_104` و `OPEN_FACE` (چهاربرگ روباز با فاز `WAVE_ROUBAZ_EXPOSE`)، قوانین کامل جمع ۱۱، بی‌بی/شاه، جاروی سرباز، سقف اختیاری ۳ کارت، سور `+۵` (و اختیاری `+۱۰` سرباز) و امتیازدهی ۲۰ امتیازی (از جمله انتقال ۷ امتیاز خاج به نفر سوم هنگام تساوی دو نفر در بازی ۳ نفره).
- **اتصال کنترلر نشست زنده و رابط کاربری فارسی RTL (`LiveSessionRuntimeController.kt`, `JamBaziSessionManager.kt`, `SessionViewModel.kt`, `RoomLobbyScreen.kt`, `LiveSessionScreen.kt`, `AppRoot.kt`, `Color.kt`, `com.example.ui.chaharbarg.*`):**
  - پیاده‌سازی `driveChaharBargLifecycleOnActor` برای قرعه اولیه بدون سرباز، پخش خودکار موج‌های ۲..۶ با HPKE، انقضای تایمر منطقی و نگهداری دست محرمانه (`localChaharBargHand`) صرفاً در RAM با پاک‌سازی در پایان/لابی؛ به‌همراه `ChaharBargSettingsSheet`، `ChaharBargGameplayScreen` (بازاستفاده از `PlayingCardVisuals`، برجسته‌سازی جمع ۱۱ و نشان سور/روباز) و `ChaharBargResultsAndDialogs`.
- **۱۲ آزمون جدید در ۴ مجموعه (مجموع ۲۷۳ آزمون موفق در ۶۸ مجموعه، ۰ هشدار کامپایل، حجم APK دیباگ `27,323,482` بایت):**
  - `ChaharBargStateMachineAndCryptoTest` (۶ آزمون)، `ChaharBargSqliteConfidentialityAndRecoveryRobolectricTest` (۲ آزمون با بازرسی بایت‌به‌بایت `raft_log_entries`)، `ChaharBargLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۴ گره‌ای ۲ به ۲ روی TCP واقعی `127.0.0.1` برای کل ۳ موج / ۴۸ حرکت / ۵۲ کارت) و `ChaharBargUiRobolectricTest` (۳ آزمون Compose Robolectric).
- **مستندات:** به‌روزرسانی `GAMES.md`، `SECURITY.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۴+)
- بازی هشتم (**خفاشی / Biss 20**) و بازی نهم (**یوگی**) و تغییر در ماژول‌های `CardDeckHpkeEngine`، Raft، امنیت یا ۶ بازی پیشین.

## [0.12.0-phase12] — فاز ۱۲: ماژول مشترک دسته‌کارت ۵۲ برگی و بازی ششم («هفت خبیث» / Haft Khabis)

### افزوده‌شده و متصل‌شده
- **ماژول قابل استفاده مجدد دسته‌کارت استاندارد ۵۲ برگی (`StandardPlayingCard.kt` در `com.example.game.carddeck` و `PlayingCardVisuals.kt` در `com.example.ui.carddeck`):**
  - مدل کامل خال‌های چهارگانه (`دل / خشت / پیک / گشنیز`)، رتبه‌های `آس..شاه`، کدگذاری کانونیکال و سازنده‌های ۵۲ و ۱۰۴ کارتی برای اشتراک‌گذاری با بازی هفتم («چهاربرگ») در فاز ۱۳، همراه با کارت‌های لمسی و توکن‌های رنگی معنایی در `Color.kt`.
- **پلاگین و موتور کامل بازی ششم — «هفت خبیث» (`com.example.game.haftkhabis.*`):**
  - `HaftKhabisModels.kt`، `HaftKhabisCommandsAndCodec.kt` (`JBHK` = `0x4A42484B`)، `HaftKhabisDealGenerator.kt`، `HaftKhabisStateMachine.kt` و `HaftKhabisGamePlugin.kt` ثبت‌شده در `DefaultGameRegistry.create()` با تصویر اختصاصی `res/drawable/img_haft_khabis_game_1797499963161.jpg`.
  - پشتیبانی کامل از `۲..۱۰` بازیکن (۱ یا ۲ دسته‌کارت خودکار)، هر ۶ کارت ویژه (`7` انباشتی +۲/+۴/+۶، `8` نوبت جایزه، `10` برعکس، `A` پرش، `J` تغییر خال وحشی + **ضریب ۲× جریمه پایانی**، `2` جریمه هدفمند `+۱`)، فریاد و مچ‌گیری «تک کارت!»، بازچینی دوره دسته، تایمر منطقی نوبت و مهروموم کامل با `HPKE (RFC 9180)` + تعهد `SHA-256`.
- **اتصال کنترلر نشست زنده و رابط کاربری فارسی RTL (`LiveSessionRuntimeController.kt`, `JamBaziSessionManager.kt`, `SessionViewModel.kt`, `RoomLobbyScreen.kt`, `LiveSessionScreen.kt`, `AppRoot.kt`, `com.example.ui.haftkhabis.*`):**
  - پیاده‌سازی `driveHaftKhabisLifecycleOnActor` برای قرعه اولیه HPKE، برآورده‌سازی تک‌کارت/دسته‌ای کشیدن کارت و بازچینی، انقضای تایمر منطقی نوبت و نگهداری دست رمزگشایی‌شده صرفاً در RAM؛ همراه با `HaftKhabisSettingsSheet`، `HaftKhabisGameplayScreen` (میز نمدی، دیالوگ‌های خال سرباز و هدف کارت ۲، نوار تصمیم فوری) و `HaftKhabisResultsScreen` (نشان ۲× سرباز و تاییدیه `SHA-256`).
- **۱۰ آزمون جدید در ۴ مجموعه (مجموع ۲۶۱ آزمون موفق در ۶۴ مجموعه، ۰ هشدار کامپایل، حجم APK دیباگ `26,230,374` بایت):**
  - `HaftKhabisStateMachineAndCryptoTest` (۴ آزمون)، `HaftKhabisSqliteConfidentialityAndRecoveryRobolectricTest` (۲ آزمون با بازرسی بایت‌به‌بایت `raft_log_entries`)، `HaftKhabisLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۳ گره‌ای روی TCP واقعی `127.0.0.1`) و `HaftKhabisUiRobolectricTest` (۳ آزمون Compose Robolectric).
- **مستندات:** به‌روزرسانی `GAMES.md`، `SECURITY.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۳+)
- بازی هفتم («چهاربرگ / پاسور») و بازی‌های بعدی («خفاشی»، «یوگی») و تغییر ماژول‌های `CardDeckHpkeEngine`، Raft، امنیت یا ۵ بازی قبلی.

## [0.11.2-phase11c] — فاز ۱۱C: نسخه‌های ویژه «اونو» (اونو فلیپ، اونو بی‌رحم و اونو آل وایلد)

### افزوده‌شده و ارتقایافته
- **موتور و کدگذار `JBUN` v2 برای سه نسخه محبوب «اونو» (`com.example.game.uno.*`):**
  - **`FLIP` (اونو فلیپ / دوطرفه — ۱۱۲/۲۲۴ کارت):** کدگذاری دووجهی روشن/تیره (`"FLIP|light|dark"`) با حفظ کامل تعهد `SHA-256` و محرمانگی SQLite؛ سمت روشن (`RED/BLUE/YELLOW/GREEN` + `+۱/Flip/WildDrawTwo`) و سمت تیره (`PINK/TEAL/ORANGE/PURPLE` + `+۵/SkipEveryone/WildDrawColor`).
  - **`NO_MERCY` (اونو بی‌رحم — ۱۴۴/۲۸۸ کارت):** حد ترحم قابل پیکربندی (`۲۰ / ۲۵ / ۳۰` کارت) با حذف خودکار بازیکن و پیروزی «آخرین نفر ایستاده»، انباشتن `+۲ -> +۴ -> +۶ -> +۱۰`، `PlayDiscardAll` (کد فرمان ۱۹)، `WildReverseDrawFour` و `WildColorRoulette` (کد فرمان ۲۰).
  - **`ALL_WILD` (اونو آل وایلد / تمام‌وحشی — ۱۱۲/۲۲۴ کارت):** بازی مستقیم کارت‌های وحشی بدون انتخاب رنگ، `WildSkipTwo`، `WildTargetedDrawTwo` و `WildForcedSwap` با بازمهروموم‌کردن دست‌ها روی HPKE.
  - حفظ ۱۰۰٪ سازگاری عقب‌رو کدگذار `JBUN` نسخه ۱ و تمام قواعد پیشین `CLASSIC` / `PARTY_STACKING`.
- **اتصال کنترلر نشست زنده و رابط کاربری متل (`LiveSessionRuntimeController.kt`, `JamBaziSessionManager.kt`, `SessionViewModel.kt`, `Color.kt`, `com.example.ui.uno.*`):**
  - افزودن توکن‌های رنگی سمت تیره در `Color.kt` (`UnoPink*`, `UnoTeal*`, `UnoOrange*`, `UnoPurple*`, `UnoFlipDarkArena*`)، انتخاب ۵ حالت و حد ترحم در `UnoSettingsSheet`، نشان سمت روشن/تیره و پیش‌نمای پشت کارت در `FLIP`، پالت تاریک در انتخاب‌گر رنگ، نشان حد ترحم و بازیکن حذف‌شده + نوار فوری `ColorRoulette` و `PlayDiscardAll` در `NO_MERCY`، و دیالوگ هدف برای `TargetedDrawTwo` / `ForcedSwap`.
- **۱۱ آزمون جدید در ۳ مجموعه (مجموع ۲۵۱ آزمون موفق در ۶۰ مجموعه، ۰ هشدار کامپایل، حجم APK دیباگ `24,921,501` بایت):**
  - `UnoVariantsStateMachineAndCryptoTest` (۵ آزمون)، `UnoVariantsSqliteAndTcpIntegrationTest` (۲ آزمون شامل بازرسی بایت‌به‌بایت SQLite در `NO_MERCY` و خوشه ۳ گره‌ای TCP واقعی `FLIP` + `ALL_WILD`) و `UnoVariantsUiRobolectricTest` (۴ آزمون Compose Robolectric).
- **مستندات:** به‌روزرسانی `GAMES.md`، `FEATURES.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۲+)
- بازی‌های کارتی و گروهی آینده (هفت خبیث / ۱۱ برگ، چهاربرگ، خفاشی، یوگی) و تغییر ماژول‌های `carddeck`، Raft، امنیت یا ۴ بازی دیگر.

## [0.11.1-phase11b] — فاز ۱۱B: اتصال نشست زنده، رابط کاربری متل فارسی RTL و ۴ مجموعه آزمون جامع «اونو»

### افزوده‌شده و متصل‌شده
- **اتصال کامل نشست زنده و کنترلر Actor (`SessionModelsAndWire.kt`, `LiveSessionRuntimeController.kt`, `JamBaziSessionManager.kt`, `SessionViewModel.kt`, `RoomLobbyScreen.kt`, `LiveSessionScreen.kt`, `AppRoot.kt`):**
  - پیاده‌سازی ارکستراسیون خودکار پخش‌کننده در `driveUnoLifecycleOnActor` برای قرعه اولیه HPKE پس از تأیید کلیدهای عمومی همتایان، برآورده‌سازی `FulfillSealedDraw` (تک‌کارت یا دسته‌ای) صرفاً برای گیرنده مجاز، بازبسته‌بندی `FulfillHandTransfer` برای قانون `۷-۰`، راستی‌آزمایی چالش بلوف `+۴ وحشی`، افشای پایان راند و انقضای تایمر منطقی نوبت در Raft، به‌همراه نگهداری دست رمزگشایی‌شده (`localUnoHand`) صرفاً در RAM و پاک‌سازی فوری هنگام پایان یا خروج.
  - افزودن متدهای دروازه نشست و ViewModel برای تمام ۱۱ فرمان تعاملی بازیکن در «اونو» و نمایش خلاصه تنظیمات زنده + دکمه بازکردن شیت تنظیمات «اونو» در `RoomLobbyScreen`؛ همچنین افزودن `equals`/`hashCode` مبتنی بر محتوای `ByteArray` در `UnoMatchState`.
- **رابط کاربری فارسی RTL با الهام از `UNO!` متل (`Color.kt` و `com.example.ui.uno.*`):**
  - افزودن توکن‌های رنگی معنایی متل در `Color.kt` (`UnoRedVivid`، `UnoBlueVivid`، `UnoGreenVivid`، `UnoYellowVivid`، `UnoObsidianBack` و ... بدون هیچ کد رنگ خام در صفحات Compose).
  - ایجاد `UnoSettingsSheet.kt`، `UnoCardVisuals.kt` (`MattelUnoCardFace` با بیضی کج کلاسیک و `MattelUnoCardBack` + نشان جریمه انباشته)، `UnoDialogsAndModals.kt` (انتخاب رنگ وحشی، انتخاب هدف تعویض ۷ و چالش بلوف `+۴`) و `UnoGameplayAndResultsScreens.kt` (نوار حریفان + «مچ‌گیری تک‌کارت!»، میدان مرکزی واکنش‌گرا، بادبزن دست محرمانه HPKE، دکمه «تک کارت!»، نتائج راند/مسابقه و تاییدیه `SHA-256`).
- **۱۱ آزمون جدید در ۴ مجموعه (مجموع ۲۴۰ آزمون موفق در ۵۷ مجموعه، ۰ هشدار کامپایل، حجم APK دیباگ `24,872,349` بایت):**
  - `UnoStateMachineAndCryptoTest` (۵ آزمون)، `UnoSqliteConfidentialityAndRecoveryRobolectricTest` (۲ آزمون با بازرسی بایت‌به‌بایت `raft_log_entries`)، `UnoLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۳ گره‌ای روی TCP واقعی `127.0.0.1` + تغییر بازی از اسم فامیل به اونو) و `UnoUiRobolectricTest` (۳ آزمون Compose Robolectric).
- **مستندات:** به‌روزرسانی `GAMES.md`، `SECURITY.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۱C+)
- نسخه‌های توسعه‌یافته اونو (`UNO Flip`، `UNO No Mercy` و `UNO All Wild` — موکول به فاز ۱۱C) و بازی‌های کارتی بعدی (هفت خبیث، چهاربرگ، خفاشی، یوگی).

## [0.11.0-phase11a] — فاز ۱۱A: ماژول دسته‌کارت مخفی مشترک (`carddeck`) و هسته بازی پنجم («اونو» / UNO)

### افزوده‌شده و اصلاح‌شده
- **ماژول قابل استفاده مجدد دسته‌کارت مخفی (`com.example.game.carddeck.*`):**
  - پیاده‌سازی `DeckSlotRef`، `SecretCardSlotEntry`، `CardDeckContext`، تعهد اسلات‌به‌اسلات و کل دسته `CardDeckCommitment` (`SHA-256`)، کدگذار باینری `CardDeckBinaryCodec` (`JBCD` = `0x4A424344`)، `DeckShuffleUtil` و `CardDeckHpkeEngine` روی `HPKE RFC 9180` برای دست اولیه، کشیدن کارت، بازچینی و انتقال/چرخش دست (۷-۰).
- **هسته کامل و پلاگین بازی پنجم — «اونو» (`com.example.game.uno.*`):**
  - `UnoModels.kt`، `UnoCommandsAndCodec.kt` (`JBUN` = `0x4A42554E` برای ۱۸ فرمان باینری)، `UnoDealGenerator.kt`، `UnoStateMachine.kt` و `UnoGamePlugin.kt` ثبت‌شده در `DefaultGameRegistry.create()` با تصویر برداری `res/drawable/img_uno_game_1797435012738.xml` (۲ تا ۱۰ بازیکن با دسته‌کارت خودکار ۱۰۸/۲۱۶ تایی، حالت‌های `PARTY_STACKING` و `CLASSIC`، انباشتن +۲/+۴/پرش، قانون ۷-۰، چالش بلوف +۴ و فریاد «تک کارت!»).
- **بهینه‌سازی لابی چندبازی و تثبیت ساخت/آزمون (`RoomLobbyScreen.kt`، `VersionedPayloadEnvelope.kt`):**
  - تبدیل انتخاب‌گر بازی در `RoomLobbyScreen` به شبکه ۳ ستونی فشرده (`48.dp`) برای جلوگیری از سرریز عمودی کارت لابی با ۵ تا ۹ بازی؛ افزودن `cause` اختیاری به `PayloadEnvelopeCodecException`، افزودن `.env.example` و هم‌ترازسازی آزمون‌های رجیستری ۵ بازی (`229/229` آزمون موفق در ۵۳ مجموعه در دو اجرای متوالی بدون هشدار کامپایل).
- **مستندات:** به‌روزرسانی `GAMES.md`، `SECURITY.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۱B+)
- صفحات رابط کاربری زنده و شیت تنظیمات «اونو» و آزمون‌های اختصاصی UI/TCP/SQLite «اونو» (فاز ۱۱B) و بازی‌های کارتی بعدی (هفت خبیث، چهاربرگ، خفاشی، یوگی).

## [0.10.0-phase10] — فاز ۱۰: پلاگین بازی چهارم («کدنیمز» / Codenames — کلاسیک تیمی و دوتایی دوئت)

### افزوده‌شده
- **پلاگین و موتور کامل «کدنیمز» (`com.example.game.codenames.*`):**
  - `CodenamesWordCatalog.kt`: بیش از ۲۲۰ واژه تک‌کلمه‌ای فارسی به‌همراه مدیریت کلمات سفارشی.
  - `CodenamesModels.kt`، `CodenamesCommandsAndCodec.kt` (`JBCN` = `0x4A42434E` برای ۱۳ فرمان + `CodenamesPrivateKeycardCodec` / `CodenamesFullRevealPayloadCodec` / `CodenamesDealerSecretBundleCodec`)، `CodenamesStateMachine.kt` و `CodenamesGamePlugin.kt` ثبت‌شده با `R.drawable.img_codenames_game_1797433966922`.
  - پشتیبانی از **کلاسیک تیمی (`۴..۱۲` نفر)** و **دوتایی همکاری (`۲..۴` نفر با ۱۵ مأمور سبز و ۳ قاتل)** روی نقشه کلید مهروموم‌شده با HPKE و تعهد `SHA-256` کارت‌به‌کارت.
- **رابط کاربری فارسی RTL (`com.example.ui.codenames.*`) و ۱۴ آزمون جدید (مجموع ۲۲۹ آزمون در ۵۳ مجموعه):**
  - `CodenamesTeamSetupScreen.kt`، `CodenamesBoardScreen.kt` و `CodenamesSettingsSheet.kt`، همراه با `CodenamesStateMachineAndCryptoTest` (۷ آزمون)، `CodenamesSqliteConfidentialityAndRecoveryRobolectricTest` (۳ آزمون)، `CodenamesLoopbackTcpIntegrationTest` (۱ آزمون) و `CodenamesUiRobolectricTest` (۳ آزمون).

## [0.9.2-phase9.2] — فاز ۹٫۲: حالت‌های محبوب بازی «جاسوس» (جاسوس سیاه، جاسوس کور / هویت مخفی، مستر وایت)

### افزوده‌شده و ارتقایافته
- **۵ حالت انتخاب‌پذیر بازی «جاسوس» (`SpyVariantMode` در `SpyModels.kt`):** افزودن `BLACK_SPY` (کلانتر، جوکر، راهنمای دسته)، `BLIND_SPY` (کارت خنثی و هم‌شکل با کلمه مشابه + خبرچین اختیاری) و `MR_WHITE` (حذف مرحله‌ای چندگانه + نفوذی اختیاری + حدس کلمه فارسی نرمال‌شده) در کنار حفظ کامل `SIMPLE_LOCATION` و `CLASSIC_ROLES`.
- **کاتالوگ ۴۰ جفت کلمه مشابه فارسی (`SpySimilarWordCatalog.kt`):** ۴۰ جفت کلمه نزدیک موضوعی به‌همراه افزودن/حذف تا ۳۰ جفت کلمه سفارشی و پشتیبانی مستقیم از تطبیق نرمال‌شده `PersianWordNormalizer` برای حدس مستر وایت.
- **کدگذار و ماشین وضعیت ارتقایافته (`JBSP` نسخه ۲ در `SpyCommandsAndCodec.kt` و `SpyStateMachine.kt`):** افزودن ۵ فرمان جدید (`SheriffShoot`، `ResolveSheriffShotElimination`، `OpenMrWhiteGuess`، `SubmitMrWhiteWordGuess`، `ResolveMultiEliminationStep`) و ارتقای `SpyPrivateRoleCardCodec` / `SpyRevealPayloadCodec` به نسخه ۲ با حفظ کامل سازگاری عقب‌رو با پیام‌های نسخه ۱.
- **رابط کاربری ضدنشت فارسی RTL (`SpySettingsSheet.kt`, `SpyGameplayAndRevealScreens.kt`, `LiveSessionRuntimeController.kt`):** انتخاب‌گر ۵ حالت و ویرایش جفت کلمه‌های مشابه، هم‌شکلی ۱۰۰٪ کارت شهروند و جاسوس کور در `BLIND_SPY`، دکمه شلیک کلانتر با دیالوگ تأیید، فهرست بازیکنان حذف‌شده، صفحه حدس متنی مستر وایت و نمایش تفکیک نقش‌ها در افشای پایان راند.
- **۱۳ آزمون جدید فاز ۹٫۲ (مجموع ۲۱۵ آزمون موفق در ۴۹ مجموعه در دو اجرای متوالی بدون هشدار کامپایل):**
  - `SpyVariantsStateMachineAndCryptoTest` (۶ آزمون)، `SpyVariantsSqliteRecoveryRobolectricTest` (۱ آزمون بازرسی SQLite و بازیابی کرش حذف مرحله‌ای)، `SpyVariantsLoopbackTcpIntegrationTest` (۲ آزمون سرتاسری ۴ گره‌ای روی TCP واقعی `127.0.0.1` برای `BLACK_SPY` و `MR_WHITE`) و `SpyVariantsUiRobolectricTest` (۴ آزمون Compose Robolectric شامل اثبات هم‌شکلی کارت `BLIND_SPY`).
- **مستندات:** به‌روزرسانی `GAMES.md`، `FEATURES.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۰+)
- بازی‌های بعدی (اونو، ۱۱ برگ، کدنیمز، خفاشی، یوگی) و تغییر معماری هسته Raft/Transport/Security/اسـم فامیل/نقطه و خط.

## [0.9.0-phase9] — فاز ۹: خط‌لوله واقعی وضعیت مخفی HPKE و پلاگین بازی سوم («جاسوس» / Spy)

### افزوده‌شده
- **خط‌لوله قابل استفاده مجدد توزیع وضعیت مخفی با HPKE + تعهد `SHA-256` (`HiddenStateDistribution.kt` در `com.example.game.core`):**
  - تعریف `HiddenDealContext` مقید به `(roomId, gameId, matchId, roundIndex, recipientPlayerId)`، `SealedHiddenDealEnvelope` با کدگذار باینری Big-Endian اختصاصی `JBH1` (`0x4A424831`)، `HiddenStateCommitment` (`SHA-256("JAMBAZI-HIDDEN-COMMIT-V1" || ...)` با نمک `16..64` بایتی) و `HiddenStateDealer`.
  - افزودن تبادل کلید عمومی HPKE امضاشده (`HpkeKeyBindingAuth` با کلید هویت بلندمدت) در پیام‌های `PeerHelloMetadata` و `JoinClusterRequest` (`JBSM`) درون کانال رمزنگاری‌شده `JBS1`، همراه با ذخیره رمزنگاری‌شده جفت‌کلید HPKE در `AndroidKeyStoreIdentityStore` (`HPKE_X25519` با AAD مقید به `alias`).
- **پلاگین کامل بازی سوم — «جاسوس» (`com.example.game.spy.*`):**
  - `SpyLocationCatalog.kt`: ۳۲ مکان فارسی در دسته‌بندی‌های متنوع هر یک همراه با ۶ تا ۸ نقش موضوعی و پشتیبانی از تا ۳۰ مکان سفارشی.
  - `SpyModels.kt` و `SpyCommandsAndCodec.kt`: پیکربندی `SpyConfig` (`۳..۱۲` بازیکن، `۱..۳` جاسوس اکیداً کمتر از نصف بازیکنان، `۱..۱۰` راند، زمان گفتگو `۳/۵/۷/۱۰` دقیقه، حالت کلاسیک با نقش در برابر ساده، شناخت جاسوس‌ها از هم، فرصت حدس نهایی) و کدگذار باینری `SpyBinaryCodec` (`JBSP` = `0x4A425350`, نسخه ۱) به‌علاوه کدگذارهای `SpyPrivateRoleCardCodec`، `SpyRevealPayloadCodec` و `SpyDealerSecretBundleCodec`.
  - `SpyStateMachine.kt`: ماشین وضعیت کاملاً قطعی (`DEALING_PENDING -> ROLE_REVEAL -> DISCUSSION -> VOTING/FINAL_VOTING -> SPY_GUESS -> ROUND_REVEAL -> MATCH_FINISHED`) بدون هیچ بایت متن ساده پیش از `CommitRoundReveal`، راستی‌آزمایی زمان‌ثابت `revealCommitmentHash`، امتیازدهی `{+2, +1, +4}`، رتبه‌بندی مسابقه‌ای (`1, 1, 3`) و لغو ایمن راند هنگام خروج دائمی پخش‌کننده (`CancelRoundDealerUnavailable`).
  - `SpyGamePlugin.kt` و دارایی محلی `res/drawable/img_spy_game_1797365335240.jpg`: ثبت با وضعیت `PRODUCTION_READY` در `DefaultGameRegistry.create()` در کنار «اسم فامیل» و «نقطه و خط».
- **یکپارچه‌سازی نشست زنده و رابط کاربری فارسی RTL (`LiveSessionRuntimeController`, `SessionViewModel`, `com.example.ui.spy.*`):**
  - خودکارسازی تولید/افشای قرعه HPKE و بازیابی بسته پخش‌کننده با محافظ هم‌زمانی `proposedSpyDealActionIds` و ارسال متقابل `helloReceivedFromPeers` در SAS ناهم‌زمان.
  - `SpySettingsSheet.kt` و `SpyGameplayAndRevealScreens.kt`: تنظیمات کامل، سپر ضدنگاه‌کردن روی کارت مخفی نقش، جدول خط‌زدن شخصی مکان‌ها، اتهام میان‌راند و رأی‌گیری نهایی، صفحه حدس ۳۰ ثانیه‌ای جاسوس و افشای پایان راند با نشان تایید رمزنگاری `SHA-256`.
- **۱۲ آزمون جدید فاز ۹ (مجموع ۲۰۲ آزمون موفق در ۴۵ مجموعه در دو اجرای متوالی بدون هشدار کامپایل):**
  - `SpyStateMachineAndCryptoTest` (۵ آزمون)، `SpySqliteConfidentialityAndRecoveryRobolectricTest` (۳ آزمون با بازرسی بایت‌به‌بایت جدول SQLite `raft_log_entries`)، `SpyLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۳ گره‌ای روی TCP واقعی `127.0.0.1`) و `SpyUiRobolectricTest` (۳ آزمون Compose Robolectric).
- **مستندات:** به‌روزرسانی `GAMES.md`، `SECURITY.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۰+)
- بازی‌های بعدی (اونو، ۱۱ برگ، کدنیمز، خفاشی، یوگی) به فاز ۱۰+ موکول شده‌اند و از `HiddenStateDistribution` بهره‌برداری خواهند کرد.

## [0.8.0-phase8] — فاز ۸: تغییر بازی در اتاق فعال و پلاگین بازی دوم («نقطه و خط» / Dots and Boxes)

### افزوده‌شده
- **پلاگین کامل بازی دوم — «نقطه و خط» (`com.example.game.dotsandboxes.*`):**
  - `DotsAndBoxesModels.kt`: پیکربندی `DotsAndBoxesConfig` (`2..6` بازیکن، ۵ پیش‌تنظیم صفحه `4×4` تا `8×8` نقطه، تایمر اختیاری `15/30/45/60` ثانیه)، مدل‌های `BoardEdge`، `BoardBox`، `DotsAndBoxesPhase` و `DotsAndBoxesMatchState`.
  - `DotsAndBoxesCommandsAndCodec.kt`: کدگذار باینری Big-Endian با جادوی اختصاصی `JBDB` (`0x4A424442`، بدون تداخل با کدگذارهای قبلی) برای `StartTurnClock`، `ClaimEdge` و `ExpireTurnTimer`.
  - `DotsAndBoxesStateMachine.kt`: ماشین وضعیت ۱۰۰٪ قطعی خالص Kotlin با ترتیب نوبت Fisher-Yates مبتنی بر `SHA-256(matchSeed)`، نوبت جایزه روی تکمیل ۱ یا ۲ خانه هم‌زمان، تایمر نوبت با واگذاری خودکار قطعی (`Auto-Pass`)، تحویل بدون بن‌بست نوبت در خروج میانه نوبت، پایان زودهنگام و رتبه‌بندی مسابقه‌ای (`1, 1, 3`).
  - `DotsAndBoxesGamePlugin.kt` و دارایی تولیدشده `res/drawable/img_dots_and_boxes_1797363045051.jpg`: ثبت با وضعیت `PRODUCTION_READY` در `DefaultGameRegistry.create()` در کنار «اسم فامیل».
- **تعمیم چندبازی در همان اتاق آفلاین (`LiveSessionRuntimeController`, `JamBaziSessionManager`, `SessionViewModel`, `RoomLobbyScreen`, `LiveSessionScreen`):**
  - افزودن انتخابگر بازی در `RoomLobbyScreen` برای جابه‌جایی میان «اسم فامیل» و «نقطه و خط» درون همان اتاق فعال بدون قطع اتصال، بدون تغییر عضویت Raft و بدون تأیید مجدد SAS (از طریق `UpdateLobbySettings` با بازنشانی Ready-Lock در حالت الف و بررسی سقف بازیکن `2..6`).
  - تعمیم `LiveSessionUiSnapshot` (`activeGameId`, `activeDotsAndBoxesState`)، `completeMatchReturnToLobby(gameId: String? = null)`، پیش‌درخواست پیکربندی پیش‌فرض بازی انتخاب‌شده در `CreateRoomScreen` و رفع برخورد پیشوند ۶ کاراکتری `ActionId` (`take(6)` -> `take(20)`).
- **رابط کاربری فارسی RTL بازی «نقطه و خط» (`com.example.ui.dotsandboxes.*`):**
  - `DotsAndBoxesSettingsSheet.kt`: انتخاب اندازه صفحه (`۴×۴` تا `۸×۸`) و تایمر اختیاری نوبت.
  - `DotsAndBoxesGameplayAndResultsScreens.kt`: تخته تعاملی Canvas واکنش‌گرا با پالت ۶ رنگ متمایز، چسباندن هوشمند لمس + نواحی لمسی دسترس‌پذیر، بنر نوبت و نشان نوبت جایزه، نوار امتیاز ۶ نفره، بنر رأی‌گیری پایان زودهنگام و صفحه نتایج رتبه‌بندی‌شده با دکمه «بازگشت به لابی / انتخاب بازی بعدی».
- **۱۳ آزمون جدید فاز ۸ (مجموع ۱۹۰ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):**
  - `DotsAndBoxesStateMachineAndCodecTest` (۷ آزمون)، `DotsAndBoxesSqliteCrashRecoveryRobolectricTest` (۲ آزمون روی SQLite واقعی)، `MultiGameLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۳ گره‌ای چندبازی روی TCP واقعی `127.0.0.1`) و `DotsAndBoxesAndGameSwitcherUiRobolectricTest` (۳ آزمون Compose Robolectric).
- **مستندات:** به‌روزرسانی `GAMES.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۹+)
- بازی‌های بعدی (اونو، جاسوس، ۱۱ برگ، کدنیمز، خفاشی، یوگی) به فاز ۹+ موکول شده‌اند.

## [0.7.1-phase7b] — فاز ۷B: اتصال تولیدی نشست اندروید، UI لابی/SAS، گیم‌پلی زنده «اسم فامیل» و آمادگی APK مستقل

### افزوده‌شده
- **اتصال تولیدی اندروید و تشخیص IPv4 محلی (`LocalNetworkAddressProvider`, `JamBaziSessionManager`):**
  - `LocalNetworkAddressProvider.kt`: تشخیص اولویت‌دار IPv4 فعال روی هات‌اسپات (`ap*`/`swlan*`/`softap*`/`tether*`/`192.168.43.*`) سپس وای‌فای (`wlan*`) و حذف رابط‌های سیم‌کارت/VPN/حلقوی به همراه راهنمای فارسی آفلاین در نبود شبکه.
  - `JamBaziSessionManager.kt` و اتصال به `DefaultAppContainer`: پیاده‌سازی `SessionGateway` متصل به `RoomRaftStorage` واقعی (`RaftLogDatabase` v2 WAL + `synchronous=FULL`)، `AndroidKeyStoreIdentityStore`، `TransportOrchestrator` (لایه ۱ TCP + NSD/UDP + لایه ۲ Bluetooth RFCOMM)، `DefaultGameRegistry.create()` و مدیریت خودکار شروع/توقف `JamBaziSessionForegroundService` همراه با دکمه «پایان نشست» اعلان.
  - قلاب‌های حداقلی و سازگار با گذشته در `SessionModelsAndWire.kt` و `LiveSessionRuntimeController.kt` برای `SecurityAlertInfo`، `updateLobbySettings`، `kickPlayer`، `transferHumanHost`، `completeMatchReturnToLobby` و حل خودکار مهلت‌های منطقی (رأی ۲۰ ثانیه‌ای پایان زودهنگام، تایمر راند، پنجره جمع‌آوری پس از قفل) توسط رهبر Raft.
- **صفحات کامل Jetpack Compose فارسی RTL (`com.example.ui.session.*` و `com.example.ui.esmfamil.*`):**
  - اتصال واقعی دکمه‌های «ساخت اتاق»، «پیوستن به اتاق» و «ساخت اتاق برای اسم فامیل» در `AppDestination`، `HomeViewModel`، `GameDetailScreen` و `AppRoot` همراه با `SessionViewModel`.
  - `PermissionsAndTransportUi.kt`: انتخابگر حالت انتقال (`خودکار`/`وای‌فای و هات‌اسپات`/`بلوتوث`)، بنر وضعیت شبکه محلی و درخواست مجوز زمان اجرا (`RequestMultiplePermissions`) با بازگشت ایمن بدون GMS.
  - `CreateAndJoinRoomScreens.kt`: ساخت اتاق (حالت الف/ب، ظرفیت ۲..۱۲) و پیوستن (فهرست کشف خودکار NSD/UDP + ورودی دستی `JB1-...` یا `IP:Port`).
  - `SecurityVerificationOverlays.kt`: دیالوگ تأیید ۶ رقمی فارسی SAS (`PendingSasVerificationDialog`) و هشدار امنیتی قرمز `KEY_MISMATCH` (`KeyMismatchSecurityAlertDialog`).
  - `RoomLobbyScreen.kt`: کپی کد پیوستن/IP، فهرست شرکت‌کنندگان با نشان‌های وضعیت، حالت الف (Ready-Lock)، حالت ب (اخراج/انتقال میزبانی)، تنظیمات بازی و دیالوگ تأیید خروج امن.
  - صفحات زنده «اسم فامیل»: `EsmFamilSettingsSheet.kt` (`۱..۱۵` ستون، راند، آستانه استاپ، تایمر)، `EsmFamilWritingScreen.kt` (`WRITING` + `LOCKED_COLLECTING`)، `EsmFamilReviewAndResultsScreens.kt` (`REVIEW_AND_SCORING` با چیپ‌های `{۰، ۵، ۱۰، ۲۰}`، `ROUND_RESULTS` / `MATCH_FINISHED` و بنر رأی‌گیری ۲۰ ثانیه‌ای پایان زودهنگام) و `LiveSessionScreen.kt`.
- **۱۱ آزمون جدید فاز ۷B (مجموع ۱۷۷ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):**
  - `LocalNetworkAndSessionWiringTest` (۳ آزمون)، `OfflineLobbyAndSecurityUiRobolectricTest` (۵ آزمون)، `LiveEsmFamilGameplayUiRobolectricTest` (۳ آزمون) و به‌روزرسانی `HomeShellRobolectricTest`.
- **مستندات:** به‌روزرسانی `FEATURES.md`، `ARCHITECTURE.md`، `NETWORKING.md` (شامل چک‌لیست آزمون ۲ تا ۴ گوشی فیزیکی)، `GAMES.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۸+)
- افزودن بازی‌های جدید (اونو، نقطه و خط، جاسوس، ۱۱ برگ، کدنیمز، خفاشی، یوگی) به فاز ۸+ موکول شده است.

## [0.7.0-phase7a] — فاز ۷A: شبکه محلی کاملاً آفلاین، هماهنگ‌کننده انتقال و کنترلر نشست زنده

### افزوده‌شده
- **لایه انتقال چندبستری ۱۰۰٪ آفلاین (`com.example.transport.*` — بدون اینترنت و بدون وابستگی اجباری GMS):**
  - `TransportModels.kt`: قرارداد `LocalPeerTransport`، مدل‌های `TransportMode`/`TransportKind`/`PeerEndpointAddress`/`DiscoveredRoom`/`TransportEvent`، سیاست بازتلاش نمایی محدود `ReconnectBackoffPolicy` و کد پیوستن فشرده `CompactJoinCode` (`JB1-...` با Base64URL خالص سازگار با API 24+ و قالب مستقیم `IP:Port`).
  - `LengthPrefixedFrameStream.kt`: فریم‌بندی طول‌پیشوندی ضد OOM (`JBFW`, بررسی سقف طول پیش از تخصیص) و بسته سیمی `TransportWirePacket` (`JBTW`: صرفاً Handshake + `EncryptedJbs1Frame` + `KeepAlive` بدون امکان ساختاری ارسال متن‌ساده Raft/بازی).
  - `TcpLocalPeerTransport.kt`: لایه ۱ اصلی روی `ServerSocket`/`Socket` (Wi-Fi LAN / هات‌اسپات موبایل / Loopback) با مهلت اتصال/خواندن، `keepAlive` و پاک‌سازی تمیز سوکت‌ها.
  - `LanDiscoveryAdapters.kt`: کشف دوگانه `AndroidNsdDiscoveryAdapter` (`_jambazi._tcp.`) + `UdpLanDiscoveryBeacon` (`JBD1`) + `CompositeLanDiscoveryBackend` + `LocalOnlyHotspotAdapter`.
  - `BluetoothAndOptionalTransports.kt`: لایه ۲ پشتیبان آفلاین `BluetoothRfcommTransport` (UUID ثابت SDP + همان فریم‌بندی `JBFW` و امنیت `JBS1`)، `WifiDirectCapabilityAdapter` و `OptionalNearbyAvailabilityProbe` (بدون وابستگی GMS).
  - `TransportSelectorAndPermissions.kt`: `TransportPermissionChecker` (API 24..36)، `TransportSelector` (زنجیره پشتیبان خودکار + انتخاب دستی کاربر) و `TransportOrchestrator`.
- **کنترلر تک‌نخی نشست زنده و سرویس پیش‌زمینه (`com.example.session.*`):**
  - `SessionModelsAndWire.kt`: `MonotonicSessionClock`، تصویر واکنش‌گرا `LiveSessionUiSnapshot` و کدگذار پیام‌های درون `JBS1` (`JBSM`).
  - `SessionSecurityManager.kt`: اجرای fail-closed دست‌دادن فاز ۵، SAS فارسی، `PeerAdmissionSecurityGate`، شکست تساوی قطعی `SIMULTANEOUS_OPEN_TIEBREAKER` و اتصال مجدد X25519 برای کلید پین‌شده.
  - `LiveSessionRuntimeController.kt`: کنترلر تک‌نخی (Actor) متصل‌کننده `LocalPeerTransport` -> امنیت فاز ۵ -> `RaftNode` -> `RoomAndGameStateMachine` -> `EsmFamilGamePlugin` + تخلیه خودکار `LocalPrivateDraftController` و خروج باوقار رهبر (§3.10).
  - `JamBaziSessionForegroundService.kt` و `AndroidManifest.xml`: سرویس پیش‌زمینه `connectedDevice` غیرصادرشونده با اعلان فارسی دائمی و مجوزهای استاندارد Google Play (`neverForLocation`، سقف `maxSdkVersion="30"` برای بلوتوث قدیمی، صفر مجوز ممنوعه).
- **۱۲ آزمون جدید فاز ۷A (مجموع ۱۶۶ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):**
  - `TcpLocalTransportTest` (۵ آزمون)، `TransportSelectorAndPermissionsTest` (۳ آزمون)، `LiveSessionLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۳ گره‌ای روی TCP واقعی `127.0.0.1`) و `ForegroundServiceAndManifestRobolectricTest` (۳ آزمون Robolectric).
- **مستندات:** ایجاد `docs/NETWORKING.md` و به‌روزرسانی `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۷B و فاز ۸+)
- صفحات کامل Jetpack Compose برای لابی زنده، تأیید SAS، جریان مجوزها و گیم‌پلی زنده «اسم فامیل» (فاز ۷B) و بازی‌های بعدی (فاز ۸+).

## [0.6.0-phase6] — فاز ۶: معماری ماژولار موتور بازی، کاتالوگ واقعی و نخستین بازی («اسم فامیل»)

### افزوده‌شده
- **معماری توسعه‌پذیر موتور بازی (`com.example.game.core.*`):**
  - `GameSessionEngine.kt`: تعریف `GamePluginDescriptor`، `EngineBackedGamePlugin<S, C>`، `GameSessionStateMachine`، `GameCommandCodec`، قاب مسیریابی باینری قطعی `GameCommandWireCodec` (`JGM1`, Big-Endian) داخل `VersionedPayloadEnvelope` (`jambazi/game-cmd`) و ابزارهای خواندن/نوشتن باینری بدون سریال‌سازی Java/Kotlin.
  - `RoomGameRaftBridge.kt`: پیاده‌سازی `RoomAndGameStateMachine` و `RoomGameCoordinator` با اشتقاق بذر ۳۲ بایتی قطعی از مدخل تعهدشده Raft، همگام‌سازی کامل با Ready-Lock `StartMatch`، تغییر وضعیت شرکت‌کنندگان، رأی‌گیری پایان زودهنگام فاز ۴ و فرمان سازگار با گذشته `CompleteMatch` (کد عملیات `14` در `JBG1`) برای بازگشت تمیز به `LOBBY`.
  - `HiddenStateBoundary.kt`: مرز پیش‌رو `HiddenStateSealerHook` و `HpkeHiddenStateSealerHook` متصل مستقیم به `PrivatePayloadSealer` (HPKE فاز ۵) برای بازی‌های دارای وضعیت مخفی آینده، همراه با `OpenInformationNoOpSealerHook`.
  - `LocalPrivateDraftLifecycle.kt`: کنترلر ۴ مرحله‌ای پیش‌نویس محلی خصوصی (`LOCAL_TYPING -> LOCK_FLUSHING -> COMMITTED_REVEALED -> CLEARED`).
- **نخستین پلاگین بازی واقعی — «اسم فامیل» (`com.example.game.esmfamil.*`):**
  - `PersianWordNormalizer.kt`: الفبای استاندارد ۲۷ حرفی فارسی، نرمال‌سازی قطعی (`ي/ی`، `ك/ک`، `آ/ا`، نیم‌فاصله، اعراب، کشیده) و پیشنهاد امتیاز `{0, 5, 10, 20}`.
  - `EsmFamilModels.kt`، `EsmFamilCommandsAndCodec.kt` (`JBF1`)، `EsmFamilStateMachine.kt` و `EsmFamilGamePlugin.kt`: ۱۱ ستون پیش‌فرض فارسی قابل سفارشی‌سازی، حروف غیرتکراری قطعی، قفل هم‌زمان استاپ با آستانه پویا در قطع اتصال، پنجره مهلت محدود منطقی `LOCKED_COLLECTING`، اعتبارسنجی صریح امتیاز در `{0, 5, 10, 20}`، پشتیبانی کامل از `PLAYER_HOST` و `HOSTLESS_READY_LOCK` (تأیید اکثریت قاطع) و رتبه‌بندی مسابقه‌ای (`1, 1, 3`).
- **فعال‌سازی کاتالوگ واقعی و تصویر محلی کارت بازی:**
  - تولید تصویر محلی کارت بازی `res/drawable/img_esm_famil_1797354172028.jpg` و ثبت `EsmFamilGamePlugin` (`PRODUCTION_READY`) در `DefaultGameRegistry.create()`.
- **۱۷ آزمون جدید فاز ۶ (مجموع ۱۵۴ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):**
  - `PersianWordNormalizerAndScoringTest` (۵ آزمون)، `EsmFamilStateMachineAndCodecTest` (۷ آزمون)، `EsmFamilSqliteCrashRecoveryRobolectricTest` (۲ آزمون روی SQLite واقعی)، `EncryptedRaftEsmFamilIntegrationTest` (۲ آزمون خوشه رمزنگاری‌شده ۴ و ۳ گره‌ای)، به‌علاوه ۱ آزمون جدید کاتالوگ واقعی در `HomeShellRobolectricTest` و به‌روزرسانی هم‌تراز `GameRegistryTest`.
- **مستندات:** ایجاد `docs/GAMES.md` و به‌روزرسانی `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### بررسی امنیتی پشتیبان‌گیری (Phase 5 Spot-Check)
- تأیید شد که `AndroidManifest.xml` (`android:allowBackup="false"`)، `res/xml/backup_rules.xml` و `res/xml/data_extraction_rules.xml` (`cloud-backup` و `device-transfer`) تمام ۵ دامنه شامل `sharedpref` (`jambazi_encrypted_identity_store`) را به‌طور واقعی از پشتیبان ابری و انتقال بین دستگاهی مستثنا کرده‌اند.

### عمداً خارج از این نسخه (فازهای ۷ تا ۸)
- بدون شبکه واقعی آفلاین (Wi-Fi LAN / Hotspot / Wi-Fi Direct / Nearby / Bluetooth)، بدون صفحه کامل لابی/تأیید SAS/گیم‌پلی زنده (فاز ۷) و بدون پیاده‌سازی سایر بازی‌ها (فاز ۸+).

## [0.5.0-phase5] — فاز ۵: امنیت محلی، رمزنگاری E2E و حریم خصوصی (`Google Tink 1.16.0` + `AndroidKeyStore`)

### افزوده‌شده
- **وابستگی رمزنگاری معتبر:** افزودن `com.google.crypto.tink:tink-android:1.16.0` (`tinkAndroid = "1.16.0"`) در `gradle/libs.versions.toml` و `app/build.gradle.kts`.
- **هویت رمزنگاری، TOFU + SAS Pinning و مقایسه زمان‌ثابت (`SecurityModels.kt`, `IdentityCryptoAndStore.kt`):**
  - پشتیبانی دوگانه از `Ed25519` (Tink) و `ECDSA P-256` (`secp256r1` / `SHA256withECDSA`)، اشتقاق قطعی و غیرقابل‌جعل `PeerId` از کلید عمومی (`SHA-256`)، مقایسه زمان‌ثابت `ConstantTime` و مخزن اعتماد `PeerTrustStore` با شکست بسته `KEY_MISMATCH` هنگام جایگزینی کلید ایستا.
- **پروتکل دست‌دادن احراز هویت متقابل و SAS (`HandshakeAndSasProtocol.kt`):**
  - دست‌دادن ۳ پیامی (`ClientHello` / `ServerHello` / `ClientFinish`) با کلید موقت `X25519` (محرمانگی پیش‌رو و صفرسازی فوری اسرار موقت)، امضای رونوشت کانونیکال، اشتقاق کلیدهای جهتی مجزا (`i2r` / `r2i`) و کد ۶ رقمی فارسی SAS از طریق `HKDF-SHA256`، کنترل مهلت ۳۰ ثانیه بر حسب ساعت منطقی و مسدودسازی ترافیک پیش از تأیید صریح SAS.
- **کانال AEAD با قالب باینری `JBS1` و ضدبازپخش (`SecureFrameAndChannel.kt`):**
  - رمزنگاری سرتاسری `AES-256-GCM` (`Tink AesGcmJce`) با قید AAD روی تمام فیلدهای سرایند (`magic`, `version`, `direction`, `roomId`, `sessionId`, `senderPeerId`, `receiverPeerId`, `sequenceNumber`)، پنجره لغزان ۱۲۸ بسته‌ای (`SlidingWindowReplayFilter` با گارد خواندنی پیش از AEAD)، دفع بازتاب (`INVALID_DIRECTION`)، جداسازی اتاق/نشست و گارد سقف پیام/Nonce (`RekeyRequired`).
- **بسته‌بندی محموله‌های خصوصی با HPKE و دروازه پذیرش خوشه (`PrivatePayloadSealer.kt`):**
  - پیاده‌سازی `HPKE (RFC 9180)` با `DHKEM_X25519_HKDF_SHA256_HKDF_SHA256_AES_256_GCM` مقید به `(roomId, purpose, recipientPeerId)` و دروازه `PeerAdmissionSecurityGate` برای مسدودسازی گره‌های `UNVERIFIED`، `SAS_PENDING`، `REJECTED` و `KEY_MISMATCH`.
- **ادغام رمزنگاری با شبیه‌ساز Raft و حاکمیت اتاق (`RaftRpcBinaryCodec.kt`, `SecureFaultyTransportBridge.kt`, `DeterministicRaftCluster.kt`):**
  - کدگذار باینری قطعی `JBR1` برای تمام ۱۰ پیام `RaftMessage` و پل انتقال رمزنگاری‌شده روی `InMemoryFaultyTransport` با قلاب مهاجم فعال روی سیم.
- **آداپتور ذخیره‌سازی امن اندروید (`AndroidKeyStoreIdentityStore.kt`):**
  - پشتیبانی از نگهداری سخت‌افزاری مستقیم `ECDSA_P256` در `AndroidKeyStore` و پیچیدن بذر `ED25519` با کلید اصلی AEAD (`AndroidKeystoreKmsClient`) همراه با AAD مقید به `alias`، بدون ذخیره متن ساده روی دیسک.
- **۱۸ آزمون جدید فاز ۵ (مجموع ۱۳۷ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):**
  - `HandshakeSasAndIdentityTest` (۸ آزمون)، `SecureFrameAndReplayTest` (۵ آزمون)، `SecureRaftAndGovernanceIntegrationTest` (۲ آزمون شامل مسدودی همتایان تأییدنشده/ردشده و آشوب کامل رمزنگاری‌شده با پیوستن/خروج پویا، Ready-Lock، انتقال رهبری، کرش/ری‌استارت، پایان زودهنگام و مهاجم فعال) و `AndroidKeyStoreIdentityStoreRobolectricTest` (۳ آزمون).
- **مستندات:** ایجاد `docs/SECURITY.md` و به‌روزرسانی `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فازهای ۶ تا ۸)
- بدون کاتالوگ بازی‌های واقعی و بازی «اسم فامیل» (فاز ۶)، بدون UI تأیید SAS/لابی و بدون شبکه واقعی Wi-Fi LAN / Hotspot / Wi-Fi Direct / Nearby / Bluetooth (فاز ۷).

## [0.4.1-phase4-audit] — ممیزی فنی فاز ۴ (دروازه پیش از فاز ۵)

### اصلاح‌شده و آزموده‌شده
- **اصلاح گارد عضویت پیش از تغییر دوره در `RaftNode` (§4.2.3 / §3.10):** جابه‌جایی بررسی `!clusterConfig.isVoter(nodeId) || !clusterConfig.isVoter(request.candidateId)` در `handleRequestVoteRequest` و `!clusterConfig.isVoter(nodeId) || !clusterConfig.isVoter(request.leaderId)` در `handleTimeoutNowRequest` به **پیش از** `stepDownToFollower`؛ بدین‌ترتیب گره حذف‌شده یا غیررأی‌دهنده با ارسال `RequestVoteRequest(isLeadershipTransfer = true)` یا `TimeoutNowRequest` با دوره بالاتر دیگر نمی‌تواند `currentTerm` را بالا ببرد یا رهبر سالم خوشه را برکنار کند.
- **۵ آزمون جدید ممیزی (مجموع ۱۱۹ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):**
  - استقلال قطعی تایمرهای ۲۰ ثانیه و ۳۰ ثانیه `RoomGovernanceStateMachine` هنگام بازپخش لاگ واحد در دو آفست ساعت محلی متفاوت (`RoomGovernanceAndRaftIntegrationTest`).
  - بازپخش `isDurableStateMachine = false` همراه با `ActionId` تکراری تعهدشده در دو اندیس متفاوت لاگ + ترکیب `JBC1` و `JBG1` + رأی فعال و کول‌داون در بازگشایی کامل SQLite (`RoomRaftStorageRobolectricTest`).
  - رفت‌وبرگشت کامل پیکربندی متعهدشده `JBC1:` در `RaftSnapshotMetadata.configurationPlaceholder` پس از بستن و بازگشایی SQLite (`RoomRaftStorageRobolectricTest`).
  - اثبات عدم احتساب خود رهبر در اکثریت `C_new` هنگام خودحذفی رهبر (§4.2.2) در خوشه ۳ به ۲ گره‌ای (`RaftDynamicMembershipTest`).
  - آزمون گارد `isLeadershipTransfer = true` و `TimeoutNowRequest` در برابر گره حذف‌شده، غیررأی‌دهنده، دوره قدیمی و لاگ قدیمی §5.4.1 (`RaftLeadershipTransferTest`).

## [0.4.0-phase4] — فاز ۴: عضویت تک‌سروری (§4.1–4.2)، انتقال رهبری (§3.10) و حاکمیت اتاق

### افزوده‌شده
- **عضویت پویا تک‌سروری Raft (§4.1–4.2):** افزودن `RaftLogEntryType.CONFIGURATION`، کدگذار باینری `ClusterConfigCodec` (`JBC1`) داخل `VersionedPayloadEnvelope`، فعال‌سازی فوری هنگام append، بازگشت قطعی هنگام کوتاه‌سازی، پیش‌شرط تعهد `NO_OP` دوره جاری، رد تغییر هم‌زمان دوم (`ConcurrentChangeInProgress`)، همگام‌سازی غیررأی‌دهنده پیش از ارتقا (`AddNonVoter` -> `isLearnerCaughtUp` -> `PromoteToVoter`)، خروج ایمن رهبر (§4.2.2)، مهار رأی‌خواهی مزاحم گره حذف‌شده (§4.2.3) و اعمال سقف ۱۲ گره.
- **انتقال رهبری (§3.10):** افزودن `TimeoutNowRequest/Response`، `transferLeadership(targetId)` با توقف موقت پیشنهادها، همگام‌سازی سریع هدف، دور زدن کنترل‌شده `PreVote` و انصراف تمیز در تایم‌اوت.
- **لایه حاکمیت اتاق خالص و قطعی (`com.example.governance`):** `RoomGovernanceModels`، `RoomGovernanceCommand` + کدگذار باینری `RoomGovernanceCodec` (`JBG1`)، `RoomGovernanceStateMachine` و `RoomGovernanceCoordinator` با جداسازی رهبر فنی Raft از میزبان انسانی، حالت الف (Ready-Lock)، حالت ب (ارتقای قطعی میزبان با `min(joinOrder)` / `min(playerId)`)، اتصال مجدد، خروج باوقار رهبر و رأی‌گیری اکثریت قاطع پایان زودهنگام (مهلت ۲۰ ثانیه، انتظار ۳۰ ثانیه و بازمحاسبه پویا در قطع بازیکن).
- **گسترش شبیه‌ساز و راستی‌آزمای ایمنی:** پشتیبانی از `addNode` و تزریق ماشین وضعیت در `DeterministicRaftCluster` و ارتقای `RaftSafetyInvariantChecker` به ۱۰ ناوردای ایمنی (شامل اکثریت پویا و ایمنی انتقال تک‌سروری §4.1).
- **۲۴ آزمون جدید فاز ۴ (مجموع ۱۱۴ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):** `RaftDynamicMembershipTest` (۱۰ آزمون)، `RaftLeadershipTransferTest` (۴ آزمون)، `RoomGovernanceAndRaftIntegrationTest` (۸ آزمون شامل آشوب ۳ بذری) و ۲ آزمون جدید کرش SQLite واقعی در `RoomRaftStorageRobolectricTest`.
- **مستندات:** افزودن `docs/GOVERNANCE.md` و به‌روزرسانی `RAFT.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فازهای ۵ تا ۸)
- بدون شبکه واقعی (LAN/Hotspot/Wi-Fi Direct/Nearby/Bluetooth)، بدون رمزنگاری Tink/SAS، بدون نصب جریانی `InstallSnapshot`، بدون UI تولیدی لابی/اتاق و بدون بازی‌های واقعی.

## [0.3.1-phase3-hardening] — ممیزی و سخت‌سازی فنی فاز ۳ (دروازه پیش از فاز ۴)

### افزوده‌شده و سخت‌سازی‌شده
- **یکتایی‌سازی پایدار در پنجره کرش بین Commit و Apply:** افزودن جدول `raft_applied_actions` (`RaftAppliedActionEntity`)، ارتقای `RaftLogDatabase` به نسخه ۲ همراه با مهاجرت صریح و غیرمخرب `MIGRATION_1_2` (`1.json -> 2.json`)، اجرای اتمیک `delegate.apply` + ثبت `ActionId` در `IdempotentActionExecutor` از طریق `RaftStorage.runAtomically`، و تراکنش‌های صریح `database.runInTransaction` در `RoomRaftStorage`.
- **`CheckQuorum` (§6.2):** پایش پیوسته تازگی تماس اکثریت در `RaftNode.tick()` و عقب‌نشینی خودکار رهبر منزوی در بازه `minElectionTimeoutMs` برای جلوگیری از اقتدار کهنه رهبر.
- **`PreVote` (§9.6):** افزودن نقش `PRE_CANDIDATE` و پیام‌های `PreVoteRequest`/`PreVoteResponse` با گارد تماس فعال رهبر تا گره جداشده هنگام بازگشت دوره رهبر سالم را مختل نکند.
- **سخت‌سازی `PayloadEnvelopeCodec`:** افزودن `PayloadEnvelopeCodecException`، محدوده نسخه پشتیبانی‌شده (`1..2`)، رد صریح نسخه‌های ناشناخته/بایت اضافی/ناقص و متد ایمن `decodeResult`.
- **۷ آزمون جدید سخت‌سازی (مجموع ۹۰ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):** `RaftCheckQuorumAndPreVoteTest` (۴ آزمون) و ۳ آزمون جدید در `RoomRaftStorageRobolectricTest` (مهاجرت `1->2` و هر دو پنجره کرش بین `durableCommitIndex` و `lastApplied` روی SQLite واقعی).

## [0.3.0-phase3] — فاز ۳: موتور خالص اجماع Raft و شبیه‌ساز قطعی خطا

### افزوده‌شده
- **هسته خالص و مستقل از اندروید Raft (`com.example.raft.*`):** مدل‌ها (`RaftNodeId`، `ActionId`، `RaftRole`، `RaftClusterConfig` با تفکیک `voters`/`nonVoters`، `MembershipChangeBoundary`، `VersionedPayloadEnvelope` + کدگذار باینری صریح `PayloadEnvelopeCodec`، `RaftLogEntry`، `RaftHardState`، `RaftSnapshotMetadata`، `RaftMessage`) و ماشین وضعیت کامل `RaftNode` (انتخابات §5.2، قید به‌روز بودن لاگ §5.4.1، قانون تعهد دوره جاری §5.4.2 و `NO_OP` ابتدای رهبری، جایگزینی اتمیک پسوند متعارض، ترتیب اجباری دوام و یکتایی‌سازی فرمان‌ها با `IdempotentActionExecutor`).
- **ذخیره‌سازی دوگانه (`RaftStorage`):** پیاده‌سازی خالص `InMemoryRaftStorage` (با ممیزی رخدادهای پایدارسازی و قلاب تزریق کرش) و آداپتور Room اختصاصی `RaftLogDatabase` (`jambazi_raft_log.db`, `version = 1`, `exportSchema = true`, طرح صادرشده در `app/schemas/com.example.data.local.raft.RaftLogDatabase/1.json`) + `RoomRaftStorage` با دوام `WAL` و `PRAGMA synchronous = FULL` بدون دستکاری `JamBaziDatabase` فاز ۲.
- **شبیه‌ساز قطعی خطا و راستی‌آزمای ۹ ناوردای ایمنی (`com.example.raft.testing`):** `InMemoryFaultyTransport`، `DeterministicRaftCluster` و `RaftSafetyInvariantChecker` برای آزمون قطعی بدون نخ/خواب واقعی.
- **۳۷ آزمون جدید فاز ۳ (مجموع ۸۳ آزمون موفق):** پوشش تمام ۳۰ سناریوی انتخابات، تکرار، §5.4.2، پارتیشن، کرش پس از پایدارسازی و خطاهای حمل‌ونقل، مرزهای کدگذار/اسنپ‌شات/غیررأی‌دهنده، دوام و بازیابی Room WAL، خوشه ۱۲ گره‌ای و آزمون‌های آشوب بذرپذیر (`1001`, `2002`, `3003`, `4004`, `5005`, `6006`, `1212`).
- **مستندات:** افزودن `docs/RAFT.md` و به‌روزرسانی `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### اصلاح‌شده
- رفع تایم‌اوت گاه‌به‌گاه ناشی از مسدود شدن `MainLooper` در `ThemePersistenceIntegrationTest` روی Robolectric بدون تغییر کد تولیدی یا تضعیف ادعاها.

### عمداً خارج از این نسخه (فازهای ۴ تا ۸)
- بدون شبکه واقعی (Wi-Fi LAN/Hotspot/Bluetooth/Nearby/Wi-Fi Direct)، بدون رمزنگاری Tink/SAS، بدون عضویت پویا (§4.1)، PreVote، CheckQuorum، انتقال رهبری، بدون Ready-Lock/ارتقای میزبان/پایان زودهنگام، بدون تغییر UI و بدون بازی واقعی.

## [0.2.0-phase2] — فاز ۲: زیرساخت ذخیره‌سازی آفلاین (Room، SQLite WAL و DataStore)

### افزوده‌شده
- **پایگاه‌داده Room (`2.7.0`) با KSP و صدور طرح:** ایجاد `JamBaziDatabase` (`version = 1`, `exportSchema = true`) و صدور فایل طرح `app/schemas/com.example.data.local.database.JamBaziDatabase/1.json`.
- **جداول پایه و روابط:** `local_player_profile` (`LocalPlayerProfileEntity`)، `saved_game_config_presets` (`SavedGameConfigPresetEntity` با ایندکس یکتا) و `saved_game_config_entries` (`SavedGameConfigEntryEntity` با کلید خارجی `ON DELETE CASCADE`) همراه با `LocalPlayerProfileDao` و `SavedGameConfigPresetDao` و تراکنش اتمیک `savePresetWithEntries`.
- **دوام SQLite WAL + `PRAGMA synchronous = FULL`:** پیاده‌سازی `DurableWalSQLiteOpenHelperFactory` و `DatabaseDurabilityStatus` برای اعمال مداوم `WAL`، `synchronous = FULL` و `foreign_keys = ON` و تأیید اجرایی از طریق `readDurabilityStatus()`.
- **مهاجرت صریح و غیرمخرب:** ایجاد `JamBaziDatabaseMigrations` بدون هیچ `fallbackToDestructiveMigration()` و آزمون کامل طرح و مسیر واقع‌گرایانه `1 -> 2` با `MigrationTestHelper`.
- **DataStore Preferences (`1.1.7`):** افزودن `AppPreferencesKeys`، `jamBaziPreferencesDataStore` (singleton)، `DataStoreAppPreferencesRepository` و ادغام پایدار حالت پوسته در `HomeViewModel` و `AppRoot`.
- **تزریق وابستگی و مخازن:** افزودن `AppContainer`، `DefaultAppContainer`، `JamBaziApplication` و مدل‌ها/مخازن مجزای لایه `domain` و `data`.
- **مستندات و آزمون‌ها:** افزودن `docs/PERSISTENCE.md`، به‌روزرسانی مستندات زنده و افزودن ۱۳ آزمون جدید برای Room، دوام، مهاجرت، DataStore و یکپارچگی پوسته (مجموع ۴۶ آزمون موفق).

### عمداً خارج از این نسخه (فازهای ۳ تا ۸)
- بدون Raft، بدون شبکه محلی/بلوتوث/Nearby/Wi-Fi Direct، بدون رمزنگاری Tink/SAS، بدون همگام‌سازی اتاق و بدون بازی واقعی.

## [0.1.1-phase1-stabilization] — تثبیت و اصلاحات کیفی فاز ۱

### اصلاح‌شده و بهبودیافته
- **Gradle Wrapper کامل (ویندوز و یونیکس):** بازیابی فایل رسمی `gradlew.bat` و هم‌ترازسازی کامل مجموعه Wrapper برای Gradle `9.3.1` (`gradlew` اجرایی، `gradlew.bat`، `gradle/wrapper/gradle-wrapper.jar`، `gradle/wrapper/gradle-wrapper.properties`).
- **اعتبارسنجی کامل تعداد بازیکنان در `PluginVerifier`:** بررسی `validateConfig(defaultConfig, playerCount)` برای **تمام** تعداد بازیکنان پشتیبانی‌شده از `minPlayers` تا `maxPlayers` به همراه گزارش دقیق `affectedPlayerCount` در خطا.
- **اعتبارسنجی ایمن منبع تصویر و جایگزین بدون کرش:** افزودن `DrawableResourceValidator` (مستقل از UI)، پیاده‌سازی اندرویدی `AndroidDrawableResourceValidator`، کد خطای `INVALID_CARD_IMAGE_RESOURCE` در `PluginVerifier` و کامپوننت `SafeGameArtworkImage` در `HomeScreen` و `GameDetailScreen`.
- **اصلاح صادقانه وزن فونت `Vazirmatn`:** حذف ثبت‌های تکراری غیرواقعی در `Type.kt` پس از بررسی هدر OpenType (`OS/2 usWeightClass = 400`، بدون `fvar`) و ثبت صرفاً `FontWeight.Normal`.
- **سیاست ایمن پشتیبان‌گیری اندروید (`STRICT_PRIVACY`):** تنظیم `android:allowBackup="false"` در `AndroidManifest.xml` و پیکربندی صریح `<exclude>` برای تمام دامنه‌ها در `backup_rules.xml` (API 24..30) و `data_extraction_rules.xml` (`cloud-backup` و `device-transfer` برای API 31+).
- **آزمون‌های رگرسیون و نقطه ذخیره Git:** افزودن آزمون‌های واحد و Robolectric برای تمام اصلاحات، تکمیل `.gitignore` و ایجاد نقطه ذخیره Git برای فاز ۱ تثبیت‌شده.

## [0.1.0-phase1] — فاز ۱: زیرساخت پایه و قرارداد ماژولار پلاگین

### افزوده‌شده
- هویت رسمی برنامه با نام «جمع‌بازی»، شناسه یکتا (`com.aistudio.jambazi.kqvmpx`) و آیکون تطبیقی اختصاصی با پس‌زمینه لاجوردی ایرانی (`#1B2A4A`).
- فونت محلی فارسی `Vazirmatn` (`res/font/vazirmatn.ttf`) و تصویر بنر محلی WebP (`res/drawable/img_hub_hero.webp`).
- پوسته Material 3 روشن و تیره با قفل دائمی چیدمان راست‌به‌چپ (`LayoutDirection.Rtl`) و ابزار تبدیل ارقام فارسی (`PersianDigits`).
- صفحه اصلی فارسی، صفحه تنظیمات بدون انتخابگر زبان، دیالوگ شفاف‌ساز محدوده فاز ۱ و صفحه خودتوصیف جزئیات بازی (`GameDetailScreen`).
- قرارداد کامل ماژولار پلاگین (`core/gameapi`): `GameConstants`، `GameCategory`، `GameMetadata`، `GamePlugin`، `PluginVerifier` و `GameRegistry`.
- یک پلاگین صرفاً آزمایشی (`TestOnlySampleGamePlugin`) در `src/test` همراه با آزمون‌های واحد و Robolectric.
- مستندات زنده پروژه در پوشه `/docs/` شامل `ARCHITECTURE.md`، `FEATURES.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فازهای ۲ تا ۸)
- بدون Room/DataStore، بدون Raft، بدون شبکه محلی/بلوتوث/Nearby، بدون رمزنگاری Tink و بدون پیاده‌سازی بازی واقعی.
