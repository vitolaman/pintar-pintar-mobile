package com.getmobilestack.kmp.pintar.app

import kotlinx.serialization.Serializable

/*
 * Type-safe navigation routes shared across features. A feature may declare extra private routes in its own
 * package; routes other features open live here so cross-feature links compile.
 */

/* Learner tabs */
@Serializable data object PortalRoute
@Serializable data object CommunityRoute
@Serializable data object JobsRoute
@Serializable data object AccountRoute

/* Merchant tabs */
@Serializable data object MerchantDashboardRoute
@Serializable data object MerchantSalesRoute
@Serializable data object MerchantProductsRoute
@Serializable data object MerchantBalanceRoute
@Serializable data object MerchantMoreRoute

/* Mentor tabs */
@Serializable data object MentorHomeRoute
@Serializable data object MentorClassesRoute
@Serializable data object MentorDiscussionRoute
@Serializable data object MentorApplicationsRoute
@Serializable data object MentorAccountRoute

/* Auth and onboarding */
@Serializable data object LoginRoute
@Serializable data object RegisterRoute
@Serializable data object ForgotPasswordRoute
@Serializable data object OnboardingRoute

/* Public merchant profile */
@Serializable data class MerchantStoreRoute(val id: String)

/* Learning */
@Serializable data class LearnRoute(val id: String, val kind: String)
@Serializable data class OwnedProductRoute(val id: String)
@Serializable data class AssignmentsRoute(val classId: String, val title: String)
@Serializable data class QuizRoute(val classId: String, val assignmentId: String)
@Serializable data class MeetingRoute(val meetingId: String)

/* Community and career */
@Serializable data class GroupRoute(val id: String)
@Serializable data class ThreadRoute(val id: String)
@Serializable data class JobRoute(val id: String)
@Serializable data object ApplicationsRoute

/* Account */
@Serializable data object NotificationsRoute
@Serializable data object LearningHistoryRoute
@Serializable data object ProfileEditRoute
@Serializable data object SettingsRoute
@Serializable data object NotificationSettingsRoute
@Serializable data object SecuritySettingsRoute
@Serializable data object BlockedUsersRoute
@Serializable data object ThemeSettingsRoute
@Serializable data object DeleteAccountRoute
@Serializable data object HelpRoute
@Serializable data object MerchantRegisterRoute
@Serializable data object MentorRegisterRoute

/* Merchant workspace */
@Serializable data class MerchantClassRoute(val id: String)
/** Blank id creates a new class. */
@Serializable data class MerchantClassEditRoute(val id: String = "")
@Serializable data object MerchantCustomersRoute
@Serializable data object MerchantAnalyticsRoute
/** The merchant's own store page with published products and no prices (the learner-facing page is [MerchantStoreRoute]). */
@Serializable data class MerchantProfileRoute(val merchantId: String)
/** Read-only Pro subscription status for a merchant. */
@Serializable data object ProSubscriptionRoute

/* Mentor workspace */
@Serializable data object MentorProfileRoute

/* Public profiles and certificates */
/** A user's public profile, opened by user id (never the mentor record id). */
@Serializable data class PublicProfileRoute(val userId: String)
@Serializable data object CertificatesRoute
