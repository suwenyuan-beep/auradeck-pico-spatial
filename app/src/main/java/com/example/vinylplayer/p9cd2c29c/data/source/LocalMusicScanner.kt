package com.example.vinylplayer.p9cd2c29c.data.source

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LocalSongItem(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val filePath: String,
    val uri: Uri,
    val hasLrc: Boolean = false,
    val lrcPath: String? = null,
    val coverPath: String? = null,
    val coverBytes: ByteArray? = null,
)

class LocalMusicScanner(private val context: Context) {

    suspend fun scanLocalMusic(): List<LocalSongItem> = withContext(Dispatchers.IO) {
        // 0. Ensure bundled royalty-free demo tracks from assets/music/ are seeded into app-private storage (no permissions needed)
        val bundledDir = seedBundledMusicIfNeeded()

        val result = mutableListOf<LocalSongItem>()

        // 1. Scan MediaStore Audio
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.TITLE} ASC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol).orEmpty().ifBlank { "未知曲目" }
                    val artist = cursor.getString(artistCol).orEmpty().ifBlank { "未知歌手" }
                    val album = cursor.getString(albumCol).orEmpty().ifBlank { "本地音乐" }
                    val duration = cursor.getLong(durCol)
                    val path = cursor.getString(dataCol).orEmpty()
                    val contentUri = ContentUris.withAppendedId(collection, id)

                    val (hasLrc, lrcPath) = checkLrcFile(path)
                    val coverPath = findCoverFile(path)
                    val coverBytes = extractEmbeddedCover(path, coverPath)

                    result.add(
                        LocalSongItem(
                            id = id,
                            title = title,
                            artist = if (artist == "<unknown>") "未知歌手" else artist,
                            album = if (album == "<unknown>") "本地音频" else album,
                            durationMs = duration,
                            filePath = path,
                            uri = contentUri,
                            hasLrc = hasLrc,
                            lrcPath = lrcPath,
                            coverPath = coverPath,
                            coverBytes = coverBytes,
                        ),
                    )
                }
            }
        }

        // 2. Also directly scan typical PICO storage directories (e.g. /sdcard/Music, app external files)
        val candidateDirs = listOfNotNull(
            bundledDir,
            context.getExternalFilesDir("Music"),
            File("/sdcard/Music"),
            File("/sdcard/Download"),
        ).distinctBy { it.absolutePath }

        for (dir in candidateDirs) {
            if (dir.isDirectory) {
                scanDirectoryRecursively(dir, result)
            }
        }

        result.distinctBy { it.filePath.ifBlank { it.title + it.artist } }
    }

    /**
     * Copies any bundled audio tracks (and optional .lrc / cover files) from APK `assets/music/`
     * into the app's private Music directory on first launch. Requires zero storage permissions.
     */
    private fun seedBundledMusicIfNeeded(): File? {
        val targetDir = context.getExternalFilesDir("Music") ?: File(context.filesDir, "Music")
        if (!targetDir.exists()) {
            targetDir.mkdirs()
        }
        runCatching {
            val assetFiles = context.assets.list("music").orEmpty()
            for (name in assetFiles) {
                val lower = name.lowercase()
                val shouldCopy = isAudioFile(name) ||
                    lower.endsWith(".lrc") ||
                    lower.endsWith(".jpg") ||
                    lower.endsWith(".jpeg") ||
                    lower.endsWith(".png") ||
                    lower.endsWith(".webp")
                if (!shouldCopy) continue

                val dest = File(targetDir, name)
                if (dest.isFile && dest.length() > 0L) continue

                val tmp = File(targetDir, "$name.tmp")
                context.assets.open("music/$name").use { input ->
                    BufferedOutputStream(FileOutputStream(tmp)).use { output ->
                        input.copyTo(output)
                    }
                }
                if (tmp.length() > 0L) {
                    tmp.renameTo(dest)
                } else {
                    tmp.delete()
                }
            }
        }
        return targetDir
    }

    private fun scanDirectoryRecursively(dir: File, outList: MutableList<LocalSongItem>) {
        val files = dir.listFiles() ?: return
        for (file in files) {
            if (file.isDirectory) {
                if (!file.name.startsWith(".")) {
                    scanDirectoryRecursively(file, outList)
                }
            } else if (isAudioFile(file.name)) {
                val path = file.absolutePath
                if (outList.none { it.filePath == path }) {
                    val song = extractSongFromFile(file)
                    outList.add(song)
                }
            }
        }
    }

    private fun extractSongFromFile(file: File): LocalSongItem {
        val path = file.absolutePath
        val (hasLrc, lrcPath) = checkLrcFile(path)
        var title = file.nameWithoutExtension
        var artist = "未知歌手"
        var album = "本地文件夹"
        var duration = 0L

        if (title.contains(" - ")) {
            val parts = title.split(" - ", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                artist = parts[0].trim()
                title = parts[1].trim()
            }
        }

        var coverBytes: ByteArray? = null

        runCatching {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(path)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { duration = it }
            coverBytes = retriever.embeddedPicture
            retriever.release()
        }
        val coverPath = findCoverFile(path)
        if (coverPath != null) {
            coverBytes = runCatching { File(coverPath).readBytes() }.getOrNull() ?: coverBytes
        }

        return LocalSongItem(
            id = file.hashCode().toLong(),
            title = title,
            artist = artist,
            album = album,
            durationMs = duration,
            filePath = path,
            uri = Uri.fromFile(file),
            hasLrc = hasLrc,
            lrcPath = lrcPath,
            coverPath = coverPath,
            coverBytes = coverBytes,
        )
    }

    private fun extractEmbeddedCover(audioPath: String, fallbackCoverPath: String?): ByteArray? {
        if (audioPath.isNotBlank()) {
            val embedded = runCatching {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(audioPath)
                val pic = retriever.embeddedPicture
                retriever.release()
                pic
            }.getOrNull()
            if (embedded != null && embedded.isNotEmpty()) return embedded
        }
        if (!fallbackCoverPath.isNullOrBlank()) {
            return runCatching { File(fallbackCoverPath).readBytes() }.getOrNull()
        }
        return null
    }

    private fun findCoverFile(audioPath: String): String? {
        if (audioPath.isBlank()) return null
        val audioFile = File(audioPath)
        val dotIdx = audioPath.lastIndexOf('.')
        if (dotIdx > 0) {
            val base = audioPath.substring(0, dotIdx)
            for (ext in listOf(".jpg", ".jpeg", ".png", ".webp")) {
                val f = File(base + ext)
                if (f.isFile && f.canRead()) return f.absolutePath
            }
        }
        val parent = audioFile.parentFile ?: return null
        for (name in listOf("cover.jpg", "cover.png", "folder.jpg", "album.jpg")) {
            val f = File(parent, name)
            if (f.isFile && f.canRead()) return f.absolutePath
        }
        return null
    }

    private fun checkLrcFile(audioPath: String): Pair<Boolean, String?> {
        if (audioPath.isBlank()) return false to null
        val dotIdx = audioPath.lastIndexOf('.')
        if (dotIdx <= 0) return false to null
        val lrcPath = audioPath.substring(0, dotIdx) + ".lrc"
        val lrcFile = File(lrcPath)
        if (lrcFile.isFile && lrcFile.canRead()) {
            return true to lrcPath
        }
        val upperLrc = File(audioPath.substring(0, dotIdx) + ".LRC")
        if (upperLrc.isFile && upperLrc.canRead()) {
            return true to upperLrc.absolutePath
        }
        return false to null
    }

    private fun isAudioFile(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".mp3") || lower.endsWith(".flac") ||
            lower.endsWith(".wav") || lower.endsWith(".aac") ||
            lower.endsWith(".ogg") || lower.endsWith(".m4a")
    }
}
