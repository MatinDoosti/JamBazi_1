package com.example.domain.model

import com.example.core.gameapi.GameCategory
import com.example.core.gameapi.GameMetadata
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId
import com.example.governance.RoomParticipant
import kotlin.random.Random

/**
 * نتیجه یک مرحله تکمیل‌شده در «جام شبکه محلی».
 * با کلید `(legIndex, matchKey)` به‌صورت کاملاً idempotent نگهداری می‌شود.
 */
data class LanTournamentLegResult(
    val legIndex: Int,
    val gameId: String,
    val matchKey: String,
    val winnerPlayerIds: List<String> = emptyList(),
    val runnerUpPlayerIds: List<String> = emptyList(),
    val pointsAwardedByPlayerId: Map<String, Int> = emptyMap(),
    val summaryNoteFa: String = "",
    val completedAtEpochMs: Long = 0L
)

/**
 * یک ردیف از جدول رده‌بندی تجمعی «جام شبکه محلی».
 */
data class LanTournamentStandingRow(
    val rank: Int,
    val playerId: String,
    val displayName: String,
    val totalPoints: Int,
    val legsWon: Int,
    val legsPlayed: Int,
    val pointsByLegIndex: Map<Int, Int>
)

/**
 * وضعیت کامل و همگام‌شده «جام شبکه محلی» بین میزبان و تمام اعضای اتاق LAN.
 * از طریق کلید رزروشده `__jb_lan_tour` داخل `LobbySettings.customOptions`
 * روی همان بستر موجود Raft / Governance تکرار می‌شود و هیچ کدک باینری بازی‌ها را تغییر نمی‌دهد.
 */
data class LanTournamentState(
    val tournamentId: String,
    val titleFa: String = DEFAULT_TITLE_FA,
    val hostPlayerId: String? = null,
    val gameIds: List<String>,
    val currentGameIndex: Int = 0,
    val scoringPreset: TournamentScoringPreset = TournamentScoringPreset.CLASSIC_PODIUM,
    val completedMatchResults: List<LanTournamentLegResult> = emptyList(),
    val cumulativeStandingsByPlayerId: Map<String, Int> = emptyMap(),
    val playerDisplayNamesById: Map<String, String> = emptyMap(),
    val isFinished: Boolean = false
) {
    val currentGameId: String?
        get() = gameIds.getOrNull(currentGameIndex)

    val completedLegIndices: Set<Int>
        get() = completedMatchResults.mapTo(HashSet()) { it.legIndex }

    val isCurrentLegCompleted: Boolean
        get() = currentGameIndex in completedLegIndices

    val hasNextGame: Boolean
        get() = !isFinished && (currentGameIndex + 1) < gameIds.size

    val nextGameId: String?
        get() = if (hasNextGame) gameIds[currentGameIndex + 1] else null

    companion object {
        const val DEFAULT_TITLE_FA: String = "جام شبکه محلی"
        const val KEY_LAN_TOURNAMENT: String = "__jb_lan_tour"
    }
}

/**
 * موتور خالص و بدون وابستگی برای چرخه حیات، چیدمان هوشمند، امتیازدهی idempotent و
 * رتبه‌بندی «جام شبکه محلی» روی تمامی ۲۴ بازی ثبت‌شده در `GameRegistry`.
 */
object LanTournamentEngine {
    const val MIN_LEGS: Int = PartyTournamentEngine.MIN_LEGS
    const val MAX_LEGS: Int = PartyTournamentEngine.MAX_LEGS
    const val MAX_TITLE_LENGTH: Int = PartyTournamentEngine.MAX_TITLE_LENGTH

    private const val CLASSIC_WINNER_POINTS = 3
    private const val CLASSIC_RUNNER_UP_POINTS = 2
    private const val CLASSIC_PARTICIPANT_POINTS = 1
    private const val WTA_WINNER_POINTS = 3

    private val TEAM_OR_CO_WINNER_GAME_IDS: Set<String> = setOf(
        "codenames",
        "mafia",
        "spy",
        "pantomime",
        "golyapooch"
    )

    fun generateRecommendedLineup(
        availableGames: List<GameMetadata>,
        legCount: Int,
        seed: Long? = null
    ): List<String> {
        require(availableGames.isNotEmpty()) { "availableGames must not be empty" }
        val targetCount = legCount.coerceIn(MIN_LEGS, MAX_LEGS)
        val rng = Random(resolvePartyRandomSeed(seed))
        val pool = availableGames.shuffled(rng)

        val selected = mutableListOf<String>()
        val usedCounts = mutableMapOf<String, Int>()
        val usedCategories = mutableMapOf<GameCategory, Int>()

        while (selected.size < targetCount) {
            val lastId = selected.lastOrNull()
            val lastCat = availableGames.firstOrNull { it.id == lastId }?.category
            val candidates = pool.filterNot { it.id == lastId }.ifEmpty { pool }
            val pick = if (selected.size < pool.size) {
                val unused = pool.filter { (usedCounts[it.id] ?: 0) == 0 }
                val diffCat = unused.filter { it.category != lastCat }
                val sub = diffCat.ifEmpty { unused }
                sub.minByOrNull { usedCategories[it.category] ?: 0 } ?: sub.first()
            } else {
                val minUse = candidates.minOf { usedCounts[it.id] ?: 0 }
                val least = candidates.filter { (usedCounts[it.id] ?: 0) == minUse }
                val diffCat = least.filter { it.category != lastCat }
                val sub = diffCat.ifEmpty { least }
                sub[rng.nextInt(sub.size)]
            }
            selected += pick.id
            usedCounts[pick.id] = (usedCounts[pick.id] ?: 0) + 1
            usedCategories[pick.category] = (usedCategories[pick.category] ?: 0) + 1
        }
        return selected
    }

    fun createTournament(
        titleFa: String = LanTournamentState.DEFAULT_TITLE_FA,
        gameIds: List<String>,
        scoringPreset: TournamentScoringPreset = TournamentScoringPreset.CLASSIC_PODIUM,
        tournamentId: String,
        hostPlayerId: String? = null
    ): LanTournamentState {
        val cleanId = tournamentId.trim()
        require(cleanId.isNotEmpty()) { "tournamentId must not be blank" }
        val cleanGames = gameIds.map { it.trim() }.filter { it.isNotEmpty() }
        require(cleanGames.size in MIN_LEGS..MAX_LEGS) {
            "LAN tournament requires $MIN_LEGS..$MAX_LEGS games, got ${cleanGames.size}"
        }
        val cleanTitle = titleFa.trim().take(MAX_TITLE_LENGTH)
            .ifEmpty { LanTournamentState.DEFAULT_TITLE_FA }
        return LanTournamentState(
            tournamentId = cleanId,
            titleFa = cleanTitle,
            hostPlayerId = hostPlayerId?.trim()?.takeIf { it.isNotEmpty() },
            gameIds = cleanGames,
            currentGameIndex = 0,
            scoringPreset = scoringPreset,
            completedMatchResults = emptyList(),
            cumulativeStandingsByPlayerId = emptyMap(),
            playerDisplayNamesById = emptyMap(),
            isFinished = false
        )
    }

    /**
     * ثبت کاملاً idempotent نتیجه یک بازی LAN در وضعیت جام.
     * - امتیاز بازیکنان موقتاً قطع‌شده (DISCONNECTED) حفظ می‌شود.
     * - اگر همان `legIndex` یا همان `matchKey` قبلاً ثبت شده باشد، وضعیت بدون تغییر برمی‌گردد.
     */
    fun recordMatchResult(
        state: LanTournamentState,
        legIndex: Int,
        gameId: String,
        matchKey: String,
        standings: List<PlayerMatchStanding>,
        participants: Map<PlayerId, GameParticipantSnapshot> = emptyMap(),
        roomParticipants: Collection<RoomParticipant> = emptyList(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): LanTournamentState {
        if (legIndex !in state.gameIds.indices) return state
        val cleanKey = matchKey.trim().ifEmpty { "leg_${legIndex}_$gameId" }
        if (state.completedMatchResults.any { it.legIndex == legIndex || it.matchKey == cleanKey }) {
            return state
        }
        if (standings.isEmpty()) return state

        val names = LinkedHashMap(state.playerDisplayNamesById)
        roomParticipants.forEach { p ->
            if (p.displayName.isNotBlank()) names[p.playerId.value] = p.displayName.trim()
        }
        participants.forEach { (pid, snap) ->
            if (snap.displayName.isNotBlank()) names[pid.value] = snap.displayName.trim()
        }

        val sortedStandings = standings.sortedBy { it.rank }
        val topRank = sortedStandings.first().rank
        val winnerIds = sortedStandings
            .filter { it.rank == topRank }
            .map { it.playerId.value }
            .distinct()
        val winnerSet = winnerIds.toSet()

        val isTeamOrMulti = winnerIds.size > 1 ||
            gameId in TEAM_OR_CO_WINNER_GAME_IDS ||
            (gameId == "chahar_barg" && standings.size == 4)

        val runnerUpIds = if (isTeamOrMulti) {
            emptyList()
        } else {
            val remaining = sortedStandings.filterNot { it.playerId.value in winnerSet }
            val secondRank = remaining.firstOrNull()?.rank
            if (secondRank != null) {
                remaining.filter { it.rank == secondRank }.map { it.playerId.value }.distinct()
            } else {
                emptyList()
            }
        }
        val runnerUpSet = runnerUpIds.toSet()

        val pointsAwarded = LinkedHashMap<String, Int>()
        sortedStandings.forEach { row ->
            val pid = row.playerId.value
            val pts = when (state.scoringPreset) {
                TournamentScoringPreset.CLASSIC_PODIUM -> when {
                    pid in winnerSet -> CLASSIC_WINNER_POINTS
                    pid in runnerUpSet -> CLASSIC_RUNNER_UP_POINTS
                    else -> CLASSIC_PARTICIPANT_POINTS
                }
                TournamentScoringPreset.WINNER_TAKES_ALL ->
                    if (pid in winnerSet) WTA_WINNER_POINTS else 0
            }
            pointsAwarded[pid] = pts
        }

        val winnerNames = winnerIds.map { id -> names[id] ?: id }
        val summaryNote = if (winnerNames.isNotEmpty()) {
            "برنده: ${winnerNames.joinToString(" و ")}"
        } else {
            ""
        }

        val legResult = LanTournamentLegResult(
            legIndex = legIndex,
            gameId = gameId,
            matchKey = cleanKey,
            winnerPlayerIds = winnerIds,
            runnerUpPlayerIds = runnerUpIds,
            pointsAwardedByPlayerId = pointsAwarded,
            summaryNoteFa = summaryNote,
            completedAtEpochMs = nowEpochMs
        )

        val updatedCumulative = LinkedHashMap(state.cumulativeStandingsByPlayerId)
        pointsAwarded.forEach { (pid, pts) ->
            updatedCumulative[pid] = (updatedCumulative[pid] ?: 0) + pts
        }
        val updatedResults = (state.completedMatchResults + legResult).sortedBy { it.legIndex }
        val allDone = updatedResults.mapTo(HashSet()) { it.legIndex }.size >= state.gameIds.size

        return state.copy(
            completedMatchResults = updatedResults,
            cumulativeStandingsByPlayerId = updatedCumulative,
            playerDisplayNamesById = names,
            isFinished = allDone
        )
    }

    /**
     * حرکت به بازی بعدی چیدمان جام در همان اتاق LAN (در صورت باقی‌ماندن مرحله بعدی).
     */
    fun advanceToNextGame(state: LanTournamentState): LanTournamentState {
        if (state.isFinished) return state
        val completed = state.completedLegIndices
        val nextIdx = ((state.currentGameIndex + 1) until state.gameIds.size)
            .firstOrNull { it !in completed }
            ?: state.gameIds.indices.firstOrNull { it !in completed }
        return if (nextIdx != null) {
            state.copy(currentGameIndex = nextIdx)
        } else {
            state.copy(isFinished = true)
        }
    }

    /**
     * محاسبه جدول امتیازات تجمعی شامل تمام بازیکنان اتاق + بازیکنان موقتاً قطع‌شده دارای امتیاز.
     */
    fun computeStandings(
        state: LanTournamentState,
        currentRoomParticipants: Collection<RoomParticipant> = emptyList()
    ): List<LanTournamentStandingRow> {
        val names = LinkedHashMap(state.playerDisplayNamesById)
        val rosterOrder = LinkedHashMap<String, Int>()
        currentRoomParticipants
            .sortedBy { it.joinOrder }
            .forEachIndexed { idx, p ->
                names[p.playerId.value] = p.displayName.ifBlank { p.playerId.value }
                rosterOrder[p.playerId.value] = idx
            }

        val allIds = LinkedHashSet<String>()
        currentRoomParticipants.sortedBy { it.joinOrder }.forEach { allIds += it.playerId.value }
        state.cumulativeStandingsByPlayerId.keys.forEach { allIds += it }
        state.completedMatchResults.forEach { res ->
            allIds += res.pointsAwardedByPlayerId.keys
        }

        data class Accum(
            val order: Int,
            val playerId: String,
            val displayName: String,
            val totalPoints: Int,
            val legsWon: Int,
            val legsPlayed: Int,
            val byLeg: Map<Int, Int>
        )

        val accumulated = allIds.mapIndexed { fallbackIdx, pid ->
            var won = 0
            var played = 0
            val perLeg = LinkedHashMap<Int, Int>()
            state.completedMatchResults.sortedBy { it.legIndex }.forEach { res ->
                val pts = res.pointsAwardedByPlayerId[pid]
                if (pts != null) {
                    perLeg[res.legIndex] = pts
                    played += 1
                    if (pid in res.winnerPlayerIds) won += 1
                }
            }
            val total = if (perLeg.isNotEmpty()) {
                perLeg.values.sum()
            } else {
                state.cumulativeStandingsByPlayerId[pid] ?: 0
            }
            Accum(
                order = rosterOrder[pid] ?: (1000 + fallbackIdx),
                playerId = pid,
                displayName = names[pid] ?: pid,
                totalPoints = total,
                legsWon = won,
                legsPlayed = played,
                byLeg = perLeg
            )
        }.sortedWith(
            compareByDescending<Accum> { it.totalPoints }
                .thenByDescending { it.legsWon }
                .thenBy { it.order }
                .thenBy { it.playerId }
        )

        val rows = mutableListOf<LanTournamentStandingRow>()
        var currentRank = 1
        accumulated.forEachIndexed { idx, entry ->
            if (idx > 0) {
                val prev = accumulated[idx - 1]
                if (entry.totalPoints != prev.totalPoints || entry.legsWon != prev.legsWon) {
                    currentRank = idx + 1
                }
            }
            rows += LanTournamentStandingRow(
                rank = currentRank,
                playerId = entry.playerId,
                displayName = entry.displayName,
                totalPoints = entry.totalPoints,
                legsWon = entry.legsWon,
                legsPlayed = entry.legsPlayed,
                pointsByLegIndex = entry.byLeg
            )
        }
        return rows
    }

    /**
     * محدوده ایمن `maxPlayers` اتاق LAN که با بیشترین بازی انتخاب‌شده سازگار باشد.
     */
    fun recommendedRoomMaxPlayers(
        gameIds: List<String>,
        availableGames: List<GameMetadata>,
        defaultMax: Int = 8
    ): Int {
        val byId = availableGames.associateBy { it.id }
        val maxSupported = gameIds
            .mapNotNull { byId[it]?.playerLimit?.maxPlayers }
            .minOrNull()
        val minRequired = gameIds
            .mapNotNull { byId[it]?.playerLimit?.minPlayers }
            .maxOrNull() ?: 2
        val target = when {
            maxSupported != null && maxSupported >= minRequired -> maxSupported.coerceIn(minRequired, 12)
            else -> defaultMax.coerceIn(minRequired.coerceAtMost(12), 12)
        }
        return target.coerceIn(2, 12)
    }
}

/**
 * کدگذار/رمزگشای JSON سبک و بدون وابستگی برای ذخیره و همگام‌سازی [LanTournamentState]
 * در `LobbySettings.customOptions` با سازگاری کامل با اتاق‌های غیرتورنمنتی.
 */
object LanTournamentCodec {

    const val KEY_LAN_TOURNAMENT: String = LanTournamentState.KEY_LAN_TOURNAMENT
    private const val SCHEMA_VERSION = 1

    fun extractFromOptions(options: Map<String, String>?): LanTournamentState? {
        val raw = options?.get(KEY_LAN_TOURNAMENT) ?: return null
        return decode(raw)
    }

    fun stripFromOptions(options: Map<String, String>): Map<String, String> =
        if (options.containsKey(KEY_LAN_TOURNAMENT)) {
            options.filterKeys { it != KEY_LAN_TOURNAMENT }
        } else {
            options
        }

    fun putIntoOptions(
        options: Map<String, String>,
        tournament: LanTournamentState
    ): Map<String, String> = buildMap(options.size + 1) {
        putAll(options)
        put(KEY_LAN_TOURNAMENT, encode(tournament))
    }

    fun mergePreservingTournament(
        existingOptions: Map<String, String>,
        newGameOptions: Map<String, String>
    ): Map<String, String> {
        val cleanNew = stripFromOptions(newGameOptions)
        val encoded = existingOptions[KEY_LAN_TOURNAMENT] ?: return cleanNew
        return buildMap(cleanNew.size + 1) {
            putAll(cleanNew)
            put(KEY_LAN_TOURNAMENT, encoded)
        }
    }

    fun encode(state: LanTournamentState): String = buildString(512) {
        append("{\"v\":").append(SCHEMA_VERSION)
        append(",\"id\":").appendQuoted(state.tournamentId)
        append(",\"t\":").appendQuoted(state.titleFa)
        append(",\"hp\":")
        if (state.hostPlayerId != null) appendQuoted(state.hostPlayerId) else append("null")
        append(",\"g\":").appendStringList(state.gameIds)
        append(",\"ci\":").append(state.currentGameIndex)
        append(",\"sp\":").appendQuoted(state.scoringPreset.wireCode)
        append(",\"f\":").append(state.isFinished)
        append(",\"cs\":").appendIntMap(state.cumulativeStandingsByPlayerId)
        append(",\"pn\":").appendStringMap(state.playerDisplayNamesById)
        append(",\"r\":[")
        state.completedMatchResults.sortedBy { it.legIndex }.forEachIndexed { idx, res ->
            if (idx > 0) append(',')
            append("{\"i\":").append(res.legIndex)
            append(",\"g\":").appendQuoted(res.gameId)
            append(",\"mk\":").appendQuoted(res.matchKey)
            append(",\"w\":").appendStringList(res.winnerPlayerIds)
            append(",\"ru\":").appendStringList(res.runnerUpPlayerIds)
            append(",\"pt\":").appendIntMap(res.pointsAwardedByPlayerId)
            append(",\"n\":").appendQuoted(res.summaryNoteFa)
            append(",\"ct\":").append(res.completedAtEpochMs)
            append('}')
        }
        append("]}")
    }

    fun decode(raw: String?): LanTournamentState? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val reader = JsonReader(raw)
            val root = reader.parseValue() as? Map<*, *> ?: return null
            reader.skipWhitespace()
            if (!reader.isAtEnd()) return null

            val id = (root["id"] as? String)?.trim().orEmpty()
            if (id.isEmpty()) return null
            val gameIds = root.stringList("g")
            if (gameIds.isEmpty()) return null

            val resultsRaw = root["r"] as? List<*> ?: emptyList<Any?>()
            val results = buildList {
                for ((fallbackIdx, item) in resultsRaw.withIndex()) {
                    val obj = item as? Map<*, *> ?: continue
                    val gId = (obj["g"] as? String)?.trim().orEmpty()
                    if (gId.isEmpty()) continue
                    add(
                        LanTournamentLegResult(
                            legIndex = obj.intOrDefault("i", fallbackIdx),
                            gameId = gId,
                            matchKey = (obj["mk"] as? String).orEmpty(),
                            winnerPlayerIds = obj.stringList("w"),
                            runnerUpPlayerIds = obj.stringList("ru"),
                            pointsAwardedByPlayerId = obj.intMap("pt"),
                            summaryNoteFa = (obj["n"] as? String).orEmpty(),
                            completedAtEpochMs = obj.longOrZero("ct")
                        )
                    )
                }
            }.sortedBy { it.legIndex }

            val ci = root.intOrDefault("ci", 0).coerceIn(0, gameIds.lastIndex)
            LanTournamentState(
                tournamentId = id,
                titleFa = (root["t"] as? String)?.trim()?.ifEmpty { LanTournamentState.DEFAULT_TITLE_FA }
                    ?: LanTournamentState.DEFAULT_TITLE_FA,
                hostPlayerId = (root["hp"] as? String)?.trim()?.takeIf { it.isNotEmpty() },
                gameIds = gameIds,
                currentGameIndex = ci,
                scoringPreset = TournamentScoringPreset.fromWireCode(root["sp"] as? String),
                completedMatchResults = results,
                cumulativeStandingsByPlayerId = root.intMap("cs"),
                playerDisplayNamesById = root.stringMap("pn"),
                isFinished = root["f"] as? Boolean ?: (results.size >= gameIds.size)
            )
        }.getOrNull()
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

    private fun StringBuilder.appendStringMap(values: Map<String, String>): StringBuilder {
        append('{')
        values.entries.sortedBy { it.key }.forEachIndexed { idx, (k, v) ->
            if (idx > 0) append(',')
            appendQuoted(k).append(':').appendQuoted(v)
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

    private fun Map<*, *>.stringList(key: String): List<String> =
        (this[key] as? List<*>)?.mapNotNull { (it as? String)?.takeIf { s -> s.isNotEmpty() } } ?: emptyList()

    private fun Map<*, *>.intMap(key: String): Map<String, Int> {
        val raw = this[key] as? Map<*, *> ?: return emptyMap()
        return buildMap {
            for ((k, v) in raw) {
                val ks = k as? String ?: continue
                val n = (v as? Number)?.toInt() ?: continue
                put(ks, n)
            }
        }
    }

    private fun Map<*, *>.stringMap(key: String): Map<String, String> {
        val raw = this[key] as? Map<*, *> ?: return emptyMap()
        return buildMap {
            for ((k, v) in raw) {
                val ks = k as? String ?: continue
                val vs = v as? String ?: continue
                put(ks, vs)
            }
        }
    }

    private class JsonReader(private val input: String) {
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
                't' -> { expectLiteral("true"); true }
                'f' -> { expectLiteral("false"); false }
                'n' -> { expectLiteral("null"); null }
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek() == '}') { pos++; return map }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                map[key] = parseValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> { pos++; return map }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek() == ']') { pos++; return list }
            while (true) {
                list += parseValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> { pos++; return list }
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
