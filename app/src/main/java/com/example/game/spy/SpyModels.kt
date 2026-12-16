package com.example.game.spy

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.HiddenDealContext
import com.example.game.core.HiddenStateDealer
import com.example.game.core.HiddenStateSealerHook
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.core.PlayerMatchStanding
import com.example.game.core.SealedHiddenDealEnvelope
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.security.CryptoSecureRandom
import com.example.security.HpkePublicKey
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import java.nio.ByteBuffer
import java.nio.ByteOrder

object SpyConstants {
    const val GAME_ID: String = "spy"
    const val MIN_PLAYERS: Int = 3
    const val MAX_PLAYERS: Int = 12
    const val MIN_SPIES: Int = 1
    const val MAX_SPIES: Int = 3
    const val MIN_ROUNDS: Int = 1
    const val MAX_ROUNDS: Int = 10
    const val DEFAULT_ROUNDS: Int = 3
    const val DEFAULT_ROUND_DURATION_SEC: Int = 300
    const val MAX_CUSTOM_LOCATIONS: Int = 30
    const val MIN_ENABLED_LOCATIONS: Int = 4
    const val MAX_CUSTOM_WORD_PAIRS: Int = 30
    const val MIN_ENABLED_WORD_PAIRS: Int = 4

    val ALLOWED_ROUND_DURATIONS_SEC: List<Int> = listOf(180, 300, 420, 600)

    const val DEFAULT_ROLE_REVEAL_GRACE_MS: Long = 45_000L
    const val DEFAULT_VOTING_DURATION_MS: Long = 30_000L
    const val DEFAULT_SPY_GUESS_DURATION_MS: Long = 30_000L
    const val DEFAULT_ACCUSATION_COOLDOWN_MS: Long = 30_000L

    const val POINTS_CITIZEN_WIN: Int = 2
    const val POINTS_WINNING_ACCUSER_BONUS: Int = 1
    const val POINTS_SPY_WIN: Int = 4

    const val KEY_VARIANT_MODE: String = "variant_mode"
    const val KEY_SPY_COUNT: String = "spy_count"
    const val KEY_TOTAL_ROUNDS: String = "total_rounds"
    const val KEY_ROUND_DURATION_SEC: String = "round_duration_sec"
    const val KEY_SHOW_LOCATION_ROLES: String = "show_location_roles"
    const val KEY_SPIES_KNOW_EACH_OTHER: String = "spies_know_each_other"
    const val KEY_ALLOW_SPY_LAST_CHANCE_GUESS: String = "allow_spy_last_chance_guess"
    const val KEY_ENABLE_SHERIFF: String = "enable_sheriff"
    const val KEY_ENABLE_JOKER: String = "enable_joker"
    const val KEY_ENABLE_SPY_HINT: String = "enable_spy_hint"
    const val KEY_ENABLE_INFORMANT: String = "enable_informant"
    const val KEY_ENABLE_UNDERCOVER_MR_WHITE: String = "enable_undercover_mr_white"
    const val KEY_DISABLED_LOCATION_IDS: String = "disabled_location_ids"
    const val KEY_CUSTOM_LOCATIONS: String = "custom_locations"
    const val KEY_DISABLED_WORD_PAIR_IDS: String = "disabled_word_pair_ids"
    const val KEY_CUSTOM_WORD_PAIRS: String = "custom_word_pairs"

    private const val LIST_SEPARATOR: String = "|"

    internal fun encodeList(items: Collection<String>): String =
        items.joinToString(LIST_SEPARATOR) { it.replace(LIST_SEPARATOR, " ").trim() }

    internal fun decodeList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(LIST_SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }
    }
}

/**
 * ۵ حالت قابل انتخاب برای بازی «جاسوس».
 */
enum class SpyVariantMode(
    val wireCode: String,
    val titleFa: String,
    val shortSummaryFa: String,
    val minPlayers: Int
) {
    SIMPLE_LOCATION(
        wireCode = "simple",
        titleFa = "ساده",
        shortSummaryFa = "شهروندان مکان مخفی را می‌بینند و جاسوس(ها) بدون مکان هستند.",
        minPlayers = 3
    ),
    CLASSIC_ROLES(
        wireCode = "classic",
        titleFa = "کلاسیک (با نقش)",
        shortSummaryFa = "هر شهروند علاوه بر مکان، یک نقش اختصاصی درون آن مکان می‌گیرد.",
        minPlayers = 3
    ),
    BLACK_SPY(
        wireCode = "black_spy",
        titleFa = "جاسوس سیاه",
        shortSummaryFa = "با کلانتر (شلیک مستقیم بدون رأی‌گیری)، جوکر (اگر رأی یا تیر بخورد می‌برد) و راهنمای دسته برای جاسوس.",
        minPlayers = 4
    ),
    BLIND_SPY(
        wireCode = "blind_spy",
        titleFa = "جاسوس کور / هویت مخفی",
        shortSummaryFa = "همه یک کلمه می‌گیرند؛ جاسوس کور کلمه مشابه می‌بیند و خودش هم نمی‌داند جاسوس است! (با خبرچین اختیاری)",
        minPlayers = 4
    ),
    MR_WHITE(
        wireCode = "mr_white",
        titleFa = "مستر وایت",
        shortSummaryFa = "شهروندان کلمه اصلی، نفوذی اختیاری کلمه مشابه و مستر وایت هیچ کلمه‌ای ندارد؛ حذف مرحله‌ای با شانس حدس مستر وایت.",
        minPlayers = 4
    );

    val usesSimilarWordCatalog: Boolean
        get() = this == BLIND_SPY || this == MR_WHITE

    companion object {
        fun fromWireCode(code: String?): SpyVariantMode =
            entries.firstOrNull { it.wireCode == code } ?: SIMPLE_LOCATION
    }
}

/**
 * نقش دقیق و حقیقی بازیکن در دورهای «جاسوس».
 */
enum class SpySecretRole(
    val wireCode: String,
    val titleFa: String
) {
    CITIZEN("citizen", "شهروند"),
    SPY("spy", "جاسوس"),
    SHERIFF("sheriff", "کلانتر"),
    JOKER("joker", "جوکر"),
    INFORMANT("informant", "خبرچین"),
    BLIND_SPY("blind_spy", "جاسوس کور"),
    MR_WHITE("mr_white", "مستر وایت");

    val isSpyTeam: Boolean
        get() = this == SPY || this == JOKER || this == BLIND_SPY || this == MR_WHITE

    companion object {
        fun fromWireCode(code: String?): SpySecretRole =
            entries.firstOrNull { it.wireCode == code } ?: CITIZEN
    }
}

/**
 * تنظیمات اعتبارسنجی‌شده و تعهدشده در لابی برای بازی «جاسوس».
 */
data class SpyConfig(
    val variantMode: SpyVariantMode = SpyVariantMode.SIMPLE_LOCATION,
    val spyCount: Int = 1,
    val totalRounds: Int = SpyConstants.DEFAULT_ROUNDS,
    val roundDurationSeconds: Int = SpyConstants.DEFAULT_ROUND_DURATION_SEC,
    val showLocationRoles: Boolean = false,
    val spiesKnowEachOther: Boolean = false,
    val allowSpyLastChanceGuess: Boolean = true,
    val enableSheriff: Boolean = true,
    val enableJoker: Boolean = true,
    val enableSpyHint: Boolean = true,
    val enableInformant: Boolean = false,
    val enableUndercoverInMrWhite: Boolean = true,
    val disabledBuiltInLocationIds: Set<String> = emptySet(),
    val customLocations: List<String> = emptyList(),
    val disabledBuiltInWordPairIds: Set<String> = emptySet(),
    val customWordPairs: List<Pair<String, String>> = emptyList(),
    val roleRevealGraceMs: Long = SpyConstants.DEFAULT_ROLE_REVEAL_GRACE_MS,
    val votingDurationMs: Long = SpyConstants.DEFAULT_VOTING_DURATION_MS,
    val spyGuessDurationMs: Long = SpyConstants.DEFAULT_SPY_GUESS_DURATION_MS,
    val accusationCooldownMs: Long = SpyConstants.DEFAULT_ACCUSATION_COOLDOWN_MS
) {
    val resolvedVariantMode: SpyVariantMode
        get() = if (variantMode == SpyVariantMode.SIMPLE_LOCATION && showLocationRoles) {
            SpyVariantMode.CLASSIC_ROLES
        } else {
            variantMode
        }

    val effectiveShowLocationRoles: Boolean
        get() = resolvedVariantMode == SpyVariantMode.CLASSIC_ROLES ||
            (resolvedVariantMode != SpyVariantMode.SIMPLE_LOCATION &&
                !resolvedVariantMode.usesSimilarWordCatalog &&
                showLocationRoles)

    val roundDurationMs: Long
        get() = roundDurationSeconds.toLong() * 1_000L

    fun enabledLocations(): List<SpyLocation> {
        val builtIn = SpyLocationCatalog.BUILT_IN_LOCATIONS.filter { it.id !in disabledBuiltInLocationIds }
        val custom = customLocations.mapIndexed { idx, name ->
            SpyLocationCatalog.buildCustomLocation(idx, name)
        }
        return builtIn + custom
    }

    fun enabledWordPairs(): List<SpyWordPair> {
        val builtIn = SpySimilarWordCatalog.BUILT_IN_PAIRS.filter { it.id !in disabledBuiltInWordPairIds }
        val custom = customWordPairs.mapIndexed { idx, (citizenWord, spyWord) ->
            SpySimilarWordCatalog.buildCustomPair(idx, citizenWord, spyWord)
        }
        return builtIn + custom
    }

    fun effectiveSpyCount(activePlayerCount: Int): Int {
        val resolved = resolvedVariantMode
        val maxAllowed = when (resolved) {
            SpyVariantMode.MR_WHITE -> {
                if (!enableUndercoverInMrWhite) 0
                else ((activePlayerCount - 3) / 2).coerceIn(SpyConstants.MIN_SPIES, SpyConstants.MAX_SPIES)
            }
            SpyVariantMode.BLACK_SPY -> {
                val jokerReserve = if (enableJoker) 1 else 0
                val maxByCitizens = (activePlayerCount - 2 - jokerReserve).coerceAtLeast(1)
                minOf(maxSpiesForPlayerCount(activePlayerCount), maxByCitizens)
            }
            else -> maxSpiesForPlayerCount(activePlayerCount)
        }
        return if (resolved == SpyVariantMode.MR_WHITE && !enableUndercoverInMrWhite) {
            0
        } else {
            spyCount.coerceIn(SpyConstants.MIN_SPIES, maxAllowed.coerceAtLeast(SpyConstants.MIN_SPIES))
        }
    }

    fun toRawConfigMap(): Map<String, String> = linkedMapOf(
        SpyConstants.KEY_VARIANT_MODE to variantMode.wireCode,
        SpyConstants.KEY_SPY_COUNT to spyCount.toString(),
        SpyConstants.KEY_TOTAL_ROUNDS to totalRounds.toString(),
        SpyConstants.KEY_ROUND_DURATION_SEC to roundDurationSeconds.toString(),
        SpyConstants.KEY_SHOW_LOCATION_ROLES to (resolvedVariantMode == SpyVariantMode.CLASSIC_ROLES || showLocationRoles).toString(),
        SpyConstants.KEY_SPIES_KNOW_EACH_OTHER to spiesKnowEachOther.toString(),
        SpyConstants.KEY_ALLOW_SPY_LAST_CHANCE_GUESS to allowSpyLastChanceGuess.toString(),
        SpyConstants.KEY_ENABLE_SHERIFF to enableSheriff.toString(),
        SpyConstants.KEY_ENABLE_JOKER to enableJoker.toString(),
        SpyConstants.KEY_ENABLE_SPY_HINT to enableSpyHint.toString(),
        SpyConstants.KEY_ENABLE_INFORMANT to enableInformant.toString(),
        SpyConstants.KEY_ENABLE_UNDERCOVER_MR_WHITE to enableUndercoverInMrWhite.toString(),
        SpyConstants.KEY_DISABLED_LOCATION_IDS to SpyConstants.encodeList(disabledBuiltInLocationIds.sorted()),
        SpyConstants.KEY_CUSTOM_LOCATIONS to SpyConstants.encodeList(customLocations),
        SpyConstants.KEY_DISABLED_WORD_PAIR_IDS to SpyConstants.encodeList(disabledBuiltInWordPairIds.sorted()),
        SpyConstants.KEY_CUSTOM_WORD_PAIRS to SpySimilarWordCatalog.encodeCustomPairs(customWordPairs)
    )

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        val mode = resolvedVariantMode
        if (playerCount !in mode.minPlayers..SpyConstants.MAX_PLAYERS) {
            errors += "حالت «${mode.titleFa}» در بازی «جاسوس» برای ${PersianDigits.formatPlayerRange(mode.minPlayers, SpyConstants.MAX_PLAYERS)} طراحی شده است."
        }
        if (spyCount !in SpyConstants.MIN_SPIES..SpyConstants.MAX_SPIES) {
            errors += "تعداد جاسوس‌ها باید بین ۱ تا ۳ نفر باشد."
        } else if (playerCount >= mode.minPlayers) {
            when (mode) {
                SpyVariantMode.BLACK_SPY -> {
                    val jokerCount = if (enableJoker) 1 else 0
                    if (spyCount * 2 >= playerCount) {
                        val maxSpies = maxSpiesForPlayerCount(playerCount)
                        errors += "برای ${PersianDigits.format(playerCount)} بازیکن، حداکثر ${PersianDigits.format(maxSpies)} جاسوس مجاز است."
                    }
                    if (playerCount - spyCount - jokerCount < 2) {
                        errors += "در حالت «جاسوس سیاه» با وجود جوکر و کلانتر، باید حداقل ۲ بازیکن در تیم شهروندان باقی بمانند (تعداد جاسوس را کاهش دهید یا جوکر را خاموش کنید)."
                    }
                }
                SpyVariantMode.MR_WHITE -> {
                    val undercoverCount = if (enableUndercoverInMrWhite) spyCount else 0
                    val nonCitizens = 1 + undercoverCount
                    if (nonCitizens * 2 >= playerCount) {
                        errors += if (playerCount == 4 && enableUndercoverInMrWhite) {
                            "برای ۴ بازیکن در حالت «مستر وایت»، حضور نفوذی کنار مستر وایت تعادل بازی را بر هم می‌زند؛ «نفوذی» را خاموش کنید یا با ۵ بازیکن به بالا بازی کنید."
                        } else {
                            "در حالت «مستر وایت»، مجموع مستر وایت (${PersianDigits.format(1)}) و نفوذی‌ها (${PersianDigits.format(undercoverCount)}) باید کمتر از نصف بازیکنان (${PersianDigits.format(playerCount)}) باشد."
                        }
                    }
                }
                else -> {
                    if (spyCount * 2 >= playerCount) {
                        val maxSpies = maxSpiesForPlayerCount(playerCount)
                        errors += "برای ${PersianDigits.format(playerCount)} بازیکن، حداکثر ${PersianDigits.format(maxSpies)} جاسوس مجاز است (تعداد جاسوس باید کمتر از نصف بازیکنان باشد)."
                    }
                }
            }
        }
        if (totalRounds !in SpyConstants.MIN_ROUNDS..SpyConstants.MAX_ROUNDS) {
            errors += "تعداد راندها باید بین ۱ تا ۱۰ باشد."
        }
        if (roundDurationSeconds !in SpyConstants.ALLOWED_ROUND_DURATIONS_SEC) {
            errors += "مدت هر راند باید یکی از گزینه‌های ۳، ۵، ۷ یا ۱۰ دقیقه باشد."
        }
        if (mode.usesSimilarWordCatalog) {
            if (customWordPairs.size > SpyConstants.MAX_CUSTOM_WORD_PAIRS) {
                errors += "حداکثر ۳۰ جفت کلمه سفارشی قابل افزودن است."
            }
            val normalizedPairs = LinkedHashSet<String>()
            for ((cw, sw) in customWordPairs) {
                val cTrim = cw.trim()
                val sTrim = sw.trim()
                if (cTrim.isEmpty() || sTrim.isEmpty()) {
                    errors += "هر دو کلمه در جفت سفارشی باید پر باشند."
                } else if (cTrim == sTrim) {
                    errors += "کلمه شهروند و کلمه مشابه («$cTrim») نباید یکسان باشند."
                } else if (!normalizedPairs.add("$cTrim~$sTrim")) {
                    errors += "جفت کلمه سفارشی «$cTrim / $sTrim» تکراری است."
                }
            }
            val enabledPairs = enabledWordPairs()
            val requiredPairs = maxOf(totalRounds, SpyConstants.MIN_ENABLED_WORD_PAIRS)
            if (enabledPairs.size < requiredPairs) {
                errors += "حداقل ${PersianDigits.format(requiredPairs)} جفت کلمه فعال برای این حالت لازم است."
            }
        } else {
            if (customLocations.size > SpyConstants.MAX_CUSTOM_LOCATIONS) {
                errors += "حداکثر ۳۰ مکان سفارشی قابل افزودن است."
            }
            val normalizedCustom = LinkedHashSet<String>()
            for (raw in customLocations) {
                val trimmed = raw.trim()
                if (trimmed.isEmpty()) {
                    errors += "نام مکان سفارشی نمی‌تواند خالی باشد."
                } else if (!normalizedCustom.add(trimmed)) {
                    errors += "مکان سفارشی «$trimmed» تکراری است."
                }
            }
            val enabled = enabledLocations()
            val requiredMin = maxOf(totalRounds, SpyConstants.MIN_ENABLED_LOCATIONS)
            if (enabled.size < requiredMin) {
                errors += "حداقل ${PersianDigits.format(requiredMin)} مکان فعال برای اجرای مسابقه لازم است."
            }
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    companion object {
        fun maxSpiesForPlayerCount(playerCount: Int): Int =
            ((playerCount - 1) / 2).coerceIn(SpyConstants.MIN_SPIES, SpyConstants.MAX_SPIES)

        fun recommendedSpyCount(playerCount: Int): Int =
            if (playerCount >= 7) 2 else 1

        fun fromRawConfigMap(raw: Map<String, String>): Result<SpyConfig> = runCatching {
            val rawMode = raw[SpyConstants.KEY_VARIANT_MODE]
            val showRoles = raw[SpyConstants.KEY_SHOW_LOCATION_ROLES]?.toBooleanStrictOrNull() ?: false
            val parsedMode = if (rawMode != null) {
                SpyVariantMode.fromWireCode(rawMode)
            } else if (showRoles) {
                SpyVariantMode.CLASSIC_ROLES
            } else {
                SpyVariantMode.SIMPLE_LOCATION
            }
            val spyCount = raw[SpyConstants.KEY_SPY_COUNT]?.toInt() ?: 1
            val totalRounds = raw[SpyConstants.KEY_TOTAL_ROUNDS]?.toInt() ?: SpyConstants.DEFAULT_ROUNDS
            val durationSec = raw[SpyConstants.KEY_ROUND_DURATION_SEC]?.toInt() ?: SpyConstants.DEFAULT_ROUND_DURATION_SEC
            val spiesKnow = raw[SpyConstants.KEY_SPIES_KNOW_EACH_OTHER]?.toBooleanStrictOrNull() ?: false
            val allowGuess = raw[SpyConstants.KEY_ALLOW_SPY_LAST_CHANCE_GUESS]?.toBooleanStrictOrNull() ?: true
            val enableSheriff = raw[SpyConstants.KEY_ENABLE_SHERIFF]?.toBooleanStrictOrNull() ?: true
            val enableJoker = raw[SpyConstants.KEY_ENABLE_JOKER]?.toBooleanStrictOrNull() ?: true
            val enableSpyHint = raw[SpyConstants.KEY_ENABLE_SPY_HINT]?.toBooleanStrictOrNull() ?: true
            val enableInformant = raw[SpyConstants.KEY_ENABLE_INFORMANT]?.toBooleanStrictOrNull() ?: false
            val enableUndercover = raw[SpyConstants.KEY_ENABLE_UNDERCOVER_MR_WHITE]?.toBooleanStrictOrNull() ?: true
            val disabledIds = SpyConstants.decodeList(raw[SpyConstants.KEY_DISABLED_LOCATION_IDS])
                .filter { it in SpyLocationCatalog.BUILT_IN_BY_ID }
                .toSet()
            val customLocs = SpyConstants.decodeList(raw[SpyConstants.KEY_CUSTOM_LOCATIONS])
            val disabledPairIds = SpyConstants.decodeList(raw[SpyConstants.KEY_DISABLED_WORD_PAIR_IDS])
                .filter { it in SpySimilarWordCatalog.BUILT_IN_BY_ID }
                .toSet()
            val customPairs = SpySimilarWordCatalog.decodeCustomPairs(raw[SpyConstants.KEY_CUSTOM_WORD_PAIRS])
            SpyConfig(
                variantMode = parsedMode,
                spyCount = spyCount,
                totalRounds = totalRounds,
                roundDurationSeconds = durationSec,
                showLocationRoles = showRoles || parsedMode == SpyVariantMode.CLASSIC_ROLES,
                spiesKnowEachOther = spiesKnow,
                allowSpyLastChanceGuess = allowGuess,
                enableSheriff = enableSheriff,
                enableJoker = enableJoker,
                enableSpyHint = enableSpyHint,
                enableInformant = enableInformant,
                enableUndercoverInMrWhite = enableUndercover,
                disabledBuiltInLocationIds = disabledIds,
                customLocations = customLocs,
                disabledBuiltInWordPairIds = disabledPairIds,
                customWordPairs = customPairs
            )
        }
    }
}

enum class SpyRoundPhase {
    DEALING_PENDING,
    ROLE_REVEAL,
    DISCUSSION,
    VOTING,
    FINAL_VOTING,
    SPY_GUESS,
    ROUND_REVEAL,
    MATCH_FINISHED
}

enum class SpyRoundWinnerSide {
    CITIZENS,
    SPIES,
    NONE_CANCELLED
}

enum class SpyRoundResolutionReason {
    CITIZENS_WIN_CAUGHT_SPY_NO_GUESS,
    CITIZENS_WIN_SPY_WRONG_GUESS,
    CITIZENS_WIN_SPY_GUESS_TIMEOUT,
    CITIZENS_WIN_SHERIFF_SHOT_ALL_SPIES,
    CITIZENS_WIN_MR_WHITE_ALL_ELIMINATED,
    SPIES_WIN_SPY_GUESSED_LOCATION,
    SPIES_WIN_MR_WHITE_GUESSED_WORD,
    SPIES_WIN_WRONG_INDICTMENT,
    SPIES_WIN_FINAL_VOTE_TIE,
    SPIES_WIN_NON_SPY_FALSE_CLAIM,
    SPIES_WIN_JOKER_EXECUTED,
    SPIES_WIN_SHERIFF_SHOT_INNOCENT,
    SPIES_WIN_NON_SHERIFF_FALSE_SHOT,
    SPIES_WIN_PARITY_REACHED,
    ROUND_CANCELLED_DEALER_UNAVAILABLE
}

enum class SpyMatchTerminationReason {
    ALL_ROUNDS_COMPLETED,
    INSUFFICIENT_ACTIVE_PLAYERS,
    EARLY_TERMINATION
}

/**
 * کارت نقش خصوصی یک بازیکن — **صرفاً** پس از رمزگشایی HPKE روی دستگاه خود بازیکن در RAM ساخته می‌شود
 * و هرگز در وضعیت عمومی [SpyMatchState]، لاگ Raft یا SQLite قرار نمی‌گیرد.
 *
 * ناوردای ضدافشا: در حالت‌های `BLIND_SPY` و `MR_WHITE`، برای جاسوس کور / نفوذی
 * فیلدهای [isSpy] = false و [secretRole] = [SpySecretRole.CITIZEN] تنظیم می‌شوند تا حتی
 * بررسی محلی دستگاه هم کارت او را از شهروند متمایز نکند.
 */
data class SpyPrivateRoleCard(
    val roundIndex: Int,
    val isSpy: Boolean,
    val locationId: String?,
    val locationNameFa: String?,
    val locationCategoryFa: String?,
    val roleNameFa: String?,
    val fellowSpyNamesFa: List<String> = emptyList(),
    val variantMode: SpyVariantMode = SpyVariantMode.SIMPLE_LOCATION,
    val secretRole: SpySecretRole = if (isSpy) SpySecretRole.SPY else SpySecretRole.CITIZEN,
    val hintCategoryFa: String? = null,
    val knownSpyNamesFa: List<String> = emptyList()
)

/**
 * محموله افشای رسمی پایان دور — صرفاً هنگام `CommitRoundReveal` در پایان دور ارسال می‌شود
 * و پیش از پذیرش، در برابر `revealCommitmentHash` با SHA-256 راستی‌آزمایی می‌گردد.
 */
data class SpyRoundRevealPayload(
    val roundIndex: Int,
    val locationId: String,
    val locationNameFa: String,
    val locationCategoryFa: String,
    val spyPlayerIds: List<PlayerId>,
    val roleByPlayerId: Map<PlayerId, String> = emptyMap(),
    val variantMode: SpyVariantMode = SpyVariantMode.SIMPLE_LOCATION,
    val sheriffPlayerId: PlayerId? = null,
    val jokerPlayerId: PlayerId? = null,
    val informantPlayerId: PlayerId? = null,
    val mrWhitePlayerId: PlayerId? = null,
    val citizenWordFa: String? = null,
    val spyWordFa: String? = null,
    val trueRoleByPlayerId: Map<PlayerId, SpySecretRole> = emptyMap()
)

/**
 * بسته محرمانه اختصاصی پخش‌کننده (درون `dealerSealedRevealEnvelope` مهروموم‌شده با HPKE برای خودش)
 * تا حتی در صورت ری‌استارت فرایند پخش‌کننده بتواند بدون هیچ متن‌ساده‌ای روی SQLite افشای پایان دور را تعهد کند.
 */
data class SpyDealerSecretBundle(
    val revealPayload: SpyRoundRevealPayload,
    val salt: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SpyDealerSecretBundle) return false
        return revealPayload == other.revealPayload && salt.contentEquals(other.salt)
    }

    override fun hashCode(): Int = 31 * revealPayload.hashCode() + salt.contentHashCode()
}

data class SpyVoteState(
    val voteSeq: Int,
    val isFinalVote: Boolean,
    val accuserPlayerId: PlayerId?,
    val accusedPlayerId: PlayerId?,
    /**
     * در `VOTING` (اتهام میان‌راند): مقدار برابر `accusedPlayerId` یعنی رأی موافق اتهام، و `null` یعنی «رد اتهام».
     * در `FINAL_VOTING`: مقدار برابر مظنون انتخاب‌شده توسط رأی‌دهنده است.
     */
    val votesByVoter: Map<PlayerId, PlayerId?>,
    val startedAtLogicalMs: Long,
    val expiresAtLogicalMs: Long
) {
    fun countVotesFor(target: PlayerId): Int = votesByVoter.values.count { it == target }
    fun countRejections(): Int = votesByVoter.values.count { it == null }
}

data class SpyLocationGuess(
    val guesserPlayerId: PlayerId,
    val guessedLocationId: String,
    val isLastChance: Boolean
)

data class SpySheriffShot(
    val shooterPlayerId: PlayerId,
    val targetPlayerId: PlayerId,
    val shotAtLogicalMs: Long
)

data class SpyMrWhiteWordGuess(
    val guesserPlayerId: PlayerId,
    val guessedWordFa: String,
    val guessedAtLogicalMs: Long
)

data class SpyEliminatedRecord(
    val playerId: PlayerId,
    val eliminatedRole: SpySecretRole,
    val viaSheriffShot: Boolean,
    val eliminatedAtLogicalMs: Long
)

data class SpyRoundRevealedOutcome(
    val roundIndex: Int,
    val revealPayload: SpyRoundRevealPayload,
    val winnerSide: SpyRoundWinnerSide,
    val reason: SpyRoundResolutionReason,
    val indictedPlayerId: PlayerId?,
    val winningAccuserPlayerId: PlayerId?,
    val spyGuess: SpyLocationGuess?,
    val roundScoreDeltas: Map<PlayerId, Int>,
    val commitmentVerified: Boolean = true,
    val finalVotesSnapshot: Map<PlayerId, PlayerId?> = emptyMap(),
    val sheriffShot: SpySheriffShot? = null,
    val mrWhiteGuess: SpyMrWhiteWordGuess? = null,
    val eliminatedHistory: List<SpyEliminatedRecord> = emptyList()
)

/**
 * وضعیت عمومی اجماعی یک دور «جاسوس» در لاگ Raft.
 *
 * ناوردای اکید محرمانگی: در فازهای `ROLE_REVEAL`, `DISCUSSION`, `VOTING`, `FINAL_VOTING`, `SPY_GUESS`:
 * - [revealedOutcome] الزاماً `null` است.
 * - نه مکان مخفی، نه کلمه شهروند/جاسوس کور، و نه هویت کلانتر/جوکر/خبرچین/جاسوس زنده در این شیء وجود ندارند.
 * - تنها بسته‌های HPKE مهروموم‌شده ([sealedRoleCardsByPlayer] و [dealerSealedRevealEnvelope]) و
 *   تعهد [revealCommitmentHash] ثبت شده‌اند.
 */
data class SpyRoundState(
    val roundIndex: Int,
    val dealerPlayerId: PlayerId,
    val startingAskerPlayerId: PlayerId,
    val sealedRoleCardsByPlayer: Map<PlayerId, ByteArray>,
    val dealerSealedRevealEnvelope: ByteArray,
    val revealCommitmentHash: ByteArray,
    val roleRevealStartedAtLogicalMs: Long,
    val roleRevealGraceDeadlineLogicalMs: Long,
    val acknowledgedPlayers: Set<PlayerId> = emptySet(),
    val discussionRemainingMs: Long,
    val discussionResumedAtLogicalMs: Long? = null,
    val lastAccusationAtByPlayer: Map<PlayerId, Long> = emptyMap(),
    val voteSeqCounter: Int = 0,
    val activeVote: SpyVoteState? = null,
    val lastCompletedVoteSnapshot: Map<PlayerId, PlayerId?> = emptyMap(),
    val indictedPlayerId: PlayerId? = null,
    val winningAccuserCandidate: PlayerId? = null,
    val awaitingIndictmentResolution: Boolean = false,
    val caughtSpyPlayerId: PlayerId? = null,
    val spyGuessDeadlineLogicalMs: Long? = null,
    val pendingSpyGuess: SpyLocationGuess? = null,
    val spyGuessTimedOut: Boolean = false,
    val pendingMrWhiteGuessMode: Boolean = false,
    val pendingMrWhiteGuess: SpyMrWhiteWordGuess? = null,
    val pendingSheriffShot: SpySheriffShot? = null,
    val sheriffShotUsed: Boolean = false,
    val sheriffEliminatedSpyIds: Set<PlayerId> = emptySet(),
    val eliminatedPlayerIds: Set<PlayerId> = emptySet(),
    val eliminatedHistory: List<SpyEliminatedRecord> = emptyList(),
    val awaitingReveal: Boolean = false,
    val dealerUnavailable: Boolean = false,
    val revealedOutcome: SpyRoundRevealedOutcome? = null,
    val lastEventLogicalMs: Long
) {
    fun currentDiscussionRemainingMs(nowLogicalMs: Long): Long {
        val resumed = discussionResumedAtLogicalMs ?: return discussionRemainingMs
        val elapsed = (nowLogicalMs - resumed).coerceAtLeast(0L)
        return (discussionRemainingMs - elapsed).coerceAtLeast(0L)
    }

    fun remainingActivePlayerIds(roomActiveIds: Set<PlayerId>): Set<PlayerId> =
        roomActiveIds.filterTo(LinkedHashSet()) { it !in eliminatedPlayerIds }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SpyRoundState) return false
        if (roundIndex != other.roundIndex ||
            dealerPlayerId != other.dealerPlayerId ||
            startingAskerPlayerId != other.startingAskerPlayerId ||
            !dealerSealedRevealEnvelope.contentEquals(other.dealerSealedRevealEnvelope) ||
            !revealCommitmentHash.contentEquals(other.revealCommitmentHash) ||
            roleRevealStartedAtLogicalMs != other.roleRevealStartedAtLogicalMs ||
            roleRevealGraceDeadlineLogicalMs != other.roleRevealGraceDeadlineLogicalMs ||
            acknowledgedPlayers != other.acknowledgedPlayers ||
            discussionRemainingMs != other.discussionRemainingMs ||
            discussionResumedAtLogicalMs != other.discussionResumedAtLogicalMs ||
            lastAccusationAtByPlayer != other.lastAccusationAtByPlayer ||
            voteSeqCounter != other.voteSeqCounter ||
            activeVote != other.activeVote ||
            lastCompletedVoteSnapshot != other.lastCompletedVoteSnapshot ||
            indictedPlayerId != other.indictedPlayerId ||
            winningAccuserCandidate != other.winningAccuserCandidate ||
            awaitingIndictmentResolution != other.awaitingIndictmentResolution ||
            caughtSpyPlayerId != other.caughtSpyPlayerId ||
            spyGuessDeadlineLogicalMs != other.spyGuessDeadlineLogicalMs ||
            pendingSpyGuess != other.pendingSpyGuess ||
            spyGuessTimedOut != other.spyGuessTimedOut ||
            pendingMrWhiteGuessMode != other.pendingMrWhiteGuessMode ||
            pendingMrWhiteGuess != other.pendingMrWhiteGuess ||
            pendingSheriffShot != other.pendingSheriffShot ||
            sheriffShotUsed != other.sheriffShotUsed ||
            sheriffEliminatedSpyIds != other.sheriffEliminatedSpyIds ||
            eliminatedPlayerIds != other.eliminatedPlayerIds ||
            eliminatedHistory != other.eliminatedHistory ||
            awaitingReveal != other.awaitingReveal ||
            dealerUnavailable != other.dealerUnavailable ||
            revealedOutcome != other.revealedOutcome ||
            lastEventLogicalMs != other.lastEventLogicalMs
        ) return false
        if (sealedRoleCardsByPlayer.size != other.sealedRoleCardsByPlayer.size) return false
        for ((k, v) in sealedRoleCardsByPlayer) {
            val ov = other.sealedRoleCardsByPlayer[k] ?: return false
            if (!v.contentEquals(ov)) return false
        }
        return true
    }

    override fun hashCode(): Int {
        var result = roundIndex
        result = 31 * result + dealerPlayerId.hashCode()
        result = 31 * result + startingAskerPlayerId.hashCode()
        result = 31 * result + revealCommitmentHash.contentHashCode()
        result = 31 * result + acknowledgedPlayers.hashCode()
        result = 31 * result + discussionRemainingMs.hashCode()
        result = 31 * result + (activeVote?.hashCode() ?: 0)
        result = 31 * result + (indictedPlayerId?.hashCode() ?: 0)
        result = 31 * result + (caughtSpyPlayerId?.hashCode() ?: 0)
        result = 31 * result + (pendingSheriffShot?.hashCode() ?: 0)
        result = 31 * result + eliminatedPlayerIds.hashCode()
        result = 31 * result + (revealedOutcome?.hashCode() ?: 0)
        return result
    }
}

data class SpyMatchState(
    val matchId: String,
    val config: SpyConfig,
    val phase: SpyRoundPhase,
    val currentRoundIndex: Int,
    val participants: Map<PlayerId, GameParticipantSnapshot>,
    val enabledLocations: List<SpyLocation>,
    val enabledWordPairs: List<SpyWordPair> = emptyList(),
    val currentRound: SpyRoundState? = null,
    val completedRounds: List<SpyRoundRevealedOutcome> = emptyList(),
    val usedLocationIds: Set<String> = emptySet(),
    val cumulativeScores: Map<PlayerId, Int> = emptyMap(),
    val standings: List<PlayerMatchStanding> = emptyList(),
    val terminationReason: SpyMatchTerminationReason? = null,
    val lastEventLogicalMs: Long = 0L
) {
    val activePlayerIds: Set<PlayerId>
        get() = participants.values.filter { it.isActive }.map { it.playerId }.toSet()

    val isMatchFinished: Boolean
        get() = phase == SpyRoundPhase.MATCH_FINISHED
}

/**
 * تولیدکننده امن توزیع هر دور «جاسوس» در حافظه RAM پخش‌کننده و گشاینده محلی بسته HPKE روی هر دستگاه.
 */
object SpyRoundDealGenerator {

    data class GeneratedDeal(
        val command: SpyCommand.CommitSealedRoundDeal,
        val secretBundle: SpyDealerSecretBundle,
        val envelope: SealedHiddenDealEnvelope
    )

    fun generateAndSealRoundDeal(
        roomId: RoomId,
        matchId: String,
        roundIndex: Int,
        config: SpyConfig,
        participants: Map<PlayerId, GameParticipantSnapshot>,
        usedLocationIds: Set<String>,
        dealerPlayerId: PlayerId,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        nowLogicalMs: Long,
        sealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook(),
        random: SecurityRandom = CryptoSecureRandom()
    ): Result<GeneratedDeal> {
        val variantMode = config.resolvedVariantMode
        val activeOrdered = participants.values
            .filter { it.isActive }
            .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
        if (activeOrdered.size < variantMode.minPlayers) {
            return Result.failure(
                IllegalStateException("Need at least ${variantMode.minPlayers} active players for ${variantMode.name}")
            )
        }

        val shuffledPlayers = activeOrdered.toMutableList()
        shuffleMutable(shuffledPlayers, random)

        val startingAsker = activeOrdered[nextIntBounded(random, activeOrdered.size)].playerId

        val plaintextByPlayer = LinkedHashMap<PlayerId, ByteArray>(activeOrdered.size)
        val trueRoleByPlayer = LinkedHashMap<PlayerId, SpySecretRole>(activeOrdered.size)
        val revealPayload: SpyRoundRevealPayload

        if (variantMode.usesSimilarWordCatalog) {
            val enabledPairs = config.enabledWordPairs()
            val pairPool = enabledPairs.filter { it.id !in usedLocationIds }.ifEmpty { enabledPairs }
            val chosenPair = pairPool[nextIntBounded(random, pairPool.size)]

            val mrWhiteId: PlayerId?
            val spyIds: List<PlayerId>
            val informantId: PlayerId?
            val blindSpyIds: List<PlayerId>

            if (variantMode == SpyVariantMode.MR_WHITE) {
                mrWhiteId = shuffledPlayers.first().playerId
                val undercoverCount = if (config.enableUndercoverInMrWhite) {
                    config.effectiveSpyCount(activeOrdered.size)
                } else {
                    0
                }
                blindSpyIds = shuffledPlayers.drop(1).take(undercoverCount)
                    .map { it.playerId }
                    .sortedBy { it.value }
                spyIds = (blindSpyIds + mrWhiteId).distinct().sortedBy { it.value }
                informantId = null
            } else {
                // BLIND_SPY
                mrWhiteId = null
                val count = config.effectiveSpyCount(activeOrdered.size)
                blindSpyIds = shuffledPlayers.take(count)
                    .map { it.playerId }
                    .sortedBy { it.value }
                spyIds = blindSpyIds
                val citizenPool = shuffledPlayers.drop(count)
                informantId = if (config.enableInformant && citizenPool.size >= 2) {
                    citizenPool.first().playerId
                } else {
                    null
                }
            }

            val blindSpyIdSet = blindSpyIds.toSet()
            val blindSpyNames = blindSpyIds.mapNotNull { participants[it]?.displayName }
            val startingForMrWhiteSafe = if (variantMode == SpyVariantMode.MR_WHITE) {
                // اگر قرعه شروع‌کننده به مستر وایت افتاد، در دورهای کوچک عادی است؛ اجازه می‌دهیم تصادفی بماند تا افشا نشود
                startingAsker
            } else {
                startingAsker
            }

            for (player in activeOrdered) {
                val pid = player.playerId
                val trueRole = when {
                    pid == mrWhiteId -> SpySecretRole.MR_WHITE
                    pid in blindSpyIdSet -> SpySecretRole.BLIND_SPY
                    pid == informantId -> SpySecretRole.INFORMANT
                    else -> SpySecretRole.CITIZEN
                }
                trueRoleByPlayer[pid] = trueRole

                val card = when (trueRole) {
                    SpySecretRole.MR_WHITE -> SpyPrivateRoleCard(
                        roundIndex = roundIndex,
                        isSpy = true,
                        locationId = null,
                        locationNameFa = null,
                        locationCategoryFa = chosenPair.categoryFa,
                        roleNameFa = null,
                        fellowSpyNamesFa = emptyList(),
                        variantMode = variantMode,
                        secretRole = SpySecretRole.MR_WHITE
                    )
                    SpySecretRole.INFORMANT -> SpyPrivateRoleCard(
                        roundIndex = roundIndex,
                        isSpy = false,
                        locationId = chosenPair.id,
                        locationNameFa = chosenPair.citizenWordFa,
                        locationCategoryFa = chosenPair.categoryFa,
                        roleNameFa = null,
                        fellowSpyNamesFa = emptyList(),
                        variantMode = variantMode,
                        secretRole = SpySecretRole.INFORMANT,
                        knownSpyNamesFa = blindSpyNames
                    )
                    SpySecretRole.BLIND_SPY -> {
                        // ناوردای ضدافشا: کارت جاسوس کور / نفوذی کاملاً شبیه شهروند بسته‌بندی می‌شود!
                        SpyPrivateRoleCard(
                            roundIndex = roundIndex,
                            isSpy = false,
                            locationId = chosenPair.id,
                            locationNameFa = chosenPair.spyWordFa,
                            locationCategoryFa = chosenPair.categoryFa,
                            roleNameFa = null,
                            fellowSpyNamesFa = emptyList(),
                            variantMode = variantMode,
                            secretRole = SpySecretRole.CITIZEN
                        )
                    }
                    else -> SpyPrivateRoleCard(
                        roundIndex = roundIndex,
                        isSpy = false,
                        locationId = chosenPair.id,
                        locationNameFa = chosenPair.citizenWordFa,
                        locationCategoryFa = chosenPair.categoryFa,
                        roleNameFa = null,
                        fellowSpyNamesFa = emptyList(),
                        variantMode = variantMode,
                        secretRole = SpySecretRole.CITIZEN
                    )
                }
                plaintextByPlayer[pid] = SpyPrivateRoleCardCodec.encode(card)
            }

            revealPayload = SpyRoundRevealPayload(
                roundIndex = roundIndex,
                locationId = chosenPair.id,
                locationNameFa = chosenPair.citizenWordFa,
                locationCategoryFa = chosenPair.categoryFa,
                spyPlayerIds = spyIds,
                roleByPlayerId = emptyMap(),
                variantMode = variantMode,
                informantPlayerId = informantId,
                mrWhitePlayerId = mrWhiteId,
                citizenWordFa = chosenPair.citizenWordFa,
                spyWordFa = if (blindSpyIds.isNotEmpty()) chosenPair.spyWordFa else null,
                trueRoleByPlayerId = trueRoleByPlayer
            )
            // Keep startingAsker unambiguous
            @Suppress("UNUSED_VARIABLE")
            val unused = startingForMrWhiteSafe
        } else {
            // SIMPLE_LOCATION, CLASSIC_ROLES, BLACK_SPY
            val enabled = config.enabledLocations()
            val pool = enabled.filter { it.id !in usedLocationIds }.ifEmpty { enabled }
            val chosenLocation = pool[nextIntBounded(random, pool.size)]

            val effectiveSpies = config.effectiveSpyCount(activeOrdered.size)
            val trueSpyIds = shuffledPlayers.take(effectiveSpies)
                .map { it.playerId }
                .sortedBy { it.value }
            val trueSpySet = trueSpyIds.toSet()

            var nonSpyRemainder = shuffledPlayers.drop(effectiveSpies)
            val jokerId: PlayerId? = if (
                variantMode == SpyVariantMode.BLACK_SPY &&
                config.enableJoker &&
                nonSpyRemainder.size >= 3
            ) {
                nonSpyRemainder.first().playerId.also { nonSpyRemainder = nonSpyRemainder.drop(1) }
            } else {
                null
            }
            val sheriffId: PlayerId? = if (
                variantMode == SpyVariantMode.BLACK_SPY &&
                config.enableSheriff &&
                nonSpyRemainder.isNotEmpty()
            ) {
                nonSpyRemainder.first().playerId.also { nonSpyRemainder = nonSpyRemainder.drop(1) }
            } else {
                null
            }

            val rolePool = chosenLocation.rolesFa.toMutableList()
            shuffleMutable(rolePool, random)

            val citizenTeamPlayers = activeOrdered.filter {
                it.playerId !in trueSpySet && it.playerId != jokerId
            }
            val roleByPlayer = LinkedHashMap<PlayerId, String>()
            if (config.effectiveShowLocationRoles) {
                citizenTeamPlayers.forEachIndexed { idx, citizen ->
                    roleByPlayer[citizen.playerId] = rolePool[idx % rolePool.size]
                }
            }

            for (player in activeOrdered) {
                val pid = player.playerId
                val trueRole = when {
                    pid in trueSpySet -> SpySecretRole.SPY
                    pid == jokerId -> SpySecretRole.JOKER
                    pid == sheriffId -> SpySecretRole.SHERIFF
                    else -> SpySecretRole.CITIZEN
                }
                trueRoleByPlayer[pid] = trueRole

                val isSpy = trueRole == SpySecretRole.SPY
                val fellowSpies = if (isSpy && config.spiesKnowEachOther && trueSpyIds.size > 1) {
                    trueSpyIds.filter { it != pid }.mapNotNull { participants[it]?.displayName }
                } else {
                    emptyList()
                }
                val hintForSpy = if (
                    isSpy &&
                    variantMode == SpyVariantMode.BLACK_SPY &&
                    config.enableSpyHint
                ) {
                    chosenLocation.categoryFa
                } else {
                    null
                }
                val card = when (trueRole) {
                    SpySecretRole.SPY -> SpyPrivateRoleCard(
                        roundIndex = roundIndex,
                        isSpy = true,
                        locationId = null,
                        locationNameFa = null,
                        locationCategoryFa = null,
                        roleNameFa = null,
                        fellowSpyNamesFa = fellowSpies,
                        variantMode = variantMode,
                        secretRole = SpySecretRole.SPY,
                        hintCategoryFa = hintForSpy
                    )
                    SpySecretRole.JOKER -> SpyPrivateRoleCard(
                        roundIndex = roundIndex,
                        isSpy = false,
                        locationId = chosenLocation.id,
                        locationNameFa = chosenLocation.nameFa,
                        locationCategoryFa = chosenLocation.categoryFa,
                        roleNameFa = "جوکر",
                        fellowSpyNamesFa = emptyList(),
                        variantMode = variantMode,
                        secretRole = SpySecretRole.JOKER
                    )
                    SpySecretRole.SHERIFF -> SpyPrivateRoleCard(
                        roundIndex = roundIndex,
                        isSpy = false,
                        locationId = chosenLocation.id,
                        locationNameFa = chosenLocation.nameFa,
                        locationCategoryFa = chosenLocation.categoryFa,
                        roleNameFa = roleByPlayer[pid] ?: "کلانتر",
                        fellowSpyNamesFa = emptyList(),
                        variantMode = variantMode,
                        secretRole = SpySecretRole.SHERIFF
                    )
                    else -> SpyPrivateRoleCard(
                        roundIndex = roundIndex,
                        isSpy = false,
                        locationId = chosenLocation.id,
                        locationNameFa = chosenLocation.nameFa,
                        locationCategoryFa = chosenLocation.categoryFa,
                        roleNameFa = roleByPlayer[pid],
                        fellowSpyNamesFa = emptyList(),
                        variantMode = variantMode,
                        secretRole = SpySecretRole.CITIZEN
                    )
                }
                plaintextByPlayer[pid] = SpyPrivateRoleCardCodec.encode(card)
            }

            revealPayload = SpyRoundRevealPayload(
                roundIndex = roundIndex,
                locationId = chosenLocation.id,
                locationNameFa = chosenLocation.nameFa,
                locationCategoryFa = chosenLocation.categoryFa,
                spyPlayerIds = trueSpyIds,
                roleByPlayerId = roleByPlayer,
                variantMode = variantMode,
                sheriffPlayerId = sheriffId,
                jokerPlayerId = jokerId,
                trueRoleByPlayerId = trueRoleByPlayer
            )
        }

        val salt = random.nextBytes(32)
        val secretBundle = SpyDealerSecretBundle(revealPayload = revealPayload, salt = salt)
        val revealBytes = SpyRevealPayloadCodec.encode(revealPayload)
        val dealerBundleBytes = SpyDealerSecretBundleCodec.encode(secretBundle)

        val dealContext = HiddenDealContext(
            roomId = roomId,
            matchId = matchId,
            roundIndex = roundIndex,
            gameId = SpyConstants.GAME_ID
        )
        val sealedEnvelope = HiddenStateDealer.sealDealForPlayers(
            sealerHook = sealerHook,
            context = dealContext,
            plaintextByPlayer = plaintextByPlayer,
            verifiedHpkeKeys = verifiedHpkeKeys,
            revealPayload = revealBytes,
            salt = salt,
            dealerPlayerId = dealerPlayerId,
            dealerRevealPlaintext = dealerBundleBytes
        ).getOrElse { return Result.failure(it) }

        val commitCmd = SpyCommand.CommitSealedRoundDeal(
            roundIndex = roundIndex,
            dealerPlayerId = dealerPlayerId,
            startingAskerPlayerId = startingAsker,
            sealedRoleCardsByPlayer = sealedEnvelope.sealedPayloadsByPlayer,
            dealerSealedRevealEnvelope = sealedEnvelope.dealerSealedRevealEnvelope,
            revealCommitmentHash = sealedEnvelope.revealCommitmentHash,
            nowLogicalMs = nowLogicalMs
        )
        return Result.success(GeneratedDeal(commitCmd, secretBundle, sealedEnvelope))
    }

    fun openLocalRoleCard(
        roomId: RoomId,
        matchState: SpyMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()
    ): Result<SpyPrivateRoleCard> {
        val round = matchState.currentRound
            ?: return Result.failure(IllegalStateException("No active Spy round"))
        val context = HiddenDealContext(
            roomId = roomId,
            matchId = matchState.matchId,
            roundIndex = round.roundIndex,
            gameId = SpyConstants.GAME_ID
        )
        return HiddenStateDealer.openLocalPlayerPayload(
            sealerHook = sealerHook,
            context = context,
            localPlayerId = localPlayerId,
            sealedPayloadsByPlayer = round.sealedRoleCardsByPlayer,
            localHpkeKeyPair = localHpkeKeyPair
        ).mapCatching { bytes ->
            SpyPrivateRoleCardCodec.decode(bytes)
        }
    }

    fun openDealerSecretBundle(
        roomId: RoomId,
        matchState: SpyMatchState,
        dealerPlayerId: PlayerId,
        dealerHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()
    ): Result<SpyDealerSecretBundle> {
        val round = matchState.currentRound
            ?: return Result.failure(IllegalStateException("No active Spy round"))
        if (round.dealerPlayerId != dealerPlayerId) {
            return Result.failure(IllegalStateException("Local player is not the dealer for round ${round.roundIndex}"))
        }
        val context = HiddenDealContext(
            roomId = roomId,
            matchId = matchState.matchId,
            roundIndex = round.roundIndex,
            gameId = SpyConstants.GAME_ID
        )
        return HiddenStateDealer.openDealerRevealEnvelope(
            sealerHook = sealerHook,
            context = context,
            dealerPlayerId = dealerPlayerId,
            dealerSealedRevealEnvelope = round.dealerSealedRevealEnvelope,
            dealerHpkeKeyPair = dealerHpkeKeyPair
        ).mapCatching { bytes ->
            SpyDealerSecretBundleCodec.decode(bytes)
        }
    }

    private fun <T> shuffleMutable(list: MutableList<T>, random: SecurityRandom) {
        for (i in list.lastIndex downTo 1) {
            val j = nextIntBounded(random, i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
    }

    private fun nextIntBounded(random: SecurityRandom, bound: Int): Int {
        require(bound > 0)
        val raw = random.nextBytes(4)
        val unsigned = ByteBuffer.wrap(raw).order(ByteOrder.BIG_ENDIAN).int.toLong() and 0xFFFF_FFFFL
        return (unsigned % bound.toLong()).toInt()
    }
}
