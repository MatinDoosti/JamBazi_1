package com.example.domain.model

import com.example.game.battleship.BattleshipConstants
import com.example.game.bluff.BluffConstants
import com.example.game.trivia.TriviaConstants
import com.example.game.golyapooch.GolYaPoochConstants
import com.example.game.daberna.DabernaConstants
import com.example.game.kahroba.KahrobaConstants
import com.example.game.football.FootballConstants
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chess.ChessConstants
import com.example.game.codenames.CodenamesConstants
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.khafashi.KhafashiConstants
import com.example.game.mafia.MafiaConstants
import com.example.game.mensch.MenschConstants
import com.example.game.pantomime.PantomimeConstants
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.spy.SpyConstants
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.uno.UnoConstants
import com.example.game.yogi.YogiConstants

/**
 * دسته‌بندی سبک بازی برای تنوع‌بخشی در پیشنهاد خودکار مراحل «جام دورهمی».
 */
enum class TournamentGameCategory {
    BOARD_STRATEGY,
    CARD,
    SOCIAL_DEDUCTION,
    WORD_TEAM,
    PARTY_ACTION
}

/**
 * منبع واحد و خالص Kotlin برای محدودیت دقیق تعداد بازیکنان بازی‌های Pass-and-Play.
 * هم [PASS_AND_PLAY_GAME_OPTIONS] در لایه UI و هم [PartyTournamentEngine] از این جدول استفاده می‌کنند
 * تا هرگز بازی ناسازگار با تعداد نفرات (مثل چهاربرگ ۳ نفره یا کدنیمز ۲ نفره) انتخاب نشود.
 */
data class PassAndPlayGameSpec(
    val gameId: String,
    val titleFa: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val defaultPlayers: Int,
    val category: TournamentGameCategory,
    val allowedPlayerCounts: List<Int>? = null
) {
    fun supportsPlayerCount(playerCount: Int): Boolean =
        if (!allowedPlayerCounts.isNullOrEmpty()) {
            playerCount in allowedPlayerCounts
        } else {
            playerCount in minPlayers..maxPlayers
        }

    fun exactAllowedCounts(): Set<Int> =
        if (!allowedPlayerCounts.isNullOrEmpty()) {
            allowedPlayerCounts.toSet()
        } else {
            (minPlayers..maxPlayers).toSet()
        }
}

val PASS_AND_PLAY_GAME_SPECS: List<PassAndPlayGameSpec> = listOf(
    PassAndPlayGameSpec(
        gameId = MenschConstants.GAME_ID,
        titleFa = "منچ",
        minPlayers = 2,
        maxPlayers = 4,
        defaultPlayers = 4,
        category = TournamentGameCategory.BOARD_STRATEGY
    ),
    PassAndPlayGameSpec(
        gameId = DotsAndBoxesConstants.GAME_ID,
        titleFa = "نقطه و خط",
        minPlayers = 2,
        maxPlayers = 4,
        defaultPlayers = 2,
        category = TournamentGameCategory.BOARD_STRATEGY
    ),
    PassAndPlayGameSpec(
        gameId = MafiaConstants.GAME_ID,
        titleFa = "مافیا",
        minPlayers = 5,
        maxPlayers = 12,
        defaultPlayers = 6,
        category = TournamentGameCategory.SOCIAL_DEDUCTION
    ),
    PassAndPlayGameSpec(
        gameId = SpyConstants.GAME_ID,
        titleFa = "جاسوس",
        minPlayers = 3,
        maxPlayers = 12,
        defaultPlayers = 4,
        category = TournamentGameCategory.SOCIAL_DEDUCTION
    ),
    PassAndPlayGameSpec(
        gameId = KhafashiConstants.GAME_ID,
        titleFa = "خفاشی",
        minPlayers = 3,
        maxPlayers = 12,
        defaultPlayers = 4,
        category = TournamentGameCategory.PARTY_ACTION
    ),
    PassAndPlayGameSpec(
        gameId = YogiConstants.GAME_ID,
        titleFa = "یوگی",
        minPlayers = 2,
        maxPlayers = 10,
        defaultPlayers = 3,
        category = TournamentGameCategory.PARTY_ACTION
    ),
    PassAndPlayGameSpec(
        gameId = CodenamesConstants.GAME_ID,
        titleFa = "کدنیمز",
        minPlayers = 4,
        maxPlayers = 10,
        defaultPlayers = 4,
        category = TournamentGameCategory.WORD_TEAM
    ),
    PassAndPlayGameSpec(
        gameId = UnoConstants.GAME_ID,
        titleFa = "اونو",
        minPlayers = 2,
        maxPlayers = 8,
        defaultPlayers = 4,
        category = TournamentGameCategory.CARD
    ),
    PassAndPlayGameSpec(
        gameId = HaftKhabisConstants.GAME_ID,
        titleFa = "هفت خبیث",
        minPlayers = 2,
        maxPlayers = 6,
        defaultPlayers = 4,
        category = TournamentGameCategory.CARD
    ),
    PassAndPlayGameSpec(
        gameId = ChaharBargConstants.GAME_ID,
        titleFa = "چهاربرگ",
        minPlayers = 2,
        maxPlayers = 4,
        defaultPlayers = 4,
        category = TournamentGameCategory.CARD,
        allowedPlayerCounts = listOf(2, 4)
    ),
    PassAndPlayGameSpec(
        gameId = PantomimeConstants.GAME_ID,
        titleFa = "پانتومیم",
        minPlayers = PantomimeConstants.MIN_PLAYERS,
        maxPlayers = PantomimeConstants.MAX_PLAYERS,
        defaultPlayers = PantomimeConstants.MIN_PLAYERS,
        category = TournamentGameCategory.PARTY_ACTION
    ),
    PassAndPlayGameSpec(
        gameId = SnakesAndLaddersConstants.GAME_ID,
        titleFa = "مار و پله",
        minPlayers = SnakesAndLaddersConstants.MIN_PLAYERS,
        maxPlayers = SnakesAndLaddersConstants.MAX_PLAYERS,
        defaultPlayers = SnakesAndLaddersConstants.MIN_PLAYERS,
        category = TournamentGameCategory.BOARD_STRATEGY
    ),
    PassAndPlayGameSpec(
        gameId = SherYadetNareConstants.GAME_ID,
        titleFa = "شعر یادت نره",
        minPlayers = SherYadetNareConstants.MIN_PLAYERS,
        maxPlayers = SherYadetNareConstants.MAX_PLAYERS,
        defaultPlayers = SherYadetNareConstants.MIN_PLAYERS,
        category = TournamentGameCategory.WORD_TEAM
    ),
    PassAndPlayGameSpec(
        gameId = TajerShahrConstants.GAME_ID,
        titleFa = "مونوپولی",
        minPlayers = TajerShahrConstants.MIN_PLAYERS,
        maxPlayers = TajerShahrConstants.MAX_PLAYERS,
        defaultPlayers = 4,
        category = TournamentGameCategory.BOARD_STRATEGY
    ),
    PassAndPlayGameSpec(
        gameId = ChessConstants.GAME_ID,
        titleFa = "شطرنج",
        minPlayers = ChessConstants.MIN_PLAYERS,
        maxPlayers = ChessConstants.MAX_PLAYERS,
        defaultPlayers = ChessConstants.MIN_PLAYERS,
        category = TournamentGameCategory.BOARD_STRATEGY
    ),
    PassAndPlayGameSpec(
        gameId = BattleshipConstants.GAME_ID,
        titleFa = "نبرد دریایی",
        minPlayers = BattleshipConstants.MIN_PLAYERS,
        maxPlayers = BattleshipConstants.MAX_PLAYERS,
        defaultPlayers = BattleshipConstants.MIN_PLAYERS,
        category = TournamentGameCategory.BOARD_STRATEGY
    ),
    PassAndPlayGameSpec(
        gameId = FootballConstants.GAME_ID,
        titleFa = "فوتبال انگشتی",
        minPlayers = FootballConstants.MIN_PLAYERS,
        maxPlayers = FootballConstants.MAX_PLAYERS,
        defaultPlayers = FootballConstants.MIN_PLAYERS,
        category = TournamentGameCategory.PARTY_ACTION
    ),
    PassAndPlayGameSpec(
        gameId = BluffConstants.GAME_ID,
        titleFa = "بلوف",
        minPlayers = BluffConstants.MIN_PLAYERS,
        maxPlayers = BluffConstants.MAX_PLAYERS,
        defaultPlayers = BluffConstants.DEFAULT_TOTAL_PLAYERS,
        category = TournamentGameCategory.CARD
    ),
    PassAndPlayGameSpec(
        gameId = TriviaConstants.GAME_ID,
        titleFa = "اطلاعات عمومی",
        minPlayers = 2,
        maxPlayers = TriviaConstants.MAX_PLAYERS,
        defaultPlayers = TriviaConstants.DEFAULT_TOTAL_PLAYERS,
        category = TournamentGameCategory.PARTY_ACTION
    ),
    PassAndPlayGameSpec(
        gameId = GolYaPoochConstants.GAME_ID,
        titleFa = "گل یا پوچ",
        minPlayers = 2,
        maxPlayers = GolYaPoochConstants.MAX_PLAYERS,
        defaultPlayers = 2,
        category = TournamentGameCategory.PARTY_ACTION,
        allowedPlayerCounts = listOf(2, 4, 6)
    ),
    PassAndPlayGameSpec(
        gameId = DabernaConstants.GAME_ID,
        titleFa = "دبرنا",
        minPlayers = 1,
        maxPlayers = 4,
        defaultPlayers = 2,
        category = TournamentGameCategory.PARTY_ACTION,
        allowedPlayerCounts = listOf(1, 2, 3, 4)
    ),
    PassAndPlayGameSpec(
        gameId = KahrobaConstants.GAME_ID,
        titleFa = "کهربا",
        minPlayers = 2,
        maxPlayers = 4,
        defaultPlayers = 3,
        category = TournamentGameCategory.BOARD_STRATEGY,
        allowedPlayerCounts = listOf(2, 3, 4)
    )
)

/**
 * الگوی امتیازدهی مراحل «جام دورهمی».
 */
enum class TournamentScoringPreset(
    val wireCode: String,
    val titleFa: String,
    val descriptionFa: String
) {
    CLASSIC_PODIUM(
        wireCode = "CLASSIC_PODIUM",
        titleFa = "کلاسیک (۳ / ۲ / ۱)",
        descriptionFa = "برنده ۳ امتیاز، نفر دوم ۲ امتیاز (در بازی‌های غیرتیمی) و بقیه ۱ امتیاز"
    ),
    WINNER_TAKES_ALL(
        wireCode = "WINNER_TAKES_ALL",
        titleFa = "فقط برنده (۳ / ۰)",
        descriptionFa = "برنده یا تیم برنده ۳ امتیاز و سایر بازیکنان ۰ امتیاز"
    );

    companion object {
        fun fromWireCode(raw: String?): TournamentScoringPreset =
            entries.firstOrNull { it.wireCode == raw } ?: CLASSIC_PODIUM
    }
}

enum class TournamentLegStatus(val wireCode: String) {
    PENDING("PENDING"),
    COMPLETED("COMPLETED"),
    SKIPPED("SKIPPED");

    companion object {
        fun fromWireCode(raw: String?): TournamentLegStatus =
            entries.firstOrNull { it.wireCode == raw } ?: PENDING
    }
}

data class TournamentPlayer(
    val id: String,
    val name: String
)

data class TournamentLeg(
    val legIndex: Int,
    val gameId: String,
    val status: TournamentLegStatus = TournamentLegStatus.PENDING,
    val winnerPlayerIds: List<String> = emptyList(),
    val runnerUpPlayerIds: List<String> = emptyList(),
    val pointsAwardedByPlayerId: Map<String, Int> = emptyMap(),
    val summaryNoteFa: String = "",
    val completedAtEpochMs: Long? = null
)

data class TournamentStandingRow(
    val rank: Int,
    val playerId: String,
    val playerName: String,
    val totalPoints: Int,
    val legsWon: Int,
    val legsPlayed: Int,
    val pointsByLegIndex: Map<Int, Int>
)

data class PartyTournamentState(
    val tournamentId: String,
    val titleFa: String = DEFAULT_TITLE_FA,
    val createdAtEpochMs: Long,
    val scoringPreset: TournamentScoringPreset = TournamentScoringPreset.CLASSIC_PODIUM,
    val players: List<TournamentPlayer>,
    val legs: List<TournamentLeg>,
    val currentLegIndex: Int = 0,
    val isFinished: Boolean = false,
    val finishedAtEpochMs: Long? = null
) {
    companion object {
        const val DEFAULT_TITLE_FA: String = "جام دورهمی"
    }
}

data class CompletedTournamentSummary(
    val tournamentId: String,
    val titleFa: String,
    val finishedAtEpochMs: Long,
    val playerCount: Int,
    val legCount: Int,
    val championNames: List<String>,
    val topScore: Int,
    val gameIds: List<String>
)

data class PartyTournamentArchive(
    val activeTournament: PartyTournamentState? = null,
    val completedHistory: List<CompletedTournamentSummary> = emptyList()
) {
    /**
     * ثبت ایمن و idempotent یک خلاصه جام پایان‌یافته در تاریخچه (حداکثر ۲۰ جام اخیر).
     */
    fun withArchivedSummary(summary: CompletedTournamentSummary): PartyTournamentArchive {
        val cleanId = summary.tournamentId.trim()
        if (cleanId.isEmpty()) return this
        val normalized = summary.copy(
            tournamentId = cleanId,
            titleFa = summary.titleFa.trim().ifEmpty { PartyTournamentState.DEFAULT_TITLE_FA },
            championNames = summary.championNames.map { it.trim() }.filter { it.isNotEmpty() },
            gameIds = summary.gameIds.map { it.trim() }.filter { it.isNotEmpty() }
        )
        val merged = (listOf(normalized) + completedHistory.filterNot { it.tournamentId == cleanId })
            .sortedWith(
                compareByDescending<CompletedTournamentSummary> { it.finishedAtEpochMs }
                    .thenByDescending { it.tournamentId }
            )
            .take(MAX_COMPLETED_HISTORY)
        return copy(completedHistory = merged)
    }

    companion object {
        const val MAX_COMPLETED_HISTORY: Int = 20
    }
}

/**
 * کدگذار/رمزگشای JSON سبک و بدون وابستگی خارجی برای بایگانی «جام دورهمی» در DataStore.
 * از UTF-8 فارسی، escape استاندارد و بازیابی بدون کرش در برابر ورودی خراب پشتیبانی می‌کند.
 */
object PartyTournamentArchiveJsonCodec {

    private const val SCHEMA_VERSION = 1

    fun encode(archive: PartyTournamentArchive): String = buildString(512) {
        append("{\"v\":").append(SCHEMA_VERSION)
        append(",\"a\":")
        val active = archive.activeTournament
        if (active == null) {
            append("null")
        } else {
            appendTournamentState(active)
        }
        append(",\"h\":[")
        archive.completedHistory.take(PartyTournamentArchive.MAX_COMPLETED_HISTORY).forEachIndexed { idx, s ->
            if (idx > 0) append(',')
            append("{\"id\":").appendQuoted(s.tournamentId)
            append(",\"t\":").appendQuoted(s.titleFa)
            append(",\"ft\":").append(s.finishedAtEpochMs)
            append(",\"pc\":").append(s.playerCount)
            append(",\"lc\":").append(s.legCount)
            append(",\"ch\":").appendStringList(s.championNames)
            append(",\"ts\":").append(s.topScore)
            append(",\"g\":").appendStringList(s.gameIds)
            append('}')
        }
        append("]}")
    }

    fun decode(raw: String?): PartyTournamentArchive {
        if (raw.isNullOrBlank()) return PartyTournamentArchive()
        return runCatching {
            val parser = TournamentJsonReader(raw)
            val root = parser.parseValue() as? Map<*, *> ?: return PartyTournamentArchive()
            parser.skipWhitespace()
            if (!parser.isAtEnd()) return PartyTournamentArchive()

            val active = (root["a"] as? Map<*, *>)?.let(::decodeTournamentState)
            val historyRaw = root["h"] as? List<*> ?: emptyList<Any?>()
            val seenIds = HashSet<String>()
            val history = buildList {
                for (item in historyRaw) {
                    val obj = item as? Map<*, *> ?: continue
                    val summary = decodeSummary(obj) ?: continue
                    if (seenIds.add(summary.tournamentId)) {
                        add(summary)
                    }
                }
            }
                .sortedWith(
                    compareByDescending<CompletedTournamentSummary> { it.finishedAtEpochMs }
                        .thenByDescending { it.tournamentId }
                )
                .take(PartyTournamentArchive.MAX_COMPLETED_HISTORY)

            PartyTournamentArchive(
                activeTournament = active,
                completedHistory = history
            )
        }.getOrElse { PartyTournamentArchive() }
    }

    private fun StringBuilder.appendTournamentState(state: PartyTournamentState) {
        append("{\"id\":").appendQuoted(state.tournamentId)
        append(",\"t\":").appendQuoted(state.titleFa)
        append(",\"ct\":").append(state.createdAtEpochMs)
        append(",\"sp\":").appendQuoted(state.scoringPreset.wireCode)
        append(",\"ci\":").append(state.currentLegIndex)
        append(",\"f\":").append(state.isFinished)
        append(",\"ft\":").append(state.finishedAtEpochMs ?: "null")
        append(",\"p\":[")
        state.players.forEachIndexed { idx, p ->
            if (idx > 0) append(',')
            append("{\"id\":").appendQuoted(p.id)
            append(",\"n\":").appendQuoted(p.name)
            append('}')
        }
        append("],\"l\":[")
        state.legs.forEachIndexed { idx, leg ->
            if (idx > 0) append(',')
            append("{\"i\":").append(leg.legIndex)
            append(",\"g\":").appendQuoted(leg.gameId)
            append(",\"s\":").appendQuoted(leg.status.wireCode)
            append(",\"w\":").appendStringList(leg.winnerPlayerIds)
            append(",\"r\":").appendStringList(leg.runnerUpPlayerIds)
            append(",\"pt\":").appendIntMap(leg.pointsAwardedByPlayerId)
            append(",\"n\":").appendQuoted(leg.summaryNoteFa)
            append(",\"ct\":").append(leg.completedAtEpochMs ?: "null")
            append('}')
        }
        append("]}")
    }

    private fun decodeTournamentState(obj: Map<*, *>): PartyTournamentState? {
        val id = (obj["id"] as? String)?.trim().orEmpty()
        if (id.isEmpty()) return null
        val playersRaw = obj["p"] as? List<*> ?: return null
        val seenPlayerIds = HashSet<String>()
        val players = buildList {
            for (item in playersRaw) {
                val po = item as? Map<*, *> ?: continue
                val pid = (po["id"] as? String)?.trim().orEmpty()
                val pname = (po["n"] as? String)?.trim().orEmpty()
                if (pid.isEmpty() || pname.isEmpty() || !seenPlayerIds.add(pid)) continue
                add(TournamentPlayer(id = pid, name = pname))
            }
        }
        if (players.size < PartyTournamentEngine.MIN_PLAYERS) return null

        val legsRaw = obj["l"] as? List<*> ?: return null
        val legs = buildList {
            for ((fallbackIdx, item) in legsRaw.withIndex()) {
                val lo = item as? Map<*, *> ?: continue
                val gameId = (lo["g"] as? String)?.trim().orEmpty()
                if (gameId.isEmpty()) continue
                add(
                    TournamentLeg(
                        legIndex = lo.intOrDefault("i", fallbackIdx),
                        gameId = gameId,
                        status = TournamentLegStatus.fromWireCode(lo["s"] as? String),
                        winnerPlayerIds = lo.stringList("w"),
                        runnerUpPlayerIds = lo.stringList("r"),
                        pointsAwardedByPlayerId = lo.intMap("pt"),
                        summaryNoteFa = (lo["n"] as? String).orEmpty(),
                        completedAtEpochMs = lo.nullableLong("ct")
                    )
                )
            }
        }.sortedBy { it.legIndex }
        if (legs.size < PartyTournamentEngine.MIN_LEGS) return null

        val isFinished = obj["f"] as? Boolean ?: legs.none { it.status == TournamentLegStatus.PENDING }
        val currentLegIndex = obj.intOrDefault("ci", 0).coerceIn(0, legs.lastIndex)
        return PartyTournamentState(
            tournamentId = id,
            titleFa = (obj["t"] as? String)?.trim()?.ifEmpty { PartyTournamentState.DEFAULT_TITLE_FA }
                ?: PartyTournamentState.DEFAULT_TITLE_FA,
            createdAtEpochMs = obj.longOrZero("ct"),
            scoringPreset = TournamentScoringPreset.fromWireCode(obj["sp"] as? String),
            players = players,
            legs = legs,
            currentLegIndex = currentLegIndex,
            isFinished = isFinished,
            finishedAtEpochMs = obj.nullableLong("ft")
        )
    }

    private fun decodeSummary(obj: Map<*, *>): CompletedTournamentSummary? {
        val id = (obj["id"] as? String)?.trim().orEmpty()
        if (id.isEmpty()) return null
        return CompletedTournamentSummary(
            tournamentId = id,
            titleFa = (obj["t"] as? String)?.trim()?.ifEmpty { PartyTournamentState.DEFAULT_TITLE_FA }
                ?: PartyTournamentState.DEFAULT_TITLE_FA,
            finishedAtEpochMs = obj.longOrZero("ft"),
            playerCount = obj.intOrDefault("pc", 0).coerceAtLeast(0),
            legCount = obj.intOrDefault("lc", 0).coerceAtLeast(0),
            championNames = obj.stringList("ch"),
            topScore = obj.intOrDefault("ts", 0),
            gameIds = obj.stringList("g")
        )
    }

    private fun StringBuilder.appendStringList(values: List<String>): StringBuilder {
        append('[')
        values.forEachIndexed { idx, value ->
            if (idx > 0) append(',')
            appendQuoted(value)
        }
        append(']')
        return this
    }

    private fun StringBuilder.appendIntMap(values: Map<String, Int>): StringBuilder {
        append('{')
        values.entries.sortedBy { it.key }.forEachIndexed { idx, (k, v) ->
            if (idx > 0) append(',')
            appendQuoted(k).append(':').append(v)
        }
        append('}')
        return this
    }

    private fun StringBuilder.appendQuoted(value: String): StringBuilder {
        append('"')
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
        return this
    }

    private fun Map<*, *>.intOrDefault(key: String, default: Int): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<*, *>.longOrZero(key: String): Long =
        (this[key] as? Number)?.toLong() ?: 0L

    private fun Map<*, *>.nullableLong(key: String): Long? =
        (this[key] as? Number)?.toLong()

    private fun Map<*, *>.stringList(key: String): List<String> =
        (this[key] as? List<*>)?.mapNotNull { (it as? String)?.takeIf { s -> s.isNotEmpty() } } ?: emptyList()

    private fun Map<*, *>.intMap(key: String): Map<String, Int> {
        val raw = this[key] as? Map<*, *> ?: return emptyMap()
        return buildMap {
            for ((k, v) in raw) {
                val keyStr = k as? String ?: continue
                val num = (v as? Number)?.toInt() ?: continue
                put(keyStr, num)
            }
        }
    }

    private class TournamentJsonReader(private val input: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= input.length

        fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        fun parseValue(): Any? {
            skipWhitespace()
            return when (peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> {
                    expectLiteral("true")
                    true
                }
                'f' -> {
                    expectLiteral("false")
                    false
                }
                'n' -> {
                    expectLiteral("null")
                    null
                }
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list += parseValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            skipWhitespace()
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = input[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > input.length) throw IllegalArgumentException("Invalid unicode escape")
                                sb.append(input.substring(pos, pos + 4).toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Unknown escape: \\$esc")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseNumber(): Long {
            val start = pos
            if (pos < input.length && input[pos] == '-') pos++
            while (pos < input.length && input[pos].isDigit()) pos++
            if (pos == start || (pos == start + 1 && input[start] == '-')) {
                throw IllegalArgumentException("Invalid number at $start")
            }
            return input.substring(start, pos).toLong()
        }

        private fun expectLiteral(literal: String) {
            if (!input.startsWith(literal, pos)) throw IllegalArgumentException("Expected '$literal' at $pos")
            pos += literal.length
        }

        private fun expect(expected: Char) {
            if (pos >= input.length || input[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at $pos")
            }
            pos++
        }

        private fun peek(): Char = if (pos < input.length) input[pos] else '\u0000'
    }
}
