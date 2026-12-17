# معماری فنی «جمع‌بازی» (JamBazi)

این سند منبع زنده معماری پروژه است و تصمیم‌های نهایی‌شده در فاز ۰ را همراه با مرز پیاده‌سازی هر فاز مستند می‌کند.

## ۱. هویت محصول و اصول پایه

- **نام رسمی فارسی برنامه:** جمع‌بازی (`app_name = جمع‌بازی`)
- **زبان و چیدمان:** تماماً فارسی (بدون رابط کاربری انگلیسی و بدون دکمه تغییر زبان)، با چیدمان راست‌به‌چپ اجباری (`LocalLayoutDirection provides LayoutDirection.Rtl`) مستقل از تنظیمات زبان دستگاه.
- **عملکرد کاملاً آفلاین:** بدون وابستگی به اینترنت، سرور ابری، حساب کاربری یا دانلود فونت و تصویر از شبکه. فونت فارسی `Vazirmatn` و دارایی‌های گرافیکی WebP به‌صورت محلی در APK قرار می‌گیرند.
- **سقف ظرفیت اتاق:** حداکثر **۱۲ بازیکن** (شامل سازنده اتاق و هماهنگ‌کننده فنی نامرئی). هر بازی می‌تواند سقف پایین‌تری درون بازه `۲..۱۲` تعریف کند.
- **پلتفرم هدف:** Android native با Kotlin، Jetpack Compose و Material 3 (`minSdk = 24`, `targetSdk = 36`, `namespace = com.example`, `applicationId = com.aistudio.jambazi.kqvmpx`).

## ۲. ساختار پیاده‌سازی‌شده در فاز ۱

در فاز ۱ تنها پوسته پایه فارسی و قرارداد ماژولار پلاگین‌ها پیاده‌سازی شده است:

- `com.example.core.util.PersianDigits`: تبدیل ارقام لاتین به ارقام فارسی (`۰-۹`) و قالب‌بندی بازه تعداد بازیکنان.
- `com.example.core.gameapi`:
  - `GameConstants`: سقف ۱۲ بازیکن، حداقل ۲ بازیکن، نسخه قرارداد پلاگین (`CORE_PLUGIN_CONTRACT_VERSION = 1`) و الگوی شناسه فنی بازی.
  - `GameCategory`: دسته‌بندی فارسی بازی‌ها.
  - `GameMetadata`, `PlayerLimitSpec`, `GameGuideFa`, `GameSettingSpec`, `SettingControlType`, `PluginCapability`, `PluginReleaseStatus`.
  - `GamePlugin`: قرارداد ماژولار پلاگین (فراداده، تنظیمات پیش‌فرض، اعتبارسنجی تنظیمات، مهاجرت نسخه پیکربندی، توصیفگر جایگاه‌های UI و قلاب‌های چرخه حیات).
  - `DrawableResourceValidator`: رابط مستقل از UI برای بررسی وجود واقعی منبع drawable کارت بازی در لایه اندروید (`AndroidDrawableResourceValidator`).
  - `PluginVerifier`: اعتبارسنج سخت‌گیرانه قرارداد پلاگین (بررسی شناسه، نسخه قرارداد، بازه ۲ تا ۱۲ نفر، تکمیل بودن راهنما و تنظیمات فارسی، بررسی وجود منبع تصویر از طریق `DrawableResourceValidator` در صورت تزریق، و بررسی اعتبار تنظیمات پیش‌فرض برای **تمامی** تعداد بازیکنان پشتیبانی‌شده از `minPlayers` تا `maxPlayers` با گزارش دقیق `affectedPlayerCount`).
  - `GameRegistry` و `DefaultGameRegistry`: ثبت اعتبارسنجی‌شده، جلوگیری از شناسه تکراری و فیلتر کردن فهرست عمومی فقط برای پلاگین‌های `PRODUCTION_READY`.
- `com.example.core.resources.AndroidDrawableResourceValidator`: بررسی ایمن وجود و نوع واقعی `drawable` بدون ایجاد کرش در زمان اجرا.
- `com.example.ui`:
  - `theme/`: پالت رنگی روشن و تیره، فونت ایستای تک‌وزنی محلی `Vazirmatn` (`R.font.vazirmatn` با `OS/2 usWeightClass = 400` و ثبت صادقانه تنها برای `FontWeight.Normal`)، شکل‌ها و `JamBaziTheme` با قفل RTL.
  - `components/`: `PhaseBoundaryDialog` و `SafeGameArtworkImage` (نمایش ایمن تصویر بازی همراه با جایگزین گرافیکی در صورت نامعتبر بودن شناسه منبع).
  - `home/`: `HomeUiState`، `HomeViewModel` و `HomeScreen` (بنر محلی WebP، دکمه‌های «ساخت اتاق» و «پیوستن به اتاق» با دیالوگ شفاف‌ساز فاز ۱، فهرست پویا و وضعیت خالی استاندارد).
  - `settings/`: `SettingsScreen` (انتخاب پوسته روشن/تیره/سیستم و اطلاعات آفلاین، بدون تغییر زبان، همراه با `BackHandler`).
  - `gamedetail/`: `GameDetailScreen` (صفحه خودتوصیف قوانین و تنظیمات فارسی آماده برای پلاگین‌های آینده).

## ۲.۱ سیاست پشتیبان‌گیری اندروید (Android Backup Policy — STRICT_PRIVACY)

پیش از ورود به فاز ۲ (ذخیره‌سازی محلی Room/DataStore) و فازهای امنیتی بعدی، سیاست «عدم پشتیبان‌گیری پیش‌فرض» روی تمام نسخه‌های پشتیبانی‌شده اندروید (`API 24..36`) اعمال شده است:

- **مانیفست (`AndroidManifest.xml`):** ویژگی `android:allowBackup="false"` فعال شده و فایل‌های صریح `@xml/backup_rules` و `@xml/data_extraction_rules` به برنامه متصل هستند.
- **اندروید ۷ تا ۱۱ (`res/xml/backup_rules.xml`):** تمامی دامنه‌ها (`root`، `file`، `database`، `sharedpref` و `external`) از پشتیبان‌گیری خودکار ابری مستثنا (`<exclude>`) شده‌اند.
- **اندروید ۱۲ به بالا (`res/xml/data_extraction_rules.xml`):** تمامی دامنه‌ها (`root`، `file`، `database`، `sharedpref` و `external`) هم در `<cloud-backup>` و هم در `<device-transfer>` مستثنا شده‌اند تا انتقال مستقیم بین دستگاه‌ها نیز داده‌های حساس را کپی نکند.
- **داده‌های محافظت‌شده (از فازهای ۲ به بعد):** پایگاه‌داده‌های Room، پیش‌نویس‌های خصوصی بازیکن، وضعیت مخفی بازی، کلیدها و keysetهای رمزنگاری و مواد امنیتی اتاق هرگز وارد پشتیبان ابری یا انتقال مستقیم دستگاه نمی‌شوند.
- **مرز امنیتی:** سیاست پشتیبان‌گیری اندروید صرفاً از استخراج خودکار از طریق سرویس‌های Backup و Device-to-Device Transfer جلوگیری می‌کند و **در برابر دستگاه‌های روت‌شده، دسترسی فیزیکی عمیق یا سیستم‌عامل آسیب‌دیده محافظت ایجاد نمی‌کند**.

## ۲.۲ پیش‌نیازهای ساخت و Gradle Wrapper

- پوشه ریشه شامل مجموعه کامل Wrapper رسمی Gradle `9.3.1` است: `gradlew` (اجرایی)، `gradlew.bat` (ویندوز)، `gradle/wrapper/gradle-wrapper.jar` و `gradle/wrapper/gradle-wrapper.properties`.
- پیکربندی `signingConfigs` در `app/build.gradle.kts` (`debugConfig` و `release`) به‌دلیل الزام سازگاری محیط میزبان بدون تغییر حفظ شده است؛ در ساخت‌های مستقل محلی بیرون از محیط میزبان، وجود فایل `debug.keystore` در ریشه پروژه (یا استفاده از پیکربندی امضای دیباگ محلی توسعه‌دهنده) مورد نیاز است. کلیدهای خصوصی و keystoreها هرگز در Git کامیت نمی‌شوند.

## ۲.۳ لایه ذخیره‌سازی آفلاین پیاده‌سازی‌شده در فاز ۲

جزئیات کامل در `docs/PERSISTENCE.md` آمده است. خلاصه اجزای اضافه‌شده در فاز ۲:

- **Room (`2.7.0`) + KSP (`2.3.14`):** پایگاه‌داده `JamBaziDatabase` (`version = 1`, `exportSchema = true`, صدور طرح به `app/schemas/com.example.data.local.database.JamBaziDatabase/1.json`) با سه جدول پایه: `local_player_profile`، `saved_game_config_presets` و `saved_game_config_entries` (با کلید خارجی `ON DELETE CASCADE` و ایندکس یکتا).
- **دوام SQLite:** کارخانه `DurableWalSQLiteOpenHelperFactory` همراه با `JournalMode.WRITE_AHEAD_LOGGING` برای اعمال پایدار `WAL`، `PRAGMA synchronous = FULL` و `PRAGMA foreign_keys = ON` روی چرخه اتصال و تأیید اجرایی از طریق `readDurabilityStatus()`.
- **مهاجرت غیرمخرب:** `JamBaziDatabaseMigrations` بدون هیچ `fallbackToDestructiveMigration()` و آزمون کامل با `MigrationTestHelper`.
- **DataStore Preferences (`1.1.7`):** `jambazi_app_preferences` (singleton) برای `theme_mode`، `sound_effects_enabled` و `haptics_enabled` با ادغام پایدار انتخاب پوسته در `HomeViewModel` و `SettingsScreen`.
- **تزریق وابستگی سبک:** `AppContainer` / `DefaultAppContainer` در `JamBaziApplication` با تفکیک کامل `domain/model`، `domain/repository` و `data/repository`.

## ۲.۴ موتور اجماع Raft و شبیه‌ساز قطعی خطا پیاده‌سازی‌شده در فاز ۳

جزئیات کامل در `docs/RAFT.md` مستند شده است. خلاصه اجزای اضافه‌شده در فاز ۳:

- **موتور خالص و مستقل از اندروید (`com.example.raft.*`):** پیاده‌سازی استاندارد Raft شامل نقش‌های `FOLLOWER`/`CANDIDATE`/`LEADER`، انتخابات با قید §5.4.1، قانون تعهد دوره جاری §5.4.2 و ثبت `NO_OP` در ابتدای رهبری، جایگزینی اتمیک پسوند متعارض، مرز صلاحیت رأی‌دهی (`voters` در برابر `nonVoters`)، یکتایی‌سازی فرمان‌ها (`ActionId` و `IdempotentActionExecutor`)، کدگذار باینری صریح `PayloadEnvelopeCodec`، و مرزهای صریح معوق `MembershipChangeBoundary` و `InstallSnapshot`.
- **ذخیره‌سازی دوگانه (`RaftStorage`):**
  - `InMemoryRaftStorage` (خالص Kotlin) همراه با ممیزی رخدادهای پایدارسازی و تزریق کرش پس از نوشتن.
  - پایگاه‌داده اختصاصی `RaftLogDatabase` (`jambazi_raft_log.db`, Room `version = 1`, `exportSchema = true`, صدور طرح به `app/schemas/com.example.data.local.raft.RaftLogDatabase/1.json`) و `RoomRaftStorage` با بازاستفاده از `DurableWalSQLiteOpenHelperFactory` فاز ۲ (`WAL` + `PRAGMA synchronous = FULL` + `foreign_keys = ON`) بدون دستکاری `JamBaziDatabase` فاز ۲.
- **شبیه‌ساز قطعی و راستی‌آزمای ایمنی (`com.example.raft.testing`):** `InMemoryFaultyTransport`، `DeterministicRaftCluster` و `RaftSafetyInvariantChecker` (پوشش ۹ ناوردای ایمنی در ۳۰ سناریوی هدفمند، آزمون‌های آشوب بذرپذیر ۳، ۵ و ۱۲ گره‌ای، و آزمون دوام/بازیابی Room WAL).

## ۲.۵ عضویت پویا (§4.1–4.2)، انتقال رهبری (§3.10) و حاکمیت اتاق پیاده‌سازی‌شده در فاز ۴

جزئیات کامل در `docs/RAFT.md` و `docs/GOVERNANCE.md` مستند شده است. خلاصه اجزای اضافه‌شده در فاز ۴:

- **تغییر عضویت تک‌سروری Raft (§4.1–4.2):** افزودن نوع مدخل `CONFIGURATION` و کدگذار باینری `ClusterConfigCodec` (`JBC1`) داخل `VersionedPayloadEnvelope`، فعال‌سازی فوری پس از append و بازگشت قطعی پس از کوتاه‌سازی، قید حداکثر یک تغییر تعهدنشده و پیش‌شرط تعهد `NO_OP` دوره جاری، جریان دو مرحله‌ای `AddNonVoter` -> همگام‌سازی (`isLearnerCaughtUp`) -> `PromoteToVoter`، خروج ایمن رهبر (§4.2.2)، مهار رأی‌خواهی مزاحم (§4.2.3) و اعمال سقف ۱۲ گره.
- **انتقال رهبری (§3.10):** افزودن `TimeoutNowRequest/Response` و `transferLeadership(targetId)` با توقف موقت پیشنهادها، همگام‌سازی سریع هدف، دور زدن کنترل‌شده `PreVote` و انصراف تمیز در تایم‌اوت.
- **حاکمیت اتاق خالص و قطعی (`com.example.governance`):** پیاده‌سازی `RoomGovernanceModels`، `RoomGovernanceCommand` + کدگذار باینری `RoomGovernanceCodec` (`JBG1`)، ماشین وضعیت قطعی `RoomGovernanceStateMachine` و هماهنگ‌کننده `RoomGovernanceCoordinator` با تفکیک کامل `technicalRaftLeaderId` از `humanHostPlayerId`، حالت الف (Ready-Lock)، حالت ب (ارتقای قطعی میزبان بر اساس `min(joinOrder)` / `min(playerId)`)، اتصال مجدد و رأی‌گیری اکثریت قاطع پایان زودهنگام (۲۰ ثانیه مهلت، ۳۰ ثانیه انتظار و بازمحاسبه پویا در خروج بازیکن).

## ۲.۶ امنیت محلی، رمزنگاری E2E و حریم خصوصی پیاده‌سازی‌شده در فاز ۵

جزئیات کامل در `docs/SECURITY.md` مستند شده است. خلاصه اجزای اضافه‌شده در فاز ۵:

- **وابستگی رمزنگاری معتبر:** افزودن `com.google.crypto.tink:tink-android:1.16.0` در کاتالوگ نسخه و `app/build.gradle.kts` (بدون هیچ رمزنگاری سفارشی).
- **هسته خالص و مستقل از اندروید (`com.example.security.*`):**
  - `SecurityModels` و `IdentityCryptoAndStore`: کلیدهای هویت بلندمدت `Ed25519` (Tink) و `ECDSA P-256` (`secp256r1` / `SHA256withECDSA`)، اشتقاق قطعی `PeerId` از کلید عمومی، مقایسه زمان‌ثابت `ConstantTime`، و مخزن اعتماد `PeerTrustStore` (TOFU + SAS Pinning با شکست بسته `KEY_MISMATCH`).
  - `HandshakeAndSasProtocol`: دست‌دادن ۳ پیامی احراز هویت متقابل (`ClientHello` / `ServerHello` / `ClientFinish`) با تبادل کلید موقت `X25519` (محرمانگی پیش‌رو و صفرسازی فوری اسرار موقت)، اشتقاق کلیدهای جهتی مجزا (`i2r`/`r2i`) و کد ۶ رقمی فارسی SAS از طریق `HKDF-SHA256` روی رونوشت کامل امضاشده.
  - `SecureFrameAndChannel`: قالب باینری قطعی `JBS1` با رمزنگاری احرازشده `AES-256-GCM` (`Tink AesGcmJce`), پنجره لغزان ضدبازپخش ۱۲۸ بسته‌ای (`SlidingWindowReplayFilter` با گارد خواندنی پیش از AEAD)، دفع بازتاب (`SecurityDirection`)، جداسازی اتاق/نشست و گارد سقف پیام/Nonce (`RekeyRequired`).
  - `PrivatePayloadSealer` و `PeerAdmissionSecurityGate`: بسته‌بندی `HPKE (RFC 9180)` (`DHKEM_X25519_HKDF_SHA256_HKDF_SHA256_AES_256_GCM`) مقید به `(roomId, purpose, recipientPeerId)` برای محموله‌های خصوصی لایه‌های ۲ و ۴، به همراه دروازه پذیرش خوشه/حاکمیت که هر همتای تأییدنشده، ردشده یا دارای `KEY_MISMATCH` را مسدود می‌کند.
  - `RaftRpcBinaryCodec` (`JBR1`) و `SecureFaultyTransportBridge`: انتقال رمزنگاری‌شده تمام ۱۰ پیام `RaftMessage` روی شبیه‌ساز خطای قطعی فاز ۳/۴.
- **آداپتور ذخیره‌سازی امن اندروید (`com.example.data.security.AndroidKeyStoreIdentityStore`):** پشتیبانی از نگهداری سخت‌افزاری مستقیم `ECDSA_P256` در `AndroidKeyStore` و پیچیدن `ED25519` با کلید اصلی AEAD در `AndroidKeyStore` (`AndroidKeystoreKmsClient`) همراه با AAD مقید به `alias` و سیاست عدم پشتیبان‌گیری `STRICT_PRIVACY`.

## ۲.۷ معماری ماژولار موتور بازی، کاتالوگ واقعی و «اسم فامیل» پیاده‌سازی‌شده در فاز ۶

جزئیات کامل در `docs/GAMES.md` مستند شده است. خلاصه اجزای اضافه‌شده در فاز ۶:

- **قرارداد توسعه‌پذیر موتور بازی (`com.example.game.core.*`):**
  - `EngineBackedGamePlugin<S, C>`، `GamePluginDescriptor`، `GameSessionStateMachine` و کدگذار سیمی `GameCommandWireCodec` (`JGM1` داخل `VersionedPayloadEnvelope` با نوع `jambazi/game-cmd`).
  - `RoomAndGameStateMachine` و `RoomGameCoordinator`: پل یکپارچه Raft + حاکمیت اتاق + موتور بازی (اشتقاق بذر ۳۲ بایتی قطعی از لاگ تعهدشده Raft، مدیریت `StartMatch`، خروج/قطع اتصال/بازگشت، رأی‌گیری پایان زودهنگام فاز ۴ و فرمان جدید `CompleteMatch` با کد عملیات `14` در `JBG1` برای بازگشت تمیز به لابی).
  - `HiddenStateSealerHook` و `HpkeHiddenStateSealerHook`: مرز پیش‌رو متصل به `PrivatePayloadSealer` (HPKE فاز ۵) برای بازی‌های آینده دارای وضعیت مخفی (جاسوس، اونو، اسم رمز، ۱۱ برگ).
  - `LocalPrivateDraftController`: پیاده‌سازی چرخه ۴ مرحله‌ای پیش‌نویس محلی خصوصی (`LOCAL_TYPING -> LOCK_FLUSHING -> COMMITTED_REVEALED -> CLEARED`).
- **نخستین پلاگین بازی واقعی — «اسم فامیل» (`com.example.game.esmfamil.*`):**
  - `PersianWordNormalizer` (الفبای استاندارد ۲۷ حرفی فارسی، نرمال‌سازی قطعی و پیشنهاد امتیاز پایه `{0, 5, 10, 20}`), `EsmFamilModels` (ستون‌های سفارشی، رتبه‌بندی مسابقه‌ای `1, 1, 3`), `EsmFamilBinaryCodec` (`JBF1`), `EsmFamilStateMachine` (قفل هم‌زمان استاپ با آستانه پویا، پنجره مهلت محدود منطقی، امتیازدهی `{0, 5, 10, 20}` در هر دو حالت `PLAYER_HOST` و `HOSTLESS_READY_LOCK`) و `EsmFamilGamePlugin` ثبت‌شده به‌عنوان `PRODUCTION_READY` در `DefaultGameRegistry.create()` همراه با تصویر محلی اختصاصی کارت بازی.

## ۲.۸ شبکه محلی آفلاین و کنترلر نشست زنده پیاده‌سازی‌شده در فاز ۷A

جزئیات کامل در `docs/NETWORKING.md` مستند شده است. خلاصه اجزای اضافه‌شده در فاز ۷A:

- **لایه انتقال چندبستری کاملاً آفلاین (`com.example.transport.*`):** قرارداد یکپارچه `LocalPeerTransport` و `TransportOrchestrator`، فریم‌بندی طول‌پیشوندی ضد OOM (`LengthPrefixedFrameStream` / `JBFW`) و بسته سیمی `TransportWirePacket` (`JBTW`: صرفاً Handshake + فریم `JBS1` + `KeepAlive` بدون امکان ساختاری ارسال متن‌ساده Raft/بازی)، `TcpLocalPeerTransport` (Wi-Fi LAN / Hotspot / Loopback)، کشف دوگانه `AndroidNsdDiscoveryAdapter` + `UdpLanDiscoveryBeacon` (`JBD1`) + `LocalOnlyHotspotAdapter` + کد پیوستن فشرده `CompactJoinCode` (`JB1-...` / `IP:Port`)، پشتیبان آفلاین `BluetoothRfcommTransport`، آداپتورهای `WifiDirectCapabilityAdapter` و `OptionalNearbyAvailabilityProbe` (بدون وابستگی GMS)، `TransportPermissionChecker` و `TransportSelector`.
- **کنترلر تک‌نخی نشست زنده و سرویس پیش‌زمینه (`com.example.session.*`):** `LiveSessionRuntimeController` روی یک نخ اختصاصی (Actor) متصل به `MonotonicSessionClock`، `SessionSecurityManager` (اجرای fail-closed فاز ۵، شکست تساوی هم‌زمان و اتصال مجدد X25519 برای کلید پین‌شده)، پیام‌های مالتی‌پلکس درون `JBS1` (`JBSM`)، خودکارسازی پذیرش دو مرحله‌ای §4.1، تخلیه خودکار `LocalPrivateDraftController` هنگام قفل دور و خروج باوقار رهبر (§3.10)، به همراه `JamBaziSessionForegroundService` (`connectedDevice`) و مجوزهای استاندارد Google Play در `AndroidManifest.xml`.

## ۲.۹ اتصال تولیدی اندروید و رابط کاربری زنده پیاده‌سازی‌شده در فاز ۷B

در فاز ۷B کل پشته فنی فازهای ۲ تا ۷A به لایه رابط کاربری فارسی RTL در Jetpack Compose متصل و به بسته APK مستقل و قابل نصب تبدیل شد:

- **تشخیص شبکه محلی و مدیریت نشست تولیدی (`LocalNetworkAddressProvider`, `JamBaziSessionManager`):**
  - `LocalNetworkAddressProvider` (در `com.example.transport`) رابط‌های غیرحلقوی فعال سیستم را اسکن می‌کند و با اولویت هات‌اسپات (`ap*`/`swlan*`/`softap*`/`tether*`/`192.168.43.*`) سپس وای‌فای (`wlan*`) و سپس IPv4 محلی سایت (با حذف `rmnet*`/`tun*`/`lo`) نشانی واقعی قابل تبلیغ و کد پیوستن `JB1-...` را تولید یا راهنمای فارسی آفلاین نمایش می‌دهد.
  - `JamBaziSessionManager : SessionGateway` (متصل در `DefaultAppContainer`) هر نشست را با `RoomRaftStorage` واقعی (`RaftLogDatabase` v2 با `WAL` + `synchronous=FULL`)، `AndroidKeyStoreIdentityStore`، `TransportOrchestrator` (`TcpLocalPeerTransport` + `CompositeLanDiscoveryBackend(AndroidNsdDiscoveryAdapter, UdpLanDiscoveryBeacon)` + `BluetoothRfcommTransport`)، `DefaultGameRegistry.create()` و مدیریت خودکار `JamBaziSessionForegroundService` (شروع هنگام ساخت/پیوستن، توقف تمیز در خروج امن یا دکمه «پایان نشست» اعلان) اجرا می‌کند.
- **صفحات و جریان‌های کامل Jetpack Compose فارسی RTL (`com.example.ui.session.*` و `com.example.ui.esmfamil.*`):**
  - `SessionViewModel` + مسیرهای ناوبری `CreateRoom`، `JoinRoom` و `LiveSession` متصل به `HomeScreen` و `GameDetailScreen`.
  - `PermissionsAndTransportUi`: انتخابگر حالت انتقال (`خودکار`/`وای‌فای و هات‌اسپات`/`بلوتوث`)، بنر وضعیت شبکه محلی و درخواست مجوز زمان اجرا (`RequestMultiplePermissions`) با بازگشت ایمن به وای‌فای/هات‌اسپات بدون کرش و بدون GMS.
  - `CreateRoomScreen` و `JoinRoomScreen`: ساخت اتاق (حالت الف یا ب، ظرفیت ۲..۱۲، نام نمایشی)، کشف خودکار اتاق‌های محلی و پیوستن دستی با کد `JB1-...` یا `IP:Port`.
  - `SecurityVerificationOverlays`: دیالوگ تأیید ۶ رقمی فارسی SAS (`PendingSasVerificationDialog`) و هشدار امنیتی قرمز شکست بسته `KEY_MISMATCH` (`KeyMismatchSecurityAlertDialog`).
  - `RoomLobbyScreen`: کپی تک‌لمسی کد پیوستن/IP، فهرست شرکت‌کنندگان با نشان‌های وضعیت و رهبر فنی/میزبان انسانی، Ready-Lock حالت الف، کنترل‌های اخراج/انتقال میزبانی حالت ب، دکمه تنظیمات بازی و دیالوگ تأیید خروج امن.
  - صفحات زنده «اسم فامیل»: `EsmFamilSettingsSheet` (`۱..۱۵` ستون، تعداد راند، آستانه استاپ و تایمر اختیاری)، `EsmFamilWritingScreen` (`WRITING` + قفل هم‌زمان `LOCKED_COLLECTING`)، `EsmFamilReviewAndScoringScreen` (چیپ‌های `{۰، ۵، ۱۰، ۲۰}` و تأیید امتیازها) و `EsmFamilScoreboardScreen` + `EarlyTerminationVoteBanner` (`ROUND_RESULTS`، `MATCH_FINISHED` و رأی‌گیری ۲۰ ثانیه‌ای پایان زودهنگام / کول‌داون ۳۰ ثانیه‌ای).
- **تعمیم چندبازی و پلاگین دوم «نقطه و خط» (فاز ۸ — `com.example.game.dotsandboxes.*` و `com.example.ui.dotsandboxes.*`):**
  - `DotsAndBoxesGamePlugin` (ثبت‌شده در `DefaultGameRegistry.create()` در کنار `EsmFamilGamePlugin` و تصویر `R.drawable.dots_and_boxes_card_1797366222876`، بدون هیچ تغییر در Raft، امنیت یا لایه انتقال).
  - `DotsAndBoxesStateMachine` و `DotsAndBoxesBinaryCodec` (`JBDB` = `0x4A424442` داخل `JGM1`/`JBE1`): موتور خالص Kotlin برای `۲..۶` بازیکن، صفحات `۴×۴` تا `۸×۸`، نوبت جایزه ۱ و ۲ خانه، تایمر منطقی اختیاری با Auto-Pass قطعی و رتبه‌بندی مسابقه‌ای (`1, 1, 3`).
  - تعمیم `LiveSessionRuntimeController`، `JamBaziSessionManager`، `SessionViewModel`، `RoomLobbyScreen` (انتخابگر بازی درون همان اتاق بدون قطع اتصال یا SAS مجدد + کنترل سقف بازیکن) و `LiveSessionScreen` (مسیریابی پویا بر پایه `activeGameId` به `DotsAndBoxesSettingsSheet`، `DotsAndBoxesGameplayScreen` و `DotsAndBoxesResultsScreen`).
- **خط‌لوله وضعیت مخفی HPKE و پلاگین سوم «جاسوس» (فاز ۹ — `com.example.game.spy.*`, `com.example.ui.spy.*`):**
  - `HiddenStateDistribution.kt` (`com.example.game.core`): زیرساخت قابل استفاده مجدد شامل `HiddenDealContext`، `SealedHiddenDealEnvelopeCodec` (`JBH1` = `0x4A424831`)، تعهد `HiddenStateCommitment` (`SHA-256`) و `HiddenStateDealer` برای توزیع محرمانه کارت‌های بازیکن بدون درج هیچ متن ساده‌ای در لاگ Raft، SQLite یا شبکه.
  - تبادل احرازشده کلید عمومی HPKE (`HpkeKeyBindingAuth` درون `JBSM` `PeerHelloMetadata` / `JoinClusterRequest` روی کانال `JBS1` با نگهداری رمزنگاری‌شده کلید خصوصی در `AndroidKeyStoreIdentityStore`)، بازگردانی هم‌تراز `helloReceivedFromPeers` در SAS نامتقارن و محافظ هم‌زمانی تولید قرعه `proposedSpyDealActionIds` در `LiveSessionRuntimeController`.
  - `SpyGamePlugin` (ثبت‌شده در `DefaultGameRegistry.create()` با تصویر `R.drawable.img_spy_game_1797365335240`)، `SpyLocationCatalog` (۳۲ مکان فارسی)، `SpyStateMachine` (`۳..۱۲` بازیکن، `DEALING_PENDING -> ROLE_REVEAL -> DISCUSSION -> VOTING/FINAL_VOTING -> SPY_GUESS -> ROUND_REVEAL -> MATCH_FINISHED`)، کدگذار `SpyBinaryCodec` (`JBSP` = `0x4A425350`) و رابط کاربری فارسی RTL (`SpySettingsSheet` و `SpyGameplayAndRevealScreens`).

- **پلاگین چهارم «کدنیمز» و حالت‌های کلاسیک/دوئت (فاز ۱۰ — `com.example.game.codenames.*`, `com.example.ui.codenames.*`):**
  - `CodenamesGamePlugin` (ثبت‌شده در `DefaultGameRegistry.create()` با تصویر `R.drawable.img_codenames_game_1797433966922`)، `CodenamesWordCatalog` (۲۲۰+ واژه فارسی + واژگان سفارشی)، `CodenamesStateMachine` (`CLASSIC_TEAMS` برای ۴..۱۲ نفر و `DUET_COOP` برای ۲..۴ نفر)، کدگذار `CodenamesBinaryCodec` (`JBCN` = `0x4A42434E`, ۱۳ فرمان)، مهروموم نقشه کلید با HPKE و تعهد `SHA-256` کارت‌به‌کارت، به همراه صفحات Compose (`CodenamesTeamSetupScreen`, `CodenamesBoardScreen`, `CodenamesSettingsSheet`).
- **ماژول دسته‌کارت مخفی مشترک و هسته پلاگین پنجم «اونو» (فاز ۱۱A — `com.example.game.carddeck.*`, `com.example.game.uno.*`):**
  - `com.example.game.carddeck.*`: موتور قابل استفاده مجدد `CardDeckHpkeEngine`، تعهد اسلات‌به‌اسلات و کل دسته `CardDeckCommitment` (`SHA-256`) و کدگذار باینری `CardDeckBinaryCodec` (`JBCD` = `0x4A424344`) برای بازی‌های کارتی مخفی.
  - `com.example.game.uno.*`: `UnoGamePlugin` (ثبت‌شده در `DefaultGameRegistry.create()` با تصویر `R.drawable.img_uno_game_1797435012738`)، `UnoStateMachine`، `UnoDealGenerator` و `UnoBinaryCodec` (`JBUN` = `0x4A42554E`, ۱۸ فرمان) برای ۲ تا ۱۰ بازیکن (۱۰۸/۲۱۶ کارت، حالت‌های `PARTY_STACKING` و `CLASSIC`)؛ به‌همراه چیدمان ۳ ستونی فشرده انتخاب‌گر ۵+ بازی در `RoomLobbyScreen`.
- **اتصال نشست زنده و رابط کاربری فارسی RTL بازی «اونو» (فاز ۱۱B و ۱۱C — `LiveSessionRuntimeController`, `SessionViewModel`, `com.example.ui.uno.*`):**
  - اتصال کامل `UnoGamePlugin` به `LiveSessionRuntimeController` (`driveUnoLifecycleOnActor` و نگهداری دست محرمانه در RAM)، `JamBaziSessionManager`، `SessionViewModel`، `RoomLobbyScreen`، `LiveSessionScreen` و `AppRoot`.
  - پیاده‌سازی رابط کاربری با الهام از `UNO!` متل با توکن‌های رنگی معنایی در `Color.kt` (`UnoSettingsSheet`، `UnoCardVisuals`، `UnoDialogsAndModals` و `UnoGameplayAndResultsScreens`) و نسخه‌های `FLIP`، `NO_MERCY` و `ALL_WILD` روی کدگذار `JBUN` v2.
- **ماژول دسته‌کارت استاندارد ۵۲ برگی و پلاگین ششم «هفت خبیث» (فاز ۱۲ — `com.example.game.carddeck.StandardPlayingCard`, `com.example.ui.carddeck.PlayingCardVisuals`, `com.example.game.haftkhabis.*`, `com.example.ui.haftkhabis.*`):**
  - `StandardPlayingCard.kt` و `PlayingCardVisuals.kt`: قرارداد مشترک ۵۲ کارتی (`PlayingSuit`/`PlayingRank`/`standardDeck52`/`doubleDeck104`) برای بازاستفاده مستقیم در «هفت خبیث» (فاز ۱۲) و «چهاربرگ» (فاز ۱۳).
  - `HaftKhabisGamePlugin` (ثبت‌شده در `DefaultGameRegistry.create()` با تصویر `R.drawable.img_haft_khabis_game_1797499963161`), `HaftKhabisStateMachine`, `HaftKhabisDealGenerator`, `HaftKhabisBinaryCodec` (`JBHK` = `0x4A42484B`) برای `۲..۱۰` بازیکن، ۶ کارت ویژه (`7/8/10/A/J/2`)، ضریب `2×` پایان با سرباز، فریاد «تک کارت!»، اتصال `driveHaftKhabisLifecycleOnActor` با نگهداری دست محرمانه صرفاً در RAM و صفحات فارسی RTL (`HaftKhabisSettingsSheet`، `HaftKhabisGameplayScreen`، `HaftKhabisResultsScreen`).
- **پلاگین هفتم «چهاربرگ / پاسور» (فاز ۱۳ — `com.example.game.chaharbarg.*` و `com.example.ui.chaharbarg.*`):**
  - `ChaharBargGamePlugin` (ثبت‌شده در `DefaultGameRegistry.create()` با تصویر `R.drawable.img_chahar_barg_1797504497974`، بازاستفاده مستقیم از `StandardPlayingCard` و `PlayingCardVisuals` و `CardDeckHpkeEngine`)، `ChaharBargStateMachine`، `ChaharBargDealGenerator`، `ChaharBargBinaryCodec` (`JBCB` = `0x4A424342`، ۷ فرمان) برای ۲، ۳ یا ۴ بازیکن (تیمی ۲ به ۲ ضربدری)، حالت‌های `CLASSIC_62`، `COMPETITIVE_104` و `OPEN_FACE` (چهاربرگ روباز)، جمع ۱۱، سور و امتیازدهی ۲۰ امتیازی (از جمله انتقال ۷ امتیاز خاج در تساوی ۳ نفره)، اتصال `driveChaharBargLifecycleOnActor` و صفحات فارسی RTL (`ChaharBargSettingsSheet`، `ChaharBargGameplayScreen`، `ChaharBargResultsAndDialogs`).

## ۳. قرارداد معماری پایدار برای فاز ۱۴+ (بازی هشتم «خفاشی» و بازی‌های آینده)

تصمیم‌های مصوب فاز ۰ هم‌اکنون در کد تولیدی فازهای ۱ تا ۱۳ پیاده‌سازی شده‌اند و به‌عنوان قرارداد پایدار برای فاز ۱۴ و افزودن بازی‌های آینده محفوظ می‌مانند:

### ۳.۱ دو حالت اداره اتاق (Governance Modes)
- **حالت الف (بدون میزبان انسانی — Mode A):** هماهنگ‌کننده فنی به‌طور نامرئی انتخاب می‌شود. برای جلوگیری از تعارض تنظیمات لابی از سازوکار **قفل آمادگی (Ready-Lock)** استفاده می‌شود: هر تغییر تاییدشده (committed) در تنظیمات لابی (از جمله تغییر بازی انتخاب‌شده)، وضعیت «آماده» همه بازیکنان را بازنشانی می‌کند و شروع مسابقه مستلزم دستیابی مجدد به شرط آمادگی است.
- **حالت ب (میزبان بازیکن — Mode B):** میزبان انسانی یکی از ۱۲ صندلی اتاق را اشغال می‌کند و نقش اداری او (`adminPlayerId`) کاملاً از نقش هماهنگ‌کننده فنی (`raftLeaderId`) جدا است. در صورت خروج دائمی میزبان، بازیکن متصل بعدی به‌صورت قطعی بر اساس کمترین `joinOrder` (و شکست تساوی با کمترین `playerId`) به میزبانی ارتقا می‌یابد.

### ۳.۲ پایان زودهنگام مسابقه
- نیازمند **اکثریت قاطع (Strict Majority)** اعضای واجد رأی: `yesVotes >= floor(E / 2) + 1` که در آن `E = |VotingMembers|`.
- مهلت رأی‌گیری ۲۰ ثانیه و دوره انتظار (cooldown) میان پیشنهادها ۳۰ ثانیه است.

### ۳.۳ اجماع، پایداری، امنیت و گسترش بازی‌ها
- **الگوریتم اجماع (فازهای ۳ و ۴):** Raft استاندارد مطابق مقاله Ongaro & Ousterhout شامل §5.4.1، §5.4.2 (`NO_OP`)، §4.1–4.2، §3.10 (Leadership Transfer)، §6.2 (CheckQuorum) و §9.6 (PreVote).
- **زمان‌بندی‌های هم‌تراز:** `heartbeat = 1s`، `CheckQuorum / minElectionTimeout = 4s`، بازه `electionTimeout = 4.0s..6.5s`، و `checkpoint = 5s`.
- **ذخیره‌سازی دوام‌پذیر (فازهای ۲ تا ۱۳):** SQLite با Room در حالت `WAL` و `PRAGMA synchronous = FULL` برای وضعیت پایدار و DataStore برای تنظیمات سبک کاربر.
- **حریم خصوصی سخت‌گیرانه (`STRICT_PRIVACY`):** تفکیک ۴ لایه داده (عمومی اجماعی، خصوصی بازیکن، پیش‌نویس محلی ۴ مرحله‌ای برای «اسم فامیل»، و محرمانه بازی مبتنی بر خط‌لوله `HPKE` + تعهد `SHA-256` در `HiddenStateDistribution.kt` و `CardDeckHpkeEngine`).
- **امنیت محلی (فازهای ۵ و ۹؛ `docs/SECURITY.md`):** کلید هویت و جفت‌کلید HPKE دستگاه در `AndroidKeyStore` (`ECDSA P-256` سخت‌افزاری، `Ed25519` و `HPKE_X25519` پیچیده‌شده با کلید اصلی AEAD)، دست‌دادن X25519 + HKDF-SHA256 + SAS، کانال E2E `AES-256-GCM` (`JBS1`) و بسته‌بندی `HPKE` (`Google Tink 1.16.0` / `JBH1` و `JBCD`).
- **انتقال آفلاین، چندبازی و کاتالوگ کامل ۷ بازی (فازهای ۷A تا ۱۳):** شبکه واقعی آفلاین، اتصال تولیدی `JamBaziSessionManager`، تغییر بازی درون همان اتاق و ۷ بازی کامل با گیم‌پلی زنده فارسی RTL («اسم فامیل»، «نقطه و خط»، «جاسوس»، «کدنیمز»، «اونو» با ۵ حالت، «هفت خبیث»، و «چهاربرگ / پاسور») آماده هستند؛ در فاز ۱۴ بازی هشتم **خفاشی (Biss 20)** و پس از آن بازی نهم **یوگی** اضافه می‌شوند.
