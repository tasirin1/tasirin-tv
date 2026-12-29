package id.tasirin.tv

import org.junit.Assert.assertEquals
import org.junit.Test

class ChannelOrderingTest {

    private fun ch(name: String) = Channel(name, "https://contoh.tv/$name.m3u8")

    @Test
    fun `channel nasional populer di depan`() {
        val input = listOf(
            ch("AFBTV Kupang"), ch("Moji"), ch("SCTV"), ch("RCTI HD"),
            ch("Trans7 HD"), ch("GTV"), ch("TVRI Aceh"), ch("TVRI HD"),
            ch("Kompas TV"), ch("Indosiar HD"),
        )
        val sorted = ChannelOrdering.sort(input).map { it.name }
        assertEquals(
            listOf(
                "RCTI HD", "GTV", "Trans7 HD", "Indosiar HD", "SCTV",
                "Moji", "Kompas TV", "TVRI HD", "AFBTV Kupang", "TVRI Aceh",
            ),
            sorted,
        )
    }
}
