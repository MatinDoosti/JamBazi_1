package com.example.core.gameapi

/**
 * نتیجه ثبت یک پلاگین در [GameRegistry].
 */
sealed interface PluginRegistrationResult {
    data class Registered(val gameId: String) : PluginRegistrationResult
    data class DuplicateId(val gameId: String) : PluginRegistrationResult
    data class Rejected(
        val gameId: String,
        val errors: List<PluginVerificationError>
    ) : PluginRegistrationResult
}

/**
 * رجیستری مرکزی و اعتبارسنجی‌شده پلاگین‌های بازی.
 * فقط پلاگین‌های معتبر را ثبت می‌کند و در فهرست عمومی ([catalogGames]) صرفاً بازی‌های آماده انتشار را نمایش می‌دهد.
 */
class GameRegistry(
    private val verifier: PluginVerifier = PluginVerifier()
) {
    private val pluginsById = LinkedHashMap<String, GamePlugin>()

    fun register(plugin: GamePlugin): PluginRegistrationResult {
        val gameId = plugin.metadata.id
        if (pluginsById.containsKey(gameId)) {
            return PluginRegistrationResult.DuplicateId(gameId)
        }

        return when (val verification = verifier.verify(plugin)) {
            is PluginVerificationResult.Valid -> {
                pluginsById[gameId] = plugin
                PluginRegistrationResult.Registered(gameId)
            }
            is PluginVerificationResult.Invalid -> {
                PluginRegistrationResult.Rejected(gameId, verification.errors)
            }
        }
    }

    fun registerAll(plugins: Iterable<GamePlugin>): List<PluginRegistrationResult> {
        return plugins.map(::register)
    }

    fun findById(gameId: String): GamePlugin? = pluginsById[gameId]

    fun allVerifiedPlugins(): List<GamePlugin> = pluginsById.values.toList()

    /**
     * فهرست بازی‌های آماده نمایش برای کاربران نهایی.
     * پلاگین‌های آزمایشی ([PluginReleaseStatus.TEST_ONLY]) و مخفی ([PluginReleaseStatus.EXPERIMENTAL_HIDDEN])
     * هرگز در این فهرست ظاهر نمی‌شوند.
     */
    fun catalogGames(): List<GameMetadata> {
        return pluginsById.values
            .map { it.metadata }
            .filter { it.releaseStatus == PluginReleaseStatus.PRODUCTION_READY }
    }
}

/**
 * سازنده رجیستری تولیدی برنامه.
 * از فاز ۶ به بعد، پلاگین‌های آماده انتشار (نخستین بازی: «اسم فامیل») پس از عبور از [PluginVerifier]
 * در فهرست عمومی کاتالوگ ثبت می‌شوند.
 */
object DefaultGameRegistry {
    fun create(
        drawableResourceValidator: DrawableResourceValidator? = null
    ): GameRegistry {
        val registry = GameRegistry(
            PluginVerifier(drawableResourceValidator = drawableResourceValidator)
        )
        registry.register(com.example.game.esmfamil.EsmFamilGamePlugin())
        registry.register(com.example.game.dotsandboxes.DotsAndBoxesGamePlugin())
        registry.register(com.example.game.spy.SpyGamePlugin())
        registry.register(com.example.game.codenames.CodenamesGamePlugin())
        registry.register(com.example.game.uno.UnoGamePlugin())
        registry.register(com.example.game.haftkhabis.HaftKhabisGamePlugin())
        registry.register(com.example.game.chaharbarg.ChaharBargGamePlugin())
        registry.register(com.example.game.khafashi.KhafashiGamePlugin())
        registry.register(com.example.game.yogi.YogiGamePlugin())
        registry.register(com.example.game.hokm.HokmGamePlugin())
        registry.register(com.example.game.mensch.MenschGamePlugin())
        registry.register(com.example.game.mafia.MafiaGamePlugin())
        registry.register(com.example.game.pantomime.PantomimeGamePlugin())
        registry.register(com.example.game.snakesandladders.SnakesAndLaddersGamePlugin())
        registry.register(com.example.game.sheryadetnare.SherYadetNareGamePlugin())
        registry.register(com.example.game.tajershahr.TajerShahrGamePlugin())
        registry.register(com.example.game.chess.ChessGamePlugin())
        registry.register(com.example.game.battleship.BattleshipGamePlugin())
        registry.register(com.example.game.football.FootballGamePlugin())
        registry.register(com.example.game.bluff.BluffGamePlugin())
        registry.register(com.example.game.trivia.TriviaGamePlugin())
        registry.register(com.example.game.golyapooch.GolYaPoochGamePlugin())
        registry.register(com.example.game.daberna.DabernaGamePlugin())
        registry.register(com.example.game.kahroba.KahrobaGamePlugin())
        return registry
    }
}
