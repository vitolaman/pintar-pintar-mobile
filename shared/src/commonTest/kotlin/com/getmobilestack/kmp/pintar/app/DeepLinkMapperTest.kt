package com.getmobilestack.kmp.pintar.app

import kotlin.test.Test
import kotlin.test.assertEquals

class DeepLinkMapperTest {
    @Test
    fun `maps certificate deep link on prod, dev, www, and relative path`() {
        val expected = DeepLinkTarget.InApp(
            route = CertificatesRoute,
            workspace = Workspace.Learner,
            requiresAuth = true,
            isRootTab = false,
        )
        assertEquals(expected, DeepLinkMapper.resolve("/profile?tab=sertifikat"))
        assertEquals(expected, DeepLinkMapper.resolve("https://pintarpintar.id/profile?tab=sertifikat"))
        assertEquals(expected, DeepLinkMapper.resolve("https://www.pintarpintar.id/profile?tab=sertifikat#sertifikat"))
        assertEquals(expected, DeepLinkMapper.resolve("https://dev.pintarpintar.id/profile?utm_source=email&tab=sertifikat"))
    }

    @Test
    fun `maps all learner companion paths`() {
        assertEquals(
            DeepLinkTarget.InApp(AccountRoute, Workspace.Learner, requiresAuth = true, isRootTab = true),
            DeepLinkMapper.resolve("https://pintarpintar.id/profile"),
        )
        assertEquals(
            DeepLinkTarget.InApp(PortalRoute, Workspace.Learner, requiresAuth = true, isRootTab = true),
            DeepLinkMapper.resolve("/portal-saya"),
        )
        assertEquals(
            DeepLinkTarget.InApp(LearnRoute("cls-123", "kelas"), Workspace.Learner, requiresAuth = true),
            DeepLinkMapper.resolve("https://dev.pintarpintar.id/kelas/cls-123"),
        )
        assertEquals(
            DeepLinkTarget.InApp(LearnRoute("bc-456", "bootcamp"), Workspace.Learner, requiresAuth = true),
            DeepLinkMapper.resolve("/bootcamp/bc-456"),
        )
        assertEquals(
            DeepLinkTarget.InApp(OwnedProductRoute("prod-789"), Workspace.Learner, requiresAuth = true),
            DeepLinkMapper.resolve("https://pintarpintar.id/produk-digital/prod-789"),
        )
        assertEquals(
            DeepLinkTarget.InApp(MeetingRoute("meet-001"), Workspace.Learner, requiresAuth = true),
            DeepLinkMapper.resolve("/absensi/meet-001"),
        )
        assertEquals(
            DeepLinkTarget.InApp(CommunityRoute, Workspace.Learner, requiresAuth = false, isRootTab = true),
            DeepLinkMapper.resolve("https://pintarpintar.id/komunitas/diskusi/abc"),
        )
        assertEquals(
            DeepLinkTarget.InApp(JobsRoute, Workspace.Learner, requiresAuth = false, isRootTab = true),
            DeepLinkMapper.resolve("/job-board"),
        )
        assertEquals(
            DeepLinkTarget.InApp(JobRoute("job-42"), Workspace.Learner, requiresAuth = false),
            DeepLinkMapper.resolve("https://dev.pintarpintar.id/job-board/job-42"),
        )
        assertEquals(
            DeepLinkTarget.InApp(SecuritySettingsRoute, Workspace.Learner, requiresAuth = true),
            DeepLinkMapper.resolve("/settings/security"),
        )
        assertEquals(
            DeepLinkTarget.InApp(HelpRoute, Workspace.Learner, requiresAuth = false),
            DeepLinkMapper.resolve("https://pintarpintar.id/bantuan/sertifikat"),
        )
    }

    @Test
    fun `maps mentor and merchant companion paths with expected workspace`() {
        assertEquals(
            DeepLinkTarget.InApp(MentorHomeRoute, Workspace.Mentor, requiresAuth = true, isRootTab = true),
            DeepLinkMapper.resolve("/mentor/dashboard"),
        )
        assertEquals(
            DeepLinkTarget.InApp(MentorClassesRoute, Workspace.Mentor, requiresAuth = true, isRootTab = true),
            DeepLinkMapper.resolve("/mentor/kelas"),
        )
        assertEquals(
            DeepLinkTarget.InApp(MentorDiscussionRoute, Workspace.Mentor, requiresAuth = true, isRootTab = true),
            DeepLinkMapper.resolve("/mentor/diskusi"),
        )
        // Mentor applicants can still be learners before acceptance, so progress-lamaran stays in Learner workspace.
        assertEquals(
            DeepLinkTarget.InApp(ApplicationsRoute, Workspace.Learner, requiresAuth = true),
            DeepLinkMapper.resolve("/mentor/progress-lamaran"),
        )
        assertEquals(
            DeepLinkTarget.InApp(MerchantDashboardRoute, Workspace.Merchant, requiresAuth = true, isRootTab = true),
            DeepLinkMapper.resolve("/merchant/dashboard"),
        )
        assertEquals(
            DeepLinkTarget.InApp(MerchantCustomersRoute, Workspace.Merchant, requiresAuth = true),
            DeepLinkMapper.resolve("https://dev.pintarpintar.id/merchant/customers"),
        )
        assertEquals(
            DeepLinkTarget.InApp(MerchantAnalyticsRoute, Workspace.Merchant, requiresAuth = true),
            DeepLinkMapper.resolve("/merchant/analytics"),
        )
    }

    @Test
    fun `never intercepts excluded transactional and sensitive paths`() {
        val excludedPaths = listOf(
            "/cart",
            "/cart/checkout",
            "/payment",
            "/payment/order-1",
            "/orders",
            "/orders/ord-123",
            "/kelas/cls-1/beli",
            "/bootcamp/bc-1/beli",
            "/produk-digital/prod-1/beli",
            "/kelas/cls-1/beli/ringkasan",
            "/voucher",
            "/voucher/HEMAT",
            "/promotion",
            "/promotion/flash-sale",
            "/merchant/settings",
            "/merchant/settings/payout",
            "/merchant/sales",
            "/merchant/sales/123",
            "/merchant/balance",
            "/merchant/balance/withdraw",
            "/settings/payment",
            "/reset-password",
            "/reset-password?token=abc",
            "/internal",
            "/internal/reports",
        )

        for (path in excludedPaths) {
            val fullUrl = "https://pintarpintar.id$path"
            assertEquals(
                DeepLinkTarget.OpenInBrowser(fullUrl),
                DeepLinkMapper.resolve(fullUrl),
                "Full URL $fullUrl must open in external browser",
            )
            assertEquals(
                DeepLinkTarget.Ignored,
                DeepLinkMapper.resolve(path),
                "Relative excluded path $path must never open in-app",
            )
        }
    }

    @Test
    fun `handles external hosts, unknown paths, and invalid inputs safely`() {
        assertEquals(
            DeepLinkTarget.OpenInBrowser("https://example.com/profile?tab=sertifikat"),
            DeepLinkMapper.resolve("https://example.com/profile?tab=sertifikat"),
        )
        assertEquals(
            DeepLinkTarget.OpenInBrowser("https://evil-pintarpintar.id/portal-saya"),
            DeepLinkMapper.resolve("https://evil-pintarpintar.id/portal-saya"),
        )
        assertEquals(
            DeepLinkTarget.OpenInBrowser("https://pintarpintar.id/privasi"),
            DeepLinkMapper.resolve("https://pintarpintar.id/privasi"),
        )
        assertEquals(
            DeepLinkTarget.InApp(PortalRoute, Workspace.Learner, requiresAuth = true, isRootTab = true),
            DeepLinkMapper.resolve("/rute-masa-depan"),
        )
        assertEquals(DeepLinkTarget.Ignored, DeepLinkMapper.resolve(""))
        assertEquals(DeepLinkTarget.Ignored, DeepLinkMapper.resolve("   "))
        assertEquals(DeepLinkTarget.Ignored, DeepLinkMapper.resolve("javascript:alert(1)"))
    }

    @Test
    fun `a certificate QR opens that person's public profile`() {
        assertEquals(
            DeepLinkTarget.InApp(PublicProfileRoute("user-7"), Workspace.Learner, requiresAuth = false),
            DeepLinkMapper.resolve("https://pintarpintar.id/profile/user-7"),
        )
        assertEquals(
            DeepLinkTarget.InApp(AccountRoute, Workspace.Learner, requiresAuth = true, isRootTab = true),
            DeepLinkMapper.resolve("https://pintarpintar.id/profile"),
        )
    }

    @Test
    fun `a shared attendance link names a class and opens on the web`() {
        val shared = "https://dev.pintarpintar.id/absensi/class-1"
        assertEquals(DeepLinkTarget.OpenInBrowser(shared), DeepLinkMapper.resolve(shared))
        assertEquals(
            DeepLinkTarget.InApp(MeetingRoute("meet-1"), Workspace.Learner, requiresAuth = true),
            DeepLinkMapper.resolve("/absensi/meet-1"),
        )
    }

    @Test
    fun `session notifications open the session while their link names the class`() {
        for (type in listOf("meeting_created", "meeting_updated", "meeting_reminder")) {
            assertEquals(
                DeepLinkTarget.InApp(MeetingRoute("meet-1"), Workspace.Learner, requiresAuth = true),
                DeepLinkMapper.resolve(DeepLinkMapper.notificationPath(type, "/bootcamp/class-1", "meeting", "meet-1")),
                type,
            )
        }
    }

    @Test
    fun `notifications without a session page keep the link they came with`() {
        assertEquals("/bootcamp/class-1", DeepLinkMapper.notificationPath("meeting_cancelled", "/bootcamp/class-1", "meeting", "meet-1"))
        assertEquals("/mentor/dashboard", DeepLinkMapper.notificationPath("meeting_mentor_reminder", "/mentor/dashboard", "meeting", "meet-1"))
        assertEquals("/kelas/class-1", DeepLinkMapper.notificationPath("submission_graded", "/kelas/class-1", "class", "class-1"))
        assertEquals("/bootcamp/class-1", DeepLinkMapper.notificationPath("meeting_created", "/bootcamp/class-1", "meeting", " "))
        assertEquals("/absensi/meet-1", DeepLinkMapper.notificationPath(null, "/absensi/meet-1", null, null))
        assertEquals("/portal-saya", DeepLinkMapper.notificationPath("order_paid", " ", null, null))
    }
}
