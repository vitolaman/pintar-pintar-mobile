package com.getmobilestack.kmp.pintar.app

import io.ktor.http.encodeURLPathPart

/**
 * Resolution target for an incoming App Link, Universal Link, or notification `deep_link_path`.
 */
sealed interface DeepLinkTarget {
    data class InApp(
        val route: Any,
        val workspace: Workspace = Workspace.Learner,
        val requiresAuth: Boolean = true,
        val isRootTab: Boolean = false,
    ) : DeepLinkTarget

    /** Transactional/excluded or non-companion URL that must be handed off to the system browser. */
    data class OpenInBrowser(val url: String) : DeepLinkTarget

    data object Ignored : DeepLinkTarget
}

/**
 * Pure KMP mapper from Pintar Pintar web URLs (`https://pintarpintar.id/...`,
 * `https://dev.pintarpintar.id/...`) and relative backend `deep_link_path` strings to
 * strictly non-transactional companion app routes.
 *
 * Exclusions mirror `pintar-pintar-fe/lib/app-links.ts` (`AASA_EXCLUDED_PATHS`) and are
 * evaluated strictly before companion inclusions so commerce/payment/financial paths are
 * never routed inside the companion app.
 */
object DeepLinkMapper {
    private val allowedHosts = setOf(
        "pintarpintar.id",
        "www.pintarpintar.id",
        "dev.pintarpintar.id",
    )

    // Evaluated strictly before companion inclusions to match web AASA rules.
    private val excludedPrefixes = listOf(
        "/cart",
        "/payment",
        "/orders",
        "/voucher",
        "/promotion",
        "/merchant/settings",
        "/merchant/sales",
        "/merchant/balance",
        "/settings/payment",
        "/reset-password",
        "/internal",
    )

    // A cancelled session no longer has a page, so that notification keeps its class link.
    private val meetingPageTypes = setOf("meeting_created", "meeting_updated", "meeting_reminder")

    /**
     * The path a notification opens. The backend links session notifications to the class, because the web has no meeting
     * page, and names the meeting in `ref_id`. The app opens that meeting directly.
     */
    fun notificationPath(type: String?, deepLinkPath: String?, refType: String?, refId: String?): String {
        val meetingId = refId?.trim()?.takeIf(String::isNotEmpty)
        if (meetingId != null && refType == "meeting" && type in meetingPageTypes) {
            return "/absensi/${meetingId.encodeURLPathPart()}"
        }
        return deepLinkPath?.trim()?.takeIf(String::isNotEmpty) ?: "/portal-saya"
    }

    fun resolve(raw: String): DeepLinkTarget {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return DeepLinkTarget.Ignored

        val parsed = parseInput(trimmed) ?: return DeepLinkTarget.Ignored
        if (parsed.isExternalHost) {
            return DeepLinkTarget.OpenInBrowser(trimmed)
        }

        val normalizedPath = normalizePath(parsed.path)
        val segments = normalizedPath.split('/').filter { it.isNotEmpty() }

        if (isExcludedPath(normalizedPath, segments)) {
            return if (parsed.originalUrl != null) {
                DeepLinkTarget.OpenInBrowser(parsed.originalUrl)
            } else {
                DeepLinkTarget.Ignored
            }
        }

        // The web shares `/absensi/{classId}`, while `notificationPath` and notifications stored before 2026-12-31 carry
        // `/absensi/{meetingId}` as a relative path. The app only has the meeting page, so shared links open the web's
        // attendance page.
        if (parsed.originalUrl != null && segments.firstOrNull().equals("absensi", ignoreCase = true)) {
            return DeepLinkTarget.OpenInBrowser(parsed.originalUrl)
        }

        val matched = matchCompanionRoute(segments, parsed.query)
        if (matched != null) return matched

        // Full URLs pointing to non-companion web pages (e.g. /privasi, /syarat) stay in the browser.
        // Relative notification paths fall back safely to the learner portal.
        return if (parsed.originalUrl != null) {
            DeepLinkTarget.OpenInBrowser(parsed.originalUrl)
        } else {
            DeepLinkTarget.InApp(
                route = PortalRoute,
                workspace = Workspace.Learner,
                requiresAuth = true,
                isRootTab = true,
            )
        }
    }

    fun isExcludedPath(normalizedPath: String, segments: List<String>): Boolean {
        val lower = normalizedPath.lowercase()
        for (prefix in excludedPrefixes) {
            if (lower == prefix || lower.startsWith("$prefix/")) return true
        }
        // Matches AASA `/*/beli*` (e.g. /kelas/{id}/beli, /bootcamp/{id}/beli, /produk-digital/{id}/beli).
        if (segments.any { it.equals("beli", ignoreCase = true) }) return true
        if (segments.size >= 2 && segments.drop(1).any { it.startsWith("beli", ignoreCase = true) }) return true
        return false
    }

    private fun matchCompanionRoute(
        segments: List<String>,
        query: Map<String, String>,
    ): DeepLinkTarget.InApp? {
        if (segments.isEmpty()) return null
        val first = segments[0].lowercase()
        val second = segments.getOrNull(1)
        val secondLower = second?.lowercase()

        return when (first) {
            "portal-saya" -> DeepLinkTarget.InApp(
                route = PortalRoute,
                workspace = Workspace.Learner,
                requiresAuth = true,
                isRootTab = true,
            )

            "profile" -> {
                if (second != null) {
                    // Certificate QR codes and shared profiles: `/profile/{userId}`, public like on the web.
                    DeepLinkTarget.InApp(route = PublicProfileRoute(second), workspace = Workspace.Learner, requiresAuth = false)
                } else if (query["tab"]?.equals("sertifikat", ignoreCase = true) == true) {
                    DeepLinkTarget.InApp(
                        route = CertificatesRoute,
                        workspace = Workspace.Learner,
                        requiresAuth = true,
                    )
                } else {
                    DeepLinkTarget.InApp(
                        route = AccountRoute,
                        workspace = Workspace.Learner,
                        requiresAuth = true,
                        isRootTab = true,
                    )
                }
            }

            "kelas" -> second?.takeIf(String::isNotBlank)?.let { id ->
                DeepLinkTarget.InApp(
                    route = LearnRoute(id = id, kind = "kelas"),
                    workspace = Workspace.Learner,
                    requiresAuth = true,
                )
            }

            "bootcamp" -> second?.takeIf(String::isNotBlank)?.let { id ->
                DeepLinkTarget.InApp(
                    route = LearnRoute(id = id, kind = "bootcamp"),
                    workspace = Workspace.Learner,
                    requiresAuth = true,
                )
            }

            "produk-digital" -> second?.takeIf(String::isNotBlank)?.let { id ->
                DeepLinkTarget.InApp(
                    route = OwnedProductRoute(id = id),
                    workspace = Workspace.Learner,
                    requiresAuth = true,
                )
            }

            "absensi" -> second?.takeIf(String::isNotBlank)?.let { meetingId ->
                DeepLinkTarget.InApp(
                    route = MeetingRoute(meetingId = meetingId),
                    workspace = Workspace.Learner,
                    requiresAuth = true,
                )
            }

            "komunitas" -> DeepLinkTarget.InApp(
                route = CommunityRoute,
                workspace = Workspace.Learner,
                requiresAuth = false,
                isRootTab = true,
            )

            "job-board" -> {
                if (!second.isNullOrBlank()) {
                    DeepLinkTarget.InApp(
                        route = JobRoute(id = second),
                        workspace = Workspace.Learner,
                        requiresAuth = false,
                    )
                } else {
                    DeepLinkTarget.InApp(
                        route = JobsRoute,
                        workspace = Workspace.Learner,
                        requiresAuth = false,
                        isRootTab = true,
                    )
                }
            }

            "mentor" -> when (secondLower) {
                null, "dashboard" -> DeepLinkTarget.InApp(
                    route = MentorHomeRoute,
                    workspace = Workspace.Mentor,
                    requiresAuth = true,
                    isRootTab = true,
                )
                "kelas" -> DeepLinkTarget.InApp(
                    route = MentorClassesRoute,
                    workspace = Workspace.Mentor,
                    requiresAuth = true,
                    isRootTab = true,
                )
                "diskusi" -> DeepLinkTarget.InApp(
                    route = MentorDiscussionRoute,
                    workspace = Workspace.Mentor,
                    requiresAuth = true,
                    isRootTab = true,
                )
                // Applicants may still be in Learner workspace before becoming a mentor.
                "progress-lamaran" -> DeepLinkTarget.InApp(
                    route = ApplicationsRoute,
                    workspace = Workspace.Learner,
                    requiresAuth = true,
                )
                else -> null
            }

            "merchant" -> when (secondLower) {
                null, "dashboard" -> DeepLinkTarget.InApp(
                    route = MerchantDashboardRoute,
                    workspace = Workspace.Merchant,
                    requiresAuth = true,
                    isRootTab = true,
                )
                "customers" -> DeepLinkTarget.InApp(
                    route = MerchantCustomersRoute,
                    workspace = Workspace.Merchant,
                    requiresAuth = true,
                )
                "analytics" -> DeepLinkTarget.InApp(
                    route = MerchantAnalyticsRoute,
                    workspace = Workspace.Merchant,
                    requiresAuth = true,
                )
                else -> null
            }

            "settings" -> when (secondLower) {
                "security" -> DeepLinkTarget.InApp(
                    route = SecuritySettingsRoute,
                    workspace = Workspace.Learner,
                    requiresAuth = true,
                )
                else -> null
            }

            "bantuan" -> DeepLinkTarget.InApp(
                route = HelpRoute,
                workspace = Workspace.Learner,
                requiresAuth = false,
            )

            else -> null
        }
    }

    private data class ParsedInput(
        val originalUrl: String?,
        val isExternalHost: Boolean,
        val path: String,
        val query: Map<String, String>,
    )

    private fun parseInput(raw: String): ParsedInput? {
        if (raw.startsWith("/")) {
            val withoutFragment = raw.substringBefore('#')
            val pathPart = withoutFragment.substringBefore('?')
            val queryPart = withoutFragment.substringAfter('?', "")
            return ParsedInput(
                originalUrl = null,
                isExternalHost = false,
                path = pathPart,
                query = parseQuery(queryPart),
            )
        }

        val schemeEnd = raw.indexOf("://")
        if (schemeEnd <= 0) return null
        val scheme = raw.substring(0, schemeEnd).lowercase()
        if (scheme != "https" && scheme != "http") return null

        val afterScheme = raw.substring(schemeEnd + 3)
        val withoutFragment = afterScheme.substringBefore('#')
        val slashIndex = withoutFragment.indexOf('/')
        val queryIndex = withoutFragment.indexOf('?')

        val authorityEnd = when {
            slashIndex >= 0 && queryIndex >= 0 -> minOf(slashIndex, queryIndex)
            slashIndex >= 0 -> slashIndex
            queryIndex >= 0 -> queryIndex
            else -> withoutFragment.length
        }
        val authority = withoutFragment.substring(0, authorityEnd)
        val host = authority.substringAfter('@').substringBefore(':').lowercase()
        if (host.isEmpty()) return null

        if (host !in allowedHosts) {
            return ParsedInput(
                originalUrl = raw,
                isExternalHost = true,
                path = "/",
                query = emptyMap(),
            )
        }

        val rest = withoutFragment.substring(authorityEnd)
        val pathPart = rest.substringBefore('?').ifEmpty { "/" }
        val queryPart = rest.substringAfter('?', "")
        return ParsedInput(
            originalUrl = raw,
            isExternalHost = false,
            path = pathPart,
            query = parseQuery(queryPart),
        )
    }

    private fun normalizePath(rawPath: String): String {
        val segments = rawPath.split('/')
            .filter { it.isNotEmpty() }
            .map { percentDecode(it, plusAsSpace = false) }
        return if (segments.isEmpty()) "/" else "/" + segments.joinToString("/")
    }

    private fun parseQuery(query: String): Map<String, String> {
        if (query.isEmpty()) return emptyMap()
        val result = linkedMapOf<String, String>()
        for (pair in query.split('&')) {
            if (pair.isEmpty()) continue
            val eq = pair.indexOf('=')
            val key = percentDecode(if (eq >= 0) pair.substring(0, eq) else pair, plusAsSpace = true).lowercase()
            val value = if (eq >= 0) percentDecode(pair.substring(eq + 1), plusAsSpace = true) else ""
            if (key.isNotEmpty()) result[key] = value
        }
        return result
    }

    private fun percentDecode(input: String, plusAsSpace: Boolean): String {
        if ('%' !in input && (!plusAsSpace || '+' !in input)) return input
        val bytes = ByteArray(input.length * 4)
        var outIndex = 0
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (c == '+' && plusAsSpace) {
                bytes[outIndex++] = ' '.code.toByte()
                i += 1
            } else if (c == '%' && i + 2 < input.length) {
                val hi = hexDigit(input[i + 1])
                val lo = hexDigit(input[i + 2])
                if (hi >= 0 && lo >= 0) {
                    bytes[outIndex++] = ((hi shl 4) or lo).toByte()
                    i += 3
                } else {
                    bytes[outIndex++] = c.code.toByte()
                    i += 1
                }
            } else {
                val encoded = c.toString().encodeToByteArray()
                if (outIndex + encoded.size <= bytes.size) {
                    encoded.copyInto(bytes, outIndex)
                    outIndex += encoded.size
                } else {
                    return input
                }
                i += 1
            }
        }
        return bytes.decodeToString(0, outIndex)
    }

    private fun hexDigit(c: Char): Int = when (c) {
        in '0'..'9' -> c - '0'
        in 'a'..'f' -> c - 'a' + 10
        in 'A'..'F' -> c - 'A' + 10
        else -> -1
    }
}
