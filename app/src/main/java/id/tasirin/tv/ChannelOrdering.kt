package id.tasirin.tv

/**
 * Urutan tampil channel: stasiun nasional populer di depan
 * (seperti aplikasi TV umumnya), sisanya mengikuti urutan playlist.
 */
object ChannelOrdering {

    // Kunci dinormalkan: huruf kecil, hanya alfanumerik.
    private val priority = listOf(
        "rcti", "mnctv", "gtv", "inews",
        "trans7", "transtv", "indosiar", "sctv",
        "moji", "tvone", "antv", "mdtv",
        "kompastv", "metrotv", "rtv", "tvri",
        "garudatv", "nusantaratv", "btv", "beritasatu",
        "bnchannel", "net", "cnnindonesia", "cnbcindonesia",
        "channeljowo", "hanacarakatv",
    )

    private fun normalize(name: String): String =
        name.lowercase().filter { it.isLetterOrDigit() }

    /** Indeks prioritas, atau Int.MAX_VALUE bila bukan channel unggulan. */
    fun priorityOf(channel: Channel): Int {
        val n = normalize(channel.name)
        // Varian daerah TVRI tidak ikut unggulan, hanya TVRI nasional/HD.
        if (n.startsWith("tvri") && n != "tvri" && n != "tvrihd" &&
            n != "tvrinasional"
        ) {
            return Int.MAX_VALUE
        }
        val idx = priority.indexOfFirst { key ->
            n == key || n == key + "hd" || n == key + "indonesia" ||
                n == key + "nasional"
        }
        return if (idx >= 0) idx else Int.MAX_VALUE
    }

    fun sort(channels: List<Channel>): List<Channel> =
        channels.withIndex()
            .sortedWith(
                compareBy<IndexedValue<Channel>> { priorityOf(it.value) }
                    .thenBy { it.index }
            )
            .map { it.value }
}
