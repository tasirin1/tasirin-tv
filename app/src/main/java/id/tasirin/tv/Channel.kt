package id.tasirin.tv

/** Satu channel dari playlist M3U. */
data class Channel(
    val name: String,
    val url: String,
    val logoUrl: String = "",
    val group: String = "Lainnya",
    val referer: String = "",
    val userAgent: String = "",
) {
    /** Kunci stabil untuk favorit/terakhir. */
    val key: String get() = "$name|$url"
}
