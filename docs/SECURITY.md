# معماری امنیت محلی و رمزنگاری «جمع‌بازی» (SECURITY — فاز ۵)

این سند مدل تهدید، انتخاب‌های رمزنگاری (مبتنی بر `Google Tink 1.16.0` و `AndroidKeyStore`)، چرخه حیات کلیدها، پروتکل دست‌دادن احراز هویت متقابل و تأیید مستقل SAS، فریم‌بندی AEAD و ضدبازپخش، بسته‌بندی HPKE محموله‌های خصوصی، دروازه پذیرش خوشه و مرز دقیق راستی‌آزمایی JVM/Robolectric در برابر دستگاه فیزیکی اندروید را مستند می‌کند.

---

## ۱. مدل تهدید و مرزهای اعتماد (Threat Model)

### ۱.۱ دشمنان و حملات تحت پوشش
«جمع‌بازی» کاملاً آفلاین و بر بستر شبکه‌های محلی غیرقابل‌اعتماد (Wi-Fi LAN، هات‌اسپات، Wi-Fi Direct، Nearby Connections و Bluetooth در فاز ۷) اجرا می‌شود. لایه امنیتی فاز ۵ در برابر دشمن شبکه فعال (Active Dolev-Yao Network Attacker) طراحی شده است:
- **شنود غیرفعال (Passive Eavesdropping):** ممانعت از خواندن پیام‌های Raft، حاکمیت اتاق و محموله‌های خصوصی بازی از طریق رمزنگاری سرتاسری `AES-256-GCM` و `HPKE`.
- **حمله میانی (MITM) و جعل هویت (Impersonation):** امضای دیجیتال هویت بلندمدت روی رونوشت کانونیکال کامل دست‌دادن + مقایسه برون‌باند رشته احراز هویت کوتاه (SAS) + قفل‌شدن کلید (TOFU + Pinning).
- **جایگزینی کلید ایستا (`KEY_MISMATCH`):** اگر همتایی که پیش‌تر برای یک `PeerId` یا `participantKey` پین شده است کلید عمومی متفاوتی ارائه کند، پروتکل به‌صورت **fail-closed** وارد وضعیت `KEY_MISMATCH` شده و هم دست‌دادن جدید و هم کانال‌های باز قبلی را فوراً مسدود می‌کند.
- **دستکاری، تزریق و کوتاه‌سازی فریم (Tampering / Truncation / Oversized DoS):** تمام فیلدهای سرایند (`JBS1`, نسخه، جهت، اتاق، نشست، فرستنده، گیرنده، شماره ترتیب) در AAD رمزنگاری احرازشده قفل شده‌اند؛ سقف صریح فریم (`1 MiB`)، بررسی بایت‌های اضافه و رد نسخه ناشناخته بدون کرش انجام می‌شود.
- **بازپخش، جابه‌جایی و بازتاب (Replay / Reorder / Reflection):** پنجره لغزان ۱۲۸ بسته‌ای (`SlidingWindowReplayFilter`)، کلیدهای جهتی مجزا (`i2r`/`r2i`) و بررسی صریح پرچم جهت (`SecurityDirection`).
- **تزریق بین‌اتاقی و بین‌نشستی (Cross-Room / Cross-Session Replay) و تنزل نسخه (Downgrade):** پیوند رمزنگاری `protocolVersion`، `roomId` و `sessionId` هم در رونوشت امضاشده دست‌دادن و هم در AAD فریم‌ها و کانتکست HPKE.
- **نفوذ همتای تأییدنشده یا ردشده به Raft:** دروازه امنیتی (`PeerAdmissionSecurityGate` و `SecureSessionChannel`) مانع رسیدن هر پیام از گره `UNVERIFIED`، `SAS_PENDING`، `REJECTED` یا `KEY_MISMATCH` به `RaftNode.onMessage` یا عضویت خوشه می‌شود.

### ۱.۲ خارج از دامنه تهدید (Explicit Non-Goals)
- دستگاه روت‌شده (Rooted)، سیستم‌عامل دستکاری‌شده، دیباگر متصل یا بدافزار دارای دسترسی سیستمی روی خود دستگاه بازیکن.
- حملات قطع سرویس فیزیکی/رادیویی (RF Jamming) در شبکه بی‌سیم محلی.
- پنهان‌کردن فراداده ترافیک (طول بسته و زمان‌بندی ارسال در شبکه محلی).

---

## ۲. اولیههای رمزنگاری (Cryptographic Primitives — Tink 1.16.0)

هیچ الگوریتم رمزنگاری سفارشی (homegrown crypto) پیاده‌سازی نشده است. تمام عملیات رمزنگاری از `com.google.crypto.tink:tink-android:1.16.0` و JCA استاندارد اندروید بهره می‌برند:

| کاربرد | الگوریتم و پیاده‌سازی | جزئیات فنی |
|---|---|---|
| هویت بلندمدت (گزینه ۱ — پیش‌فرض موتور) | `Ed25519` (`Tink Ed25519Sign` / `Ed25519Verify`) | بذر ۳۲ بایتی؛ در اندروید با کلید اصلی AEAD در `AndroidKeyStore` پیچیده می‌شود و هرگز به‌صورت متن ساده ذخیره نمی‌شود |
| هویت بلندمدت (گزینه ۲ — سخت‌افزاری مستقیم) | `ECDSA P-256` (`secp256r1` / `SHA256withECDSA`) | کلید خصوصی غیرقابل استخراج مستقیماً درون `AndroidKeyStore` (`API 24+`) |
| تبادل کلید موقت (Forward Secrecy) | `X25519` (`Tink X25519`) | جفت‌کلید تازه ۳۲ بایتی (RFC 7748 clamping) در هر نشست؛ رد کلید صفر و خروجی اشتراکی تمام‌صفر (low-order points) |
| اشتقاق کلید و SAS | `HKDF-SHA256` (`Tink Hkdf.computeHkdf("HMACSHA256", ...)`) | نمک `SHA-256(canonicalTranscript)` + برچسب‌های دامنه مجزا (`JAMBAZI-V1-I2R-AEAD`, `JAMBAZI-V1-R2I-AEAD`, `JAMBAZI-V1-SAS-TOKEN`) |
| رمزنگاری احرازشده کانال (E2E AEAD) | `AES-256-GCM` (`Tink AesGcmJce`) | کلید ۳۲ بایتی مجزا برای هر جهت، IV تصادفی ۱۲ بایتی و تگ احراز هویت ۱۶ بایتی روی AAD سرایند `JBS1` |
| بسته‌بندی محموله‌های خصوصی (لایه‌های ۲ و ۴) | `HPKE (RFC 9180)` (`Tink HybridConfig` — `DHKEM_X25519_HKDF_SHA256_HKDF_SHA256_AES_256_GCM`) | کپسوله‌سازی X25519 موقت تازه در هر فراخوانی با `contextInfo` کانونیکال مقید به `roomId`, `purpose`, `recipientPeerId` |
| مقایسه زمان‌ثابت | `MessageDigest.isEqual` (`ConstantTime`) | برای مقایسه کلیدها، `PeerId`، جادوی فریم و کد SAS |

---

## ۳. چرخه حیات کلید و نگهداری در `AndroidKeyStore`

1. **اشتقاق قطعی `PeerId`:** هر `PeerId` به‌صورت قطعی از `SHA-256("JAMBAZI-PEER-ID-V1" || algWireCode || len || canonicalPublicKey)` (۱۶ بایت اول به‌صورت hex با پیشوند `peer-`) ساخته می‌شود. سازنده `PeerPublicIdentity` این پیوند را به‌صورت fail-closed بررسی می‌کند تا جعل شناسه با کلید دیگر ناممکن باشد.
2. **ذخیره‌سازی تولیدی اندروید (`com.example.data.security.AndroidKeyStoreIdentityStore`):**
   - **حالت `ECDSA_P256`:** تولید مستقیم در `AndroidKeyStore` با `KeyGenParameterSpec` (`PURPOSE_SIGN | PURPOSE_VERIFY`, `DIGEST_SHA256`, منحنی `secp256r1`) بدون قابلیت استخراج کلید خصوصی.
   - **حالت `ED25519`:** تولید بذر ۳۲ بایتی از `SecureRandom`، پیچیدن فوری با کلید اصلی `AES-256-GCM` در `AndroidKeyStore` (`AndroidKeystoreKmsClient.getOrGenerateNewAeadKey("android-keystore://jambazi_identity_master_aead_v1")`) همراه با AAD مقید به `alias` و نوع الگوریتم (`JAMBAZI-ANDROID-IDSTORE-V1:<alias>:ED25519`)، صفرسازی بلافاصله بذر خام در حافظه (`seed.fill(0)`)، و ذخیره صرفاً ciphertext پیچیده‌شده و کلید عمومی در `SharedPreferences` خصوصی (`MODE_PRIVATE`).
   - **حفاظت `STRICT_PRIVACY` در برابر پشتیبان‌گیری:** مطابق `AndroidManifest.xml` (`android:allowBackup="false"`), `backup_rules.xml` و `data_extraction_rules.xml`، کل `sharedpref` و پایگاه‌داده‌ها از `cloud-backup` و `device-transfer` مستثنا هستند.
3. **پاک‌سازی اسرار موقت (Zeroization):**
   - کلید خصوصی موقت X25519 و `sharedSecret` بلافاصله پس از اشتقاق کلیدهای ترافیک و SAS با `.fill(0)` صفرسازی می‌شوند (`isEphemeralPrivateKeyZeroized() == true`).
   - در انقضای مهلت، رد SAS، خطای امضا یا بستن کانال (`closeAndZeroize()`), کلیدهای نشست و مواد موقت بلافاصله صفرسازی و دسترسی به کانال قفل می‌شود.

---

## ۴. پروتکل دست‌دادن احراز هویت متقابل و اشتقاق SAS

پروتکل ۳ پیامی در `HandshakeSession` (`HandshakeAndSasProtocol.kt`):
1. **`ClientHello` (آغازگر -> پاسخ‌دهنده):** `protocolVersion = 1`, `roomId`, `sessionId`, `initiatorIdentity`, `initiatorEphemeralPublicKey (X25519)`, `initiatorNonce (32B)`.
2. **`ServerHello` (پاسخ‌دهنده -> آغازگر):** بررسی نسخه/اتاق/نشست/کلید موقت و `PeerTrustStore`، تولید X25519 موقت و نانس ۳۲ بایتی، محاسبه `sharedSecret` و صفرسازی فوری `ephPriv`، ساخت رونوشت کانونیکال باینری، امضای `SHA-256("JAMBAZI-HANDSHAKE-V1-SERVER" || transcript)`، و اشتقاق کلیدهای جهتی و `SasCode`.
3. **`ClientFinish` (آغازگر -> پاسخ‌دهنده):** راستی‌آزمایی امضای پاسخ‌دهنده، محاسبه `sharedSecret` و صفرسازی فوری `ephPriv`، اشتقاق کلیدهای جهتی و `SasCode`، و امضای `SHA-256("JAMBAZI-HANDSHAKE-V1-CLIENT" || transcript || responderSignature)`.
4. **اشتقاق و نمایش SAS:**
   - ۳۲ بایت ماده SAS از `HKDF-SHA256(sharedSecret, SHA-256(transcript), "JAMBAZI-V1-SAS-TOKEN")` مشتق می‌شود.
   - ۴ بایت نخست به کد ۶ رقمی (`000000..999999`) تبدیل و با ارقام فارسی به قالب خوانای `۱۲۳-۴۵۶` نمایش داده می‌شود (`SasCode.toPersianDisplay()`)، به همراه ۸ کاراکتر هگز اثرانگشت (`fingerprintTokenHex`).
   - مقایسه زمان‌ثابت از طریق `matchesConstantTime()`.
5. **تأیید یا رد SAS و قفل اعتماد (TOFU + Pinning):**
   - پیش از `confirmSasMatch()` وضعیت همتا `SAS_PENDING` است و هرگونه تلاش برای ارسال/دریافت فریم محافظت‌شده با `PEER_UNVERIFIED` رد می‌شود.
   - `confirmSasMatch()` همتا را با وضعیت `VERIFIED` در `PeerTrustStore` پین کرده و `SecureSessionChannel` را آزاد می‌کند.
   - `rejectSasMismatch()` کلیدها را صفرسازی، همتا را `REJECTED` علامت‌گذاری و دست‌دادن‌های بعدی آن را مسدود می‌کند.
   - مهلت پیش‌فرض دست‌دادن ۳۰ ثانیه بر حسب ساعت منطقی (`RaftClock`) است (`TIMED_OUT` + صفرسازی خودکار).

---

## ۵. قالب فریم AEAD (`JBS1`), پنجره ضدبازپخش و سیاست سقف Nonce / Rekey

### ۵.۱ ساختار باینری قطعی `JBS1` (`SecureFrameCodec`)
- **سرایند احرازشده (AAD — Big-Endian):**
  - `magic[4] = "JBS1"` | `protocolVersion: UShort (1)` | `direction: Byte (1=I2R, 2=R2I)`
  - `roomId` (طول `Int` + UTF-8) | `sessionId` | `senderPeerId` | `receiverPeerId` | `sequenceNumber: Long (> 0)`
- **بدنه رمزنگاری‌شده:** `ciphertextLen: Int` | `Tink AES-256-GCM (12B IV || ciphertext || 16B tag)`
- **حدود ایمنی تجزیه:** `MAX_FRAME_SIZE_BYTES = 1 MiB`، `MAX_ID_LENGTH_BYTES = 256`، رد بایت‌های اضافه در انتهای فریم، رد نسخه ناشناخته (`UNSUPPORTED_PROTOCOL_VERSION`) و رد فریم کوتاه/ناقص (`MALFORMED_FRAME`).

### ۵.۲ پنجره لغزان ضدبازپخش (`SlidingWindowReplayFilter`)
- اندازه پیش‌فرض پنجره: **۱۲۸ بسته** (قابل پیکربندی در بازه `16..4096`).
- **گارد ضد DoS پنجره:** متد `checkSequence(seq)` کاملاً خواندنی است و پیش از رمزگشایی AEAD اجرا می‌شود. ثبت شماره ترتیب (`recordAccepted(seq)`) **صرفاً پس از تأیید کامل تگ احراز هویت GCM** انجام می‌گیرد؛ بنابراین فریم جعلی با `sequenceNumber = 999_999` هرگز نمی‌تواند پنجره را جلو ببرد.
- بسته‌های خارج از ترتیب درون بازه `[highestSeen - windowSize + 1 .. highestSeen]` دقیقاً یک‌بار پذیرفته می‌شوند؛ تکرار با `REPLAY_DETECTED` و بسته‌های قدیمی‌تر از لبه پنجره (`diff >= windowSize`) با `STALE_SEQUENCE_OUTSIDE_WINDOW` رد می‌شوند.

### ۵.۳ سیاست سقف Nonce و بازکلیدگذاری (Rekey Policy)
- هر `SecureSessionChannel` دارای شمارنده یکنواخت خروجی `outboundSequenceNumber` و سقف صریح `maxMessagesPerSession` (پیش‌فرض: `1_000_000L` پیام؛ بسیار پایین‌تر از مرز تصادف birthday برای IV تصادفی ۹۶ بیتی AES-GCM در Tink، که ریسک برخورد را بسیار کمتر از `2^-32` نگه می‌دارد).
- به محض رسیدن به سقف (`outboundSequenceNumber >= maxMessagesPerSession`)، متد `seal()` هیچ فریم جدیدی تولید نمی‌کند و نتیجه `FrameSealResult.RekeyRequired` برمی‌گرداند تا لایه انتقال پیش از ارسال پیام بعدی دست‌دادن X25519 تازه و `SessionId` جدید اجرا کند (همان‌طور که در `SecureFaultyTransportBridge` پیاده‌سازی شده است).

---

## ۶. بسته‌بندی HPKE محموله‌های خصوصی و ادغام با Raft / حاکمیت اتاق

- **`PrivatePayloadSealer`:** از `DHKEM_X25519_HKDF_SHA256_HKDF_SHA256_AES_256_GCM` (HPKE RFC 9180) برای محموله‌های خصوصی لایه ۲ (کارت/نقش مخفی بازیکن) و لایه ۴ (وضعیت محرمانه بازی) استفاده می‌کند. هر بسته‌بندی به `contextInfo = "JAMBAZI-HPKE-V1" || roomId || purpose || recipientPeerId` مقید است تا انتقال بین اتاق‌ها، نقش‌ها یا گیرندگان ناممکن باشد.
- **خط‌لوله واقعی توزیع وضعیت مخفی و تعهد افشا (فاز ۹ — `HiddenStateDistribution.kt`):**
  - **جفت‌کلید HPKE اختصاصی دستگاه و تبادل احرازشده:** هر بازیکن دارای جفت‌کلید HPKE `X25519` است که بخش خصوصی آن در `AndroidKeyStoreIdentityStore` به‌صورت رمزنگاری‌شده با کلید اصلی AEAD (همراه با AAD مقید به `alias` و الگوریتم `HPKE_X25519`) ذخیره می‌شود و هرگز به‌صورت متن ساده روی دیسک قرار نمی‌گیرد. کلید عمومی HPKE در قالب `HpkeKeyBindingAuth` با کلید هویت بلندمدت امضا شده و از طریق پیام‌های `PeerHelloMetadata` / `JoinClusterRequest` (`JBSM`) درون کانال احرازشده `JBS1` مبادله و در `PeerTrustStore` فقط پس از تأیید امضا و تطابق `PeerId` ثبت می‌شود.
  - **مهروموم هر کارت بازیکن و تعهد `SHA-256` (`JBH1`):** در آغاز هر راند، `HiddenStateDealer` یک بسته `SealedHiddenDealEnvelope` (`JBH1`) شامل مهروموم مجزای HPKE برای کارت هر بازیکن (`deal:<matchId>:r<round>`), بسته مهروموم‌شده برای پخش‌کننده جهت افشا و بازیابی کرش (`dealer-reveal:<matchId>:r<round>`), و تعهد `HiddenStateCommitment` (`SHA-256("JAMBAZI-HIDDEN-COMMIT-V1" || roomId || gameId || matchId || roundIndex || canonicalRevealPayload || salt)`) تولید و در لاگ Raft ثبت می‌کند. هنگام افشای پایان راند (`CommitRoundReveal`), تمامی گره‌ها به‌صورت قطعی تعهد `SHA-256` را در زمان ثابت راستی‌آزمایی می‌کنند تا پخش‌کننده نتواند پس از دیدن نتیجه راند، مکان یا جاسوس را تغییر دهد (Equivocation Resistance).
  - **مرز اعتماد واقعی P2P (Honest Dealer-RAM Boundary):** در معماری کاملاً آفلاین و بدون سرور میانی «جمع‌بازی»، گرهی که نقش پخش‌کننده فنی راند (رهبر فعلی Raft) را بر عهده دارد به‌طور موقت هنگام تولید قرعه در RAM خود کارت‌ها را می‌سازد و فوراً برای تک‌تک بازیکنان با HPKE مهروموم می‌کند؛ بنابراین در برابر شنود شبکه، بازرسی لاگ Raft، پایگاه‌داده SQLite (`raft_log_entries.encoded_envelope`) و هر پیرو دیگر محرمانگی کامل برقرار است، اما اگر سیستم‌عامل یا حافظه RAM خود دستگاه پخش‌کننده روت/آلوده شده باشد (§۱.۲)، این گره در همان راند به اسرار تولیدشده در حافظه موقت خودش دسترسی دارد. هر گونه دستکاری بعدی در زمان افشا به‌دلیل تعهد `SHA-256` متعهدشده در Raft ناممکن است.
  - **تضمین کارت‌به‌کارت در کدنیمز و دسته‌کارت مخفی در اونو، هفت خبیث و چهاربرگ (فازهای ۱۰ تا ۱۳) و تفکیک اطلاعات‌باز در خفاشی (فاز ۱۴):** در بازی «کدنیمز»، نقشه کلید ۲۵ کارت صرفاً با HPKE برای سرگروه‌ها (یا طرف‌های الف/ب در دوئت) مهروموم می‌شود و افشای هر تک‌کارت هنگام حدس با تعهد `SHA-256` مستقل همان خانه راستی‌آزمایی می‌گردد. در ماژول مشترک دسته‌کارت (`com.example.game.carddeck.*` — `JBCD`) و چرخه‌های زنده «اونو» (`driveUnoLifecycleOnActor`)، «هفت خبیث» (`driveHaftKhabisLifecycleOnActor`) و «چهاربرگ / پاسور» (`driveChaharBargLifecycleOnActor` با پخش موج‌به‌موج `CommitHandDeal` و `CommitWaveDeal` روی دسته‌کارت ۵۲ برگی `StandardPlayingCard`)، هر اسلات دسته‌کارت دارای نمک مستقل ۱۶..۶۴ بایتی و تعهد `SHA-256` (`JAMBAZI-DECK-SLOT-V1` و `JAMBAZI-DECK-FULL-V1`) است و دست اولیه، موج‌های بعدی ۴ کارتی، کشیدن کارت (`FulfillSealedDraw`)، جریمه‌های هدفمند و انباشتی، بازچینی دسته (`epoch`) و انتقال/چرخش دست ۷-۰ (`FulfillHandTransfer`) با کانتکست مجزا (`CardDeckContext`) روی HPKE صرفاً برای گیرنده مجاز مهروموم می‌شوند تا هیچ کارت پنهانی (حتی موج‌های آینده در «چهاربرگ») در لاگ Raft، جدول `raft_log_entries` SQLite یا شبکه به‌صورت متن ساده قرار نگیرد؛ همچنین دست‌های رمزگشایی‌شده (`localUnoHand`، `localHaftKhabisHand` و `localChaharBargHand`) صرفاً در حافظه RAM دستگاه نگه داشته شده و هنگام اتمام مسابقه، خروج یا بازگشت به لابی بلافاصله پاک‌سازی می‌شوند (تأییدشده با بازرسی بایت‌به‌بایت SQLite در `UnoSqliteConfidentialityAndRecoveryRobolectricTest`، `HaftKhabisSqliteConfidentialityAndRecoveryRobolectricTest` و `ChaharBargSqliteConfidentialityAndRecoveryRobolectricTest`). بازی هشتم «خفاشی» (`KhafashiGamePlugin`، کدگذار `JBKH`) به‌دلیل ماهیت اطلاعات‌باز گروهی خود صراحتاً با `requiresPrivateSealing = false` (`OpenInformationNoOpSealerHook`) روی همان کانال احرازشده و رمزنگاری‌شده `JBS1` + `Raft` اجرا می‌شود و هیچ تأثیری بر مرزهای HPKE بازی‌های مخفی پیشین نمی‌گذارد.
- **`RaftRpcBinaryCodec` (`JBR1`):** کدگذار باینری قطعی (Big-Endian) برای تمام ۱۰ نوع پیام `RaftMessage` جهت رمزنگاری کامل ترافیک اجماع درون `JBS1` بدون سریال‌سازی Java/Kotlin.
- **`PeerAdmissionSecurityGate` و `SecureFaultyTransportBridge`:** هیچ گره‌ای با وضعیت غیر از `VERIFIED` اجازه ارسال RPC به `RaftNode` یا ورود به عضویت پویا (§4.1) را ندارد.

---

## ۷. مرز صریح راستی‌آزمایی: JVM / Robolectric در برابر TEE / StrongBox دستگاه فیزیکی

| لایه | راستی‌آزمایی‌شده در JVM / Robolectric (فازهای ۵ تا ۱۴) | نیازمند آزمون روی دستگاه فیزیکی اندروید (خارج از محیط ابری بدون ADB) |
|---|---|---|
| موتور خالص پروتکل (`com.example.security.*`) و خط‌لوله HPKE (`HiddenStateDistribution` و `CardDeckHpkeEngine`) | **۱۰۰٪ آزموده‌شده و قطعی** (Ed25519، ECDSA P-256، X25519، HKDF-SHA256، AES-256-GCM، HPKE `JBH1` و `JBCD`، امضای `HpkeKeyBindingAuth`، تعهد `SHA-256`، SAS، TOFU/`KEY_MISMATCH`، ضدبازپخش، بازتاب، Rekey، ادغام Raft+حاکمیت+جاسوس+کدنیمز+اونو+هفت خبیث+چهاربرگ+خفاشی) | رفتار پروتکل باینری یکسان است؛ نیازمند آزمون کارایی در گوشی‌های واقعی میان‌رده/پایین‌رده |
| آداپتور `AndroidKeyStoreIdentityStore` (حالت `ED25519` و `HPKE_X25519`) | آزموده‌شده در Robolectric با تزریق `MasterKeyAeadProvider` (`AesGcmJce`): ذخیره رمزنگاری‌شده کلید هویت و جفت‌کلید HPKE در `SharedPreferences`، عدم ذخیره متن ساده، قید AAD به `alias`، رد دستکاری دیسک و بازیابی پس از ری‌استارت | تأیید واقعی تولید و نگهداری کلید اصلی `AndroidKeystoreKmsClient` (`android-keystore://jambazi_identity_master_aead_v1`) درون TEE/StrongBox و پایداری پس از ری‌استارت دستگاه |
| آداپتور `AndroidKeyStoreIdentityStore` (حالت `ECDSA_P256` سخت‌افزاری) | امضا و راستی‌آزمایی `secp256r1` (`SHA256withECDSA`) در JVM آزموده‌شده؛ خود ارائه‌دهنده سخت‌افزاری `AndroidKeyStore` در Robolectric وجود ندارد | آزمون کامل `KeyPairGenerator(..., "AndroidKeyStore")`، تأیید `KeyInfo.isInsideSecureHardware` (TEE/StrongBox) و امضای واقعی در API 24..36 |
| سیاست پشتیبان‌گیری (`STRICT_PRIVACY`) | مانیفست (`allowBackup=false`) و قواعد XML در Robolectric تأیید شده‌اند | بررسی عملی `bmgr` / Android Auto Backup و انتقال دستگاه-به‌دستگاه روی دستگاه واقعی |
