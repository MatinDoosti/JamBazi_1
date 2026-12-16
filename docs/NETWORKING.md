# شبکه محلی کاملاً آفلاین، اتصال تولیدی و کنترلر نشست زنده «جمع‌بازی» (Phases 7A & 7B — NETWORKING)

این سند معماری لایه انتقال کاملاً آفلاین (`com.example.transport.*`)، تشخیص نشانی شبکه محلی (`LocalNetworkAddressProvider`)، مدیر نشست تولیدی (`JamBaziSessionManager`)، کنترلر تک‌نخی نشست زنده (`com.example.session.*`)، ماتریس مجوزهای اندروید (`API 24..36`) و چک‌لیست آزمون ۲ تا ۴ گوشی فیزیکی را مستند می‌کند.

## ۱. اصل معماری: ۱۰۰٪ آفلاین و بدون وابستگی اجباری به Play Services

- هیچ ترافیکی به اینترنت یا سرور ابری ارسال نمی‌شود؛ مجوز `INTERNET` صرفاً برای سوکت‌های محلی TCP روی Wi-Fi LAN و هات‌اسپات موبایل استفاده می‌شود.
- پروژه هیچ وابستگی کامپایلی به `Google Play Services` یا `Nearby Connections SDK` ندارد؛ بنابراین روی دستگاه‌های فاقد GMS (مانند گوشی‌های هواوی یا رام‌های سفارشی) بدون کرش کار می‌کند.
- **مرز امنیتی ساختاری (فاز ۵):** قالب بسته سیمی `TransportWirePacket` (`JBTW`) هیچ کدی برای پیام متن‌ساده Raft، حاکمیت یا بازی ندارد و صرفاً پیام‌های دست‌دادن (`ClientHello` / `ServerHello` / `ClientFinish`)، فریم‌های رمزنگاری‌شده `JBS1` (`AES-256-GCM`) و `KeepAlive` خالی را می‌پذیرد.

## ۲. لایه‌های انتقال آفلاین، تشخیص IPv4 محلی و اتصال تولیدی

| اولویت | لایه انتقال | پیاده‌سازی | کشف و پیوستن |
|---|---|---|---|
| **لایه ۱ (اصلی)** | `TCP_LAN` (Wi-Fi LAN / Mobile Hotspot / Local-Only Hotspot) | `TcpLocalPeerTransport` + `LengthPrefixedFrameStream` (`JBFW`, سقف ضد OOM برابر `MAX_WIRE_FRAME_BYTES`) | کشف دوگانه `AndroidNsdDiscoveryAdapter` (`_jambazi._tcp.`) + `UdpLanDiscoveryBeacon` (`JBD1`, پورت `45991`) + `LocalOnlyHotspotAdapter` + کد پیوستن فشرده `CompactJoinCode` (`JB1-...`) و آدرس مستقیم `IP:Port` |
| **لایه ۲ (پشتیبان رادیویی بدون وای‌فای)** | `BLUETOOTH_RFCOMM` (Bluetooth Classic RFCOMM) | `BluetoothRfcommTransport` (شناسه SDP ثابت `8c5b2e40-7f1a-4c9d-9e3b-4a7d6f2c1b0e`، همان فریم‌بندی `JBFW` و امنیت `JBS1`) | دستگاه‌های جفت‌شده + اتصال RFCOMM مستقیم با شکست تمیز در صورت خاموشی/نبود مجوز |
| **لایه ۳ (وابسته به سخت‌افزار)** | `WIFI_DIRECT` و `NEARBY_OPTIONAL` | `WifiDirectCapabilityAdapter` (`WifiP2pManager` + `FEATURE_WIFI_DIRECT`) و `OptionalNearbyAvailabilityProbe` (بررسی ایمن زمان اجرا بدون SDK اجباری) | انتخاب خودکار در `TransportSelector` (`AUTO`: `TCP_LAN -> WIFI_DIRECT -> BLUETOOTH_RFCOMM -> NEARBY_OPTIONAL`) به همراه انتخاب دستی کاربر |

- **تشخیص واقعی IPv4 محلی (`LocalNetworkAddressProvider` — فاز ۷B):** با اسکن رابط‌های فعال غیرحلقوی، رابط‌های هات‌اسپات (`ap*`/`swlan*`/`softap*`/`tether*`/`192.168.43.*`) را نسبت به وای‌فای (`wlan*`) و آدرس‌های محلی سایت در اولویت قرار می‌دهد و رابط‌های سیم‌کارت/VPN (`rmnet*`/`tun*`/`ppp*`/`lo`) را کنار می‌گذارد. در صورت نبود شبکه محلی، راهنمای فارسی روشن (اتصال به وای‌فای، روشن کردن هات‌اسپات یا انتخاب حالت بلوتوث) به کاربر نمایش می‌دهد.
- **اتصال تولیدی در `JamBaziSessionManager` (فاز ۷B):** متصل به `RoomRaftStorage` (`RaftLogDatabase` v2 با `WAL` + `synchronous=FULL`)، `AndroidKeyStoreIdentityStore`، `TransportOrchestrator`، `DefaultGameRegistry.create()` و مدیریت خودکار شروع/توقف `JamBaziSessionForegroundService`.

## ۳. مدل هم‌زمانی تک‌نخی (Single-Threaded Actor) و ساعت یکنواخت

- تمام خواندن/نوشتن‌های سوکت در `Dispatchers.IO` اجرا می‌شوند اما **تمام** پردازش‌های `SessionSecurityManager`، `RaftNode`، `RoomAndGameStateMachine`، `RoomGameCoordinator` و `LocalPrivateDraftController` به‌طور اکید روی یک نخ اختصاصی (`JamBazi-SessionActor-*`) در `LiveSessionRuntimeController` سریال‌سازی می‌شوند تا هرگونه رقابت داده (Data Race) ساختاری ناممکن باشد.
- زمان‌بندی‌ها و مهلت‌ها از `MonotonicSessionClock` (`SystemClock.elapsedRealtime()` در اندروید و `System.nanoTime()` در JVM) تغذیه می‌شوند و هرگز به ساعت دیواری وابسته نیستند؛ رهبر Raft در حلقه تیک منطقی به‌طور خودکار انقضای رأی‌گیری ۲۰ ثانیه‌ای پایان زودهنگام، تایمر اختیاری راند و پنجره جمع‌آوری پس از قفل را حل‌وفصل می‌کند.
- **باز شدن هم‌زمان و اتصال مجدد:** با شکست تساوی قطعی (`localPeerId < remotePeerId`)، تأخیر پشتیبان برای سمت ثانویه (`+500ms`) و گارد `SIMULTANEOUS_OPEN_TIEBREAKER` در `SessionSecurityManager`، اتصال مجدد همتای قبلاً پین‌شده دست‌دادن تازه `X25519` (محرمانگی پیش‌رو) اجرا می‌کند بدون اینکه دو سوکت هم‌زمان دچار cross-wiring شوند.
- **مالتی‌پلکس درون `JBS1` (`JBSM`):** پیام‌های `RaftRpc` (`JBR1`)، `PeerHelloMetadata`، `JoinClusterRequest` (پذیرش دو مرحله‌ای §4.1)، `ClientActionForward` (ارسال فرمان‌های پیرو به رهبر با `ActionId` یکتا) و `PeerDirectoryGossip` (ساخت مش کامل رمزنگاری‌شده) صرفاً پس از عبور همتا از `PeerAdmissionSecurityGate` مبادله می‌شوند.

## ۴. ماتریس مجوزهای اندروید (`API 24..36`) و سرویس پیش‌زمینه

| زیرسامانه | Android 7–10 (API 24–29) | Android 11 (API 30) | Android 12 (API 31–32) | Android 13–16 (API 33–36) |
|---|---|---|---|---|
| `TCP_LAN` (Wi-Fi / Hotspot) | فقط install-time (`INTERNET`, `ACCESS_WIFI_STATE`, `ACCESS_NETWORK_STATE`) | بدون مجوز runtime | بدون مجوز runtime | بدون مجوز runtime |
| `LOCAL_ONLY_HOTSPOT` / `WIFI_DIRECT` | بدون `FINE_LOCATION` جدید در مانیفست | بدون `FINE_LOCATION` | بدون `FINE_LOCATION` | `NEARBY_WIFI_DEVICES` (`neverForLocation`) |
| `BLUETOOTH_RFCOMM` | `BLUETOOTH` + `BLUETOOTH_ADMIN` (`maxSdkVersion="30"`) | `BLUETOOTH` + `BLUETOOTH_ADMIN` | `BLUETOOTH_SCAN` (`neverForLocation`), `BLUETOOTH_CONNECT`, `BLUETOOTH_ADVERTISE` | `BLUETOOTH_SCAN` (`neverForLocation`), `BLUETOOTH_CONNECT`, `BLUETOOTH_ADVERTISE` |
| `JamBaziSessionForegroundService` | `FOREGROUND_SERVICE` (`connectedDevice`) | `FOREGROUND_SERVICE` | `FOREGROUND_SERVICE` | `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_CONNECTED_DEVICE` + `POST_NOTIFICATIONS` |

- سرویس `JamBaziSessionForegroundService` غیرقابل صدور (`exported="false"`) با اعلان فارسی دائمی و دکمه صریح «پایان نشست» (`ACTION_STOP_SESSION`) است.

## ۵. چک‌لیست آزمون آفلاین روی ۲ تا ۴ گوشی فیزیکی (پیش از انتشار عمومی)

پیش از نصب گسترده یا افزودن بازی‌های فاز ۸+، نصب مستقیم `app-debug.apk` روی ۲ تا ۴ گوشی اندرویدی (حتی بدون سیم‌کارت/دیتا و در حالت هواپیما با وای‌فای/بلوتوث روشن) و اجرای ۵ سناریوی زیر توصیه می‌شود:

1. **آزمون مودم Wi-Fi مشترک (کشف خودکار NSD + UDP):**
   - هر ۲ تا ۴ گوشی به یک مودم Wi-Fi بدون اینترنت وصل شوند.
   - گوشی A «ساخت اتاق» را بزند و گوشی‌های B/C/D در صفحه «پیوستن به اتاق» اتاق را در فهرست کشف خودکار ببینند و با یک لمس متصل شوند.
2. **آزمون هات‌اسپات موبایل + کد پیوستن فشرده (`CompactJoinCode`):**
   - روی گوشی A هات‌اسپات موبایل (بدون دیتا) روشن شود؛ در لابی نشانی محلی (`192.168.43.1` یا معادل آن) و کد `JB1-...` کپی شود.
   - گوشی‌های B/C/D به هات‌اسپات وصل شوند و اگر multicast روی رام محدود بود، کد `JB1-...` یا `IP:Port` را دستی وارد کرده و متصل شوند.
3. **آزمون پشتیبان بلوتوث (`BLUETOOTH_RFCOMM`) بدون وای‌فای:**
   - وای‌فای و هات‌اسپات خاموش شود، دو گوشی از طریق تنظیمات اندروید با هم جفت (Pair) شوند، حالت انتقال روی «بلوتوث» قرار گیرد، مجوزهای `BLUETOOTH_CONNECT`/`BLUETOOTH_SCAN` تأیید و اتصال دوطرفه آزمایش شود؛ همچنین در صورت رد مجوز، نمایش بنر فارسی و کلید بازگشت به وای‌فای بدون کرش تأیید شود.
4. **آزمون امنیتی SAS و MITM (`KEY_MISMATCH`):**
   - هنگام اتصال دو گوشی، کد ۶ رقمی فارسی SAS در هر دو صفحه مقایسه شود؛ یک‌بار گزینه «رد و مسدودسازی» انتخاب و قطع فوری اتصال بررسی شود، سپس اتصال مجدد و «تأیید و اتصال» انجام شود.
   - پس از پاک کردن داده یک گوشی (تولید کلید هویت تازه در `AndroidKeyStore`) و تلاش برای اتصال مجدد با همان شناسه در تست کلید پین‌شده، نمایش هشدار قرمز `KEY_MISMATCH` و مسدودسازی fail-closed بررسی شود.
5. **آزمون سرتاسری «اسم فامیل» با ۲ بازیکن و استاپ هم‌زمان + پس‌زمینه:**
   - تنظیم `۲` راند و `stopThreshold = 2` (یا `1`) در شیت تنظیمات «اسم فامیل»، آماده شدن همه در حالت الف (Ready-Lock) یا شروع توسط میزبان در حالت ب.
   - نوشتن پاسخ‌های فارسی روی هر دو گوشی، فشردن دکمه «استپ!» و تأیید قفل هم‌زمان و جمع‌آوری خودکار پاسخ‌ها (`LOCKED_COLLECTING` -> `REVIEW_AND_SCORING`).
   - اصلاح امتیاز با چیپ‌های `{۰، ۵، ۱۰، ۲۰}`، تأیید امتیازها، مشاهده جدول نتایج راند/نهایی (`ROUND_RESULTS`/`MATCH_FINISHED`) و بازگشت تمیز به لابی.
   - آزمون قفل کوتاه صفحه (بررسی فعال ماندن اعلان فارسی `JamBaziSessionForegroundService`)، رأی‌گیری پایان زودهنگام (۲۰ ثانیه) و خروج باوقار رهبر Raft بدون قطع شدن بازی بازیکنان باقی‌مانده.
