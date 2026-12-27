# راهنمای انتشار نسخه نهایی «جمع‌بازی» (Release Checklist — v1.5.0)

این سند راهنمای گام‌به‌گام امضای نسخه انتشار، ساخت APK/AAB با `applicationId = "com.jambazi.app"` (`versionCode = 6`, `versionName = "1.5.0"`), استقرار سرور رله آنلاین سخت‌سازی‌شده و آزمون میدانی روی گوشی واقعی اندروید است.

---

## ۱. راه‌اندازی امضای انتشار (یک‌بار برای کلید آپلود محلی)

1. ساخت کلید `upload` با RSA 2048 بیتی خارج از مخزن Git:
```powershell
keytool -genkeypair -v `
  -keystore C:\keys\jambazi-upload-key.jks `
  -alias upload `
  -keyalg RSA -keysize 2048 -validity 10000
```
2. ساخت فایل `keystore.properties` در ریشه پروژه (این فایل در `.gitignore` است و هرگز وارد Git نمی‌شود):
```properties
storeFile=C:/keys/jambazi-upload-key.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=upload
keyPassword=YOUR_KEY_PASSWORD
```
3. **معادل متغیرهای محیطی در CI:**
   - `KEYSTORE_PATH`
   - `STORE_PASSWORD`
   - `KEY_ALIAS` (پیش‌فرض: `upload`)
   - `KEY_PASSWORD`

---

## ۲. دستورهای ساخت نسخه انتشار (در دو اجرای مجزا)

> **هشدار مهم:** هرگز `:app:lintDebug` را در یک دستور مشترک با `:app:assembleRelease` یا `:app:bundleRelease` اجرا نکنید (به‌دلیل تداخل خروجی KSP در AGP).

1. **ساخت APK و AAB بهینه‌شده با R8 و Resource Shrinking:**
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "C:\Users\user\AppData\Local\Android\Sdk"
.\gradlew.bat :app:assembleRelease :app:bundleRelease --console=plain
```
   - خروجی‌های اندازه‌گیری‌شده فاز ۶۸:
     - `app/build/outputs/apk/release/app-release.apk` (`10,346,078` بایت / `9.87 MB`، بدون امضا در نبود keystore، R8 + Resource Shrinking فعال)
     - `app/build/outputs/apk/debug/app-debug.apk` (`33,056,222` بایت / `31.52 MB`)
     - کتابخانه‌های بومی داخل `lib/`: صرفاً `libandroidx.graphics.path.so` و `libdatastore_shared_counter.so` (به‌صورت غیرفشرده برای سازگاری با صفحات حافظه ۱۶KB)
   - **بایگانی حیاتی:** فایل `app/build/outputs/mapping/release/mapping.txt` را برای هر `versionCode` نگه دارید تا گزارش‌های خطای R8 قابل رمزگشایی باشند.

2. **اجرای مجزای Lint:**
```powershell
.\gradlew.bat :app:lintDebug --console=plain
```
   - باید با **۰ خطا** به پایان برسد.

---

## ۳. راه‌اندازی سریع سرور رله آنلاین (`JamBaziRelayServerCli`)

سرور رله بدون دانش (`JBRL`) هیچ دسترسی به متن ساده بازی ندارد و تمام رمزنگاری `HPKE / AEAD JBS1` در گوشی‌ها انجام می‌شود.

- **ساخت JAR مستقل (خالص JVM، `3.25 MB`):**
```powershell
.\gradlew.bat :app:packageRelayServerJar --offline --console=plain
```
  خروجی در `app/build/libs/jambazi-relay-server.jar` ساخته می‌شود.
- **اجرا و استقرار:** برای اجرای محلی یا استقرار تولیدی با **Docker + Nginx TLS stream** یا **systemd**، به [deploy/relay/README.md](../deploy/relay/README.md) مراجعه کنید.
- در اپلیکیشن (بخش **اتاق آنلاین ← کد ۶رقمی**)، نشانی را به شکل `tls://<your-domain>:7443` وارد کنید.

---

## ۴. چک‌لیست آزمون میدانی روی گوشی واقعی (نسخه R8)

- **اجرای سرد و پایداری:**
  - نصب تمیز APK بهینه‌شده با R8، اجرای سرد بدون کرش.
  - ذخیره و بازیابی تاریخچه Room و تنظیمات DataStore (`savedRelayEndpoint`، تم، صدا).
- **حالت‌های آفلاین:**
  - **تک‌نفره با هوش مصنوعی (۱۷ بازی):** شامل «کهربا» (با قوانین سفارشی فاز ۶۷)، «مونوپولی»، «شطرنج»، «نبرد دریایی»، «فوتبال انگشتی»، «بلوف»، «اطلاعات عمومی»، «گل یا پوچ»، «دبرنا» و «شعر یادت نره».
  - **بازی روی یک گوشی (۲۲ بازی):** صفحه حریم خصوصی بین نوبت‌ها و حالت راوی مافیا.
  - **راهنمای سریع تصویری (۲۴ بازی):** بررسی نمایش در تمام ۲۴ بازی ثبت‌شده.
  - **جام دورهمی:** بررسی رتبه‌بندی مسابقه‌ای (`1, 1, 3`) و سازگاری ۱۷ بازی ۲ نفره.
- **شبکه محلی (LAN Wi-Fi / هات‌اسپات):**
  - ساخت اتاق توسط میزبان، اسکن QR / کد پیوستن، تأیید کد SAS، همگام‌سازی نوبت رمزنگاری‌شده با HPKE، اتصال مجدد و اعلان سرویس پیش‌زمینه.
- **اتاق آنلاین اینترنتی (کد ۶رقمی):**
  - ساخت اتاق آنلاین ← کپی/اشتراک‌گذاری کد ۶رقمی ← پیوستن مهمان با اینترنت موبایل (با ارقام فارسی یا لاتین) ← اجرای یک دست کامل «تاجرشهر»، «مافیا» یا «شعر یادت نره» ← بستن تمیز اتاق.
