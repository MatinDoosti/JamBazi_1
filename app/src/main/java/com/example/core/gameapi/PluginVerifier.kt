package com.example.core.gameapi

import com.example.core.util.PersianDigits

/**
 * کدهای خطای اعتبارسنجی پلاگین بازی.
 */
enum class PluginVerificationErrorCode {
    INVALID_GAME_ID,
    INCOMPATIBLE_CONTRACT_VERSION,
    INVALID_SCHEMA_VERSION,
    BLANK_REQUIRED_TEXT,
    MISSING_CARD_IMAGE_RESOURCE,
    INVALID_CARD_IMAGE_RESOURCE,
    INVALID_PLAYER_LIMITS,
    INVALID_ALLOWED_PLAYER_COUNTS,
    INCOMPLETE_PERSIAN_GUIDE,
    DUPLICATE_SETTING_KEY,
    INCOMPLETE_SETTING_SPECIFICATION,
    INVALID_SETTING_CONTROL_SPEC,
    INVALID_DEFAULT_CONFIG
}

/**
 * یک خطای مشخص در اعتبارسنجی قرارداد پلاگین.
 * در صورت بروز خطا برای تعداد بازیکن مشخص، [affectedPlayerCount] مقدار آن تعداد را نگهداری می‌کند.
 */
data class PluginVerificationError(
    val code: PluginVerificationErrorCode,
    val messageFa: String,
    val affectedPlayerCount: Int? = null
)

/**
 * نتیجه بررسی اعتبارسنجی یک [GamePlugin].
 */
sealed interface PluginVerificationResult {
    data object Valid : PluginVerificationResult
    data class Invalid(val errors: List<PluginVerificationError>) : PluginVerificationResult
}

/**
 * اعتبارسنج قرارداد پلاگین‌ها.
 * تضمین می‌کند هیچ بازی ناقص، ناسازگار، دارای تصویر نامعتبر یا خارج از سقف ۱۲ بازیکن وارد فهرست برنامه نشود
 * و تنظیمات پیش‌فرض آن برای تمامی تعداد بازیکنان پشتیبانی‌شده معتبر باشد.
 */
class PluginVerifier(
    private val expectedContractVersion: Int = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
    private val maxRoomPlayers: Int = GameConstants.ROOM_MAX_PLAYERS,
    private val minGamePlayers: Int = GameConstants.GAME_MIN_PLAYERS,
    private val drawableResourceValidator: DrawableResourceValidator? = null
) {
    fun verify(plugin: GamePlugin): PluginVerificationResult {
        val errors = mutableListOf<PluginVerificationError>()
        val meta = plugin.metadata

        if (!GameConstants.GAME_ID_REGEX.matches(meta.id)) {
            errors += PluginVerificationError(
                code = PluginVerificationErrorCode.INVALID_GAME_ID,
                messageFa = "شناسه فنی بازی معتبر نیست."
            )
        }

        if (meta.contractVersion != expectedContractVersion) {
            errors += PluginVerificationError(
                code = PluginVerificationErrorCode.INCOMPATIBLE_CONTRACT_VERSION,
                messageFa = "نسخه قرارداد پلاگین با هسته برنامه سازگار نیست."
            )
        }

        if (meta.configSchemaVersion < 1 || meta.stateSchemaVersion < 1) {
            errors += PluginVerificationError(
                code = PluginVerificationErrorCode.INVALID_SCHEMA_VERSION,
                messageFa = "نسخه طرح تنظیمات یا وضعیت بازی باید حداقل ۱ باشد."
            )
        }

        if (meta.titleFa.isBlank() || meta.shortDescriptionFa.isBlank()) {
            errors += PluginVerificationError(
                code = PluginVerificationErrorCode.BLANK_REQUIRED_TEXT,
                messageFa = "نام فارسی و توضیح کوتاه بازی نمی‌تواند خالی باشد."
            )
        }

        validateCardImageResource(meta.cardImageRes, errors)

        val playerLimitsValid = validatePlayerLimits(meta.playerLimit, errors)
        validateGuide(meta.guide, errors)
        validateSettings(meta.settingSpecs, errors)

        if (playerLimitsValid) {
            val defaultConfig = plugin.defaultConfig()
            val supportedPlayerCounts = (meta.playerLimit.minPlayers..meta.playerLimit.maxPlayers)
                .filter { meta.playerLimit.isSupported(it) }

            for (playerCount in supportedPlayerCounts) {
                when (val configResult = plugin.validateConfig(defaultConfig, playerCount)) {
                    is ConfigValidationResult.Valid -> Unit
                    is ConfigValidationResult.Invalid -> {
                        errors += PluginVerificationError(
                            code = PluginVerificationErrorCode.INVALID_DEFAULT_CONFIG,
                            messageFa = "تنظیمات پیش‌فرض بازی برای ${PersianDigits.format(playerCount)} بازیکن معتبر نیست: ${configResult.errorsFa.joinToString("؛ ")}",
                            affectedPlayerCount = playerCount
                        )
                    }
                }
            }
        }

        return if (errors.isEmpty()) {
            PluginVerificationResult.Valid
        } else {
            PluginVerificationResult.Invalid(errors)
        }
    }

    private fun validateCardImageResource(
        cardImageRes: Int,
        errors: MutableList<PluginVerificationError>
    ) {
        if (cardImageRes == 0) {
            errors += PluginVerificationError(
                code = PluginVerificationErrorCode.MISSING_CARD_IMAGE_RESOURCE,
                messageFa = "تصویر محلی کارت بازی تعریف نشده است."
            )
            return
        }

        if (drawableResourceValidator != null && !drawableResourceValidator.isValidDrawable(cardImageRes)) {
            errors += PluginVerificationError(
                code = PluginVerificationErrorCode.INVALID_CARD_IMAGE_RESOURCE,
                messageFa = "شناسه تصویر کارت بازی در منابع برنامه موجود یا معتبر نیست."
            )
        }
    }

    private fun validatePlayerLimits(
        limit: PlayerLimitSpec,
        errors: MutableList<PluginVerificationError>
    ): Boolean {
        if (limit.minPlayers < minGamePlayers ||
            limit.maxPlayers > maxRoomPlayers ||
            limit.minPlayers > limit.maxPlayers
        ) {
            errors += PluginVerificationError(
                code = PluginVerificationErrorCode.INVALID_PLAYER_LIMITS,
                messageFa = "تعداد بازیکنان باید بین ${PersianDigits.format(minGamePlayers)} تا ${PersianDigits.format(maxRoomPlayers)} نفر باشد."
            )
            return false
        }

        val allowed = limit.allowedCounts
        if (allowed != null) {
            if (allowed.isEmpty() || allowed.any { it !in limit.minPlayers..limit.maxPlayers }) {
                errors += PluginVerificationError(
                    code = PluginVerificationErrorCode.INVALID_ALLOWED_PLAYER_COUNTS,
                    messageFa = "مقادیر مجاز تعداد بازیکنان با حداقل و حداکثر تعریف‌شده هم‌خوانی ندارد."
                )
                return false
            }
        }

        return true
    }

    private fun validateGuide(
        guide: GameGuideFa,
        errors: MutableList<PluginVerificationError>
    ) {
        val hasEmptyField = guide.summaryFa.isBlank() ||
            guide.objectiveFa.isBlank() ||
            guide.basicRulesFa.isEmpty() ||
            guide.basicRulesFa.any { it.isBlank() } ||
            guide.howPlayersParticipateFa.isBlank() ||
            guide.winConditionFa.isBlank() ||
            guide.playerCountExplanationFa.isBlank()

        if (hasEmptyField) {
            errors += PluginVerificationError(
                code = PluginVerificationErrorCode.INCOMPLETE_PERSIAN_GUIDE,
                messageFa = "راهنمای فارسی بازی باید به‌طور کامل تکمیل شده باشد."
            )
        }
    }

    private fun validateSettings(
        specs: List<GameSettingSpec>,
        errors: MutableList<PluginVerificationError>
    ) {
        val seenKeys = mutableSetOf<String>()
        for (spec in specs) {
            if (spec.key.isBlank() || !seenKeys.add(spec.key)) {
                errors += PluginVerificationError(
                    code = PluginVerificationErrorCode.DUPLICATE_SETTING_KEY,
                    messageFa = "کلید تنظیمات «${spec.key}» تکراری یا خالی است."
                )
            }

            if (spec.titleFa.isBlank() ||
                spec.whatItDoesFa.isBlank() ||
                spec.gameplayEffectFa.isBlank() ||
                spec.recommendedValueFa.isBlank()
            ) {
                errors += PluginVerificationError(
                    code = PluginVerificationErrorCode.INCOMPLETE_SETTING_SPECIFICATION,
                    messageFa = "توضیحات فارسی تنظیم «${spec.titleFa.ifBlank { spec.key }}» ناقص است."
                )
            }

            when (val control = spec.controlType) {
                is SettingControlType.Stepper -> {
                    if (control.step <= 0 || control.min > control.max) {
                        errors += PluginVerificationError(
                            code = PluginVerificationErrorCode.INVALID_SETTING_CONTROL_SPEC,
                            messageFa = "بازه عددی تنظیم «${spec.titleFa}» معتبر نیست."
                        )
                    }
                }
                is SettingControlType.SingleChoice -> {
                    if (control.options.size < 2 || control.options.any { it.value.isBlank() || it.labelFa.isBlank() }) {
                        errors += PluginVerificationError(
                            code = PluginVerificationErrorCode.INVALID_SETTING_CONTROL_SPEC,
                            messageFa = "گزینه‌های تنظیم «${spec.titleFa}» باید حداقل دو مورد معتبر فارسی داشته باشند."
                        )
                    }
                }
                is SettingControlType.Toggle -> {
                    if (control.onLabelFa.isBlank() || control.offLabelFa.isBlank()) {
                        errors += PluginVerificationError(
                            code = PluginVerificationErrorCode.INVALID_SETTING_CONTROL_SPEC,
                            messageFa = "برچسب‌های کلید دوحالته «${spec.titleFa}» نمی‌تواند خالی باشد."
                        )
                    }
                }
                is SettingControlType.CustomList -> {
                    if (control.itemNameFa.isBlank()) {
                        errors += PluginVerificationError(
                            code = PluginVerificationErrorCode.INVALID_SETTING_CONTROL_SPEC,
                            messageFa = "عنوان آیتم فهرست «${spec.titleFa}» نمی‌تواند خالی باشد."
                        )
                    }
                }
            }
        }
    }
}
