package com.getmobilestack.kmp.pintar.feature.account

import com.getmobilestack.kmp.pintar.account.OwnCertificate
import com.getmobilestack.kmp.pintar.certificate.certificateDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CertificateOpeningTest {
    private fun cert(delivery: String?, file: String? = null, link: String? = null) =
        OwnCertificate("c", "class-1", "Kelas", delivery = delivery, fileUrl = file, certificateUrl = link)

    @Test fun `opens by delivery mode like the web`() {
        assertEquals(CertificateOpening.Web("https://merchant.example/cert"), certificateOpening(cert("link", link = "https://merchant.example/cert")))
        assertEquals(CertificateOpening.Web("https://cdn.example/c.pdf"), certificateOpening(cert("file", file = "https://cdn.example/c.pdf")))
        assertEquals(CertificateOpening.Web("https://cdn.example/old.pdf"), certificateOpening(cert(null, file = "https://cdn.example/old.pdf")))
        assertEquals(CertificateOpening.Template("class-1"), certificateOpening(cert("template")))
    }

    @Test fun `unsafe or missing links explain instead of opening`() {
        assertIs<CertificateOpening.Missing>(certificateOpening(cert("link", link = "javascript:alert(1)")))
        assertIs<CertificateOpening.Missing>(certificateOpening(cert("file")))
    }

    @Test fun `certificate dates keep the calendar day`() {
        assertEquals("12 Oktober 2026", certificateDate("2026-10-12"))
        assertEquals("", certificateDate(null))
    }
}
