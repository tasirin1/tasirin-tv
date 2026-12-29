package id.tasirin.tv

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Mengambil playlist M3U dari URL pilihan pengguna.
 * Bawaan: daftar channel publik Indonesia dari iptv-org.
 * Hasil terakhir disimpan sebagai cache supaya aplikasi tetap
 * bisa dibuka saat jaringan bermasalah.
 */
class PlaylistRepository(context: Context) {

    private val cacheFile = File(context.filesDir, "playlist_cache.m3u")
    private val cacheUrlFile = File(context.filesDir, "playlist_cache.url")

    data class Result(val channels: List<Channel>, val fromCache: Boolean)

    /** Harus dipanggil dari thread latar. */
    fun load(url: String): Result {
        return try {
            val text = download(url)
            val channels = M3uParser.parse(text)
            if (channels.isEmpty()) throw IllegalStateException("Playlist kosong")
            cacheFile.writeText(text)
            cacheUrlFile.writeText(url)
            Result(channels, fromCache = false)
        } catch (e: Exception) {
            val cached = readCache(url)
            if (cached.isNotEmpty()) {
                Result(cached, fromCache = true)
            } else {
                throw e
            }
        }
    }

    private fun readCache(url: String): List<Channel> {
        return try {
            if (!cacheFile.exists()) return emptyList()
            if (cacheUrlFile.exists() && cacheUrlFile.readText().trim() != url) {
                return emptyList()
            }
            M3uParser.parse(cacheFile.readText())
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun download(url: String): String {
        var current = url
        repeat(5) {
            val conn = URL(current).openConnection() as HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.instanceFollowRedirects = false
            conn.setRequestProperty("User-Agent", "TasirinTV/0.1.0")
            conn.setRequestProperty("Accept", "*/*")
            try {
                when (val code = conn.responseCode) {
                    in 200..299 -> return conn.inputStream.bufferedReader().use { it.readText() }
                    in 300..399 -> {
                        val location = conn.getHeaderField("Location")
                            ?: throw IllegalStateException("Redirect tanpa alamat (HTTP $code)")
                        current = URL(URL(current), location).toString()
                    }
                    else -> throw IllegalStateException("HTTP $code saat mengambil playlist")
                }
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Terlalu banyak redirect")
    }

    companion object {
        const val DEFAULT_PLAYLIST_URL =
            "https://iptv-org.github.io/iptv/countries/id.m3u"
    }
}
