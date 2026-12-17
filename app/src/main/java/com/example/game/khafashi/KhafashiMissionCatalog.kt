package com.example.game.khafashi

/**
 * یک مأموریت («جنگولک») در بازی «خفاشی» (Biss 20).
 */
data class KhafashiMission(
    val id: String,
    val titleFa: String,
    val instructionFa: String,
    val iconTag: String,
    val isCustom: Boolean = false
)

/**
 * فهرست رسمی ۳۵ جنگولک خلاقانه و جمع‌دوستانه فارسی برای بازی «خفاشی»
 * همراه با پشتیبانی از ۰ تا ۱۵ مأموریت سفارشی بازیکنان.
 */
object KhafashiMissionCatalog {

    val CATALOG_MISSIONS: List<KhafashiMission> = listOf(
        KhafashiMission("km_01", "بگو «خفاش!»", "به‌جای گفتن عدد، یک‌صدا با حالت خفاشی بگو «خفاش!»", "bat"),
        KhafashiMission("km_02", "دو بار دست بزن", "بدون گفتن عدد، دقیقاً دو بار دست بزن", "clap"),
        KhafashiMission("km_03", "بلند شو و بشین", "فوری یک‌بار بایست و دوباره سر جایت بنشین (بدون گفتن عدد)", "stand"),
        KhafashiMission("km_04", "بشکن بزن", "به‌جای عدد، با انگشتانت یک بشکن محکم بزن", "snap"),
        KhafashiMission("km_05", "میو بگو", "با صدای گربه ناز بگو «میو!»", "cat"),
        KhafashiMission("km_06", "عدد به انگلیسی", "این عدد را با لهجه غلیظ انگلیسی بگو", "lang"),
        KhafashiMission("km_07", "به همسایه دست بده", "به‌جای عدد، به نفر کناری‌ات یک های‌فایو بزن", "highfive"),
        KhafashiMission("km_08", "سوت بزن", "به‌جای گفتن عدد، یک سوت کوتاه بزن", "whistle"),
        KhafashiMission("km_09", "بگو «نقی!»", "با هیجان به سبک پایتخت داد بزن «نقی!»", "shout"),
        KhafashiMission("km_10", "چشمک بزن", "بی‌صدا به نفر روبه‌رو یک چشمک واضح بزن", "wink"),
        KhafashiMission("km_11", "نوک بینی را بگیر", "با انگشت اشاره نوک بینی‌ات را بگیر و عدد را نگو", "nose"),
        KhafashiMission("km_12", "صدای موتور دربیار", "بگو «وِرررروم!» انگار گاز موتور می‌دهی", "engine"),
        KhafashiMission("km_13", "نجوا کن", "عدد را خیلی آرام و درگوشی زمزمه کن", "whisper"),
        KhafashiMission("km_14", "بگو «یا ابوالفضل!»", "دستت را روی صورتت بگذار و بگو «یا ابوالفضل!»", "drama"),
        KhafashiMission("km_15", "ضربه روی زانو", "دو بار آرام با کف دست روی زانوهایت بزن", "tap"),
        KhafashiMission("km_16", "سلام نظامی بده", "دست راستت را مثل سلام نظامی بالا ببر و ساکت بمان", "salute"),
        KhafashiMission("km_17", "بگو «موش بخورتت!»", "عدد را نگو و بگو «موش بخورتت!»", "funny"),
        KhafashiMission("km_18", "لبخند غلیظ بزن", "دو ثانیه یک لبخند دندان‌نما تحویل جمع بده (بدون حرف)", "smile"),
        KhafashiMission("km_19", "صدای ربات دربیار", "عدد را مثل ربات بریده‌بریده بگو", "robot"),
        KhafashiMission("km_20", "بزن روی شانه خودت", "دو بار آهسته به شانه خودت بزن و بگو «آفرین!»", "pat"),
        KhafashiMission("km_21", "عدد برعکس", "رقم‌های عدد را برعکس یا بریده‌حروفی تلفظ کن (مثلاً هِ-فت-ده)", "reverse"),
        KhafashiMission("km_22", "گوش چپ را بگیر", "با دست راست گوش چپت را بگیر و حرفی نزن", "ear"),
        KhafashiMission("km_23", "بگو «قورباغه!»", "بپر بالا و بگو «قورباغه!»", "frog"),
        KhafashiMission("km_24", "هورا بکش", "هردو دست را بالا ببر و کوتاه بگو «هورا!»", "cheer"),
        KhafashiMission("km_25", "چشم‌ها را ببند", "چشم‌هایت را ۱ ثانیه ببند و سر تکان بده", "blink"),
        KhafashiMission("km_26", "صدای زنگ در", "بگو «دینگ‌دانگ!» و زنگ فرضی را فشار بده", "bell"),
        KhafashiMission("km_27", "قلب با دست بساز", "با دو دست شکل قلب بساز و عدد را نگو", "heart"),
        KhafashiMission("km_28", "بگو «چایی بیار!»", "عدد را نگو و با حالت رسمی بگو «چایی بیار!»", "tea"),
        KhafashiMission("km_29", "با پا بکوب زمین", "یک ضربه محکم ولی بی‌خطر با پا به زمین بزن", "stomp"),
        KhafashiMission("km_30", "صدای کلاغ", "دو بار بگو «قار قار!»", "crow"),
        KhafashiMission("km_31", "تغییر جهت دست", "با دست اشاره کن «برگردید!» و بگو «هوپ!»", "flip"),
        KhafashiMission("km_32", "بگو «آب قند!»", "پیشانی‌ات را بگیر و بگو «آب قند!»", "dizzy"),
        KhafashiMission("km_33", "بو بکش", "دو بار مثل کارآگاه هوا را بو بکش (بدون گفتن عدد)", "sniff"),
        KhafashiMission("km_34", "بگو «بفرما!»", "با تعارف دست بگو «بفرما!»", "polite"),
        KhafashiMission("km_35", "صدای تیک‌تاک", "مثل ساعت بگو «تیک‌تاک!»", "clock")
    )

    fun buildCustomMissions(rawList: List<String>): List<KhafashiMission> {
        return rawList.mapNotNull { raw ->
            val cleaned = raw.replace('\r', ' ').replace('\n', ' ').trim()
                .take(KhafashiConstants.MAX_CUSTOM_MISSION_CHARS)
            if (cleaned.isEmpty()) null else cleaned
        }.take(KhafashiConstants.MAX_CUSTOM_MISSIONS).mapIndexed { idx, text ->
            KhafashiMission(
                id = "custom_${idx + 1}",
                titleFa = text,
                instructionFa = text,
                iconTag = "custom",
                isCustom = true
            )
        }
    }

    fun resolvePool(customMissions: List<String>): List<KhafashiMission> {
        val custom = buildCustomMissions(customMissions)
        return CATALOG_MISSIONS + custom
    }
}
