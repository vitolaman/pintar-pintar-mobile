package com.getmobilestack.kmp.pintar.text

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UserTextTest {
    private fun text(value: String) = userText(value, Color.Blue)

    @Test fun `plain text keeps lines and turns hyphen bullets into dots`() {
        assertEquals("Paket ini:\n• Video\n• File & latihan\n\nSelesai", text("Paket ini:\r\n- Video\n- File & latihan\n\nSelesai").text)
    }

    @Test fun `editor HTML becomes styled text without tags`() {
        val result = text("<p>Belajar <b>AutoCAD</b> &amp; <em>Revit</em></p><ul><li>Satu</li><li>Dua</li></ul>")
        assertEquals("Belajar AutoCAD & Revit\n\n• Satu\n• Dua", result.text)
        val bold = result.spanStyles.single { it.item.fontWeight == FontWeight.Bold }
        assertEquals("AutoCAD", result.text.substring(bold.start, bold.end))
    }

    @Test fun `line breaks typed inside formatted text stay`() {
        assertEquals("Baris satu\nBaris dua", text("<b>Baris satu</b>\nBaris  dua").text)
    }

    @Test fun `ordered lists are numbered`() {
        assertEquals("1. Satu\n2. Dua", text("<ol><li>Satu</li><li>Dua</li></ol>").text)
    }

    @Test fun `only web and mail links stay clickable`() {
        val result = text("""<p><a href="https://pintarpintar.id">Situs</a> <a href="javascript:alert(1)">Jahat</a> <a href='mailto:a@b.id'>Surel</a></p>""")
        assertEquals("Situs Jahat Surel", result.text)
        val links = result.getLinkAnnotations(0, result.length).map { (it.item as LinkAnnotation.Url).url }
        assertEquals(listOf("https://pintarpintar.id", "mailto:a@b.id"), links)
    }

    @Test fun `scripts and unknown tags never show`() {
        val result = text("<div>Halo<script>alert('x')</script><img src=x onerror=alert(1)> <span style=\"color:red\">dunia</span></div><br>")
        assertEquals("Halo dunia", result.text)
        assertTrue('<' !in result.text)
    }

    @Test fun `entities decode including numeric`() {
        assertEquals("Rp 100 < 200 \" ' é", decodeEntities("Rp&nbsp;100 &lt; 200 &quot; &#39; &#xE9;"))
    }
}
