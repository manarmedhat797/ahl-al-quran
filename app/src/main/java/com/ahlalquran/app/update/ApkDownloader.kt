package com.ahlalquran.app.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

/** Resumable APK download (HTTP Range) with SHA-256 verification. Progress is 0..1, or null if size unknown. */
object ApkDownloader {

    suspend fun download(
        url: String,
        dir: File,
        release: ReleaseInfo,
        onProgress: (Float?) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val final = File(dir, "update-${release.versionCode}.apk")
        val part = File(dir, "update-${release.versionCode}.apk.part")

        // Drop APKs/partials of other versions.
        dir.listFiles()?.forEach { if (it != final && it != part) it.delete() }

        if (final.exists() && sha256(final) == release.sha256) {
            onProgress(1f)
            return@withContext final
        }
        final.delete()

        var existing = if (part.exists()) part.length() else 0L
        val builder = Request.Builder().url(url)
        if (existing > 0) builder.header("Range", "bytes=$existing-")

        UpdateRepository.client.newCall(builder.build()).execute().use { res ->
            if (res.code == 416) { // our partial is not valid for this file -> start over next try
                part.delete()
                throw IOException("resume rejected, retry")
            }
            if (!res.isSuccessful) throw IOException("download failed HTTP ${res.code}")
            val partial = res.code == 206
            if (!partial) existing = 0 // server ignored Range
            val body = res.body ?: throw IOException("empty body")
            val total = if (release.size > 0) release.size
            else body.contentLength().let { if (it > 0) it + existing else -1L }

            FileOutputStream(part, partial && existing > 0).use { out ->
                val buf = ByteArray(64 * 1024)
                var received = existing
                val input = body.byteStream()
                while (true) {
                    coroutineContext.ensureActive()
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    received += n
                    onProgress(if (total > 0) (received.toFloat() / total).coerceIn(0f, 1f) else null)
                }
            }
        }

        if (sha256(part) != release.sha256) {
            part.delete()
            throw IOException("checksum mismatch")
        }
        if (!part.renameTo(final)) throw IOException("cannot finalize file")
        onProgress(1f)
        final
    }

    private fun sha256(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { s ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = s.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
