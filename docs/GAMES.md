# معماری پلاگین‌های بازی و مشخصات «اسم فامیل» (GAMES)

این سند قرارداد رسمی و توسعه‌پذیر موتور بازی «جمع‌بازی» (`com.example.game.core`) و پیاده‌سازی کامل نخستین بازی واقعی («اسم فامیل» / Name-Family-City در `com.example.game.esmfamil`) را در فاز ۶ مستند می‌کند.

---

## ۱. معماری ماژولار پلاگین بازی (`com.example.game.core`)

برای افزودن بازی‌های آینده (اونو، نقطه و خط، جاسوس، ۱۱ برگ، اسم رمز، خفاشی، یوگی) **بدون هیچ تغییری در Raft، حاکمیت اتاق یا لایه انتقال/امنیت**، ساختار زیر ایجاد شده است:

1. **`EngineBackedGamePlugin<S, C> : GamePlugin` (`GameSessionEngine.kt`):**
   - گسترش مستقیم قرارداد فاز ۱ (`com.example.core.gameapi.GamePlugin`) با حفظ سازگاری کامل با `PluginVerifier` و `GameRegistry`.
   - ارائه `GamePluginDescriptor` (شناسه پایدار، عناوین فارسی/انگلیسی، بازه بازیکن `2..12`، دسته‌بندی، پرچم‌های قابلیت `supportsHiddenState` / `requiresPrivateSealing` / `supportsLocalPrivateDrafts` و نسخه‌های طرحواره `config`/`state`/`command`).
   - کارخانه ساخت ماشین وضعیت کاملاً خالص و قطعی: `createSessionStateMachine(rawConfig, participants, matchSeed)`.
2. **قالب سیمی و ذخیره‌سازی باینری مستقل از پلاگین (`JGM1` داخل `JBE1`):**
   - تمام فرمان‌های بازی در `VersionedPayloadEnvelope(schemaVersion = 1, contentType = "jambazi/game-cmd", payload = ...)` بسته‌بندی می‌شوند.
   - قاب مسیریابی `GameCommandWireCodec` (`JGM1`, Big-Endian):
     `[4B MAGIC='JGM1'][4B wireVersion=1][4B gameIdLen][gameId UTF-8][4B payloadLen][gameSpecificPayload]`
   - بدون هیچ سریال‌سازی اشیای Java/Kotlin؛ با رد صریح بایت ناقص، بایت اضافی، نسخه ناشناخته و ناهماهنگی `gameId`.
3. **پل یکپارچه Raft + حاکمیت + بازی (`RoomAndGameStateMachine` و `RoomGameCoordinator` در `RoomGameRaftBridge.kt`):**
   - پیاده‌سازی `RaftStateMachine` با `isDurableStateMachine = false` (بازپخش ۱۰۰٪ قطعی پس از کرش از روی لاگ SQLite `RoomRaftStorage` همراه با یکتایی‌سازی `ActionId`).
   - اشتقاق بذر ۳۲ بایتی کاملاً قطعی هر مسابقه (`SHA-256("JAMBAZI-MATCH-SEED-V1" || roomId || gameId || logIndex || logTerm || completedMatchCount || settingsVersion)`) — **هرگز** از ساعت محلی (`System.currentTimeMillis()`) یا تصادفی‌ساز غیرقطعی استفاده نمی‌شود.
   - هم‌ترازی کامل با چرخه حیات `RoomGovernanceStateMachine`:
     - شروع جلسه بازی صرفاً پس از تعهد `StartMatch` (`LOBBY -> IN_MATCH`) و قفل آمادگی (Ready-Lock).
     - اطلاع‌رسانی قطعی رویدادهای `LeaveRoom`، `MarkPlayerDisconnected`، `ReconnectPlayer` و `KickPlayer` به ماشین وضعیت بازی فعال.
     - پشتیبانی کامل از رأی‌گیری پایان زودهنگام فاز ۴ (`PASSED_EARLY_TERMINATION`) با فراخوانی `onEarlyTermination`، حفظ امتیازها و تاریخچه دورهای تکمیل‌شده، و بازگشت اتاق به `LOBBY`.
     - فرمان حاکمیتی جدید و سازگار با گذشته `CompleteMatch(gameId)` (کد عملیات `14` در `JBG1`) که صرفاً پس از رسیدن بازی به `isMatchFinished == true` اجازه بازگشت تمیز از `IN_MATCH` به `LOBBY` و افزایش `completedMatchCount` را بدون آسیب به صندلی/میزبان می‌دهد.
4. **مرز پیش‌رو وضعیت مخفی مبتنی بر HPKE (`HiddenStateBoundary.kt`):**
   - رابط `HiddenStateSealerHook` با دو پیاده‌سازی:
     - `HpkeHiddenStateSealerHook`: متصل مستقیم به `PrivatePayloadSealer` فاز ۵ (`Tink 1.16.0` — `DHKEM_X25519_HKDF_SHA256_HKDF_SHA256_AES_256_GCM`) با قید کانتکست کانونیکال `(roomId, "game:$gameId:$purpose", recipientPeerId)` برای بازی‌های آینده دارای وضعیت مخفی (جاسوس، اونو، اسم رمز، ۱۱ برگ).
     - `OpenInformationNoOpSealerHook`: fail-closed برای بازی‌های اطلاعات باز مانند «اسم فامیل».
5. **چرخه ۴ مرحله‌ای پیش‌نویس محلی خصوصی (`LocalPrivateDraftController` در `LocalPrivateDraftLifecycle.kt`):**
   - مراحل ۴گانه: `LOCAL_TYPING` -> `LOCK_FLUSHING` -> `COMMITTED_REVEALED` -> `CLEARED`.
   - نوشتن کاملاً محلی روی دستگاه بدون ارسال پیش از استاپ/قفل؛ قفل فوری در لحظه ارسال تصویر پاسخ و مسدودسازی هر ویرایش بعدی؛ پاک‌سازی کامل در پایان دور یا پایان/توقف زودهنگام مسابقه.

---

## ۲. بازی واقعی اول: «اسم فامیل» (`esm_famil` — Name-Family-City)

### ۲.۱ کاتالوگ و پیکربندی (`EsmFamilGamePlugin` و `EsmFamilConfig`)
- ثبت‌شده در `DefaultGameRegistry.create()` با وضعیت `PRODUCTION_READY`، تصویر محلی اختصاصی (`R.drawable.img_esm_famil_1797354172028`) و عبور کامل از `PluginVerifier` برای تمام تعداد بازیکنان `۲..۱۲` (شامل بررسی `AndroidDrawableResourceValidator`).
- **ستون‌ها (دسته‌بندی‌ها):** ۱۱ ستون پیش‌فرض فارسی (`اسم، فامیل، شهر، کشور، میوه، غذا، رنگ، حیوان، اشیاء، شغل، ماشین`) با پشتیبانی کامل از افزودن، ویرایش، جابه‌جایی و حذف (`1..15` ستون غیرخالی و غیرتکراری پس از نرمال‌سازی).
- **تنظیمات اعتبارسنجی‌شده پیش از شروع:**
  - `total_rounds`: بین `1` تا `20` (محدود به ظرفیت الفبای ۲۷ حرفی در حالت غیرتکراری).
  - `stop_threshold`: بین `1` تا `playerCount`؛ هنگام بازی، حد نصاب مؤثر به‌صورت پویا برابر `min(stopThreshold, activePlayers.size)` (با حداقل `1`) محاسبه می‌شود تا قطع اتصال بازیکن هرگز باعث بن‌بست نشود.
  - `round_time_limit_sec`: اختیاری (`0` = بدون تایمر و صرفاً با استاپ، یا `30..600` ثانیه) بر پایه مهرهای زمانی منطقی تعهدشده در لاگ Raft.
  - `lock_flush_grace_ms`: پنجره مهلت محدود منطقی (پیش‌فرض `5000ms`، بازه `1000..30000ms`) برای دریافت پاسخ بازیکنان غیرمتوقف‌کننده پس از قفل دور.
  - `non_repeating_letters`: پیش‌فرض `true`.

### ۲.۲ الفبای استاندارد فارسی و نرمال‌سازی قطعی (`PersianWordNormalizer`)
- **الفبای منتخب ۲۷ حرفی:** `ا، ب، پ، ت، ج، چ، ح، خ، د، ر، ز، س، ش، ص، ط، ع، غ، ف، ق، ک، گ، ل، م، ن، و، ه، ی`.
- **حروف نادر مستثناشده از قرعه‌کشی استاندارد:** `ث، ذ، ژ، ض، ظ` (به‌دلیل کمبود واژه‌های رایج در ستون‌های استاندارد).
- **انتخاب حرف قطعی:** با `SHA-256("JAMBAZI-ESMFAMIL-LETTER-V1" || matchSeed || roundIndex)` از میان حروف مصرف‌نشده انتخاب می‌شود؛ همه گره‌ها دقیقاً همان حرف را بدون تکرار می‌بینند.
- **قواعد نرمال‌سازی قطعی:**
  - یکسان‌سازی `ي`/`ى`/`ئ` -> `ی`، `ك` -> `ک`، `آ`/`أ`/`إ`/`ٱ` -> `ا`، `ة`/`ۀ` -> `ه`، `ؤ` -> `و`.
  - حذف اعراب/حرکات/تشدید (`\u064B..\u065F`، `\u0670`، `\u06D6..\u06ED`)، کشیده (`ـ`) و کاراکترهای کنترلی نامرئی.
  - تبدیل نیم‌فاصله (`\u200C`) به فاصله واحد، برش ابتدا/انتها، فشرده‌سازی فاصله‌های متوالی و کوچک‌سازی لاتین با `Locale.ROOT`.

### ۲.۳ چرخه فازهای دور، استاپ هم‌زمان و کدگذار `JBF1`
- فازها: `CONFIGURING` -> `READY_TO_START` -> `WRITING` -> `LOCKED_COLLECTING` -> `REVIEW_AND_SCORING` -> `ROUND_RESULTS` -> دور بعدی (`WRITING`) یا `MATCH_FINISHED`.
- **۸ فرمان باینری در `EsmFamilBinaryCodec` (`JBF1`, Big-Endian, `schemaVersion = 1`):**
  1. `StartRound(roundIndex, nowLogicalMs)`
  2. `PressStop(playerId, roundIndex, answersSnapshot, nowLogicalMs)`
  3. `SubmitLockFlushAnswers(playerId, roundIndex, answersSnapshot, nowLogicalMs)`
  4. `ExpireRoundTimer(roundIndex, nowLogicalMs)`
  5. `ExpireLockFlushGrace(roundIndex, nowLogicalMs)`
  6. `SetWordScore(actorPlayerId, roundIndex, targetPlayerId, category, score)`
  7. `ApproveRoundScores(playerId, roundIndex)`
  8. `AdvanceAfterRoundResults(actorPlayerId, roundIndex, nowLogicalMs)`
- **قفل هم‌زمان و ضدتقلب:**
  - فشار تکراری استاپ توسط همان بازیکن با همان `ActionId` هم‌توان است و با `ActionId` جدید با `DUPLICATE_STOP_VOTE` رد می‌شود.
  - به محض رسیدن `activeStopVotes.size >= effectiveStopThreshold` (یا انقضای تایمر اختیاری)، دور هم‌زمان قفل می‌شود (`LOCKED_COLLECTING` یا مستقیماً `REVIEW_AND_SCORING` اگر همه بازیکنان فعال پاسخ خود را ارسال کرده باشند).
  - هرگونه ویرایش پس از قفل یا ارسال مجدد از سوی بازیکن ثبت‌شده (`PLAYER_ALREADY_FLUSHED`) رد می‌شود.
  - اگر بازیکنی در `LOCKED_COLLECTING` پاسخ ندهد یا قطع شود، هم رویداد قطع اتصال و هم انقضای `ExpireLockFlushGrace` دور را بدون بن‌بست وارد `REVIEW_AND_SCORING` می‌کنند.

### ۲.۴ امتیازدهی رسمی `{0, 5, 10, 20}` و رتبه‌بندی
- **پیشنهاد خودکار پایه:**
  - `0`: خالی یا مغایر با حرف آغازین دور.
  - `5`: پاسخ معتبر تکراری (مشترک بین ۲ بازیکن یا بیشتر پس از نرمال‌سازی).
  - `10`: پاسخ معتبر یکتا هنگامی که حداقل یک بازیکن دیگر نیز پاسخ معتبر در همان ستون نوشته است.
  - `20`: پاسخ معتبر یکتا هنگامی که هیچ بازیکن دیگری پاسخ معتبر در آن ستون ننوشته است.
- **محدودیت صریح مجموعه امتیازها:** `SetWordScore` هر مقداری خارج از `{0, 5, 10, 20}` (مانند `7`, `15`, `-5`) را با `INVALID_SCORE_VALUE` رد می‌کند.
- **ادغام با دو حالت حاکمیت اتاق:**
  - **`PLAYER_HOST`:** تنها میزبان انسانی (`humanHostPlayerId`) مجاز به اصلاح امتیازها، نهایی‌سازی دور و رفتن به دور بعدی است.
  - **`HOSTLESS_READY_LOCK`:** هر بازیکن فعال می‌تواند امتیاز واژه‌ای را اصلاح کند، اما هر اصلاح فوراً مجموعه تأییدها (`scoreApprovals`) را به `{actor}` بازنشانی می‌کند تا اجماع اکثریت قاطع (`>= floor(active/2) + 1`) دوباره تأیید شود و هیچ بازیکنی نتواند یک‌جانبه تقلب کند.
- **رتبه‌بندی مسابقه‌ای (`Competition Ranking`):** امتیازهای مساوی رتبه یکسان می‌گیرند و رتبه بعدی پرش دارد (`1, 1, 3`).

### ۲.۵ رابط کاربری زنده فارسی RTL (پیاده‌سازی‌شده در فاز ۷B)
- تمام جریان زنده بازی «اسم فامیل» در `com.example.ui.esmfamil.*` و متصل به `LiveSessionScreen` پیاده‌سازی شده است:
  - `EsmFamilSettingsSheet`: ویرایش ستون‌ها (`۱..۱۵` شامل افزودن، حذف و جابه‌جایی بالا/پایین)، تعداد راند (`۱..۲۰`)، آستانه استاپ (`۱..playerCount`) و تایمر اختیاری راند.
  - `EsmFamilWritingScreen`: نمایش برجسته حرف هدف فارسی، پیشرفت استاپ (`استپ: X از Y نفر`)، تایمر اختیاری، فیلدهای خصوصی محلی برای تمام ستون‌ها، دکمه «استپ!» و بنر قفل هم‌زمان (`LOCKED_COLLECTING`) با غیرفعال‌سازی فوری فیلدها.
  - `EsmFamilReviewAndScoringScreen`: مرور ستون‌به‌ستون پاسخ‌ها، نمایش امتیاز پیشنهادی پایه، چیپ‌های لمسی `{۰، ۵، ۱۰، ۲۰}`، و دکمه تأیید امتیازها (توسط میزبان در حالت ب یا اکثریت قاطع در حالت الف).
  - `EsmFamilScoreboardScreen` و `EarlyTerminationVoteBanner`: جدول رتبه‌بندی مسابقه‌ای (`1, 1, 3`)، اعلام برنده نهایی در `MATCH_FINISHED`، دکمه «راند بعدی» / «بازگشت به لابی» و بنر رأی‌گیری پایان زودهنگام (۲۰ ثانیه شمارش معکوس و ۳۰ ثانیه انتظار).

---

## ۳. بازی واقعی دوم: «نقطه و خط» (`dots_and_boxes` — Dots and Boxes — فاز ۸)

### ۳.۱ کاتالوگ، ظرفیت بازیکن و پیکربندی (`DotsAndBoxesGamePlugin` و `DotsAndBoxesConfig`)
- ثبت‌شده در `DefaultGameRegistry.create()` با وضعیت `PRODUCTION_READY`، دسته‌بندی `GameCategory.STRATEGY`، تصویر محلی اختصاصی (`R.drawable.dots_and_boxes_card_1797366222876`) و عبور کامل از `PluginVerifier` برای تمام تعداد بازیکنان `۲..۶` (شامل بررسی `AndroidDrawableResourceValidator`).
- **تغییر بازی در همان اتاق آفلاین:** در `RoomLobbyScreen` کاربران می‌توانند بدون قطع اتصال، بدون عضویت مجدد Raft و بدون تأیید مجدد SAS میان «اسم فامیل» و «نقطه و خط» جابه‌جا شوند (از طریق `RoomGovernanceCommand.UpdateLobbySettings` با بازنشانی خودکار Ready-Lock در حالت الف). اگر اتاق بیش از ۶ بازیکن فعال داشته باشد، هشدار روشن فارسی در لابی نمایش داده شده و شروع «نقطه و خط» مسدود می‌شود.
- **پیش‌تنظیم‌های اندازه صفحه (`grid_size`):**
  - `۴×۴` نقطه (`۹` خانه، `۲۴` خط) — کوچک
  - `۵×۵` نقطه (`۱۶` خانه، `۴۰` خط) — استاندارد (پیش‌فرض)
  - `۶×۶` نقطه (`۲۵` خانه، `۶۰` خط) — متوسط
  - `۷×۷` نقطه (`۳۶` خانه، `۸۴` خط) — بزرگ
  - `۸×۸` نقطه (`۴۹` خانه، `۱۱۲` خط) — خیلی بزرگ
- **تایمر اختیاری هر نوبت (`turn_time_limit_sec`):** غیرفعال (`0`) یا یکی از گزینه‌های `15 / 30 / 45 / 60` ثانیه، مبتنی بر ساعت منطقی تعهدشده در Raft. رفتار قطعی در انقضای زمان: **واگذاری خودکار نوبت (Auto-Pass)** به بازیکن فعال بعدی در `turnOrder` بدون کشیدن خط تصادفی.

### ۳.۲ ماشین وضعیت قطعی و کدگذار باینری `JBDB` (`DotsAndBoxesStateMachine` و `DotsAndBoxesBinaryCodec`)
- **ترتیب نوبت قطعی:** مشتق از `matchSeed` تعهدشده Raft با Fisher-Yates مبتنی بر `SHA-256("JAMBAZI-DOTSANDBOXES-TURNORDER-V1" || matchSeed || step)`.
- **۳ فرمان باینری Big-Endian در `DotsAndBoxesBinaryCodec` (`JBDB` = `0x4A424442`, `schemaVersion = 1` درون `JGM1`):**
  1. `StartTurnClock(nowLogicalMs)` (کد عملیات `1`)
  2. `ClaimEdge(playerId, edge, nowLogicalMs)` (کد عملیات `2`)
  3. `ExpireTurnTimer(expectedTurnSeq, nowLogicalMs)` (کد عملیات `3`)
- **قواعد رسمی:**
  - اعتبارسنجی دقیق نوبت فعلی، محدوده مختصات و تکراری نبودن ضلع.
  - تکمیل ۱ یا ۲ خانه هم‌جوار با یک ضلع: افزودن `+1` یا `+2` امتیاز به مالک و اعطای **نوبت جایزه (Bonus Turn)** بدون تغییر نوبت.
  - تکمیل ۰ خانه: انتقال نوبت به بازیکن فعال بعدی در `turnOrder`.
  - خروج/اخراج بازیکن در میانه نوبت: تحویل فوری و بدون بن‌بست نوبت به بازیکن فعال بعدی؛ در صورت باقی ماندن کمتر از ۲ بازیکن فعال، پایان تمیز مسابقه (`INSUFFICIENT_ACTIVE_PLAYERS`).
  - پشتیبانی کامل از رأی‌گیری پایان زودهنگام (`EARLY_TERMINATION`)، پایان طبیعی با تکمیل تمام خانه‌ها (`ALL_BOXES_CLAIMED`)، رتبه‌بندی مسابقه‌ای (`1, 1, 3`) و بازگشت به لابی با `CompleteMatch`.

### ۳.۳ رابط کاربری زنده فارسی RTL (`com.example.ui.dotsandboxes.*`)
- `DotsAndBoxesSettingsSheet`: انتخاب اندازه صفحه (`۴×۴` تا `۸×۸`) و تایمر اختیاری نوبت (`۰ / ۱۵ / ۳۰ / ۴۵ / ۶۰` ثانیه) و ثبت در اتاق.
- `DotsAndBoxesGameplayScreen`: بنر نوبت زنده با رنگ بازیکن، نشان نوبت جایزه، شمارشگر خانه‌های باقی‌مانده و تایمر نوبت، نوار امتیاز تا ۶ بازیکن با پالت ۶ رنگ متمایز، صفحه تعاملی Canvas واکنش‌گرا (`BoxWithConstraints` + چسباندن هوشمند لمس به نزدیک‌ترین ضلع خالی + نواحی لمسی دقیق و دسترس‌پذیر + نمایش حروف اول بازیکن مالک در مرکز خانه‌ها)، بنر رأی‌گیری پایان زودهنگام و خروج امن.
- `DotsAndBoxesResultsScreen`: کارت برنده/برندگان مشترک، جدول رتبه‌بندی مسابقه‌ای (`1, 1, 3`) با نشان رنگ بازیکنان و دکمه «بازگشت به لابی / انتخاب بازی بعدی».

---

## ۴. بازی واقعی سوم: «جاسوس» (`spy` — Spy — فاز ۹ و ۹٫۲)

### ۴.۱ کاتالوگ، ۵ حالت محبوب بازی و پیکربندی (`SpyGamePlugin`, `SpyLocationCatalog`, `SpySimilarWordCatalog`, `SpyConfig`)
- ثبت‌شده در `DefaultGameRegistry.create()` با وضعیت `PRODUCTION_READY`، دسته‌بندی `GameCategory.HIDDEN_ROLE`، تصویر محلی اختصاصی (`R.drawable.img_spy_game_1797365335240`)، قابلیت‌های `PluginCapability.HIDDEN_INFORMATION` و `PluginCapability.TIMED_PHASES`، `requiresPrivateSealing = true` و `hiddenStateSealerHook = HpkeHiddenStateSealerHook()`.
- از `PluginVerifier` برای تمامی تعداد بازیکنان پشتیبانی‌شده (`۳..۱۲` نفر، از جمله با `AndroidDrawableResourceValidator`) عبور کامل دارد.
- **۵ حالت انتخاب‌پذیر بازی (`SpyVariantMode` — فاز ۹٫۲):**
  1. **ساده (`SIMPLE_LOCATION`، حداقل ۳ بازیکن):** شهروندان مکان مخفی را می‌بینند و جاسوس(ها) بدون مکان هستند.
  2. **کلاسیک با نقش (`CLASSIC_ROLES`، حداقل ۳ بازیکن):** هر شهروند علاوه بر مکان، یک نقش موضوعی اختصاصی درون آن مکان می‌گیرد.
  3. **جاسوس سیاه (`BLACK_SPY`، حداقل ۴ بازیکن):** دارای نقش‌های ویژه **کلانتر (`SHERIFF`)** (امکان یک شلیک مستقیم در گفتگو بدون نیاز به رأی‌گیری؛ اصابت به جاسوس در حالت تک‌جاسوسی فوراً دور را به نفع شهروندان پایان می‌دهد یا در چندجاسوسی حذف مرحله‌ای می‌کند، ولی شلیک به بی‌گناه موجب برد فوری جاسوس‌ها می‌شود)، **جوکر (`JOKER`)** (اگر با رأی یا تیر کلانتر حذف شود، **جوکر** و تیم جاسوس می‌برند) و پرچم اختیاری راهنمای دسته برای جاسوس (`enable_spy_hint`).
  4. **جاسوس کور / هویت مخفی (`BLIND_SPY`، حداقل ۴ بازیکن):** مبتنی بر کاتالوگ جفت‌کلمه‌های مشابه؛ شهروندان کلمه اصلی و جاسوس کور کلمه مشابه را با **ظاهر و عنوان کاملاً یکسان و خنثی** روی کارت خود می‌بینند بدون آنکه خودشان بدانند جاسوس هستند (فرصت حدس نهایی غیرفعال است؛ به‌همراه نقش اختیاری **خبرچین (`INFORMANT`)** که فهرست جاسوس‌ها را روی کارت خود می‌بیند).
  5. **مستر وایت (`MR_WHITE`، حداقل ۴ بازیکن):** شهروندان کلمه اصلی، نفوذی اختیاری (`enable_undercover_mr_white`) کلمه مشابه و **مستر وایت** هیچ کلمه‌ای نمی‌گیرد (`؟`)؛ رأی‌گیری **حذف مرحله‌ای (`ResolveMultiEliminationStep`)** تا یافتن تمام عوامل نفوذی ادامه دارد و هنگام اخراج مستر وایت یک فرصت **حدس کلمه فارسی** با تطبیق نرمال‌شده `PersianWordNormalizer` باز می‌شود.
- **کاتالوگ مکان‌ها (`SpyLocationCatalog`) و جفت‌کلمه‌های مشابه (`SpySimilarWordCatalog`):**
  - ۳۲ مکان منتخب فارسی هر یک با دسته‌بندی فارسی و ۶ تا ۸ نقش موضوعی + امکان غیرفعال‌سازی و افزودن تا ۳۰ مکان سفارشی.
  - ۴۰ جفت کلمه فارسی هم‌خانواده/نزدیک در `SpySimilarWordCatalog` (از جمله مترو/قطار، چای/قهوه، دریا/استخر، سینما/تئاتر، پیتزا/برگر و ...) برای حالت‌های `BLIND_SPY` و `MR_WHITE` + امکان غیرفعال‌سازی و افزودن تا ۳۰ جفت کلمه سفارشی (حداقل `max(totalRounds, 4)` مورد فعال).
- **تنظیمات اعتبارسنجی‌شده (`SpyConfig`):**
  - `variant_mode`، `spy_count` (`۱..۳` و متناسب با ظرفیت حالت منتخب)، `total_rounds` (`۱..۱۰`)، `round_duration_sec` (`180 / 300 / 420 / 600` ثانیه)، `show_location_roles` (سازگار با گذشته)، `spies_know_each_other`، `allow_spy_last_chance_guess`، `enable_sheriff`، `enable_joker`، `enable_spy_hint`، `enable_informant` و `enable_undercover_mr_white`.

### ۴.۲ خط‌لوله وضعیت مخفی HPKE و تعهد `SHA-256` (`HiddenStateDistribution.kt` — `JBH1`)
- زیرساخت مشترک قابل استفاده مجدد برای بازی‌های دارای وضعیت مخفی (`Spy` و بازی‌های فاز ۱۰+ مانند اونو، ۱۱ برگ و کدنیمز) در `com.example.game.core.HiddenStateDistribution.kt`:
  - **`HiddenDealContext`:** قید کانتکست کانونیکال `(roomId, gameId, matchId, roundIndex, recipientPlayerId)` برای جلوگیری از انتقال بسته بین اتاق‌ها، بازی‌ها، مسابقه‌ها، راندها یا بازیکنان.
  - **`SealedHiddenDealEnvelope` (`JBH1` = `0x4A424831`):** بسته‌بندی تمام کارت‌های نقش مهروموم‌شده بازیکنان با `HPKE RFC 9180` (`DHKEM_X25519_HKDF_SHA256_HKDF_SHA256_AES_256_GCM`) + بسته مهروموم‌شده افشای پخش‌کننده برای بازیابی پس از کرش + تعهد رمزنگاری `revealCommitmentHash` (۳۲ بایت).
  - **`HiddenStateCommitment`:** تعهد قطعی `SHA-256("JAMBAZI-HIDDEN-COMMIT-V1" || roomId || gameId || matchId || roundIndex || canonicalRevealPayload || salt)` با نمک `۱۶..۶۴` بایتی جهت جلوگیری از تغییر نتیجه توسط پخش‌کننده هنگام افشای پایان راند.
  - **تضمین صفر متن ساده در لاگ Raft و SQLite:** کل کارت نقش مخفی هر بازیکن (`SpyPrivateRoleCardCodec` نسخه ۲، سازگار با نسخه ۱) صرفاً پس از رمزگشایی محلی HPKE با کلید خصوصی دستگاه خودش خوانده می‌شود؛ در نتیجه نه در جدول `raft_log_entries.encoded_envelope` و نه روی ترافیک شبکه، نام مکان/کلمه مخفی یا هویت جاسوس/مستر وایت/کلانتر/جوکر پیش از `CommitRoundReveal` وجود ندارد.

### ۴.۳ ماشین وضعیت قطعی و کدگذار باینری `JBSP` (`SpyStateMachine` و `SpyBinaryCodec`)
- **فازهای راند (`SpyRoundPhase`):**
  `DEALING_PENDING -> ROLE_REVEAL -> DISCUSSION -> VOTING / FINAL_VOTING -> SPY_GUESS / MR_WHITE_GUESS -> ROUND_REVEAL -> MATCH_FINISHED`.
- **۱۸ فرمان باینری Big-Endian در `SpyBinaryCodec` (`JBSP` = `0x4A425350`, `schemaVersion = 2` با سازگاری کامل عقب‌رو با `schemaVersion = 1` درون `JGM1`):**
  1..13. فرمان‌های اصلی فاز ۹ (`CommitSealedRoundDeal`، `AcknowledgeRoleSeen`، `ExpireRoleRevealGrace`، `StartAccusationVote`، `CastVote`، `ExpireVoteTimer`، `ExpireDiscussionTimer`، `OpenSpyLastChanceGuess`، `SubmitSpyLocationGuess`، `ExpireSpyGuessTimer`، `CommitRoundReveal` با `SpyRevealPayloadCodec` v2، `AdvanceAfterRoundReveal`، `CancelRoundDealerUnavailable`).
  14. `SheriffShoot` (کد عملیات `14` — شلیک مستقیم کلانتر در `BLACK_SPY`).
  15. `ResolveSheriffShotElimination` (کد عملیات `15` — حذف یک جاسوس در چندجاسوسی و ادامه راند).
  16. `OpenMrWhiteGuess` (کد عملیات `16` — باز کردن فرصت حدس کلمه برای مستر وایت حذف‌شده).
  17. `SubmitMrWhiteWordGuess` (کد عملیات `17` — ثبت حدس کلمه و تطبیق نرمال‌شده با `PersianWordNormalizer`).
  18. `ResolveMultiEliminationStep` (کد عملیات `18` — پیشبرد حذف مرحله‌ای در `MR_WHITE`).
- **امتیازدهی رسمی و رتبه‌بندی:**
  - برد شهروندان (شناسایی جاسوس(ها)/مستر وایت بدون حدس درست، یا حذف همه نفوذی‌ها): **`+2` امتیاز** برای هر شهروند (و کلانتر/خبرچین) و **`+1` امتیاز** اضافه برای شروع‌کننده اتهام موفق.
  - برد تیم جاسوس / جوکر / مستر وایت (حدس درست مکان یا کلمه فارسی، انتخاب بی‌گناه در رأی‌گیری نهایی، شلیک اشتباه کلانتر یا حذف جوکر): **`+4` امتیاز** برای اعضای تیم برنده.
  - خروج به `< minPlayers` بازیکن فعال یا پایان زودهنگام فاز ۴ به وضعیت `MATCH_FINISHED` با رتبه‌بندی مسابقه‌ای (`1, 1, 3`) و بازگشت تمیز به لابی با `CompleteMatch`.

### ۴.۴ رابط کاربری زنده فارسی RTL (`com.example.ui.spy.*`)
- `SpySettingsSheet`: انتخاب‌گر کامل ۵ حالت بازی (`SIMPLE_LOCATION`, `CLASSIC_ROLES`, `BLACK_SPY`, `BLIND_SPY`, `MR_WHITE`)، تنظیمات ویژه هر حالت (کلانتر/جوکر/راهنما، خبرچین، نفوذی در مستر وایت)، مدیریت مکان‌های پیش‌فرض/سفارشی و مدیریت ۴۰ جفت کلمه مشابه پیش‌فرض و تا ۳۰ جفت کلمه سفارشی.
- `SpyGameplayAndRevealScreens`:
  - `SpyRoleRevealScreen`: سپر ضدنگاه‌کردن؛ کارت کاملاً خنثی و هم‌شکل بین شهروند و جاسوس کور در حالت `BLIND_SPY` (بدون نمایش برچسب «جاسوس» یا رنگ هشدار)، نمایش کلانتر/جوکر/خبرچین/مستر وایت در حالت‌های متناظر و دکمه «نقشم را دیدم».
  - `SpyDiscussionScreen` و ابزارهای کمکی روی دستگاه: جدول خط‌زدن شخصی مکان‌ها/کلمه‌ها، دکمه شلیک کلانتر با دیالوگ تأیید هدف، فهرست بازیکنان حذف‌شده در `MR_WHITE`، دکمه اتهام و پنل حدس مکان.
  - `SpyVotingAndGuessScreens`: رأی‌گیری اتهام میان‌راند و نهایی، حدس ۳۰ ثانیه‌ای مکان برای جاسوس و صفحه اختصاصی حدس متنی کلمه فارسی برای مستر وایت.
  - `SpyRoundRevealAndResultsScreens`: افشای کلمه/مکان و تفکیک نقش تمام بازیکنان (شهروند، کلانتر، جوکر، خبرچین، جاسوس کور، مستر وایت) همراه با نشان تایید رمزنگاری `SHA-256`، امتیاز راند، جدول رتبه‌بندی مسابقه‌ای (`1, 1, 3`) و دکمه «راند بعدی» / «بازگشت به لابی».

---

## ۵. بازی واقعی چهارم: «کدنیمز» (`codenames` — Codenames — فاز ۱۰)

### ۵.۱ کاتالوگ، دو حالت کلاسیک و دوئت، و پیکربندی (`CodenamesGamePlugin`, `CodenamesWordCatalog`, `CodenamesConfig`)
- ثبت‌شده در `DefaultGameRegistry.create()` با وضعیت `PRODUCTION_READY`، دسته‌بندی `GameCategory.STRATEGY`، تصویر محلی اختصاصی (`R.drawable.img_codenames_game_1797433966922`)، قابلیت‌های `PluginCapability.HIDDEN_INFORMATION` و `PluginCapability.TIMED_PHASES` و `hiddenStateSealerHook = HpkeHiddenStateSealerHook()`.
- از `PluginVerifier` برای تمامی تعداد بازیکنان `۲..۱۲` عبور کامل دارد (در حالت `AUTO` به‌طور خودکار برای `۲..۳` بازیکن روی `DUET_COOP` و برای `۴+` بازیکن روی `CLASSIC_TEAMS` تنظیم می‌شود).
- **دو حالت رسمی بازی (`CodenamesMode`):**
  1. **کلاسیک تیمی (`CLASSIC_TEAMS`، ۴ تا ۱۲ بازیکن):** صفحه ۵×۵ با ۲۵ کارت واژه فارسی (تیم آغازگر ۹ کارت، تیم دوم ۸ کارت، ۷ شهروند خنثی و ۱ قاتل مرگبار)؛ هر تیم حداقل ۱ سرگروه (`Spymaster`) و ۱ بازیکن (`Operative`) دارد.
  2. **دوتایی همکاری (`DUET_COOP`، ۲ تا ۴ بازیکن):** دو نقشه کلید نامتقارن برای طرف الف و طرف ب با مجموع ۱۵ مأمور سبز (۳ مأمور مشترک و ۶ مأمور اختصاصی در هر سمت)، ۳ کارت قاتل در هر سمت، و سقف ژتون نوبت قابل انتخاب (`۷ / ۹ / ۱۱` ژتون).
- **فهرست واژگان فارسی (`CodenamesWordCatalog`):** بیش از ۲۲۰ واژه تک‌کلمه‌ای استاندارد فارسی به‌همراه پشتیبانی از واژگان سفارشی (`cn_custom_words`) و نرمال‌سازی بدون تکرار.
- **تنظیمات اعتبارسنجی‌شده (`CodenamesConfig`):** `cn_mode` (`AUTO` / `CLASSIC_TEAMS` / `DUET_COOP`)، تایمر اختیاری نوبت (`۰ / ۶۰ / ۹۰ / ۱۲۰` ثانیه)، کنترل سخت‌گیرانه زیررشته سرنخ (`cn_enforce_clue_check`) و ژتون‌های دوئت (`۷ / ۹ / ۱۱`).

### ۵.۲ نقشه کلید HPKE، تعهد کارت‌به‌کارت `SHA-256` و کدگذار `JBCN`
- **محرمانگی نقشه کلید (`CodenamesPrivateKeycard`):** نقشه رنگ ۲۵ کارت صرفاً با `HPKE (RFC 9180)` برای سرگروه‌ها (یا طرف‌های الف/ب در دوئت) مهروموم می‌شود؛ بازیکنان عادی تا پیش از کشف کارت یا پایان بازی هرگز رنگ‌های مخفی را نمی‌بینند و هیچ متن ساده‌ای در لاگ Raft یا SQLite ذخیره نمی‌شود.
- **تعهد دوگانه کارت‌به‌کارت و کل صفحه:** در آغاز دور، ۲۵ تعهد مستقل `SHA-256` برای تک‌کارت‌ها (`cardCommitments` و در دوئت `duetSideBCardCommitments`) همراه با تعهد کل نقشه (`fullRevealCommitmentHash`) و بسته رمزنگاری‌شده پخش‌کننده ثبت می‌شود؛ هر کشف کارت با `RevealCardOutcome` و نمک اختصاصی خود به‌صورت زمان‌ثابت راستی‌آزمایی می‌شود.
- **۱۳ فرمان باینری Big-Endian در `CodenamesBinaryCodec` (`JBCN` = `0x4A42434E`, `schemaVersion = 1` درون `JGM1`):**
  `AssignTeamRole`, `AutoAssignTeams`, `LockTeamsToStartDeal`, `CommitCodenamesDeal`, `SubmitClue`, `ExpireClueTimer`, `ToggleCardSuggestion`, `ConfirmCardGuess`, `RevealCardOutcome`, `EndGuessTurn`, `ExpireGuessTimer`, `CommitFullBoardReveal`, `CancelRoundDealerUnavailable`.
- **رابط کاربری فارسی RTL (`com.example.ui.codenames.*`):** `CodenamesTeamSetupScreen` (انتخاب تیم/نقش و تقسیم خودکار)، `CodenamesBoardScreen` (شبکه ۵×۵ واکنش‌گرا، علامت‌گذاری پیشنهاد هم‌تیمی‌ها، ثبت سرنخ و عدد تا `۹` یا `∞`، نمایش نقشه کلید برای سرگروه، شمارنده کارت‌های باقی‌مانده و نتایج نهایی) و `CodenamesSettingsSheet`.

---

## ۶. ماژول دسته‌کارت مخفی (`com.example.game.carddeck`) و هسته بازی پنجم: «اونو» (`uno` — فاز ۱۱A)

### ۶.۱ زیرساخت قابل استفاده مجدد دسته‌کارت رمزنگاری‌شده (`carddeck` — `JBCD`)
- طراحی‌شده برای اشتراک‌گذاری میان بازی‌های کارتی دارای دست پنهان («اونو»، «هفت خبیث»، «چهاربرگ»):
  - **`DeckSlotRef` و `SecretCardSlotEntry`:** جداسازی مرجع عمومی اسلات `(deckEpoch, slotIndex)` از هویت واقعی کارت (`cardCode`) و نمک ۱۶..۶۴ بایتی مستقل هر اسلات.
  - **`CardDeckContext` و `CardDeckCommitment`:** قید کانتکست به `(roomId, gameId, matchId, roundIndex)` با تعهد `SHA-256` هم برای تک‌اسلات (`JAMBAZI-DECK-SLOT-V1`) و هم برای کل دسته‌کارت در یک دوره (`JAMBAZI-DECK-FULL-V1`).
  - **`CardDeckBinaryCodec` (`JBCD` = `0x4A424344`, نسخه ۱):** کدگذار باینری قطعی برای محموله دست بازیکن (`SealedCardHandPayload`) و بسته محرمانه پخش‌کننده (`DealerSecretDeckBundle`).
  - **`CardDeckHpkeEngine` (`CardDeckSealerAndDealer.kt`):** بُر زدن بدون سوگیری (`DeckShuffleUtil` با Rejection Sampling)، مهروموم‌کردن دست اولیه بازیکنان و بسته پخش‌کننده روی HPKE، اجرای کشیدن کارت مهروموم‌شده (`draw`), بازچینی دسته‌کارت سوخته به دوره جدید (`epoch + 1`) و انتقال/چرخش دست‌ها (قانون ۷-۰) بدون افشای هیچ بایت متن ساده روی شبکه یا SQLite.

### ۶.۲ هسته بازی پنجم: «اونو» (`com.example.game.uno.*` — فاز ۱۱A)
- ثبت‌شده در `DefaultGameRegistry.create()` با وضعیت `PRODUCTION_READY`، دسته‌بندی `GameCategory.CARD`، تصویر محلی (`R.drawable.img_uno_game_1797435012738`)، قابلیت‌های `PluginCapability.HIDDEN_INFORMATION` و `PluginCapability.TIMED_PHASES` و `requiresPrivateSealing = true` (`UnoGamePlugin`).
- **پشتیبانی از ۲ تا ۱۰ بازیکن (`UnoConstants` & `UnoConfig`):**
  - برای ۲ تا ۶ بازیکن به‌طور خودکار با دسته‌کارت استاندارد ۱۰۸تایی و برای ۷ تا ۱۰ بازیکن با دسته‌کارت دوبل ۲۱۶تایی.
  - دو حالت **`PARTY_STACKING` (دورهمی/انباشتی)** و **`CLASSIC` (رسمی)**: انباشتن اختیاری `+۲` روی `+۲`، `+۴` روی `+۴`/`+۲`، پرش زنجیره‌ای، قانون تعویض/چرخش دست `۷-۰`، چالش بلوف `+۴ وحشی` در حالت کلاسیک، فریاد «تک کارت!» و جریمه مچ‌گیری `+۲`، هدف قهرمانی (`تک‌دستی / ۱۰۰ / ۲۵۰ / ۵۰۰`) و تایمر اختیاری نوبت (`۰ / ۱۵ / ۲۰ / ۳۰` ثانیه).
- **ماشین وضعیت قطعی و کدگذار `JBUN` (`UnoStateMachine`, `UnoDealGenerator`, `UnoBinaryCodec`):**
  - **۱۸ فرمان باینری Big-Endian (`JBUN` = `0x4A42554E`, نسخه ۱ درون `JGM1`):** `CommitInitialDeal`, `ChooseOpeningWildColor`, `PlayCard`, `RequestDrawFromPile`, `PassAfterDraw`, `AcceptPendingPenalty`, `ChallengeWildDrawFour`, `DeclineWildDrawFourChallenge`, `ResolveWildDrawFourChallenge`, `CallUno`, `CatchForgotUno`, `FulfillSealedDraw`, `CommitDeckReshuffle`, `FulfillHandTransfer`, `CommitRoundReveal`, `AdvanceToNextRound`, `ExpireTurnTimer`, `CancelRoundDealerUnavailable`.
  - راستی‌آزمایی زمان‌ثابت `SHA-256` هر کارت بازی‌شده در برابر `slotCommitments`، امتیازدهی استاندارد کارت‌های باقی‌مانده (`0..9`, `20` برای کنشی، `50` برای وحشی) و پایان راند با بازگشت تمیز به لابی.
  - **اتصال زنده نشست و رابط کاربری فارسی RTL با الهام از متل (فاز ۱۱B — `LiveSessionRuntimeController` و `com.example.ui.uno.*`):**
    - ارکستراسیون خودکار پخش‌کننده در نشست زنده (`driveUnoLifecycleOnActor`): توزیع اولیه مهروموم‌شده با HPKE پس از تأیید کلید عمومی همتایان، برآورده‌سازی تک‌کارت یا دسته‌ای `FulfillSealedDraw` صرفاً برای گیرنده، بازبسته‌بندی `FulfillHandTransfer` در قانون `۷-۰`، راستی‌آزمایی چالش بلوف `+۴ وحشی`، افشای پایان راند و انقضای خودکار تایمر منطقی نوبت در Raft، به‌همراه نگهداری دست رمزگشایی‌شده (`localUnoHand`) صرفاً در RAM و پاک‌سازی فوری در پایان/خروج.
    - توکن‌های رنگی معنایی متل در `Color.kt` (قرمز، آبی، سبز، زرد، مشکی وحشی، حاشیه عاجی و رینگ رنگ فعال میز — بدون هیچ کد رنگ خام در صفحات) و شیت تنظیمات `UnoSettingsSheet` (حالت `PARTY_STACKING`/`CLASSIC`، امتیاز هدف `تک‌دستی / ۱۰۰ / ۲۵۰ / ۵۰۰`، تایمر نوبت و سوییچ‌های قواعد اختیاری).
    - صفحات زنده گیم‌پلی و نتایج (`UnoGameplayAndResultsScreens.kt`, `UnoCardVisuals.kt`, `UnoDialogsAndModals.kt`): نوار حریفان با شمارش پشت کارت و دکمه «مچ‌گیری تک‌کارت!»، میدان مرکزی واکنش‌گرا (`BoxWithConstraints` + انیمیشن رینگ رنگ فعال + دسته کشیدن با نشان جریمه انباشته + کارت دورریز + نوار تصمیم فوری کارت کشیده‌شده)، بادبزن کارت‌های رمزگشایی‌شده HPKE، دیالوگ‌های انتخاب رنگ وحشی / هدف تعویض ۷ / چالش بلوف `+۴` و جدول رتبه‌بندی با افشای تأییدشده `SHA-256`.

### ۶.۳ نسخه‌های ویژه «اونو» (فاز ۱۱C — `FLIP`، `NO_MERCY` و `ALL_WILD`)
- کدگذار باینری **`JBUN` نسخه ۲** (با حفظ سازگاری کامل عقب‌رو با پیام‌های نسخه ۱) و ۲ فرمان تازه (`PlayDiscardAll` کد ۱۹ و `ChooseColorRouletteColor` کد ۲۰) به‌همراه فیلدهای اختیاری هدف تعویض/جریمه و افشای رولت رنگ:
  1. **اونو فلیپ / دوطرفه (`FLIP` — ۲ تا ۱۰ بازیکن، دسته ۱۱۲ یا ۲۲۴ تایی):**
     - کدگذاری هم‌زمان هر دو سمت روشن (`LIGHT`: قرمز، آبی، زرد، سبز + `+۱`، پرش، برعکس، `Flip`، وحشی، وحشی `+۲`) و تیره (`DARK`: صورتی، فیروزه‌ای، نارنجی، بنفش + `+۵`، پرش همه `SkipEveryone`، برعکس، `Flip`، وحشی، وحشی تا رنگ دلخواه `WildDrawColor`) درون اسلات یکسان با قالب `"FLIP|light|dark"` و حفظ ۱۰۰٪ تعهد `SHA-256` اسلات‌به‌اسلات و محرمانگی SQLite.
     - با بازی کارت `Flip` وضعیت کل میز (`activeFlipSide`) بین `LIGHT` و `DARK` برمی‌گردد و کل دسته/دورریز/دست‌های بازیکنان بدون بازتوزیع سمت دیگر نمایان می‌شوند. در صورت `WildDrawColor` بازیکن بعدی تا زمان دریافت کارت هم‌رنگ تیره انتخاب‌شده به‌صورت مهروموم‌شده با HPKE (و بازچینی ایمن در تمام شدن دسته) کارت می‌کشد.
  2. **اونو بی‌رحم (`NO_MERCY` — ۲ تا ۱۰ بازیکن، دسته ۱۴۴ یا ۲۸۸ تایی):**
     - قانون **حد ترحم (`mercyHandLimit`: ۲۰ / ۲۵ / ۳۰ کارت، پیش‌فرض ۲۵):** با رسیدن یا عبور دست یک بازیکن فعال از حد ترحم، آن بازیکن فوراً حذف (`ELIMINATED`) شده، دست او از رقابت کنار می‌رود و تنها بازیکن باقی‌مانده پیروز فوری راند («آخرین نفر ایستاده») می‌شود.
     - انباشتن تشدیدشونده جریمه (`+۲ -> +۴ -> +۶ -> +۱۰`)، کارت‌های **`PlayDiscardAll`** (حذف هم‌زمان همه کارت‌های هم‌رنگ دست با بررسی دسته‌ای تعهدات `SHA-256`)، **`WildReverseDrawFour`** (در دو نفره جریمه به خود حریف بازمی‌گردد بدون اجبار بازی‌کننده)، **`WildDrawSix (+۶)`**، **`WildDrawTen (+۱۰)`**، **`WildColorRoulette`** (حریف بعدی رنگ دلخواه را انتخاب می‌کند و تا زمان دیدن آن رنگ کارت می‌کشد) و قانون اجباری `۷-۰` در این حالت.
  3. **اونو آل وایلد / تمام‌وحشی (`ALL_WILD` — ۲ تا ۱۰ بازیکن، دسته ۱۱۲ یا ۲۲۴ تایی):**
     - تمام کارت‌های دسته‌کارت وحشی هستند و بدون تطبیق رنگ و بدون بازشدن دیالوگ رنگ قابل بازی مستقیم‌اند؛ شامل `Wild`، `WildSkip`، **`WildSkipTwo`** (ردکردن دو بازیکن فعال بعدی)، `WildReverse`، `WildDrawTwo`، `WildDrawFour`، **`WildTargetedDrawTwo`** (انتخاب هر حریف فعال برای کشیدن ۲ کارت) و **`WildForcedSwap`** (انتخاب هر حریف فعال و تعویض اجباری تمام دست‌ها از طریق بازمهروموم‌کردن HPKE).

### ۶.۴ ماژول مشترک دسته‌کارت استاندارد ۵۲ برگی و بازی ششم: «هفت خبیث» (`haft_khabis` — فاز ۱۲)
- **ماژول قابل استفاده مجدد دسته‌کارت استاندارد ۵۲ برگی (`StandardPlayingCard.kt` در `carddeck` و `PlayingCardVisuals.kt` در `ui.carddeck`):**
  - تعریف خال‌های چهارگانه فارسی (`HEARTS` دل ♥، `DIAMONDS` خشت ♦، `SPADES` پیک ♠، `CLUBS` گشنیز/خاج ♣) و رتبه‌های `ACE..KING` با کدگذاری کانونیکال (`H_A`، `D_10`، `S_J`، `C_7`)، سازنده‌های `standardDeck52()` و `doubleDeck104()` سازگار با تعهد اسلات `SHA-256` در `CardDeckHpkeEngine` و قطعات بصری لمسی کارت‌ها برای اشتراک‌گذاری مستقیم با بازی «چهاربرگ» در فاز ۱۳.
- **ثبت پلاگین ششم (`HaftKhabisGamePlugin` و `HaftKhabisStateMachine`):**
  - ثبت‌شده در `DefaultGameRegistry.create()` با وضعیت `PRODUCTION_READY`، دسته‌بندی `GameCategory.CARD`، تصویر محلی (`R.drawable.img_haft_khabis_game_1797499963161`)، `supportsHiddenState = true`، `requiresPrivateSealing = true` و پشتیبانی از `۲..۱۰` بازیکن (به‌صورت خودکار ۱ دسته ۵۲ کارتی برای `۲..۵` بازیکن و ۲ دسته ۱۰۴ کارتی برای `۶..۱۰` بازیکن).
  - **۶ کارت ویژه ایرانی و قواعد رسمی:**
    - `۷` (۷ خبیث): جریمه انباشتی `+۲` با قابلیت روی‌هم‌انباشتن (`۷` روی `۷` -> `+۴/+۶/+۸`) تا پذیرش یا بازی ۷ بعدی.
    - `۸` (جایزه نوبت): اعطای یک نوبت اضافه پیوسته به بازی‌کننده (اگر ۸ آخرین کارت باشد راند همان‌جا تمام می‌شود).
    - `۱۰` (برعکس): معکوس‌شدن جهت گردش میز (و پرش نوبت در بازی ۲ نفره).
    - `A` (آس / پرش): رد کردن نوبت بازیکن فعال بعدی.
    - `J` (سرباز — وحشی در تمام اوقات + **ضریب ۲× جریمه**): بازی روی هر کارتی برای تغییر خال فعال میز؛ و در صورت پایان‌دادن راند با کارت سرباز، امتیاز منفی باقی‌مانده تمام حریفان **۲ برابر** محاسبه می‌شود (`jackFinishMultiplierApplied`).
    - `۲` (هدف دلخواه `+۱` — قابل تنظیم): انتخاب هر حریف فعال برای کشیدن ۱ کارت مهروموم‌شده با `HPKE` بدون از دست رفتن نوبت بازی‌کننده.
  - **فریاد «تک کارت!» و امتیاز منفی تجمعی (`۲..۱۰` = مقدار عددی، `Q`=`3`، `K`=`4`، `A`=`11`، `J`=`20`):**
    - حالت‌های `STANDARD_IRANIAN` (تک‌دستی یا چنددستی) و `NEGATIVE_POINTS` با سقف جریمه قابل انتخاب (`۰ / ۱۰۰ / ۱۵۰ / ۲۰۰`)؛ بازیکن با کمترین مجموع امتیاز منفی برنده مسابقه است.
- **کدگذار باینری `JBHK` (`0x4A42484B`, نسخه ۱ درون `JGM1`) و رابط کاربری فارسی RTL (`com.example.ui.haftkhabis.*`):**
  - ۱۱ فرمان باینری Big-Endian شامل `CommitInitialDeal`، `ChooseOpeningSuit`، `PlayCard`، `RequestDrawFromPile`، `PassAfterDraw`، `AcceptPendingPenalty`، `CallSingleCard`، `CatchForgotSingleCard`، `FulfillSealedDraw`، `CommitDeckReshuffle`، `CommitRoundReveal`، `AdvanceToNextRound`، `ExpireTurnTimer` و `CancelRoundDealerUnavailable`.
  - اتصال کامل به `LiveSessionRuntimeController` (`driveHaftKhabisLifecycleOnActor`) با نگهداری دست محرمانه (`localHaftKhabisHand`) صرفاً در RAM و پاک‌سازی آن در پایان/لابی، به‌همراه صفحات `HaftKhabisSettingsSheet`، `HaftKhabisGameplayScreen` (میز نمدی فیروزه‌ای-زمردی، نوار حریفان + مچ‌گیری تک‌کارت، دیالوگ خال سرباز و هدف کارت ۲، نوار تصمیم کارت کشیده‌شده) و `HaftKhabisResultsScreen` (نشان ۲× سرباز و تاییدیه `SHA-256`).

### ۶.۵ بازی هفتم: «چهاربرگ / پاسور» (`chahar_barg` — فاز ۱۳)
- **بازاستفاده مستقیم از زیرساخت مشترک کارت (`StandardPlayingCard`، `PlayingCardVisuals` و `CardDeckHpkeEngine` / `JBCD`):**
  - بدون تکرار مدل کارت یا منطق رمزنگاری؛ دسته‌کارت استاندارد ۵۲ برگی، تعهد `SHA-256` اسلات‌به‌اسلات (`JAMBAZI-DECK-SLOT-V1` و `JAMBAZI-DECK-FULL-V1`) و کانتکست مجزا برای هر دست و هر موج (`ChaharBargDealGenerator`).
- **ثبت پلاگین هفتم (`ChaharBargGamePlugin` و `ChaharBargStateMachine`):**
  - ثبت‌شده در `DefaultGameRegistry.create()` با وضعیت `PRODUCTION_READY`، دسته‌بندی `GameCategory.CARD`، تصویر محلی (`R.drawable.img_chahar_barg_1797504497974`)، `requiresPrivateSealing = true` و قابلیت‌های `HIDDEN_INFORMATION` و `TIMED_PHASES`.
  - **۲، ۳ یا ۴ بازیکن (تیمی ۲ به ۲ ضربدری):**
    - ۲ نفره: ۶ موج ۴کارتی برای هر بازیکن؛ ۳ نفره: ۴ موج ۴کارتی؛ ۴ نفره: ۳ موج ۴کارتی در دو تیم روبه‌رو (`TEAM_A`: صندلی‌های ۱ و ۳، `TEAM_B`: صندلی‌های ۲ و ۴).
    - در آغاز هر دست، ۴ کارت **بدون سرباز** روی زمین باز می‌شوند (هر سرباز هنگام چیدمان اولیه به دسته بازمی‌گردد و با کارت غیرسرباز بعدی جایگزین می‌شود).
  - **سه حالت رسمی و قوانین جمع ۱۱ (`ChaharBargMode` و `ChaharBargCaptureRules`):**
    - **`CLASSIC_62` (کلاسیک ۶۲ امتیازی):** هدف ۶۲ امتیاز با توقف خودکار ثبت «سور» پس از رسیدن امتیاز بازیکن/تیم به ۵۰+ (`SUR_DISABLE_THRESHOLD_62 = 50`).
    - **`COMPETITIVE_104` (رقابتی ۱۰۴ امتیازی):** مسابقه چنددستی تا ۱۰۴ امتیاز بدون توقف سور پیش از پایان.
    - **`OPEN_FACE` (چهاربرگ روباز):** فاز `WAVE_ROUBAZ_EXPOSE` در آغاز هر موج برای رو کردن اجباری ۱ کارت از ۴ کارت دست هر بازیکن روی میز پیش از شروع بازی آن موج.
    - **جمع‌کردن و انداختن:** کارت‌های عددی (`A=1` تا `10`) زیرمجموعه‌هایی با مجموع دقیق `11` را برمی‌دارند (با گزینه اختیاری سقف ۳ کارت زمین)، بی‌بی (`Q`) فقط بی‌بی و شاه (`K`) فقط شاه را می‌زند، و سرباز (`J`) تمامی کارت‌های عددی و سرباز روی زمین را جارو می‌کند ولی هرگز بی‌بی/شاه را برنمی‌دارد.
    - **سور (`+5` / گزینه اختیاری `+10` سرباز):** خالی‌کردن کامل زمین پیش از نوبت آخر دست؛ هرگز با نوبت آخر دست یا پس از رسیدن به ۵۰ در حالت ۶۲ یا (در حالت پیش‌فرض) با سرباز ثبت نمی‌شود. باقی‌مانده زمین در پایان نوبت آخر بدون سور به آخرین جمع‌کننده (`lastCapturerScorerKey`) می‌رسد.
  - **۲۰ امتیاز رسمی هر دست (`ChaharBargScorerHandBreakdown`):**
    - بیشترین گشنیز/خاج (`+7` — **در بازی ۳ نفره در صورت تساوی دو بازیکن در بیشترین خاج، تمام ۷ امتیاز به نفر سوم می‌رسد**)، `۱۰ خشت` (`+3`)، `۲ خاج` (`+2`)، هر `آس` (`+1`) و هر `سرباز` (`+1`).
- **کدگذار باینری `JBCB` (`0x4A424342`, نسخه ۱ درون `JGM1`) و رابط کاربری فارسی RTL (`com.example.ui.chaharbarg.*`):**
  - ۷ فرمان باینری Big-Endian (`CommitHandDeal`، `CommitWaveDeal`، `ExposeRoubazCard`، `PlayCard`، `ExpireTurnTimer`، `AdvanceToNextHand`، `CancelHandDealerUnavailable`).
  - ارکستراسیون کامل موج‌به‌موج در `LiveSessionRuntimeController` (`driveChaharBargLifecycleOnActor`) با نگهداری دست رمزگشایی‌شده (`localChaharBargHand`) صرفاً در RAM و پاک‌سازی فوری آن در پایان/لابی؛ به‌همراه `ChaharBargSettingsSheet`، `ChaharBargGameplayScreen` (میز نمدی با انتخاب چندکارت زمین + خط‌نشان جمع ۱۱، نوار حریفان/تیم ۲ به ۲، بج کارت روباز و نشان سور) و `ChaharBargResultsAndDialogs` (جدول تفکیک ۲۰ امتیاز + سور و رتبه‌بندی مسابقه‌ای).

### ۶.۶ بازی هشتم: «خفاشی / Biss 20» (`khafashi` — فاز ۱۴)
- **ثبت پلاگین هشتم (`KhafashiGamePlugin` و `KhafashiStateMachine`):**
  - ثبت‌شده در `DefaultGameRegistry.create()` با وضعیت `PRODUCTION_READY`، دسته‌بندی `GameCategory.PARTY_ACTION`، تصویر محلی (`R.drawable.img_khafashi_game_1797509033334`)، `requiresPrivateSealing = false` (`OpenInformationNoOpSealerHook`) و قابلیت `PluginCapability.TIMED_PHASES`.
  - طراحی‌شده برای `۲..۱۲` بازیکن و جاگیری بدون تغییر ارتفاع شبکه ۳ ستونی در `RoomLobbyScreen` (`3+3+2` = ۳ ردیف بدون بریدگی نمای فشرده).
- **چهار سطح دشواری و ۳۵ جنگولک فارسی (`KhafashiDifficulty` و `KhafashiMissionCatalog`):**
  - **`BACHE_SHODI` («بچه شدی؟»):** ۶ مأموریت سبک و گرم‌کننده.
  - **`NAGHI_MAMOOLI` («نقی معمولی» — پیش‌فرض):** ۱۰ مأموریت استاندارد و پرهیجان.
  - **`DARE_DARDAM_MIGIRE` («داره دردم می‌گیره»):** ۱۴ مأموریت نفس‌گیر حافظه‌ای.
  - **`MARD_AFKAN` («مرد افکن»):** ۱۸ مأموریت حرفه‌ای؛ با جابه‌جایی ۲ عدد اولیه، تمامی ۲۰ عدد ۱ تا ۲۰ درگیر قوانین می‌شوند بدون هیچ هم‌پوشانی میان اعداد مأموریت‌ها و جفت جابه‌جایی اولیه.
  - کاتالوگ پیش‌فرض شامل **۳۵ مأموریت جنگولک فارسی** یکتا به‌همراه افزودن تا `۱۵` مأموریت سفارشی (حداکثر ۶۴ نویسه) است؛ چیدمان دو عدد جابه‌جاشده (`swapNumberA < swapNumberB`) و انتخاب اعداد/مأموریت‌ها کاملاً قطعی با `SHA-256` Fisher-Yates از `matchSeed` ساخته می‌شود.
- **مکانیک شمارش ۱ تا ۲۰، مخفی‌شدن حافظه‌ای قوانین قبلی، داوری و تایمر منطقی (`KhafashiStateMachine`):**
  - چرخه حیات: `INITIAL_SWAP_PREVIEW -> COUNTING -> NEW_RULE_REVEAL / MISTAKE_REVIEW -> MATCH_FINISHED`.
  - با پایان بی‌نقص دور شمارش `۱..۲۰`، یک مأموریت جدید از استخر باز می‌شود (`NEW_RULE_REVEAL`) و **تمامی قوانین پیشین به‌صورت روبه‌پایین مخفی می‌شوند** (`faceDownRuleCount = unlockedMissionsCount`) تا بازیکنان بر حافظه خود تکیه کنند.
  - تایمر کوتاه هر شماره بر پایه ساعت منطقی (`۳` ثانیه پیش‌فرض، `۵` ثانیه یا بدون تایمر) به‌صورت خودکار توسط کنترلر رهبر در انقضای مهلت (`ExpireStepTimer`)، اشتباه را با علت `TIMEOUT_EXCEEDED` به صفحه داوری می‌برد.
  - **داوری شفاف (`MISTAKE_REVIEW`):** هر بازیکن می‌تواند اشتباه لحظه‌ای را گزارش دهد (`ReportMistake`)؛ در صفحه داوری پاسخ دقیق گام جاری (`expectedRuleForStep` + لیست بازشونده قوانین قبلی برای راستی‌آزمایی) نمایش داده می‌شود و با تأیید خطا (`ConfirmMistake`) `+۱` خطا ثبت شده و بازیکن خطاکار بدون بازشدن مأموریت جدید، دور بعدی را از عدد `۱` از نو آغاز می‌کند.
  - **دو حالت پایان و امتیازدهی (`KhafashiScoringMode`):** `COMPETITIVE` (رقابتی — کم‌خطاترین‌ها رتبه `1` را می‌گیرند) و `FRIENDLY` (دوستانه — در اتمام کامل مأموریت‌ها همه با هم برنده و در پرشدن سقف خطای `۳ / ۴ / ۵` تنها فرد خطاکار بازنده می‌شود).
- **کدگذار باینری `JBKH` (`0x4A424B48`, نسخه ۱ درون `JGM1`) و رابط کاربری فارسی RTL (`com.example.ui.khafashi.*`):**
  - ۷ فرمان باینری Big-Endian (`StartCountingRound`، `CompleteCountStep`، `ReportMistake`، `ExpireStepTimer`، `ConfirmMistake`، `DismissMistake`، `AcknowledgeNewRule`).
  - اتصال به `LiveSessionRuntimeController` (`autoExpireKhafashiTimerIfNeeded`) به‌همراه `KhafashiSettingsSheet`، `KhafashiGameplayScreen` (نوار وضعیت + شمارش معکوس منطقی، کارت حافظه/جابه‌جایی با شمارنده قوانین مخفی و دکمه بزرگ شمارش نوبت + دکمه گزارش اشتباه) و `KhafashiResultsAndDialogs` (جدول رتبه‌بندی کم‌خطاها و صفحه داوری خطا).

---

## ۷. راهنمای افزودن بازی‌های آینده (فاز ۱۵+)

برای افزودن بازی نهم (**یوگی**) و بازی‌های بعدی در فازهای آینده:
1. یک پکیج مستقل `com.example.game.<gameId>` ایجاد کنید و در بازی‌های کارتی مستقیماً از `com.example.game.carddeck.*` (`StandardPlayingCard`، `CardDeckHpkeEngine` و `JBCD`) و قطعات بصری `com.example.ui.carddeck.PlayingCardVisuals` بازاستفاده کنید.
2. کدگذار باینری Big-Endian (`GameCommandCodec`) با جادوی ۴ بایتی یکتا و ماشین وضعیت خالص (`GameSessionStateMachine`) را بدون وابستگی به ساعت سیستم یا Android بنویسید.
3. برای بازی‌های دارای وضعیت مخفی، قابلیت `PluginCapability.HIDDEN_INFORMATION` را فعال و `hiddenStateSealerHook = HpkeHiddenStateSealerHook()` همراه با ابزارهای `HiddenStateDistribution.kt` (`JBH1`) یا `CardDeckHpkeEngine` (`JBCD`) را متصل کنید؛ و برای بازی‌های اطلاعات‌باز (مانند «نقطه و خط» و «خفاشی») از `OpenInformationNoOpSealerHook` بهره ببرید.
4. پلاگین `EngineBackedGamePlugin` را در `DefaultGameRegistry.create()` ثبت و با `PluginVerifier`، آزمون‌های بازپخش SQLite، خوشه TCP واقعی و UI Compose راستی‌آزمایی کنید.
