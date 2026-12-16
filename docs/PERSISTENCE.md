# معماری لایه ذخیره‌سازی آفلاین «جمع‌بازی» (PERSISTENCE)

این سند جزئیات پیاده‌سازی‌شده در **فاز ۲** (Room + SQLite WAL + `PRAGMA synchronous = FULL` + DataStore Preferences) و مرز آن با فازهای آینده (۳ تا ۸) را مستند می‌کند.

## ۱. انتخاب فناوری و نسخه‌های دقیق

- **Room:** `2.7.0` (`room-runtime`, `room-ktx`, `room-compiler` با KSP `2.3.14` و `room-testing` برای آزمون‌های مهاجرت).
- **DataStore Preferences:** `1.1.7` (`androidx.datastore:datastore-preferences`).
- **عملکرد کاملاً آفلاین:** هیچ وابستگی ابری، شبکه یا حساب کاربری در این لایه وجود ندارد.

## ۲. طرح پایگاه‌داده Room (نسخه ۱) و مسیر صدور طرح

- **نام فایل پایگاه‌داده:** `jambazi_local.db` (در پوشه خصوصی `databases/` برنامه).
- **کلاس پایگاه‌داده:** `com.example.data.local.database.JamBaziDatabase` (`version = 1`, `exportSchema = true`).
- **مسیر صدور طرح تحت کنترل نسخه:** `app/schemas/com.example.data.local.database.JamBaziDatabase/1.json`.
- **شناسه درهم‌سازی طرح نسخه ۱ (`identityHash`):** `6d32317d88327accb028a16ff2f07c2e`.

### ۲.۱ جدول‌ها و روابط پیاده‌سازی‌شده (حداقل طرح موجه و برگشت‌پذیر)

1. **`local_player_profile` (`LocalPlayerProfileEntity`)**
   - کلید اصلی: `profile_id` (`INTEGER`, تک‌ردیفی با مقدار ثابت `1`).
   - ستون‌ها: `display_name_fa`، `avatar_token`، `created_at_epoch_ms`، `updated_at_epoch_ms`.
   - هدف: نگهداری نمایه نمایشی محلی بازیکن روی دستگاه (بدون کلید خصوصی رمزنگاری؛ کلیدهای هویتی در فاز ۵ صرفاً در `AndroidKeyStore` نگهداری می‌شوند).
2. **`saved_game_config_presets` (`SavedGameConfigPresetEntity`)**
   - کلید اصلی: `preset_id` (`INTEGER AUTOINCREMENT`).
   - ستون‌ها: `game_id`، `preset_name_fa`، `config_schema_version`، `is_default`، `created_at_epoch_ms`، `updated_at_epoch_ms`.
   - ایندکس‌ها:
     - یکتا: `index_saved_game_config_presets_game_id_preset_name_fa` روی `(game_id, preset_name_fa)`.
     - جست‌وجو: `index_saved_game_config_presets_game_id_is_default` روی `(game_id, is_default)`.
   - هدف: ذخیره پیش‌تنظیم‌های انتخابی کاربر برای پلاگین‌های بازی بدون تکرار فراداده ایستای `GameRegistry`.
3. **`saved_game_config_entries` (`SavedGameConfigEntryEntity`)**
   - کلید اصلی ترکیبی: `(preset_id, setting_key)`.
   - ستون‌ها: `preset_id`، `setting_key`، `setting_value`.
   - کلید خارجی: `preset_id -> saved_game_config_presets(preset_id)` با `ON DELETE CASCADE`.
   - ایندکس: `index_saved_game_config_entries_preset_id` روی `(preset_id)`.

### ۲.۲ موارد عمداً خارج از پایگاه‌داده در فاز ۲
- فراداده ایستای پلاگین‌ها (در `GameRegistry` می‌ماند).
- وضعیت موقت UI و ناوبری.
- جداول لاگ Raft، عضویت اتاق، وضعیت بازی‌های فعال یا پیش‌نویس‌های محلی فازهای ۳ تا ۶.

## ۳. مسئولیت DAOها، مخازن و تزریق وابستگی

- **DAOها (`data/local/dao/`):**
  - `LocalPlayerProfileDao`: مشاهده واکنش‌گرا (`Flow`), دریافت، `@Upsert` و حذف نمایه محلی.
  - `SavedGameConfigPresetDao`: کوئری‌های `@Transaction` روی `@Relation` (`SavedGameConfigPresetWithEntries`)، حذف آبشاری با FK، و متد `@Transaction savePresetWithEntries(...)` که پاک‌کردن پرچم پیش‌فرض قبلی، ثبت/به‌روزرسانی والد و جایگزینی رکوردهای فرزند را به‌صورت اتمیک انجام می‌دهد.
- **مرز مخازن (`domain/repository/` و `data/repository/`):**
  - مدل‌های دامنه (`LocalPlayerProfile`, `SavedGameConfigPreset`, `AppPreferences`) از موجودیت‌های Room جدا هستند.
  - کامپوزابل‌ها هرگز دسترسی مستقیم به Room یا DataStore ندارند.
  - تمام عملیات نوشتن/خواندن `suspend` در مخازن Room با `Dispatchers.IO` خارج از ترد اصلی اجرا می‌شوند.
- **تزریق وابستگی (`di/AppContainer.kt` و `JamBaziApplication.kt`):**
  - `DefaultAppContainer` نمونه‌های یکتای `JamBaziDatabase`، `DataStore`، `GameRegistry` و مخازن را به‌صورت تنبل (`lazy`) در طول عمر فرایند برنامه مدیریت می‌کند.

## ۴. پیکربندی دوام SQLite: WAL و `PRAGMA synchronous = FULL`

- در SQLite اندروید، حالت `journal_mode=WAL` در سرآیند فایل پایگاه‌داده ذخیره می‌شود، اما `PRAGMA synchronous` یک تنظیم **سطح اتصال (per-connection)** است و پیش‌فرض اندروید برای WAL برابر با `NORMAL (1)` است.
- برای جلوگیری از وابستگی به یک اجرای منفرد، کارخانه سفارشی `DurableWalSQLiteOpenHelperFactory` (بر پایه `FrameworkSQLiteOpenHelperFactory`) همراه با `.setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)` به `Room.databaseBuilder` تزریق شده است و موارد زیر را اعمال می‌کند:
  1. در `onConfigure(db)`: فعال‌سازی WAL، فعال‌سازی کلیدهای خارجی (`setForeignKeyConstraintsEnabled(true)`) و اجرای `PRAGMA synchronous = FULL` + `PRAGMA foreign_keys = ON`.
  2. پس از `onOpen(db)`: اعمال مجدد `PRAGMA synchronous = FULL` و `PRAGMA foreign_keys = ON`.
  3. هنگام دریافت `writableDatabase` و `readableDatabase` (در صورت نبودن داخل تراکنش فعال): اعمال مجدد `PRAGMA synchronous = FULL` و `PRAGMA foreign_keys = ON`.
- **تأیید اجرایی:** متد `JamBaziDatabase.readDurabilityStatus()` و آزمون `JamBaziDatabaseDurabilityAndDaoTest` روی پایگاه‌داده فایلی واقعی تأیید می‌کنند که `PRAGMA journal_mode == "wal"`، `PRAGMA synchronous == 2 (FULL)` و `PRAGMA foreign_keys == 1` در بازگشایی اولیه، پس از تلاش برای بازگردانی به `NORMAL` و پس از بستن و بازگشایی مجدد پایگاه‌داده برقرار هستند.
- **محدودیت‌های صادقانه پلتفرم:**
  - در `SQLiteConnectionPool` اندروید، تمام تراکنش‌های نوشتن و `checkpoint`ها از اتصال نوشتن اصلی عبور می‌کنند، اما اندروید callback عمومی جداگانه‌ای برای اتصال‌های خواندن داخلیِ استخر ارائه نمی‌دهد.
  - `PRAGMA synchronous = FULL` ریسک از دست رفتن تراکنش‌های تاییدشده پس از خاموشی ناگهانی را کاهش می‌دهد، اما **هیچ تضمینی در برابر خرابی سخت‌افزاری، کش حافظه فلش معیوب، فساد فایل‌سیستم یا سیستم‌عامل آسیب‌دیده ایجاد نمی‌کند**.

## ۵. راهبرد مهاجرت پایگاه‌داده (Migrations)

- فایل `JamBaziDatabaseMigrations` رجیستری مرکزی مهاجرت‌ها است (`CURRENT_SCHEMA_VERSION = 1`، بدون مهاجرت جعلی تولیدی در نسخه ۱).
- استفاده از `fallbackToDestructiveMigration()` و `fallbackToDestructiveMigrationOnDowngrade()` در `JamBaziDatabase` به‌طور کامل ممنوع است و در `JamBaziMigrationTest` با آزمون عدم پاک‌شدن داده هنگام ناسازگاری نسخه تأیید شده است.
- هر تغییر طرح آینده (فاز ۳ به بعد) مستلزم افزایش نسخه، ثبت آبجکت `Migration` صریح در `JamBaziDatabaseMigrations.ALL`، ذخیره فایل JSON صادرشده جدید در `app/schemas/` و افزودن آزمون مهاجرت در `JamBaziMigrationTest` است.
- مسیر مهاجرت واقع‌گرایانه `1 -> 2` (افزودن ستون `last_used_at_epoch_ms` و ایندکس متناظر روی پایگاه‌داده ایجادشده از فایل واقعی `1.json`) در `JamBaziMigrationTest` اجرا و بازگشایی آن تأیید شده است.

## ۶. لایه DataStore Preferences

- **فایل ذخیره‌سازی:** `datastore/jambazi_app_preferences.preferences_pb` (ساخته‌شده از طریق `Context.jamBaziPreferencesDataStore` به‌صورت singleton در سطح فرایند).
- **کلیدهای تایپ‌شده (`AppPreferencesKeys`):**
  - `theme_mode` (`String`, پیش‌فرض `AppThemeMode.SYSTEM`): متصل به `HomeViewModel` و انتخابگر پوسته در صفحه تنظیمات.
  - `sound_effects_enabled` (`Boolean`, پیش‌فرض `true`).
  - `haptics_enabled` (`Boolean`, پیش‌فرض `true`).
- **مقاومت در برابر خطا:** مقادیر نامعتبر/ناشناخته `theme_mode` بدون پرتاب استثنا به `AppThemeMode.SYSTEM` برمی‌گردند و خطای `IOException` هنگام خواندن، به `emptyPreferences()` و مقادیر پیش‌فرض ایمن تبدیل می‌شود.
- **مرز امنیتی DataStore:** هیچ گذرواژه، کلید خصوصی، راز نشست اتاق یا داده مخفی بازی در DataStore ذخیره نمی‌شود.

## ۷. انطباق با `STRICT_PRIVACY` و سیاست پشتیبان‌گیری اندروید

- فایل‌های ذخیره‌سازی ایجادشده در فاز ۲ و جایگاه آن‌ها:
  - `databases/jambazi_local.db` (و فایل‌های `-wal` / `-shm`): تحت دامنه `database` اندروید.
  - `files/datastore/jambazi_app_preferences.preferences_pb`: تحت دامنه `file` اندروید.
- در `AndroidManifest.xml` مقدار `android:allowBackup="false"` دست‌نخورده باقی مانده و هر دو فایل `res/xml/backup_rules.xml` (API 24..30) و `res/xml/data_extraction_rules.xml` (API 31+ برای هر دو بخش `cloud-backup` و `device-transfer`) تمامی دامنه‌ها (`root`, `file`, `database`, `sharedpref`, `external`) را به‌صورت صریح `<exclude>` می‌کنند؛ بنابراین نه پایگاه‌داده Room و نه فایل DataStore در پشتیبان ابری یا انتقال مستقیم دستگاه استخراج نمی‌شوند.
