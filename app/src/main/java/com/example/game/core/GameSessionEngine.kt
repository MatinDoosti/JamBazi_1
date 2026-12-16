package com.example.game.core

import com.example.core.gameapi.GameCategory
import com.example.core.gameapi.GameMetadata
import com.example.core.gameapi.GamePlugin
import com.example.core.gameapi.PluginCapability
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodecException
import com.example.raft.model.VersionedPayloadEnvelope
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * توصیفگر استاندارد و مستقل از پلتفرم یک پلاگین بازی برای ثبت در موتور بازی و کاتالوگ.
 */
data class GamePluginDescriptor(
    val gameId: String,
    val titleFa: String,
    val titleEn: String,
    val descriptionFa: String,
    val descriptionEn: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val category: GameCategory,
    val supportsHiddenState: Boolean,
    val requiresPrivateSealing: Boolean,
    val supportsLocalPrivateDrafts: Boolean,
    val configSchemaVersion: Int,
    val stateSchemaVersion: Int,
    val commandSchemaVersion: Int
)

fun GameMetadata.toPluginDescriptor(
    titleEn: String,
    descriptionEn: String,
    commandSchemaVersion: Int = 1,
    requiresPrivateSealing: Boolean = PluginCapability.HIDDEN_INFORMATION in capabilities
): GamePluginDescriptor = GamePluginDescriptor(
    gameId = id,
    titleFa = titleFa,
    titleEn = titleEn,
    descriptionFa = shortDescriptionFa,
    descriptionEn = descriptionEn,
    minPlayers = playerLimit.minPlayers,
    maxPlayers = playerLimit.maxPlayers,
    category = category,
    supportsHiddenState = PluginCapability.HIDDEN_INFORMATION in capabilities,
    requiresPrivateSealing = requiresPrivateSealing,
    supportsLocalPrivateDrafts = PluginCapability.LOCAL_DRAFTS in capabilities,
    configSchemaVersion = configSchemaVersion,
    stateSchemaVersion = stateSchemaVersion,
    commandSchemaVersion = commandSchemaVersion
)

/**
 * تصویر قطعی و غیرقابل تغییر از یک شرکت‌کننده برای مصرف در ماشین وضعیت بازی.
 */
data class GameParticipantSnapshot(
    val playerId: PlayerId,
    val displayName: String,
    val joinOrder: Long,
    val status: ParticipantStatus
) {
    val isActive: Boolean
        get() = status == ParticipantStatus.ACTIVE
}

fun RoomParticipant.toGameSnapshot(): GameParticipantSnapshot = GameParticipantSnapshot(
    playerId = playerId,
    displayName = displayName,
    joinOrder = joinOrder,
    status = status
)

/**
 * بستر قطعی برگرفته از مدخل تعهدشده Raft و وضعیت حاکمیت اتاق هنگام اعمال یک فرمان بازی.
 * هیچ مقدار غیرقطعی مانند زمان ساعت محلی (`System.currentTimeMillis()`) در این بستر وجود ندارد.
 */
data class GameSessionContext(
    val roomId: RoomId,
    val governanceMode: RoomGovernanceMode,
    val humanHostPlayerId: PlayerId?,
    val participants: Map<PlayerId, GameParticipantSnapshot>,
    val logIndex: Long,
    val logTerm: Long
) {
    val activePlayerIds: Set<PlayerId>
        get() = participants.values.filter { it.isActive }.map { it.playerId }.toSet()
}

/**
 * نتیجه قطعی اعمال یک فرمان روی ماشین وضعیت بازی.
 */
sealed interface GameTransitionOutcome {
    data class Applied(val summary: String) : GameTransitionOutcome
    data class Rejected(val reason: String) : GameTransitionOutcome
}

/**
 * رکورد ممیزی انتقال وضعیت بازی در یک اندیس تعهدشده Raft.
 */
data class GameTransitionRecord(
    val logIndex: Long,
    val term: Long,
    val actionId: ActionId,
    val gameId: String,
    val outcome: GameTransitionOutcome
)

/**
 * رتبه نهایی یک بازیکن با رتبه‌بندی مسابقه‌ای قطعی (Competition Ranking: 1, 1, 3).
 */
data class PlayerMatchStanding(
    val playerId: PlayerId,
    val totalScore: Int,
    val rank: Int
)

/**
 * قرارداد کدگذار/رمزگشای باینری صریح و Big-Endian برای فرمان‌های هر پلاگین بازی.
 */
interface GameCommandCodec<C> {
    val gameId: String
    val schemaVersion: Int

    fun encodePayload(command: C): ByteArray
    fun decodePayload(bytes: ByteArray): C

    fun encodeToEnvelope(command: C): VersionedPayloadEnvelope {
        val wireBytes = GameCommandWireCodec.wrap(
            gameId = gameId,
            gamePayload = encodePayload(command)
        )
        return VersionedPayloadEnvelope(
            schemaVersion = GameCommandWireCodec.WIRE_VERSION,
            contentType = VersionedPayloadEnvelope.CONTENT_TYPE_GAME_COMMAND,
            payload = wireBytes
        )
    }

    fun decodeFromEnvelope(envelope: VersionedPayloadEnvelope): C {
        val frame = GameCommandWireCodec.unwrapFromEnvelope(envelope)
        if (frame.gameId != gameId) {
            throw PayloadEnvelopeCodecException(
                "Game command envelope targets '${frame.gameId}', expected '$gameId'"
            )
        }
        return decodePayload(frame.gamePayload)
    }
}

/**
 * قاب مسیریابی مستقل از پلاگین برای مدخل‌های `jambazi/game-cmd` در لاگ Raft.
 *
 * قالب باینری (Big-Endian):
 * `[4B MAGIC='JGM1'][4B wireVersion=1][4B gameIdLen][gameId UTF-8][4B payloadLen][gamePayload]`
 */
data class GameCommandWireFrame(
    val gameId: String,
    val gamePayload: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is GameCommandWireFrame) return false
        return gameId == other.gameId && gamePayload.contentEquals(other.gamePayload)
    }

    override fun hashCode(): Int = 31 * gameId.hashCode() + gamePayload.contentHashCode()
}

object GameCommandWireCodec {
    private const val MAGIC: Int = 0x4A474D31 // "JGM1"
    const val WIRE_VERSION: Int = 1

    fun wrap(gameId: String, gamePayload: ByteArray): ByteArray {
        require(gameId.isNotBlank()) { "gameId must not be blank" }
        val writer = GameBinaryWriter()
        writer.writeInt(MAGIC)
        writer.writeInt(WIRE_VERSION)
        writer.writeString(gameId)
        writer.writeBytes(gamePayload)
        return writer.toByteArray()
    }

    fun unwrap(bytes: ByteArray): GameCommandWireFrame {
        if (bytes.size < 16) {
            throw PayloadEnvelopeCodecException("Truncated game wire frame (${bytes.size} bytes)")
        }
        val reader = GameBinaryReader(bytes)
        val magic = reader.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid game wire magic: 0x${magic.toString(16)}")
        }
        val version = reader.readInt()
        if (version != WIRE_VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported game wire version: $version")
        }
        val gameId = reader.readString()
        if (gameId.isBlank()) {
            throw PayloadEnvelopeCodecException("Blank gameId in game wire frame")
        }
        val payload = reader.readBytes()
        if (reader.hasRemaining()) {
            throw PayloadEnvelopeCodecException(
                "Unexpected trailing bytes in game wire frame (${reader.remaining()} bytes)"
            )
        }
        return GameCommandWireFrame(gameId = gameId, gamePayload = payload)
    }

    fun unwrapFromEnvelope(envelope: VersionedPayloadEnvelope): GameCommandWireFrame {
        if (envelope.contentType != VersionedPayloadEnvelope.CONTENT_TYPE_GAME_COMMAND) {
            throw PayloadEnvelopeCodecException(
                "Unexpected game envelope contentType: ${envelope.contentType}"
            )
        }
        if (envelope.schemaVersion != WIRE_VERSION) {
            throw PayloadEnvelopeCodecException(
                "Unsupported game envelope schemaVersion: ${envelope.schemaVersion}"
            )
        }
        return unwrap(envelope.payload)
    }
}

/**
 * قرارداد ماشین وضعیت قطعی و خالص هر جلسه بازی.
 */
interface GameSessionStateMachine<S : Any, C : Any> {
    val gameId: String
    val state: S
    val isMatchFinished: Boolean
    val finalStandings: List<PlayerMatchStanding>

    fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: C
    ): GameTransitionOutcome

    fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome?

    fun onEarlyTermination(
        context: GameSessionContext
    ): GameTransitionOutcome
}

/**
 * قرارداد توسعه‌یافته پلاگین‌های دارای موتور اجرایی قطعی.
 * تمامی بازی‌های واقعی آینده (اسم فامیل، اونو، نقطه و خط، جاسوس، ۱۱ برگ، اسم رمز، خفاشی، یوگی)
 * این رابط را پیاده‌سازی می‌کنند و بدون هیچ تغییری در Raft یا حاکمیت اتاق به هسته متصل می‌شوند.
 */
interface EngineBackedGamePlugin<S : Any, C : Any> : GamePlugin {
    val descriptor: GamePluginDescriptor
    val commandCodec: GameCommandCodec<C>
    val hiddenStateSealerHook: HiddenStateSealerHook
        get() = OpenInformationNoOpSealerHook

    fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<S, C>
}

/**
 * ابزار مشترک نوشتن باینری Big-Endian برای کدگذارهای فرمان بازی (بدون سریال‌سازی Java/Kotlin).
 */
class GameBinaryWriter {
    private val stream = ByteArrayOutputStream()
    private val scratch = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN)

    fun writeByte(value: Byte) {
        stream.write(value.toInt() and 0xFF)
    }

    fun writeBoolean(value: Boolean) {
        writeByte(if (value) 1.toByte() else 0.toByte())
    }

    fun writeInt(value: Int) {
        scratch.clear()
        scratch.putInt(value)
        stream.write(scratch.array(), 0, 4)
    }

    fun writeLong(value: Long) {
        scratch.clear()
        scratch.putLong(value)
        stream.write(scratch.array(), 0, 8)
    }

    fun writeString(value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        writeInt(bytes.size)
        stream.write(bytes)
    }

    fun writeBytes(bytes: ByteArray) {
        writeInt(bytes.size)
        stream.write(bytes)
    }

    fun writeStringMap(map: Map<String, String>) {
        val sorted = map.entries.sortedBy { it.key }
        writeInt(sorted.size)
        for ((k, v) in sorted) {
            writeString(k)
            writeString(v)
        }
    }

    fun toByteArray(): ByteArray = stream.toByteArray()
}

/**
 * ابزار مشترک خواندن باینری Big-Endian با بررسی دقیق طول و مرز بافر.
 */
class GameBinaryReader(bytes: ByteArray) {
    private val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)

    fun hasRemaining(): Boolean = buffer.hasRemaining()
    fun remaining(): Int = buffer.remaining()

    fun readByte(): Byte {
        if (buffer.remaining() < 1) {
            throw PayloadEnvelopeCodecException("Unexpected EOF reading byte")
        }
        return buffer.get()
    }

    fun readBoolean(): Boolean = when (val b = readByte()) {
        0.toByte() -> false
        1.toByte() -> true
        else -> throw PayloadEnvelopeCodecException("Invalid boolean byte: $b")
    }

    fun readInt(): Int {
        if (buffer.remaining() < 4) {
            throw PayloadEnvelopeCodecException("Unexpected EOF reading int")
        }
        return buffer.int
    }

    fun readLong(): Long {
        if (buffer.remaining() < 8) {
            throw PayloadEnvelopeCodecException("Unexpected EOF reading long")
        }
        return buffer.long
    }

    fun readString(): String {
        val len = readInt()
        if (len < 0 || len > buffer.remaining()) {
            throw PayloadEnvelopeCodecException("Invalid UTF-8 string length: $len")
        }
        val bytes = ByteArray(len)
        buffer.get(bytes)
        return String(bytes, Charsets.UTF_8)
    }

    fun readBytes(): ByteArray {
        val len = readInt()
        if (len < 0 || len > buffer.remaining()) {
            throw PayloadEnvelopeCodecException("Invalid byte-array length: $len")
        }
        val bytes = ByteArray(len)
        buffer.get(bytes)
        return bytes
    }

    fun readStringMap(maxEntries: Int = 64): Map<String, String> {
        val count = readInt()
        if (count < 0 || count > maxEntries) {
            throw PayloadEnvelopeCodecException("Invalid map entry count: $count")
        }
        val result = LinkedHashMap<String, String>(count)
        repeat(count) {
            val k = readString()
            val v = readString()
            result[k] = v
        }
        return result
    }
}
