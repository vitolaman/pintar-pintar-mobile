package com.getmobilestack.kmp.pintar.learning

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class CertificateViewTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test fun `issued certificates open by their delivery mode`() {
        assertEquals(CertificateView.Link("https://merchant.example/c/1"), certificateView(CertificateStatus("issued", delivery = "link", certificateUrl = "https://merchant.example/c/1")))
        assertEquals(CertificateView.File("https://cdn.example/c.pdf"), certificateView(CertificateStatus("issued", delivery = "file", downloadUrl = "https://cdn.example/c.pdf")))
        val template = CertificateTemplate("Pengantar Gambar Teknik", "Enrico", 85.0, "ABC123")
        assertIs<CertificateView.Template>(certificateView(CertificateStatus("issued", delivery = "template", template = template, certificateNumber = "PGT-0001")))
    }

    @Test fun `pending or unsafe certificates have no view`() {
        assertNull(certificateView(CertificateStatus("pending", delivery = "link", certificateUrl = "https://merchant.example/c/1")))
        assertNull(certificateView(CertificateStatus("issued", delivery = "link", certificateUrl = "javascript:alert(1)")))
        assertNull(certificateView(null))
    }

    @Test fun `template certificate decodes from the learning response`() {
        val status = json.decodeFromString<CertificateStatus>(
            """{"status":"issued","cert_no":"PGT-0001","file_download_url":null,"delivery":"template","certificate_url":null,"template":{"class_name":"Kelas","merchant_logo_url":null,"mentor_name":null,"signature_url":null,"final_score":null,"verification_code":"V1"},"graded_assignments":1,"assignment_count":2,"requirements":{"auto_issue":false,"min_attendance_percent":75,"min_score":70},"progress":50,"attendance_percent":null,"average_score":null}""",
        )
        assertEquals("V1", status.template?.verificationCode)
        assertEquals(2, status.assignmentCount)
    }
}
