package com.example.game.sheryadetnare.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.graphics.scale
import androidx.core.net.toUri
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.Locale

/**
 * اسکنر فوق‌سریع موسیقی محلی مبتنی بر Storage Access Framework (Android 7 تا 16 / API 24-36):
 * - پیمایش بازگشتی تمام زیرپوشه‌ها بدون سقف ۹۸ یا ۱۰۰ آهنگ (پشتیبانی تا ۲٬۵۰۰ آهنگ).
 * - شناسایی تمام فرمت‌های صوتی اندروید بر اساس MIME و پسوند (به‌صورت case-insensitive).
 * - جفت‌سازی هوشمند فایل‌های متن همگام `.lrc` و `.txt` در همان پوشه یا کل درخت پوشه‌ها.
 * - اسکن اولیه آنی (< ۱ ثانیه) بدون اجرای `MediaMetadataRetriever` داخل حلقه اسکن؛
 *   فراداده‌های ID3 و کاور آلبوم به‌صورت تنبل (`enrichTrackMetadata`) فقط برای آهنگ دور جاری خوانده می‌شوند.
 */
object LocalMusicScanner {

    const val MAX_FOLDER_TRACKS = 2_500
    private const val MAX_TREE_DEPTH = 12
    private const val MAX_LRC_BYTES = 256 * 1024
    private const val MAX_ARTWORK_DIM_PX = 260
    private const val DEFAULT_ESTIMATED_DURATION_MS = 180_000L

    internal val SUPPORTED_EXTENSIONS = setOf(
        "mp3", "m4a", "aac", "flac", "ogg", "opus",
        "wav", "wma", "amr", "3gp", "webm", "mpeg", "mp2", "mp4"
    )
    private val LYRICS_EXTENSIONS = setOf("lrc", "txt")
    private val TRACK_PREFIX_REGEX = Regex("""^\d{1,3}[\s._-]+""")
    private val NORMALIZE_PUNCT_REGEX = Regex("""[\p{P}\p{S}\u200C]+""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    /**
     * بررسی خالص کاتلین برای تشخیص فایل‌های صوتی مجاز (قابل تست در JVM).
     */
    fun isSupportedAudioFile(fileName: String, mimeType: String = ""): Boolean {
        val cleanMime = mimeType.trim().lowercase(Locale.US)
        if (cleanMime.startsWith("video/")) return false
        if (cleanMime.startsWith("audio/") || cleanMime == "application/ogg") return true
        val ext = fileName.trim().substringAfterLast('.', "").lowercase(Locale.US)
        return ext.isNotEmpty() && ext in SUPPORTED_EXTENSIONS
    }

    /**
     * بررسی پسوند فایل متن همگام (`.lrc` یا `.txt`).
     */
    fun isLyricsFile(fileName: String): Boolean {
        val ext = fileName.trim().substringAfterLast('.', "").lowercase(Locale.US)
        return ext in LYRICS_EXTENSIONS
    }

    /**
     * نرمال‌سازی کلید نام فایل برای جفت‌سازی مطمئن `.mp3` با `.lrc` / `.txt`.
     */
    fun normalizeMatchKey(name: String): String =
        name.trim()
            .lowercase(Locale.ROOT)
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace('ة', 'ه')
            .replace(NORMALIZE_PUNCT_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()

    /**
     * اسکن فوری فایل‌های انتخاب‌شده از `OpenMultipleDocuments` (بدون مسدودسازی با `MediaMetadataRetriever`).
     */
    fun scanPickedAudioUris(
        context: Context,
        uris: List<Uri>,
        lrcByBaseName: Map<String, Uri> = emptyMap()
    ): List<SongTrackItem> {
        val result = ArrayList<SongTrackItem>(minOf(uris.size, MAX_FOLDER_TRACKS))
        for (uri in uris) {
            if (result.size >= MAX_FOLDER_TRACKS) break
            val meta = queryFastDocumentMeta(context, uri)
            val displayName = meta.displayName.ifEmpty { uri.lastPathSegment.orEmpty() }
            if (displayName.isEmpty()) continue
            val baseKey = normalizeMatchKey(LrcLyricsParser.baseNameWithoutExtension(displayName))
            val matchingLrcUri = if (baseKey.isNotEmpty()) lrcByBaseName[baseKey] else null
            val (artist, title) = parseArtistAndTitleFromFilename(displayName)
            result += SongTrackItem(
                id = "local_${uri.toString().hashCode().toUInt()}",
                title = title,
                artist = artist,
                durationMs = DEFAULT_ESTIMATED_DURATION_MS,
                sourceType = SongSourceType.LOCAL_DEVICE,
                audioUriOrUrl = uri.toString(),
                lrcUriString = matchingLrcUri?.toString(),
                sizeBytes = meta.sizeBytes,
                lastModifiedMs = meta.lastModifiedMs
            )
        }
        return result
    }

    /**
     * پیمایش بازگشتی و فوق‌سریع پوشه انتخاب‌شده با `OpenDocumentTree`.
     * در طول اسکن فقط ستون‌های سریع `DocumentsContract` خوانده می‌شوند.
     */
    fun scanFolderTree(context: Context, treeUri: Uri): List<SongTrackItem> {
        val resolver = context.contentResolver
        val rootDocId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (_: Throwable) {
            return emptyList()
        }

        val audioEntries = ArrayList<ScannedAudioEntry>(256)
        // Prefer .lrc over .txt when both exist for the same key
        val sameFolderLyrics = HashMap<String, Pair<Uri, Boolean>>()
        val globalLyrics = HashMap<String, Pair<Uri, Boolean>>()
        val visitedDocIds = HashSet<String>()
        val queue = ArrayDeque<Pair<String, Int>>()
        queue.add(rootDocId to 0)
        visitedDocIds.add(rootDocId)

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        while (queue.isNotEmpty() && audioEntries.size < MAX_FOLDER_TRACKS) {
            val (parentDocId, depth) = queue.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            try {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                    while (cursor.moveToNext() && audioEntries.size < MAX_FOLDER_TRACKS) {
                        val docId = if (idCol >= 0) cursor.getString(idCol).orEmpty() else ""
                        val name = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                        if (docId.isEmpty() || name.isEmpty()) continue

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth < MAX_TREE_DEPTH && visitedDocIds.add(docId)) {
                                queue.add(docId to (depth + 1))
                            }
                            continue
                        }

                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        when {
                            isLyricsFile(name) -> {
                                val isLrc = name.substringAfterLast('.', "").equals("lrc", ignoreCase = true)
                                val baseKey = normalizeMatchKey(LrcLyricsParser.baseNameWithoutExtension(name))
                                if (baseKey.isNotEmpty()) {
                                    val folderKey = "$parentDocId|$baseKey"
                                    val existingFolder = sameFolderLyrics[folderKey]
                                    if (existingFolder == null || (isLrc && !existingFolder.second)) {
                                        sameFolderLyrics[folderKey] = docUri to isLrc
                                    }
                                    val existingGlobal = globalLyrics[baseKey]
                                    if (existingGlobal == null || (isLrc && !existingGlobal.second)) {
                                        globalLyrics[baseKey] = docUri to isLrc
                                    }
                                }
                            }
                            isSupportedAudioFile(name, mime) -> {
                                val sizeBytes = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                                val lastMod = if (modCol >= 0 && !cursor.isNull(modCol)) cursor.getLong(modCol).coerceAtLeast(0L) else 0L
                                audioEntries += ScannedAudioEntry(
                                    uri = docUri,
                                    displayName = name,
                                    parentDocId = parentDocId,
                                    sizeBytes = sizeBytes,
                                    lastModifiedMs = lastMod
                                )
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
                // Skip unreadable directories gracefully and continue scanning siblings
            }
        }

        val tracks = ArrayList<SongTrackItem>(audioEntries.size)
        for (entry in audioEntries) {
            val baseKey = normalizeMatchKey(LrcLyricsParser.baseNameWithoutExtension(entry.displayName))
            val lrcUri = if (baseKey.isNotEmpty()) {
                sameFolderLyrics["${entry.parentDocId}|$baseKey"]?.first
                    ?: globalLyrics[baseKey]?.first
            } else {
                null
            }
            val (artist, title) = parseArtistAndTitleFromFilename(entry.displayName)
            tracks += SongTrackItem(
                id = "local_${entry.uri.toString().hashCode().toUInt()}",
                title = title,
                artist = artist,
                durationMs = DEFAULT_ESTIMATED_DURATION_MS,
                sourceType = SongSourceType.LOCAL_DEVICE,
                audioUriOrUrl = entry.uri.toString(),
                lrcUriString = lrcUri?.toString(),
                sizeBytes = entry.sizeBytes,
                lastModifiedMs = entry.lastModifiedMs
            )
        }
        return tracks
    }

    /**
     * استخراج تنبل فراداده‌های ID3، مدت‌زمان دقیق، کاور آلبوم و متن همگام `.lrc/.txt`
     * فقط برای ۱ آهنگ انتخاب‌شده (یا ۱ آهنگ پیش‌بارگذاری دور بعد).
     */
    fun enrichTrackMetadata(context: Context, track: SongTrackItem): SongTrackItem {
        if (track.sourceType != SongSourceType.LOCAL_DEVICE) return track
        val uri = try {
            track.audioUriOrUrl.toUri()
        } catch (_: Throwable) {
            return track
        }

        val parsedLrc = track.parsedLrc ?: track.lrcUriString?.let { lrcStr ->
            try {
                readLrcText(context, lrcStr.toUri())?.let { LrcLyricsParser.parse(it) }
            } catch (_: Throwable) {
                null
            }
        }

        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val id3Title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            val id3Artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(1_000L)
                ?: track.durationMs
            val artBytes = track.artworkBytes ?: try {
                retriever.embeddedPicture?.let { downscaleArtwork(it) }
            } catch (_: Throwable) {
                null
            }
            track.copy(
                title = id3Title ?: track.title,
                artist = id3Artist ?: track.artist,
                durationMs = durationMs,
                artworkBytes = artBytes,
                parsedLrc = parsedLrc
            )
        } catch (_: Throwable) {
            track.copy(parsedLrc = parsedLrc)
        } finally {
            try {
                retriever.release()
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * محتوای متنی فایل `.lrc` / `.txt` را با پشتیبانی از UTF-8 / UTF-16 و سقف حجم ایمن می‌خواند.
     */
    fun readLrcText(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(4096)
                var total = 0
                while (total < MAX_LRC_BYTES) {
                    val read = stream.read(chunk, 0, minOf(chunk.size, MAX_LRC_BYTES - total))
                    if (read <= 0) break
                    buffer.write(chunk, 0, read)
                    total += read
                }
                val bytes = buffer.toByteArray()
                when {
                    bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
                        String(bytes, Charset.forName("UTF-16LE"))
                    bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
                        String(bytes, Charset.forName("UTF-16BE"))
                    else -> String(bytes, Charsets.UTF_8)
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * استخراج نام خواننده و عنوان آهنگ از نام فایل به‌عنوان fallback سریع (مثلاً `Artist - SongTitle.mp3`).
     */
    fun parseArtistAndTitleFromFilename(fileName: String): Pair<String, String> {
        val base = LrcLyricsParser.baseNameWithoutExtension(fileName)
            .replace('_', ' ')
            .replace(TRACK_PREFIX_REGEX, "")
            .trim()
        val separators = listOf(" - ", " – ", " — ")
        for (sep in separators) {
            val idx = base.indexOf(sep)
            if (idx > 0 && idx + sep.length < base.length) {
                val artist = base.substring(0, idx).trim()
                val title = base.substring(idx + sep.length).trim()
                if (artist.isNotEmpty() && title.isNotEmpty()) {
                    return artist to title
                }
            }
        }
        return "خواننده ناشناس" to base.ifEmpty { "آهنگ بدون نام" }
    }

    private fun downscaleArtwork(rawBytes: ByteArray): ByteArray? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null
        var sampleSize = 1
        while (
            boundsOpts.outWidth / sampleSize > MAX_ARTWORK_DIM_PX * 2 ||
            boundsOpts.outHeight / sampleSize > MAX_ARTWORK_DIM_PX * 2
        ) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts) ?: return null
        return try {
            val scale = minOf(
                1f,
                MAX_ARTWORK_DIM_PX.toFloat() / maxOf(bmp.width, bmp.height).coerceAtLeast(1)
            )
            val scaled = if (scale < 0.99f) {
                bmp.scale(
                    width = (bmp.width * scale).toInt().coerceAtLeast(1),
                    height = (bmp.height * scale).toInt().coerceAtLeast(1)
                )
            } else {
                bmp
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 84, out)
            if (scaled !== bmp) scaled.recycle()
            bmp.recycle()
            out.toByteArray()
        } catch (_: Throwable) {
            try {
                bmp.recycle()
            } catch (_: Throwable) {
            }
            null
        }
    }

    private fun queryFastDocumentMeta(context: Context, uri: Uri): FastDocumentMeta {
        return try {
            val projection = arrayOf(
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameCol = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndex(OpenableColumns.SIZE)
                    val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    FastDocumentMeta(
                        displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else "",
                        sizeBytes = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L,
                        lastModifiedMs = if (modCol >= 0 && !cursor.isNull(modCol)) cursor.getLong(modCol).coerceAtLeast(0L) else 0L
                    )
                } else {
                    FastDocumentMeta()
                }
            } ?: FastDocumentMeta()
        } catch (_: Throwable) {
            FastDocumentMeta(displayName = uri.lastPathSegment.orEmpty())
        }
    }

    private data class ScannedAudioEntry(
        val uri: Uri,
        val displayName: String,
        val parentDocId: String,
        val sizeBytes: Long,
        val lastModifiedMs: Long
    )

    private data class FastDocumentMeta(
        val displayName: String = "",
        val sizeBytes: Long = 0L,
        val lastModifiedMs: Long = 0L
    )
}
