package id.tasirin.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uParserTest {

    @Test
    fun `parse atribut dan header vlcopt`() {
        val text = """
            #EXTM3U
            #EXTINF:-1 tvg-id="KompasTV.id" tvg-logo="https://contoh/logo.png" http-referrer="https://contoh.tv/" group-title="News",Kompas TV (1080p)
            #EXTVLCOPT:http-user-agent=Mozilla/5.0 Contoh
            https://contoh.tv/live/kompas.m3u8
        """.trimIndent()
        val channels = M3uParser.parse(text)
        assertEquals(1, channels.size)
        val c = channels[0]
        assertEquals("Kompas TV", c.name)
        assertEquals("https://contoh.tv/live/kompas.m3u8", c.url)
        assertEquals("https://contoh/logo.png", c.logoUrl)
        assertEquals("Berita", c.group)
        assertEquals("https://contoh.tv/", c.referer)
        assertEquals("Mozilla/5.0 Contoh", c.userAgent)
    }

    @Test
    fun `nama mengandung koma dan user agent berkoma`() {
        val text = """
            #EXTINF:-1 http-user-agent="Mozilla/5.0 (Windows NT 10.0; Win64, x64)" group-title="General",TV, Indonesia (720p) [Not 24/7]
            https://contoh.tv/a.m3u8
        """.trimIndent()
        val channels = M3uParser.parse(text)
        assertEquals(1, channels.size)
        assertEquals("TV, Indonesia", channels[0].name)
        assertEquals("Umum", channels[0].group)
    }

    @Test
    fun `duplikat url dan channel dewasa dibuang`() {
        val text = """
            #EXTINF:-1 group-title="General",Satu
            https://contoh.tv/sama.m3u8
            #EXTINF:-1 group-title="General",Dua
            https://contoh.tv/sama.m3u8
            #EXTINF:-1 group-title="Adult",Tiga
            https://contoh.tv/dewasa.m3u8
            #EXTINF:-1 group-title="Undefined",Empat
            http://contoh.tv/empat.m3u8
        """.trimIndent()
        val channels = M3uParser.parse(text)
        assertEquals(listOf("Satu", "Empat"), channels.map { it.name })
        assertEquals("Lainnya", channels[1].group)
    }

    @Test
    fun `urutan kategori umum di atas lainnya di bawah`() {
        val sorted = M3uParser.sortGroups(
            listOf("Lainnya", "Religi", "Berita", "Umum", "Zebra")
        )
        assertEquals(listOf("Umum", "Berita", "Religi", "Zebra", "Lainnya"), sorted)
        assertTrue(M3uParser.parse("").isEmpty())
    }
}
