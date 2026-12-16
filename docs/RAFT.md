# موتور اجماع Raft، عضویت پویا و شبیه‌ساز قطعی خطا — «جمع‌بازی» (فازهای ۳ و ۴)

این سند معماری، رفتار پروتکل، عضویت تک‌سروری (§4.1–4.2)، انتقال رهبری (§3.10)، قراردادهای پایداری، شبیه‌ساز خطا، ناورداهای آزموده‌شده و مرزهای صریح موتور اجماع Raft را مستند می‌کند.

> **مرز صریح فاز ۴:** موتور Raft و لایه حاکمیت اتاق (`docs/GOVERNANCE.md`) کاملاً خالص (Pure Kotlin)، قطعی و مستقل از اندروید هستند و **هنوز لایه شبکه واقعی (فاز ۷)، امنیت Tink/SAS (فاز ۵)، UI تولیدی اتاق یا بازی‌های واقعی (فاز ۶+)** را شامل نمی‌شوند.

---

## ۱. ساختار پکیج‌ها و جداسازی لایه‌ها

- **`com.example.raft.model` (خالص Kotlin):**
  - `RaftNodeId`, `ActionId`
  - `RaftRole` (`FOLLOWER`, `PRE_CANDIDATE`, `CANDIDATE`, `LEADER`)
  - `ClusterMember`, `RaftClusterConfig` (با تفکیک صریح `voters` و `nonVoters`، توابع انتقال تک‌سروری، `MAX_CLUSTER_SIZE = 12` و محاسبه `quorumSize = voters.size / 2 + 1`) و مرز فعال `MembershipChangeBoundary`
  - `ClusterConfigCodec`: کدگذار/رمزگشای باینری قطعی (`JBC1`, Big-Endian) برای ذخیره پیکربندی خوشه درون `VersionedPayloadEnvelope` و کدگذاری متنی قطعی برای `RaftSnapshotMetadata`
  - `VersionedPayloadEnvelope` و `PayloadEnvelopeCodec` (قالب Big-Endian با هدر `JBE1`، محدوده نسخه پشتیبانی‌شده `1..2`، `CONTENT_TYPE_CONFIGURATION = "raft/cluster-config"`، `CONTENT_TYPE_GOVERNANCE_COMMAND = "jambazi/governance-cmd"`، رد نسخه ناشناخته/بایت ناقص/مخدوش با `PayloadEnvelopeCodecException` و متد ایمن `decodeResult`)
  - `RaftLogEntryType` (`NO_OP`, `COMMAND`, `CONFIGURATION`), `RaftLogEntry`, `RaftHardState`, `RaftSnapshotMetadata`
  - `RaftMessage`: `PreVoteRequest/Response`, `RequestVoteRequest/Response` (شامل پرچم `isLeadershipTransfer`), `AppendEntriesRequest/Response`, `TimeoutNowRequest/Response` (§3.10)، و مرز معوق `InstallSnapshotRequest/Response`
- **`com.example.raft.storage` (خالص Kotlin):**
  - قرارداد `RaftStorage` (شامل `loadAppliedActionIds`، `recordAppliedAction` و `runAtomically`)
  - `InMemoryRaftStorage` با تاریخچه ممیزی رخدادهای پایدارسازی (`PersistenceEvent`) و قلاب‌های تزریق کرش پس از نوشتن پایدار
- **`com.example.raft.transport` (خالص Kotlin):**
  - قرارداد `RaftTransport`
- **`com.example.raft.core` (خالص Kotlin):**
  - `RaftClock` / `LogicalClock`, `RaftRandom` / `SeededRaftRandom`
  - `RaftTimingConfig` (`heartbeatIntervalMs = 1000`، `minElectionTimeoutMs = 4000`، `maxElectionTimeoutMs = 6500`، `enablePreVote = true`، `enableCheckQuorum = true`، `learnerCatchUpMaxLagEntries = 0`، `leadershipTransferTimeoutMs = 4000`، `maxClusterSize = 12`)
  - `RaftStateMachine` (شامل پرچم `isDurableStateMachine` برای تفکیک ماشین وضعیت پایدار از بازپخش فرّار)، `AppliedCommandRecord`, `IdempotentActionExecutor`
  - `ProposalResult`, `MembershipChange`, `MembershipChangeResult`, `LearnerCatchUpStatus`, `LeadershipTransferResult`
  - `RaftNode`: ماشین وضعیت کامل Raft شامل §5.2، §5.4.1، §5.4.2، §4.1–4.2، §3.10، `PreVote` (§9.6) و `CheckQuorum` (§6.2)
- **`com.example.raft.testing` (خالص Kotlin):**
  - `InMemoryFaultyTransport`, `DeterministicRaftCluster` (با پشتیبانی از `addNode`، تغییر عضویت پویا، انتقال رهبری و تزریق ماشین وضعیت دلخواه), `RaftSafetyInvariantChecker` (۱۰ ناوردای ایمنی)
- **`com.example.data.local.raft` (آداپتور Room/SQLite — کاملاً جدا از موتور خالص):**
  - `RaftLogDatabase` (`jambazi_raft_log.db`, `version = 2`, `exportSchema = true`, طرح‌های `1.json` و `2.json` + `MIGRATION_1_2`) و `RoomRaftStorage` با تراکنش‌های صریح SQLite، `WAL` و `PRAGMA synchronous = FULL` (مدخل‌های `CONFIGURATION` و `GOVERNANCE` بدون نیاز به تغییر طرحواره جدید مستقیماً از طریق `RaftLogEntryEntity` و `PayloadEnvelopeCodec` ذخیره می‌شوند).

---

## ۲. مدل وضعیت و قواعد پایدارسازی (Durability Ordering)

### ۲.۱ وضعیت پایدار و فرّار
- **وضعیت پایدار (`RaftHardState` + لاگ + فراداده اسنپ‌شات + `raft_applied_actions`):**
  - `currentTerm`، `votedFor`، `durableCommitIndex`
  - مدخل‌های لاگ (`NO_OP`، `COMMAND`، `CONFIGURATION`)
  - `RaftSnapshotMetadata` (`lastIncludedIndex`, `lastIncludedTerm`, `configurationPlaceholder` شامل پیکربندی متعهدشده با کدگذاری `JBC1:`)
  - شناسه‌های `ActionId` اعمال‌شده در جدول `raft_applied_actions`
- **وضعیت فرّار روی گره:**
  - `clusterConfig` (آخرین پیکربندی در لاگ — فعال‌شده بلافاصله پس از append)، `committedClusterConfig`، `latestConfigLogIndex`، `committedConfigLogIndex`، `role`، `leaderId`، `commitIndex`، `lastApplied`، `votesReceived`، `nextIndex`، `matchIndex`، `leadershipTransferTarget`، `leadershipTransferDeadlineMs`، `noOpEntryIndexInCurrentTerm`، `noOpCommittedInCurrentTerm`

### ۲.۲ ترتیب اجباری دوام (Strict Durability Ordering)
1. **پیش از رأی مثبت:** `currentTerm` و `votedFor` پایدار می‌شوند، سپس `RequestVoteResponse(voteGranted = true)` ارسال می‌گردد.
2. **پیش از تایید تکرار لاگ:** مدخل‌های جدید یا جایگزینی پسوند متعارض (`appendEntries` / `replaceSuffix`) پایدار و پیکربندی بازمحاسبه می‌شود، سپس `AppendEntriesResponse(success = true, matchIndex)` ارسال می‌گردد.
3. **پیش از اعلام یا اعمال تعهد:** `durableCommitIndex` پایدار می‌شود، سپس `commitIndex` و `committedClusterConfig` پیش رفته و مدخل‌ها به `IdempotentActionExecutor` تحویل داده می‌شوند.

---

## ۳. قوانین پروتکل: انتخابات، تکرار، عضویت پویا (§4.1–4.2) و انتقال رهبری (§3.10)

- **قوانین هسته Raft (§5.2، §5.3، §5.4.1، §5.4.2، §6.2، §9.6):**
  - قید به‌روز بودن لاگ در انتخابات (§5.4.1)، قانون تعهد دوره جاری با `NO_OP` ابتدای رهبری (§5.4.2 — `NO_OP` هرگز مدخل غایب در لاگ رهبر جدید را بازیابی نمی‌کند)، جایگزینی اتمیک پسوند متعارض، `PreVote` (§9.6) و `CheckQuorum` (§6.2).
- **تغییر عضویت تک‌سروری (§4.1–4.2):**
  - **تک‌سروری بودن:** هر انتقال پیکربندی حداکثر یک رأی‌دهنده را تغییر می‌دهد (`voterSymmetricDifferenceCount <= 1`) و سقف `12` گره اعمال می‌شود.
  - **پیش‌شرط تعهد دوره جاری:** رهبر جدید تا پیش از تعهد `NO_OP` دوره جاری تغییر عضویت را با `CurrentTermNotCommitted` رد می‌کند.
  - **حداکثر یک تغییر تعهدنشده:** در صورت وجود مدخل `CONFIGURATION` تعهدنشده (`latestConfigLogIndex > commitIndex`)، پیشنهاد دوم با `ConcurrentChangeInProgress` رد می‌شود.
  - **فعال‌سازی فوری و بازگشت قطعی:** هر گره بلافاصله پس از افزودن مدخل `CONFIGURATION` به لاگ، پیکربندی جدید را فعال می‌کند و در صورت کوتاه‌سازی پسوند متعارض (`replaceSuffix`) یا بازیابی از حافظه، دقیقاً به آخرین پیکربندی موجود در لاگ بازمی‌گردد.
  - **همگام‌سازی غیررأی‌دهنده (§4.2.1):** گره جدید ابتدا به‌عنوان `AddNonVoter` (Learner) وارد می‌شود، بدون حق رأی لاگ را تکرار می‌کند و تنها پس از تحقق `isLearnerCaughtUp` با `PromoteToVoter` ارتقا می‌یابد (وگرنه `LearnerNotCaughtUp`).
  - **خروج ایمن رهبر (§4.2.2) و مهار گره حذف‌شده (§4.2.3):** رهبر در صورت حذف خود، تغییر را صرفاً با اکثریت رأی‌دهندگان جدید (`clusterConfig.voters` بدون احتساب خود رهبر) تعهد می‌کند، اعلان پایانی می‌فرستد و تمیز به `FOLLOWER` عقب‌نشینی می‌کند؛ گره‌های فعال در بازه تماس فعال رهبر (`minElectionTimeoutMs`) پیام‌های `RequestVote` مزاحم را نادیده می‌گیرند و حتی در صورت ارسال `isLeadershipTransfer = true` یا `TimeoutNowRequest` با دوره بالاتر، پیش از هرگونه افزایش `currentTerm` یا عقب‌نشینی، رأی‌دهنده بودن فرستنده و گیرنده را کنترل کرده و گره حذف‌شده یا غیررأی‌دهنده را بدون اختلال در خوشه رد می‌کنند.
- **انتقال رهبری (§3.10):**
  - `transferLeadership(targetId)` اهداف غیررأی‌دهنده، ناشناس یا خود رهبر را رد می‌کند، پذیرش پیشنهادهای جدید را متوقف (`LeadershipTransferInProgress`) و همگام‌سازی لاگ هدف را تسریع می‌کند.
  - به‌محض همگام شدن هدف، رهبر `TimeoutNowRequest` ارسال می‌کند و هدف بلافاصله انتخابات را با `isLeadershipTransfer = true` (دور زدن `PreVote` و گارد تماس فعال رهبر، با حفظ کامل قید رأی‌دهنده بودن کاندیدا و به‌روز بودن لاگ §5.4.1) آغاز کرده و رهبر می‌شود.
  - اگر هدف ظرف `leadershipTransferTimeoutMs` پاسخ ندهد یا کرش/پارتیشن شده باشد، انتقال به‌صورت تمیز لغو شده و رهبر پذیرش پیشنهادها را از سر می‌گیرد.

---

## ۴. یکتایی‌سازی فرمان‌ها (Idempotency) و پنجره کرش بین Commit و Apply

- هر فرمان کاربردی (`COMMAND`) دارای `ActionId` یکتاست و تکرار آن در `proposeCommand` با `DuplicateActionId` رد می‌شود.
- **پنجره الف (کرش پس از ذخیره `durableCommitIndex` و پیش از اعمال):** در راه‌اندازی مجدد از روی لاگ پایدار بدون جاانداختن بازپخش و یک بار اجرا می‌شود.
- **پنجره ب (کرش پس از اجرای `delegate` و پیش از پیشروی `lastApplied`):** برای ماشین وضعیت پایدار (`isDurableStateMachine = true`)، `IdempotentActionExecutor` اجرای `delegate` و ثبت `actionId` در `raft_applied_actions` را درون `storage.runAtomically` انجام می‌دهد تا پس از بازگشایی SQLite دوباره اجرا نشود؛ برای ماشین وضعیت خالص بازپخش‌شونده درون‌حافظه‌ای (`isDurableStateMachine = false` مانند `RoomGovernanceStateMachine` در حافظه)، در ری‌استارت کل تاریخچه تعهدشده به‌صورت قطعی بازسازی می‌شود.

---

## ۵. شبیه‌ساز قطعی خطا و ۱۰ ناوردای ایمنی آزموده‌شده

`RaftSafetyInvariantChecker` به‌صورت پیوسته ۱۰ ناوردای ایمنی را در تمام سناریوهای هدفمند و آزمون‌های آشوب بذرپذیر (آزمون اجرایی؛ نه اثبات صوری ریاضی) کنترل می‌کند:
1. **Election Safety** (حتی در طول تغییرات عضویت هم‌پوشان §4.1)
2. **Leader Append-Only**
3. **Log Matching**
4. **Leader Completeness**
5. **State Machine Safety**
6. **No Uncommitted Application**
7. **No Duplicate Action Application**
8. **Persistent Vote & Log Ordering**
9. **Dynamic-Config Quorum Commitment** (راستی‌آزمایی اکثریت هر مدخل تعهدشده نسبت به پیکربندی فعال همان اندیس)
10. **Single-Server Membership Safety (§4.1)** (تغییر حداکثر یک رأی‌دهنده در هر انتقال تعهدشده و حداکثر یک `CONFIGURATION` تعهدنشده روی هر رهبر)

---

## ۶. ویژگی‌های عمداً معوق‌شده به فازهای بعدی

- **فشرده‌سازی کامل لاگ و `InstallSnapshot` چندتکه‌ای:** در فاز ۴ فراداده `RaftSnapshotMetadata` پیکربندی متعهدشده را به‌صورت خودکار با قالب قطعی `JBC1:` ذخیره و در بازیابی می‌خواند، اما ارسال جریانی تکه‌های اسنپ‌شات و پاک‌سازی فیزیکی پیشوند لاگ مطابق `docs/PHASES.md` همچنان به‌عنوان مرز صریح معوق (`INSTALL_SNAPSHOT_DEFERRED_TO_FUTURE_PHASE`) برای فازهای بعدی نگهداری شده است.
- **امنیت، بازی‌ها و شبکه واقعی:** `AndroidKeyStore`/Tink/SAS (فاز ۵)، اولین بازی واقعی «اسم فامیل» (فاز ۶) و انتقال آفلاین Wi-Fi LAN/Hotspot/Nearby/Wi-Fi Direct/Bluetooth (فاز ۷).
