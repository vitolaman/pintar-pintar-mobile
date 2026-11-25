package com.getmobilestack.kmp.pintar.app

import com.getmobilestack.kmp.pintar.account.ApiAccountRepository
import com.getmobilestack.kmp.pintar.account.ApiAccountSettingsRepository
import com.getmobilestack.kmp.pintar.account.ApiAvatarUploader
import com.getmobilestack.kmp.pintar.account.ApiProfileRepository
import com.getmobilestack.kmp.pintar.catalog.ApiBundleRepository
import com.getmobilestack.kmp.pintar.catalog.ApiCatalogRepository
import com.getmobilestack.kmp.pintar.catalog.ApiHomeRepository
import com.getmobilestack.kmp.pintar.catalog.ApiMerchantRepository
import com.getmobilestack.kmp.pintar.catalog.ApiPromotionRepository
import com.getmobilestack.kmp.pintar.community.ApiCommunityRepository
import com.getmobilestack.kmp.pintar.dashboard.ApiDashboardRepository
import com.getmobilestack.kmp.pintar.dashboard.ApiMerchantManagementRepository
import com.getmobilestack.kmp.pintar.detail.ApiProductDetailRepository
import com.getmobilestack.kmp.pintar.help.ApiHelpRepository
import com.getmobilestack.kmp.pintar.jobs.ApiJobApplicationRepository
import com.getmobilestack.kmp.pintar.jobs.ApiJobsRepository
import com.getmobilestack.kmp.pintar.learning.ApiAssignmentRepository
import com.getmobilestack.kmp.pintar.learning.ApiClassWorkspaceRepository
import com.getmobilestack.kmp.pintar.learning.ApiLearningRepository
import com.getmobilestack.kmp.pintar.review.ApiReviewRepository
import com.getmobilestack.kmp.pintar.shopping.ApiOrderRepository
import com.getmobilestack.kmp.pintar.shopping.ApiProRepository
import com.getmobilestack.kmp.pintar.shopping.ApiShoppingRepository
import com.getmobilestack.kmp.pintar.shopping.ApiVoucherRepository
import io.ktor.client.HttpClient

/** One instance per app: the HTTP client and every backend repository. Screens read it through [LocalApp]. */
class AppGraph(val client: HttpClient) {
    val catalog = ApiCatalogRepository(client)
    val home = ApiHomeRepository(client)
    val merchants = ApiMerchantRepository(client)
    val bundles = ApiBundleRepository(client)
    val promotions = ApiPromotionRepository(client)
    val productDetail = ApiProductDetailRepository(client)
    val reviews = ApiReviewRepository(client)
    val account = ApiAccountRepository(client)
    val accountSettings = ApiAccountSettingsRepository(client)
    val avatarUploader = ApiAvatarUploader(client)
    val shopping = ApiShoppingRepository(client)
    val vouchers = ApiVoucherRepository(client)
    val orders = ApiOrderRepository(client)
    val pro = ApiProRepository(client)
    val learning = ApiLearningRepository(client)
    val assignments = ApiAssignmentRepository(client)
    val classWorkspace = ApiClassWorkspaceRepository(client)
    val jobs = ApiJobsRepository(client)
    val jobApplications = ApiJobApplicationRepository(client)
    val dashboard = ApiDashboardRepository(client)
    val merchantManagement = ApiMerchantManagementRepository(client)
    val help = ApiHelpRepository(client)
    val community = ApiCommunityRepository(client)
    val profiles = ApiProfileRepository(client)
}
