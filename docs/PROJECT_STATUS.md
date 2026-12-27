# وضعیت فعلی پروژه «جمع‌بازی» (PROJECT_STATUS)

> آخرین هم‌گام‌سازی: **۲۰۲۶-۱۲-۲۷** — نسخه `1.5.0` (`versionCode = 6`, `applicationId = "com.jambazi.app"`, `namespace = "com.example"`, `minSdk = 24`, `targetSdk = 36`, R8 + Resource Shrinking فعال)

برای مراحل امضای انتشار و چک‌لیست آزمون میدانی روی دستگاه واقعی، [RELEASE_CHECKLIST.md](RELEASE_CHECKLIST.md) را ببینید.

این سند تصویر دقیق و صادقانه کدبیس فعلی را ثبت می‌کند و به‌عنوان نقطه مرجع پیش از ادامه بازآرایی یا انتشار عمومی نگهداری می‌شود.

---

## ۱. ماتریس بازی‌های ثبت‌شده در `DefaultGameRegistry` (۱۶ بازی)

| # | شناسه (`GAME_ID`) | نام فارسی | ربات آفلاین (تک‌نفره / لابی) | محدوده بازیکن |
|---|---|---|---|---|
| ۱ | `hokm` | حکم | **بله** (`HokmBotAi`) | ۲ تا ۴ نفره |
| ۲ | `mensch` | منچ | **بله** (`MenschBotAi`) | ۲ تا ۴ نفره |
| ۳ | `chahar_barg` | چهاربرگ / پاسور | **بله** (`ChaharBargBotAi`) | ۲ تا ۴ نفره |
| ۴ | `haft_khabis` | هفت خبیث | **بله** (`HaftKhabisBotAi`) | ۲ تا ۱۰ نفره (تک‌نفره ۲ تا ۴) |
| ۵ | `uno` | اونو (۵ حالت) | **بله** (`UnoBotAi`) | ۲ تا ۱۰ نفره (تک‌نفره ۲ تا ۴) |
| ۶ | `dots_and_boxes` | نقطه و خط | **بله** (`DotsAndBoxesBotAi`) | ۲ تا ۶ نفره (تک‌نفره ۲ تا ۴) |
| ۷ | `snakes_and_ladders` | مار و پله | **بله** (`SnakesAndLaddersBot`) | ۲ تا ۴ نفره |
| ۸ | `sher_yadet_nare` | شعر یادت نره | **بله** (`SherYadetNareBot`) | ۲ تا ۱۰ نفره (تک‌نفره با ۱ تا ۳ ربات) |
| ۹ | `tajer_shahr` | تاجرشهر | **بله** (`TajerShahrBot`) | ۲ تا ۶ نفره (تک‌نفره با ۱ تا ۳ ربات) |
| ۱۰ | `esm_famil` | اسم فامیل | خیر (چندنفره انسانی) | ۲ تا ۱۲ نفره |
| ۱۱ | `spy` | جاسوس | خیر (چندنفره انسانی) | ۳ تا ۱۲ نفره |
| ۱۲ | `codenames` | کدنیمز | خیر (چندنفره انسانی) | ۲ تا ۱۲ نفره |
| ۱۳ | `khafashi` | خفاشی / Biss 20 | خیر (چندنفره انسانی) | ۲ تا ۱۲ نفره |
| ۱۴ | `yogi` | یوگی | خیر (چندنفره انسانی) | ۲ تا ۱۲ نفره |
| ۱۵ | `mafia` | مافیا بدون راوی | خیر (چندنفره انسانی) | ۵ تا ۱۲ نفره |
| ۱۶ | `pantomime` | پانتومیم | خیر (چندنفره انسانی) | ۴ تا ۱۲ نفره (۲ تا ۴ تیم) |

**خلاصه به‌روز (فاز ۶۸):** **۲۴ بازی** در `DefaultGameRegistry.create()` ثبت شده‌اند؛ **۱۷ بازی** دارای هوش مصنوعی آفلاین (`SOLO_AI_GAME_OPTIONS`)، **۲۲ بازی** دارای Pass-and-Play آفلاین (`PASS_AND_PLAY_GAME_SPECS`) و **۲۴ راهنمای سریع تصویری** (`GameQuickGuideCatalog`). در فاز ۶۷ قوانین سفارشی «کهربا» (حذف رزرو کور، خرید انحصاری با ژتون، جریمه کارت خریداری‌نشده و ادعای ۱ اشراف‌زاده خارج از نوبت) تکمیل شد و در فاز ۶۸ آماده‌سازی انتشار P0 انجام پذیرفت.

---

## ۱.۵. اتاق‌های آنلاین اینترنتی با کد ۶رقمی (فاز ۴۵)

- **پروتکل رله بدون دانش `JBRL` (`RelayProtocolCodec.kt`):** قاب‌بندی باینری نسخه ۱ با ۱۲ نوع بسته و محافظت سقف `512 KiB`؛ سرور رله (`JamBaziRelayServer.kt`) و نسخه CLI مستقل (`JamBaziRelayServerCli.kt`) صرفاً فریم‌های رمزنگاری‌شده `AEAD JBS1 / HPKE` را بر اساس `(roomCode, peerSlotId)` مسیریابی می‌کنند و هرگز به متن ساده بازی دسترسی ندارند.
- **انتقال و نشست زنده (`OnlineRelayPeerTransport.kt`):** پیاده‌سازی `TransportKind.ONLINE_RELAY` و `PeerEndpointAddress.RelayRoomAddress` بدون هیچ وابستگی جدید Gradle (صرفاً سوکت‌های استاندارد JDK/TLS با SNI و بررسی میزبان) و اتصال یکپارچه به `JamBaziSessionManager` و `SessionViewModel` با ذخیره نشانی سرور رله در DataStore (`online_relay_endpoint`).
- **رابط کاربری تمام‌فارسی:** انتخابگر دوحالته (`شبکه محلی (وای‌فای)` / `اتاق آنلاین (کد ۶رقمی)`) در `CreateRoomScreen` و `JoinRoomScreen` (با پذیرش ارقام فارسی/عربی/لاتین و پیام امنیتی HPKE) و نمایش کد ۶رقمی با کپی/اشتراک‌گذاری در `RoomLobbyScreen`.

---

## ۲. بهبودهای اخیر UX تک‌نفره

- **انتخابگر ۶ بازی هوش مصنوعی (`app/src/main/java/com/example/ui/home/SoloAiGamePickerDialog.kt`):** کارت تک‌نفره در `HomeScreen` به‌جای بازکردن مستقیم «چهاربرگ»، پنجره پیمایشی فارسی شامل هر ۶ بازی دارای ربات (`حکم، منچ، چهاربرگ، هفت خبیث، اونو، نقطه و خط`) را نمایش می‌دهد و هر انتخاب مستقیم به دیالوگ راه‌اندازی تک‌نفره همان بازی می‌رود.
- **اصلاح بریدگی افقی در صفحه‌های باریک:** برچسب‌ها و چیدمان دکمه‌ها در `SoloChaharBargSetupDialog`، `SoloHokmSetupDialog`، `SoloMenschSetupDialog` و `SoloCardGameSetupDialog` برای عرض‌های فشرده گوشی (مثل `360dp`) اصلاح شده‌اند.

---

## ۳. وضعیت بازآرایی `LiveSessionRuntimeController` و فازهای ۲۵ تا ۴۳C

طول فعلی `app/src/main/java/com/example/session/LiveSessionRuntimeController.kt`: حدود **۲٬۹۶۰ خط** (کاهش از ~**۶٬۵۰۳ خط**؛ بدون تغییر در پروتکل سیمی Raft، رمزنگاری HPKE/AEAD یا طرح Room). اکنون این کلاس صرفاً به‌عنوان نمای هماهنگ‌کننده (Actor/Transport/Governance Facade) عمل می‌کند.

### ماژول‌های استخراج‌شده، مافیا بدون راوی (فاز ۲۵) و ارتقای بصری (فاز ۲۶)
- `session/snapshot/SessionSnapshotBuilder.kt`: سازنده خالص و بدون اثر جانبی `LiveSessionUiSnapshot`.
- `session/social/SessionSocialManager.kt`: مدیریت actor-confined تاریخچه چت، واکنش‌های شناور، کل‌کل‌های رومیزی، انقضای TTL (`pruneExpired`) و کپی محافظتی در گترها.
- `session/games/SessionBotCoordinator.kt`: مدیریت actor-confined سرعت/تاخیر ربات، زمان‌بندی نوبت ربات (`isTurnReady`)، کول‌داون ایموت ربات و حذف قدیمی‌ترین کلیدهای `triggeredBotEmoteKeys` با سقف FIFO **۱۲۸**.
- `session/games/SessionGameCommandHandler.kt`: اعتبارسنجی، تولید `ActionId`، رمزگذاری باینری و صف‌بندی فرمان‌های هر ۱۲ بازی (۴۹ فرمان پیشین + **۷ فرمان جدید مافیا**: `acknowledgeMafiaRoleSeen`، `advanceMafiaDiscussion`، `castMafiaDayVote`، `finishMafiaDefense`، `castMafiaEliminationVote`، `submitMafiaNightAction`، `advanceMafiaMorningReport`).
- `session/runtime/SessionTimerCoordinator.kt`: محاسبه تایمرهای همگام‌شده (شامل `SyncedTimerKeys.MAFIA_PHASE`) و انقضای تایمرهای منطقی در رهبر.
- `session/games/lifecycle/CardGameBotPacing.kt`: زمان‌بندی مشترک تاخیر حرکت ربات در بازی‌های کارتی.
- **۹ درایور چرخه حیات بازی (`session/games/lifecycle/`):**
  - `DotsAndBoxesLifecycleDriver.kt`، `MenschLifecycleDriver.kt`، `UnoLifecycleDriver.kt`، `HaftKhabisLifecycleDriver.kt`، `ChaharBargLifecycleDriver.kt`، `HokmLifecycleDriver.kt`، `SpyLifecycleDriver.kt`، `CodenamesLifecycleDriver.kt` و **`MafiaLifecycleDriver.kt`** (جدید در فاز ۲۵).
- **فاز ۲۵ — «مافیا بدون راوی» (`game/mafia/*`, `ui/mafia/*`):**
  - ۵ تا ۱۲ بازیکن، نقش‌های مهروموم‌شده با HPKE، اقدامات شبانه هم‌اندازه مهروموم‌شده، گزارش‌های محرمانه کارآگاه و گذر خودکار مراحل راوی (`ROLE_REVEAL`، `DAY_DISCUSSION`، `DAY_VOTING`، `DEFENSE`، `ELIMINATION_VOTE`، `NIGHT_ACTIONS`، `MORNING_REPORT`).
  - اتصال به `SessionGateway`/`SessionGameCommandHandler` (۷ اکشن)، `SyncedTimerKeys.MAFIA_PHASE`، آزمون یکپارچه ۵ گره‌ای `MafiaLoopbackTcpIntegrationTest` و آزمون محرمانگی/بازیابی SQLite (`MafiaSqliteConfidentialityAndRecoveryRobolectricTest`).
- **فاز ۲۶ — کیت بصری مشترک میز بازی (`ui/components/GameTableVisuals.kt`):**
  - `GameTableAtmosphere`، `GameAtmosphericBackdrop`، `GameAtmosphereOverlay`، `GamePhaseTimerPill`، `CompactGamePhaseTimerPill`، `GameMomentBanner`، `HoldToRevealSecretCard`، `MatchVictoryHeader` و `Modifier.playableCardLift` (با انیمیشن‌های محدود و تست‌پذیر؛ بدون افزودن `rememberInfiniteTransition` — تنها مورد پیشین در `SyncedCountdown.kt:124` دست‌نخورده است).
  - اعمال‌شده روی **مافیا بدون راوی** و **۸ بازی اصلی**: فاز ۲۶A (`حکم`، `چهاربرگ`، `اونو`، `هفت خبیث`) و فاز ۲۶B (`منچ`، `نقطه و خط`، `جاسوس`، `کدنیمز`).
- **سخت‌سازی‌های هم‌زمانی و کیفیت:**
  - رد درخواست‌های بیرونی در `onActor()` بلافاصله پس از `isShutDown == true` با `CancellationException`، سقف FIFO **۲۵۶** برای `seenSocialEventIds` و مدیریت تمیز `CancellationException` در `leaveRoomGracefully()`.
  - رفع هشدار غیرضروری `report != null` در `MafiaPhasePanels.kt:1050` در جریان ممیزی نهایی (`compileReleaseKotlin` اکنون با **۰ هشدار**).

- **فاز ۲۷ — رفع اشکالات گیم‌پلی دستگاه واقعی و ریتم بازی‌های کارتی:**
  - رفع باگ آینه‌ای شدن لمس RTL در **منچ** با مختصات یکپارچه `LayoutDirection.Ltr` + `Alignment.TopStart` + `.absoluteOffset`.
  - رفع تراز راست‌چین کارت‌های وسط میز در **حکم** با چیدمان مرکزی LTR.
  - اصلاح ریتم حرکت ربات‌ها (`SLOW` / `NORMAL` / `FAST`)، برجسته‌سازی «آخرین حرکت» و افزودن نمایش نگهداشت کارت پایانی پیش از رفتن به صفحه نتایج (`rememberPostMatchResultsHold` و `PostMatchFinalCardHoldOverlay`) در حکم، چهاربرگ، اونو و هفت خبیث.
- **فاز ۲۸ — بازطراحی `HomeScreen`، `RoomLobbyScreen` و QR دعوت آفلاین:**
  - شبکه ۲×۲ بالایی در `HomeScreen` و کاتالوگ ۲×۲ به ترتیب محبوبیت برای ۱۲ بازی، به‌همراه ارتقای بصری `RoomLobbyScreen`.
  - مولد و کارت QR دعوت تمام‌کوتلین و بدون وابستگی خارجی مطابق ISO/IEC 18004 (نسخه‌های ۱ تا ۱۰، سطح تصحیح خطای M) در `RoomInviteQrCode`.
- **فاز ۲۹ — دورهمی تک‌گوشی آفلاین (`بازی روی یک گوشی` / Pass-and-Play):**
  - پشتیبانی اولیه آفلاین برای ۶ بازی (`mensch`، `dots_and_boxes`، `mafia`، `spy`، `khafashi`، `yogi`) — گسترش‌یافته به **۱۰ بازی** در فاز ۳۷C — با بازاستفاده مستقیم از `*StateMachine`ها و صفحات واقعی Compose.
  - استفاده از `PassAndPlaySessionController` و سپر حریم خصوصی (`PassDeviceHandoffOverlay`) با کلیدهای HPKE موقت درون‌حافظه‌ای (بدون هیچ تأثیر بر نشست‌های شبکه‌ای).
- **فاز ۳۰ (A و B) — بازطراحی بصری تمام‌برداری با `Compose Canvas`:**
  - **۳۰A:** بازطراحی **اونو** (کارت‌های بیضی مورب کلاسیک و دسته سه‌کارته) و **منچ** (تخته گردویی، مهره‌های براق سه‌بعدی و تاس لبه‌دار سه‌بعدی).
  - **۳۰B:** بازطراحی **اسم فامیل** (دفتر خط‌دار فارسی و مهر حرف)، **کدنیمز** (کارت‌های پرونده و مهر جاسوسی)، **یوگی** (کارت‌های رومیزی مصور) و **خفاشی** (فضای شبانه مهتابی و قاب‌های دقیق).
- **فاز ۳۱ — سطح هوش مصنوعی (`BotDifficulty`) و شخصی‌سازی زنده میز بازی:**
  - افزودن ۳ سطح قطعی و بذرپذیر `EASY` / `MEDIUM` / `HARD` به هر ۶ موتور ربات (`Hokm`، `ChaharBarg`، `Uno`، `HaftKhabis`، `Mensch` و `DotsAndBoxes`) همراه با `SessionBotCoordinator.currentBotDifficulty()`.
  - گسترش `AppPreferences` و `InGameQuickSettingsSheet` با `botDifficulty`، `tableThemeOverride` (با حفظ `VICTORY_GOLD` در صفحه نتایج)، `cardBackTheme` (`CLASSIC_PERSIAN` پیش‌فرض)، `largeCardMode`، سرعت، صدا و لرزش در گیم‌پلی، Pass-and-Play، `SoloAiGamePickerDialog` و `RoomLobbyScreen`.
- **فاز ۳۲ — سخت‌سازی انتشار، پاک‌سازی Lint و راستی‌آزمایی نهایی:**
  - تکمیل قواعد R8/ProGuard در `app/proguard-rules.pro` برای Tink shaded protobuf، `JamBaziDatabase`، `RoomRaftStorage`، `androidx.room.**` و `enum values()/valueOf()` در پکیج‌های `core`/`domain`/`session`/`game`.
  - رفع ایمن ۷ هشدار کد-محور Lint: `RedundantLabel` در `AndroidManifest.xml` و ۳ مورد `ApplySharedPref` + ۳ مورد `UseKtx` در `AndroidKeyStoreIdentityStore.kt` با `androidx.core.content.edit` (بدون تغییر رفتار دوام `commit()` در نوشتن‌های بحرانی کلید).
  - افزودن `clearSecrets()` روی `PassAndPlayMafiaDealer` و `PassAndPlaySpyDealer` و فراخوانی آن در `clearState()` / `clearSession()` برای پاک‌سازی کلیدهای HPKE موقت هنگام خروج از دورهمی تک‌گوشی.
- **فاز ۳۳A — دوام هم‌گام کلیدها، `PassAndPlayViewModel` و تایمرهای یکنواخت مافیا/جاسوس:**
  - بازگرداندن `commit()` هم‌گام و بررسی‌شده (همراه با `@SuppressLint("ApplySharedPref")` و توضیح علت) در `deleteIdentity()`، `deleteHpkeKeyPair()` و `createHardwareBackedEcdsaP256()` درون `AndroidKeyStoreIdentityStore.kt` برای جلوگیری از ریسک از دست رفتن حذف/متادیتای کلید با `apply()` غیرهم‌گام در فاز ۳۲.
  - انتقال `PassAndPlaySessionController` از `remember {}` به `PassAndPlayViewModel` با ذخیره تنها ۲ کلید غیرحساس در `SavedStateHandle` (`pnp_had_active_match`، `pnp_last_game_id`)، اعلان ایمن بازیابی پس از مرگ فرآیند (`pnp_process_death_notice`) بدون نشت راز و پاک‌سازی در `onCleared()`.
  - افزودن تیکینگ یکنواخت چرخه‌حیات‌محور (`repeatOnLifecycle(RESUMED)` با `SystemClock.elapsedRealtime()`) در `PassAndPlayHostScreen` و اجرای منقضی‌سازی قطعی و بدون تکرار ددلاین‌ها (`MAFIA_PHASE`، `SPY_DISCUSSION`، `SPY_VOTE`) در `PassAndPlaySessionController` با توقف تمیز در زمان قفل حریم خصوصی.
- **فاز ۳۳B — تفکیک بار QR دعوت، دیکودر مستقل ISO/IEC 18004 و سخت‌سازی CI:**
  - معرفی `sealed class RoomInviteQrPayload` (`CompactCode` در برابر `DirectEndpoint` با URI استاندارد `jambazi://join?host=...&port=...[&room=...]`) در `RoomInviteQrCode.kt`؛ برچسب و پیام کپی متمایز در `RoomLobbyScreen` و پنهان‌کردن دکمه QR هنگام نبود داده معتبر؛ ترجمه در `SessionViewModel.joinByManualCodeOrAddress` و راهنمای زنده پارس (`manual_join_parsed_hint`) در `CreateAndJoinRoomScreens`.
  - افزودن دیکودر مرجع کاملاً مستقل و بدون وابستگی خارجی ISO/IEC 18004 (`RoomInviteQrIndependentDecoderTest`) برای رمزگشایی و راستی‌آزمایی تمام نسخه‌های **۱ تا ۱۰** (همراه با آزمون خرابی بیت داده / سندروم RS، وارونه‌سازی بیت فرمت و متن UTF-8 فارسی).
  - اصلاح `.github/workflows/android-ci.yml`: جداسازی بررسی بدون امضای Release از ساخت امضاشده (گیت‌شده با `KEYSTORE_BASE64`، `STORE_PASSWORD`، `KEY_PASSWORD` و `keyAlias = "upload"`) و آپلود گزارش‌های XML/HTML آزمون‌ها با `if: always()`.

- **فاز ۳۴A — پروفایل آفلاین بازیکن، آمار، تاریخچه یکپارچه و دستاوردها:**
  - پیاده‌سازی `PlayerStatsAndAchievements.kt` و `PlayerProfileAndStatsScreen.kt` (سقف ۲۰۰ رکورد اخیر + شمارنده‌های مادام‌العمر در DataStore JSON بدون تغییر طرح Room) همراه با ۸ دستاورد آفلاین و ثبت خودکار مسابقات `SOLO_AI`، `LOCAL_NETWORK` و `PASS_AND_PLAY`.
  - اتصال به `HomeScreen`، `AppDestination`، `AppRoot`، `SessionViewModel`، `PassAndPlayViewModel` و `CompletedMatchRecordExtractor`.
- **فاز ۳۴B — رفع انتقال زنجیره برد، بنچمارک آماری و تنظیم تاکتیکی ۶ موتور ربات:**
  - افزودن `evictedTrailingWinStreak` (کلید `"ts"` با سازگاری عقب‌رو) به `PlayerLifetimeCounters` در `PlayerStatsAndAchievements.kt` تا زنجیره برد در مرز حذف رکورد ۲۰۰ام حفظ شود.
  - رفع باگ عدم قطعیت میان-JVM در `UnoBotAi.kt` (جایگزینی `e.card.hashCode()` با `e.card.color.ordinal * 41 + e.card.value.ordinal`) و تنظیم تاکتیکی سطوح `HARD` و `MEDIUM` در هر ۶ ربات (`DotsAndBoxes`، `Hokm`، `ChaharBarg`، `Uno`، `HaftKhabis`، `Mensch`) بدون شکستن تست‌های قطعی موجود.
  - افزودن مجموعه آزمون آماری خالص JVM (`BotDifficultyStatisticalBenchmarkTest` — ۶۰ بذر × ۲ جابه‌جایی صندلی = **۲٬۱۶۰ مسابقه واقعی**، ۰ حرکت غیرقانونی، **۶٫۸۹۶ ثانیه** در اجرای کامل و **۴٫۹۷ ثانیه** مستقل).
  - حذف بررسی اضافه `localPlayerId != null &&` در `CompletedMatchRecordExtractor.kt:129` برای حفظ `:app:compileReleaseKotlin` با **۰ هشدار**.
- **فاز ۳۵A — راهنمای سریع تصویری («آموزش سریع بازی») برای هر ۱۲ بازی:**
  - پیاده‌سازی `GameQuickGuideCatalog.kt` (۱۲/۱۲ بازی مطابق ماشین‌های وضعیت واقعی) و `GameQuickGuideSheet.kt` (مودال تمام‌فارسی RTL با نمودارهای `Compose Canvas`، گام‌به‌گام تعاملی و آزمونک تک‌سؤالی).
  - اتصال به `RoomLobbyScreen`، `PassAndPlaySetupSheet`، `InGameQuickSettingsSheet`، `LiveSessionScreen`، `PassAndPlayHostScreen` و `GameDetailScreen` با آیکون `Icons.AutoMirrored.Filled.MenuBook`.
- **فاز ۳۵B — ابزار هوشمند دورهمی (`Smart Party Organizer`):**
  - پیاده‌سازی `PartyOrganizerModels.kt` (کدک JSON فارسی UTF-8 بدون وابستگی برای ذخیره تا ۱۲ جمع در DataStore، موتور `PartyGamePickerEngine` بدون تکرار فوری و موتور قطعی `PartyShuffleEngine` برای بُر زدن و تیم‌بندی متوازن ۲ تا ۴ تیم).
  - پیاده‌سازی `PartyOrganizerSheet.kt` (تب «چه بازی‌ای بکنیم؟» متصل به آموزش سریع و شروع مستقیم + تب «قرعه‌کشی و تیم‌بندی» با افزودن/حذف بازیکن و کارت ذخیره درون‌صفحه‌ای بدون تداخل دیالوگ) و اتصال به `HomeScreen` (`home_party_organizer_button`)، `AppRoot`، `HomeViewModel` و `PassAndPlaySetupSheet` (`pnp_saved_rosters_row`، `pnp_shuffle_order_button`، `pnp_save_roster_button`).
  - نگه‌داشت بنرهای هشدار/حداقل بازیکن در `RoomLobbyScreen` مستقیماً زیر خلاصه بازی پیش از دکمه `lobby_quick_guide_button` تا چیدمان صفحه‌های باریک بدون جابه‌جایی حفظ شود.

- **فاز ۳۶A — ممیزی امنیت، ضدنشت و سخت‌سازی فریم‌بندی شبکه:**
  - اعتبارسنجی دقیق `UNEXPECTED_SEALED_CARD_KEYS` و `EMPTY_DEALER_REVEAL_ENVELOPE` در `MafiaStateMachine` و `SpyStateMachine`، صفرسازی بایت‌های `salt` در `clearSecrets()` (Pass-and-Play و درایورهای چرخه حیات)، و قفل فوری بدون انیمیشن سپر حریم خصوصی (`EnterTransition.None togetherWith ExitTransition.None`) در `PassAndPlayHostScreen`.
  - گاردهای طول قبل از تخصیص حافظه و رمزگشایی سخت‌گیرانه `UTF-8` (`CodingErrorAction.REPORT`) در `RaftRpcBinaryCodec`، `TransportWirePacketCodec`، `SecureFrameCodec`، `EncryptedSessionMessageCodec`، `LanDiscoveryPacketCodec`، `CompactJoinCode` (`MAX_INPUT_LENGTH = 256`)، `RoomInviteQrPayload` (`MAX_QR_INPUT_LENGTH = 512`) و `GameBinaryReader.readStringMap`.
  - افزودن `MafiaAndSpySecurityAuditTest` (**۴ آزمون**) و `NetworkFramingAndProtocolSecurityTest` (**۵ آزمون**).
- **فاز ۳۶B — پرچم اختیاری R8، اجرای واقعی `:app:minifyReleaseWithR8` و سخت‌سازی `proguard-rules.pro`:**
  - افزودن ویژگی Gradle `jambazi.enableMinify` (پیش‌فرض `false`) متصل به `isMinifyEnabled` و `isShrinkResources` در `buildTypes.release` داخل `app/build.gradle.kts` بدون تغییر در `applicationId`، وابستگی‌ها یا `signingConfigs`.
  - حذف `-dontwarn com.google.crypto.tink.**` غیرضروری و افزودن قواعد `keep` برای `enum` در پکیج‌های `governance`، `raft`، `security` و `transport` + قانون صریح `RaftLogEntryType { <fields>; }` (رفع شکاف واقعی `RaftRpcBinaryCodec.kt:188`).
  - اجرای موفق `:app:minifyReleaseWithR8 -Pjambazi.enableMinify=true`: بدون `missing_rules.txt`، `mapping.prt` (**۹٬۵۹۱٬۹۹۸ بایت**)، تک‌DEX `classes.dex` (**۸٬۷۰۲٬۷۹۲ بایت**).
- **فاز ۳۷A — بازطراحی واقعی دستگاه برای «اونو» و «هفت خبیث»:**
  - رفع کدر شدن رنگ کارت‌ها و پیاده‌سازی طراحی کلاسیک متل در **اونو** (بیضی مورب ۲۶- درجه، میز شعاعی بدون کادر، بادبزن تک‌ردیفه با `key(slotRef)`، نمایش بدون برش کارت‌های صندلی بالا در `TabletopTopPeripheralSeat` و رفع BiDi شمارش کارت/امتیاز).
  - انتقال **هفت خبیث** به فرش قرمز ایرانی مشترک (`bg_chahar_barg_crimson_carpet`)، اصلاح برچسب‌های فارسی (`راند ۱`، `برداشت کارت` / `۱۷ برگ`) و جای‌گذاری `specialTagFa` در پایین-وسط کارت.
  - اصلاح `SuspiciousIndentation` در `CardTabletopComponents.kt:233` و هم‌گام‌سازی انتظار اشتراک پس‌زمینه در `Phase19BackdropAndDealingTest.kt`.
- **فاز ۳۷B — اصلاحات واقعی دستگاه برای حکم، چهاربرگ، منچ، خفاشی، تنظیمات سریع و جزئیات بازی:**
  - **حکم (`HokmGameplayScreen.kt`):** جایگزینی اسکرول افقی با `FannedCardsRow` تک‌ردیفه و محاسبه عرض کارت بر اساس فرمول `W <= 2*available/(N+1) - 2dp` (عدم هم‌پوشانی مرکز لمس تمام ۱۳ کارت)، تغییر اتمسفر پیش‌فرض از `EMERALD_FELT (0.56f)` به `ROYAL_BURGUNDY (0.22f)`، حذف برش کارت‌های یار بالا، اجازه شکستن ۲ خطی نوار «آخرین حرکت» و افزودن کادرهای کم‌رنگ جایگاه‌های خالی وسط میز.
  - **چهاربرگ (`ChaharBargGameplayScreen.kt`):** حذف برش کارت‌های بالا، تفکیک `cb_wave_badge` به `دور ۱/۲` • `دست X` (رفع BiDi)، افزایش فاصله نشان سور از کارت امتیاز، کنتراست واضح برای دکمه غیرفعال «جمع (۰)» و تفکیک هایلایت آبی-فیروزه‌ای (`0xFF38BDF8`) «آخرین حرکت» از کادر طلایی انتخاب/جمع ۱۱.
  - **منچ (`MenschGameplayScreen.kt`):** انتقال `momentBannerInfo` به لایه شناور `zIndex(8f)` داخل باکس تخته برای حذف کامل پرش عمودی هنگام آوردن ۶ یا زدن مهره، با حفظ کامل مختصات لمس LTR.
  - **خفاشی (`KhafashiVisuals.kt`, `KhafashiGameplayScreen.kt`):** افزودن حاشیه بالای محتوا و کوچک/بالاتر بردن هلال ماه و بال برای عدم برخورد با حروف فارسی RTL، شفاف‌سازی متن «مأموریت بازشده: X از Y» و وسط‌چین‌سازی نوار بازیکنان.
  - **تنظیمات سریع و جزئیات بازی (`InGameQuickSettingsSheet.kt`, `GameDetailScreen.kt`, `AppRoot.kt`):** افزودن `navigationBarsPadding()` و فاصله انتهایی برای جلوگیری از برش ردیف آخر رنگ میز، و افزودن دکمه «بازی روی یک گوشی («نام بازی»)» (`game_detail_pass_and_play_button`) متصل به `PassAndPlaySetupSheet`.
- **فاز ۳۷C — گسترش Pass-and-Play آفلاین از ۶ به ۱۰ بازی:**
  - پیاده‌سازی رانرهای ماژولار `PassAndPlayCardAndCodenamesRunners.kt` (`SeatHandoffTracker` یکنواخت + `generateEphemeralPassAndPlayKeys`) با بازاستفاده از ماشین‌های وضعیت و صفحات واقعی فاز ۳۷A/37B: **کدنیمز** (`۴..۱۰` نفر، نمایش کلید سرگروه فقط در `SPYMASTER_CLUE` پس از بازگشایی و `null` سخت‌گیرانه در `OPERATIVE_GUESS`)، **اونو** (`۲..۸` نفر)، **هفت خبیث** (`۲..۶` نفر) و **چهاربرگ** (**دقیقاً ۲ یا ۴ نفر** با `allowedPlayerCounts = listOf(2, 4)` و اعتبارسنجی `IllegalArgumentException`).
  - حفظ کامل پرده حریم خصوصی آنی، صفرسازی `salt` در `clearSecrets()` و تأیید ثبت خودکار آمار مسابقه برای هر ۴ بازی در `PassAndPlayViewModel` و `CompletedMatchRecordExtractor` (بدون تغییر کد آمار).

- **فاز ۳۸A — تفکیک آمار دورهمی، ثبت ایمن مسابقه و دقت ظرفیت/بذر تصادفی:**
  - تفکیک انتساب نتیجه در `PlayerStatsAndAchievements.kt` و `CompletedMatchRecordExtractor.kt` با `MatchOutcomeAttribution` (`PERSONAL_WIN` / `PERSONAL_LOSS` / `GROUP_SHARED`)، شمارنده‌های جداگانه شخصی/دورهمی و سازگاری عقب‌رو با JSON قدیمی؛ اصلاح نمایش تاریخچه و ادغام معنایی `semantics(mergeDescendants = true)` روی نشان نتیجه در `PlayerProfileAndStatsScreen.kt`.
  - جایگزینی `collectLatest` با `collect` به‌همراه `Mutex` و `NonCancellable` در `PassAndPlayViewModel.kt` و `SessionViewModel.kt` تا ثبت آمار در خروج/شروع مجدد فوری از دست نرود یا تکرار نشود.
  - هم‌ترازسازی دقیق ظرفیت بازیکنان به تفکیک حالت اجرا در `SoloAiGamePickerDialog.kt`، `PartyOrganizerModels.kt` و `PartyOrganizerSheet.kt` (چهاربرگ تک‌نفره/تک‌گوشی فقط `{2, 4}`) و استفاده از بذر پیش‌فرض `SecureRandom` (`resolvePartyRandomSeed`) در ابزار دورهمی و `PassAndPlaySetupSheet`.
- **فاز ۳۸B — سخت‌سازی حذف `AndroidKeyStoreIdentityStore`، شفاف‌سازی مرز حافظه JVM و راستی‌آزمایی QR با ZXing:**
  - افزودن `KeyDeletionResult` و `AndroidKeyStoreProvider` در `AndroidKeyStoreIdentityStore.kt` برای تفکیک صریح «نبود ارائه‌دهنده `AndroidKeyStore` در JVM/Robolectric» (شامل `NoSuchProviderException` و `KeyStoreException` دارای علت `NoSuchAlgorithmException`) از خطای واقعی حذف یا باقی‌ماندن alias یتیم (`HardwareDeleteFailed`)؛ افزودن پوشش‌های `suspend` (`*OffMain`) روی `Dispatchers.IO` با حفظ دوام `commit()` هم‌گام و سازگاری کامل فراخوان‌های هم‌گام پیشین.
  - اصلاح ادبیات امنیتی در `docs/SECURITY.md` برای تفکیک صفرسازی آرایه‌های بایت خام (`seed`، `ephPriv`، `sharedSecret`، `salt`) از پاک‌کردن مرجع اشیای کپسوله‌شده Tink (`KeysetHandle` / `Ed25519Sign`) در حافظه JVM.
  - افزودن `testImplementation("com.google.zxing:core:3.5.3")` (بدون هیچ تغییر در وابستگی‌های تولیدی) و آزمون `RoomInviteQrZxingTest` (**۳/۳ موفق**؛ تأیید برابری دقیق رشته‌ای و بایتی کدهای فشرده `JB1-...`، متن UTF-8 فارسی و آدرس‌های مستقیم LAN توسط `QRCodeReader`).
- **فاز ۳۹A — موتور، امتیازدهی، سریال‌سازی و دوام DataStore «جام دورهمی»:**
  - پیاده‌سازی `PartyTournamentModels.kt` و `PartyTournamentEngine.kt` با بازاستفاده مستقیم از ظرفیت دقیق هر بازی در `PASS_AND_PLAY_GAME_SPECS` (`PassAndPlayGamePickerDialog.kt`) تا هیچ بازی ناسازگاری وارد ترکیب تورنمنت نشود، تولید ترکیب تصادفی پیش‌فرض با `java.security.SecureRandom` و محاسبه دقیق جدول امتیاز و رتبه‌بندی.
  - اتصال ذخیره‌سازی اتمی در `AppPreferencesKeys.kt`، `AppPreferences.kt`، `AppPreferencesRepository.kt`، `DataStoreAppPreferencesRepository.kt` و `InMemoryAppPreferencesRepository.kt` بدون هیچ تغییر در طرح Room یا وابستگی‌های Gradle.
- **فاز ۳۹B — رابط کاربری «جام دورهمی» و پل رفت‌وبرگشت Pass-and-Play:**
  - پیاده‌سازی `TournamentSharedUi.kt`، `TournamentRecordLegDialog.kt`، `PartyTournamentSetupScreen.kt` و `PartyTournamentHubScreen.kt` با بازاستفاده کامل از منطق فاز ۳۹A و افزودن مسیرهای `TournamentSetup` و `TournamentHub` در `AppDestination.kt`.
  - افزودن بنر ورود اختصاصی در `HomeScreen.kt` (`home_tournament_tile` و `home_tournament_active_badge` با `semantics(mergeDescendants = true) {}`، بدون تغییر شبکه ۲×۲ `RoomActionsGrid`) و اتصال کامل چرخه اجرا و بازگشت در `AppRoot.kt`، `HomeViewModel.kt`، `HomeUiState.kt`، `PassAndPlayViewModel.kt` (`lastFinishedMatchRecord` و `captureCurrentFinishedMatchRecord()`) و `PassAndPlayHostScreen.kt` (`isTournamentLeg`، `tournamentLegBadgeFa` و متن خروج «بازگشت به جدول جام»).

- **فاز ۴۰A — موتور خالص «پانتومیم»، بانک واژگان و کدک باینری `JBPM`:**
  - پیاده‌سازی `PantomimeModels`، `PantomimeWordBank` (**۲۴۰ عبارت فارسی یکتا و قابل اجرا** در ۸ دسته‌بندی × ۳ سطح دشواری ۱/۲/۳ امتیاز با تایمر هوشمند ۶۰/۹۰/۱۲۰ ثانیه)، `PantomimeCommandsAndCodec` (`JBPM` با بررسی سخت‌گیرانه طول و مرز)، `PantomimeStateMachine` و `PantomimeGamePlugin`.
- **فاز ۴۰B — رابط تئاتر، اثر هنری، راهنمای سریع و Pass-and-Play «پانتومیم»:**
  - افزودن `bg_card_pantomime.xml`، پس‌زمینه مخملی و نورافکن در `GameBackdropScaffold`، راهنمای سریع در `GameQuickGuideCatalog` / `GameQuickGuideSheet`، رابط کاربری ۶ مرحله‌ای RTL (`PantomimeVisuals`، `PantomimeGameplayScreen`)، و رانر `PassAndPlayPantomimeRunner` با پرده حریم خصوصی و دکمه مخفی پیش‌فرض مشاهده واژه توسط مجری؛ ثبت بازی #۱۳ در `DefaultGameRegistry` و بازی #۱۱ در `PASS_AND_PLAY_GAME_SPECS` و اتصال به «جام دورهمی» و ثبت آمار.
- **فاز ۴۰C — اتصال کامل LAN، آزمون TCP ۴ گره‌ای و جمع‌بندی انتشار:**
  - افزودن هوک‌های حداقلی LAN در `LiveSessionRuntimeController`، `SessionSnapshotBuilder`، `SessionTimerCoordinator` (`SyncedTimerKeys.PANTOMIME_TURN`)، `SessionGameCommandHandler`، `JamBaziSessionManager` و `SessionViewModel`، به‌همراه استخراج `LiveSessionScreenRoute` در `AppRoot.kt` برای ماندن زیر سقف بایت‌کد ۶۴KB و افزودن `PantomimeLanSessionTest` (۴ گره واقعی TCP).
  - رفع رگرسیون چیدمان `RoomLobbyScreen` (تفکیک `item("game_card")` از `item("game_summary_card")` برای حفظ دیدپذیری خلاصه بازی با ۱۳+ بازی روی صفحه‌های فشرده) و هم‌ترازسازی اسکرول در `HaftKhabisUiRobolectricTest`، `UnoUiRobolectricTest` و `ChaharBargUiRobolectricTest`، به‌همراه رفع ۲ هشدار Kotlin Release در `PantomimeGamePlugin.kt:30` و `PantomimeGameplayScreen.kt:633`.
- **فاز ۴۱A — موتور خالص «مار و پله» (`snakes_and_ladders`)، تخته ۱۰×۱۰، ربات و کدک `JBSL`:**
  - پیاده‌سازی `SnakesAndLaddersStateMachine`، `SnakesAndLaddersBoard` (هندسه مارپیچی ۱۰×۱۰، ۸ پله، ۸ مار و ۸ خانه ویژه مجزای `PARTY_CHALLENGE`: سپر ضد مار، تاس جایزه، جابه‌جایی تاکتیکی، توقف یک نوبت)، حالت‌های `CLASSIC` و `PARTY_CHALLENGE`، قوانین `BOUNCE_BACK` / `EXACT_STAY`، سوختن نوبت با سه ۶ پیاپی، ربات ۳ سطحی قطعی `SnakesAndLaddersBot` و کدک باینری سخت‌گیرانه `JBSL`.
- **فاز ۴۱B — رابط تخته ۱۰×۱۰، اثر هنری، راهنمای سریع، Solo-AI، Pass-and-Play و تورنمنت:**
  - افزودن `bg_card_snakes_and_ladders.xml`، پس‌زمینه رومیزی، راهنمای سریع ۱۴ بازی، تخته ۱۰×۱۰ قفل‌شده LTR با `Compose Canvas` (`SnakesAndLaddersVisuals`، `SnakesAndLaddersGameplayScreen` با بنر شناور `zIndex(8f)` و پنجره جابه‌جایی تاکتیکی)، `SoloSnakesAndLaddersSetupDialog`، `PassAndPlaySnakesAndLaddersRunner` و ثبت بازی #۱۴ در `DefaultGameRegistry`، #۱۲ در `PASS_AND_PLAY_GAME_SPECS` و #۷ در `SOLO_AI_GAME_OPTIONS` به‌همراه اتصال به «جام دورهمی» و ثبت آمار.
- **فاز ۴۱C — اتصال کامل LAN و آزمون TCP واقعی:**
  - افزودن هوک‌های حداقلی LAN در `LiveSessionRuntimeController`، `SessionSnapshotBuilder`، `JamBaziSessionManager`، `SessionViewModel`، `AppRoot` (`LiveSessionScreenRoute`) و خلاصه فارسی `RoomLobbyScreen` (`lobby_snakes_and_ladders_summary`)، رفع هشدار `!!` غیرضروری در `MenschStateMachineTest.kt:292` و افزودن `SnakesAndLaddersLanSessionTest` (آزمون ۲ گره TCP واقعی در حالت `PARTY_CHALLENGE` با `RollDice`، `ChooseSwapTarget`، همگرایی `MATCH_FINISHED`، استخراج آمار و بازگشت به لابی).
- **فاز ۴۲A — موتور خالص «حالت راوی اختیاری مافیا» (God-Mode):**
  - پیاده‌سازی `MafiaNarratorModels.kt` و `MafiaNarratorEngine.kt` برای ۵ تا ۱۲ بازیکن (توزیع متوازن پدرخوانده/مافیا/دکتر/کارآگاه/تک‌تیرانداز اختیاری/شهروند، بذر پیش‌فرض `SecureRandom` و بذر قطعی آزمون، عبور خودکار نقش‌های شبانه حذف‌شده، سقف خودنجاتی دکتر، استعلام منفی پدرخوانده برای کارآگاه، قانون خطای شلیک تک‌تیرانداز، تفکیک گزارش صبح عمومی و یادداشت محرمانه راوی، رأی‌گیری روز و تشخیص برنده) بدون تغییر در `MafiaStateMachine` بدون راوی، پروتکل‌های Raft/HPKE یا `LiveSessionRuntimeController`.
- **فاز ۴۲B — داشبورد راوی، انتخابگر حالت Pass-and-Play و پل آمار/تورنمنت:**
  - پیاده‌سازی داشبورد ۹ مرحله‌ای Noir-Crimson (`MafiaNarratorVisuals.kt` و `MafiaNarratorScreen.kt`) با کشوی نقش‌ها (`narrator_roles_peek_toggle`) و یادداشت محرمانه صبح (`narrator_private_notes_toggle`) پنهان به‌صورت پیش‌فرض، ادغام معنایی نشان نتیجه کارآگاه (`narrator_detective_result_badge`)، و رانر `PassAndPlayMafiaNarratorRunner.kt` (پرده حریم خصوصی هر صندلی در پخش نقش + یک پرده تحویل یک‌باره به راوی + گذر خودکار در عبور از استعلام کارآگاه + تایمر منطقی گفتگو/دفاعیه).
  - افزودن انتخابگر حالت مافیا در `PassAndPlaySetupSheet` (پیش‌فرض «بدون راوی (خودکار)»)، به‌روزرسانی نکته راهنمای سریع `"mafia"` در `GameQuickGuideCatalog.kt` و اتصال استخراج نتایج گروهی (`PASS_AND_PLAY` / `GROUP_SHARED`) به `CompletedMatchRecordExtractor` و `PartyTournamentEngine`.
- **فاز ۴۳A — موتور خالص «شعر یادت نره» (`sher_yadet_nare`)، بانک ۱۵۰ بیت و کدک `JBSY`:**
  - پیاده‌سازی `SherYadetNareModels`، `PersianPoetryBank` (**۱۵۰ بیت و ضرب‌المثل منظوم کلاسیک فارسی بدون کپی‌رایت** — ۵ مجموعه × ۳ سطح دشواری × ۱۰ بیت)، `SherYadetNareCommandsAndCodec` (`JBSY`)، `SherYadetNareStateMachine` (حالت `MISSING_WORD_CHOICE` ۳۰ ثانیه‌ای با راهنمای ۵۰/۵۰ و پاداش +۵ رگه برد، و حالت `PARTY_RECITE` ۴۵ ثانیه‌ای با راهنمای سرنخ و امتیازدهی داور)، ربات ۳ سطحی `SherYadetNareBot` و `SherYadetNareGamePlugin`.
- **فاز ۴۳B — رابط تذهیب، اثر هنری، راهنمای سریع ۱۵ بازی، Solo-AI #8 و Pass-and-Play #13:**
  - افزودن `bg_card_sher_yadet_nare.xml`، پس‌زمینه `ILLUMINATED_POETRY_DIVAN`، راهنمای سریع ۱۵ بازی، رابط فارسی RTL (`SherYadetNareVisuals.kt`، `SherYadetNareGameplayScreen.kt`)، `SoloSherYadetNareSetupDialog.kt` و `PassAndPlaySherYadetNareRunner.kt`؛ ثبت بازی #۱۵ در `DefaultGameRegistry`، #۸ در `SOLO_AI_GAME_OPTIONS` و #۱۳ در `PASS_AND_PLAY_GAME_SPECS` با اتصال به «جام دورهمی» و `CompletedMatchRecordExtractor`.
- **فاز ۴۳C — اتصال کامل LAN، تایمر همگام و آزمون TCP دو گره‌ای:**
  - افزودن هوک‌های حداقلی LAN و تایمر همگام در `SessionSnapshotBuilder.kt`، `SessionTimerCoordinator.kt` (`SyncedTimerKeys.SHER_YADET_NARE_TURN` و فرمان رهبرمحور `SherYadetNareCommand.ExpireTurnTimer`)، `LiveSessionRuntimeController.kt`، `JamBaziSessionManager.kt`، `SessionViewModel.kt`، `AppRoot.kt` (`LiveSessionScreenRoute`) و `RoomLobbyScreen.kt` (`lobby_sher_yadet_nare_summary`، مخفی‌سازی دکمه تنظیمات برای `sher_yadet_nare` و شبکه `chunked(4)` ۱۵ بازی).
  - افزودن `SherYadetNareLanSessionTest` (آزمون ۲ گره زنده `LiveSessionRuntimeController` روی TCP واقعی برای تایمر همگام، همگام‌سازی راهنما، انتخاب‌ها، همگرایی، استخراج آمار `PartyMatchRecord`/`PlayerMatchRecord` و بازگشت به لابی).

---

## ۴. آمار دقیق آزمون‌ها و CI

- **فایل‌های آزمون واحد/Robolectric (`app/src/test/`):** **۱۴۵ فایل `.kt`** — **۶۵۱** متد `@Test` (**۶۵۱/۶۵۱ موفق** در **۱۴۴ suite XML**، ۰ خطا، ۰ ناموفق، ۰ ردشده)
- **فایل‌های آزمون ابزارمند (`app/src/androidTest/`):** **۱ فایل `.kt`** — **۱** متد `@Test`
- **کامپایل Release (`:app:compileReleaseKotlin`):** **۰ خطا، ۰ هشدار** (`:app:compileReleaseJavaWithJavac`، `:app:mergeDexRelease`، `:app:lintVitalRelease` و `:app:assembleDebug` موفق؛ صفر وابستگی تولیدی جدید)
- **اجرای اختیاری R8 (`:app:minifyReleaseWithR8 -Pjambazi.enableMinify=true`):** **موفق** — `mapping.prt` (**۹٬۵۹۱٬۹۹۸ بایت**)، تک‌DEX `classes.dex` (**۸٬۷۰۲٬۷۹۲ بایت**)، `missing_rules.txt` ناموجود.
- **Android Lint (`:app:lintDebug`):** **۰ خطا، ۰ خطای بحرانی، ۷۷ هشدار غیربحرانی** (۰ هشدار جدید در فاز ۴۳ شامل `bg_card_sher_yadet_nare.xml`)
- **بررسی `rememberInfiniteTransition` در فاز ۴۳:** صفر مورد اضافه شده در `game/sheryadetnare/*`، `ui/sheryadetnare/*` و `PassAndPlaySherYadetNareRunner.kt`.
- **خروجی APK دیباگ:** `app/build/outputs/apk/debug/app-debug.apk` (**۵۱٬۴۷۶٬۴۶۲ بایت**)
- **CI (`.github/workflows/android-ci.yml`):**
  - اجرا: `:app:testDebugUnitTest :app:assembleDebug :app:lintDebug`
  - بررسی بدون امضای Release: `:app:compileReleaseKotlin :app:compileReleaseJavaWithJavac :app:mergeDexRelease :app:lintVitalRelease`
  - ساخت امضاشده Release (`:app:assembleRelease :app:bundleRelease`): تنها هنگام تأمین سکرت‌های `KEYSTORE_BASE64`، `STORE_PASSWORD` و `KEY_PASSWORD` (با `umask 077`، حذف خودکار keystore پس از اجرا و `keyAlias = "upload"`).
  - آپلود گزارش‌های XML و HTML آزمون‌های واحد با `if: always()` (موفقیت و شکست)، گزارش‌های Android Lint (`HTML`/`XML`/`TXT`)، `jambazi-debug-apk` و به‌صورت شرطی `jambazi-release-signed`.

---

## ۵. شکاف‌های شناخته‌شده و چک‌لیست پیش از انتشار عمومی

1. **`applicationId` نهایی‌شده (فاز ۶۸):** مقدار `applicationId` در `app/build.gradle.kts` به **`com.jambazi.app`** تغییر یافت (`namespace = "com.example"` بدون تغییر باقی ماند تا از جابه‌جایی پرریسک ایمپورت‌های `R` جلوگیری شود).
2. **کوچک‌سازی R8 فعال و تأییدشده (فاز ۶۸):** ساخت آفلاین `:app:assembleRelease` با R8 و Resource Shrinking با موفقیت کامل شد (`app-release.apk` = **۱۰٬۳۴۶٬۰۷۸ بایت / ۹.۸۷ MB**، `app-debug.apk` = **۳۳٬۰۵۶٬۲۲۲ بایت / ۳۱.۵۲ MB**). کتابخانه‌های `.so` موجود در `lib/` فقط شامل `libandroidx.graphics.path.so` و `libdatastore_shared_counter.so` (به‌صورت غیرفشرده برای هم‌ترازی صفحه ۱۶KB) هستند.
3. **سخت‌سازی سرور رله (فاز ۶۸):** سقف سراسری اتصالات (`maxTotalClients = 1500`)، سقف هر IP (`maxConnectionsPerIp = 16`)، محدودکننده پنجره لغزان برای تلاش‌های ناموفق پیوستن با cooldown و پاک‌سازی قطعی شمارنده‌ها در `finally` به `JamBaziRelayServer.kt` اضافه شد.
4. **سبزکردن CI و کش Robolectric (فاز ۶۸):** نرمال‌سازی `gradlew` به LF با `.gitattributes`، کش `~/.m2/repository/org/robolectric` و `~/.robolectric` در `.github/workflows/android-ci.yml`، محدودکردن workers به `--max-workers=2` با تلاش مجدد خودکار برای خطای موقت `HTTP 429`، و بررسی غیر‌امضاشده `:app:assembleRelease :app:lintVitalRelease`.
5. **امضای Release:** فایل `my-upload-key.jks` در مخزن وجود ندارد؛ بنابراین ساخت امضاشده (`:app:assembleRelease` / `:app:bundleRelease`) در CI نیازمند تنظیم GitHub Secrets شامل `KEYSTORE_BASE64`، `STORE_PASSWORD` و `KEY_PASSWORD` (همراه با `keyAlias = "upload"` تعریف‌شده در `app/build.gradle.kts`) است.
6. **آزمون دستگاه‌های فیزیکی متعدد:** آزمون شبکه واقعی چندگوشی (Wi-Fi/Hotspot/Bluetooth) با ۲ تا ۱۲ دستگاه واقعی خارج از محیط ابری است و باید پیش از انتشار عمومی کامل اجرا شود.

