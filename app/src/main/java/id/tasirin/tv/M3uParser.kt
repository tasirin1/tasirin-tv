package id.tasirin.tv

/**
 * Parser playlist M3U (format iptv-org dan sejenisnya).
 * Mendukung atribut tvg-logo/group-title/http-referrer/http-user-agent
 * pada #EXTINF dan baris #EXTVLCOPT / #EXTGRP.
 */
object M3uParser {

    private val attrRegex = Regex("""([\w-]+)="([^"]*)"""")
    private val qualityRegex = Regex("""\s*\((?:\d{3,4}[pi]|HD|SD|FHD|UHD)\)\s*$""", RegexOption.IGNORE_CASE)
    private val tagRegex = Regex("""\s*\[[^\]]*]\s*$""")

    private val groupNames = mapOf(
        "undefined" to "Lainnya",
        "general" to "Umum",
        "news" to "Berita",
        "religious" to "Religi",
        "kids" to "Anak",
        "movies" to "Film",
        "sports" to "Olahraga",
        "music" to "Musik",
        "entertainment" to "Hiburan",
        "education" to "Pendidikan",
        "business" to "Bisnis",
        "cooking" to "Kuliner",
        "lifestyle" to "Gaya Hidup",
        "documentary" to "Dokumenter",
        "comedy" to "Komedi",
        "animation" to "Animasi",
        "weather" to "Cuaca",
        "travel" to "Wisata",
        "science" to "Sains",
        "culture" to "Budaya",
        "family" to "Keluarga",
        "series" to "Serial",
    )

    fun parse(text: String): List<Channel> {
        val result = mutableListOf<Channel>()
        val seenUrls = mutableSetOf<String>()

        var name = ""
        var logo = ""
        var group = ""
        var referer = ""
        var userAgent = ""
        var pending = false

        fun reset() {
            name = ""; logo = ""; group = ""; referer = ""; userAgent = ""
            pending = false
        }

        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    reset()
                    pending = true
                    val attrs = attrRegex.findAll(line).associate {
                        it.groupValues[1].lowercase() to it.groupValues[2]
                    }
                    logo = attrs["tvg-logo"].orEmpty()
                    group = attrs["group-title"].orEmpty()
                    referer = attrs["http-referrer"].orEmpty()
                    userAgent = attrs["http-user-agent"].orEmpty()
                    name = cleanName(nameAfterComma(line))
                }
                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    val opt = line.substringAfter(':')
                    when {
                        opt.startsWith("http-referrer=", ignoreCase = true) ->
                            referer = opt.substringAfter('=').trim()
                        opt.startsWith("http-user-agent=", ignoreCase = true) ->
                            userAgent = opt.substringAfter('=').trim()
                    }
                }
                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    group = line.substringAfter(':').trim()
                }
                line.startsWith("#") -> Unit // tag lain diabaikan
                else -> {
                    val url = line
                    if (pending && name.isNotEmpty() &&
                        (url.startsWith("http://") || url.startsWith("https://")) &&
                        seenUrls.add(url)
                    ) {
                        val displayGroup = displayGroup(group)
                        // Channel dewasa tidak ditampilkan.
                        if (!displayGroup.equals("Adult", true) &&
                            !displayGroup.equals("XXX", true)
                        ) {
                            result += Channel(
                                name = name,
                                url = url,
                                logoUrl = logo,
                                group = displayGroup,
                                referer = referer,
                                userAgent = userAgent,
                            )
                        }
                    }
                    reset()
                }
            }
        }
        return result
    }

    /** Nama channel adalah teks sesudah koma pertama di luar tanda kutip. */
    private fun nameAfterComma(line: String): String {
        var inQuotes = false
        for (i in line.indices) {
            val c = line[i]
            if (c == '"') inQuotes = !inQuotes
            if (c == ',' && !inQuotes) return line.substring(i + 1).trim()
        }
        return ""
    }

    /** "RCTI HD (1080p) [Not 24/7]" -> "RCTI HD". */
    fun cleanName(raw: String): String {
        var n = raw.trim()
        while (true) {
            val stripped = n.replace(tagRegex, "").replace(qualityRegex, "").trim()
            if (stripped == n) break
            n = stripped
        }
        return n
    }

    fun displayGroup(raw: String): String {
        val g = raw.trim()
        if (g.isEmpty()) return "Lainnya"
        return groupNames[g.lowercase()] ?: g
    }

    /** Urutan kategori: yang umum di atas, Lainnya paling bawah. */
    fun sortGroups(groups: Collection<String>): List<String> {
        val preferred = listOf(
            "Umum", "Berita", "Hiburan", "Olahraga", "Film", "Anak",
            "Musik", "Religi", "Pendidikan", "Bisnis", "Kuliner",
            "Gaya Hidup", "Dokumenter", "Komedi", "Animasi", "Serial",
            "Keluarga", "Budaya", "Sains", "Wisata", "Cuaca",
        )
        return groups.sortedWith(
            compareBy<String> {
                when {
                    it == "Lainnya" -> Int.MAX_VALUE
                    preferred.indexOf(it) >= 0 -> preferred.indexOf(it)
                    else -> preferred.size
                }
            }.thenBy { it.lowercase() }
        )
    }
}
