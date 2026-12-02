package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.domain.model.AudioTrack
import com.example.domain.model.LyricLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LyricsRepository(private val context: Context) {

    fun parseLrc(rawText: String): List<LyricLine> {
        val lines = mutableListOf<LyricLine>()
        val tagRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")

        rawText.lineSequence().forEach { line ->
            val matches = tagRegex.findAll(line).toList()
            if (matches.isNotEmpty()) {
                val lyricBody = tagRegex.replace(line, "").trim()
                if (lyricBody.isNotEmpty()) {
                    matches.forEach { match ->
                        val min = match.groupValues[1].toLongOrNull() ?: 0L
                        val sec = match.groupValues[2].toLongOrNull() ?: 0L
                        val fracStr = match.groupValues[3]
                        val ms = when (fracStr.length) {
                            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                            3 -> fracStr.toLongOrNull() ?: 0L
                            else -> 0L
                        }
                        val totalMs = min * 60_000L + sec * 1_000L + ms
                        lines += LyricLine(timestampMs = totalMs, text = lyricBody)
                    }
                }
            }
        }

        if (lines.isEmpty()) {
            // Plain text fallback (unsynchronized lines)
            rawText.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("[") }
                .forEachIndexed { idx, text ->
                    lines += LyricLine(timestampMs = idx * 4_000L, text = text)
                }
        }

        return lines.sortedBy { it.timestampMs }
    }

    suspend fun loadLyricsForTrack(track: AudioTrack): List<LyricLine> = withContext(Dispatchers.IO) {
        val savedLrc = File(lyricsCacheDir(), "${track.id}.lrc")
        if (savedLrc.exists()) {
            return@withContext parseLrc(savedLrc.readText())
        }

        // Attempt sidecar .lrc next to local file if readable
        val uri = runCatching { Uri.parse(track.contentUri) }.getOrNull()
        if (uri?.scheme == "file") {
            val audioFile = uri.path?.let(::File)
            val sidecar = audioFile?.parentFile?.let { File(it, "${audioFile.nameWithoutExtension}.lrc") }
            if (sidecar != null && sidecar.exists() && sidecar.canRead()) {
                return@withContext parseLrc(sidecar.readText())
            }
        }
        emptyList()
    }

    suspend fun importLrcFromUri(trackId: String, uri: Uri): List<LyricLine> = withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: return@withContext emptyList()
        val parsed = parseLrc(raw)
        if (parsed.isNotEmpty()) {
            val out = File(lyricsCacheDir(), "$trackId.lrc")
            out.writeText(raw)
        }
        parsed
    }

    suspend fun saveCustomLyrics(trackId: String, rawText: String): List<LyricLine> = withContext(Dispatchers.IO) {
        val parsed = parseLrc(rawText)
        if (parsed.isNotEmpty()) {
            File(lyricsCacheDir(), "$trackId.lrc").writeText(rawText)
        }
        parsed
    }

    fun activeLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var active = 0
        for (i in lines.indices) {
            if (lines[i].timestampMs <= positionMs) {
                active = i
            } else {
                break
            }
        }
        return active
    }

    private fun lyricsCacheDir(): File {
        return File(context.filesDir, "lyrics").apply { mkdirs() }
    }
}
