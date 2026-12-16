package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.data.auth.AuthRemoteDataSource
import com.nativelap.eumshoppingmall.core.data.auth.AuthRemoteDataSourceImpl
import com.nativelap.eumshoppingmall.core.data.catalog.CatalogRemoteDataSource
import com.nativelap.eumshoppingmall.core.data.catalog.CatalogRemoteDataSourceImpl
import com.nativelap.eumshoppingmall.core.data.catalog.CatalogRepositoryImpl
import com.nativelap.eumshoppingmall.core.domain.AccountRepository
import com.nativelap.eumshoppingmall.core.domain.AppConfigRepository
import com.nativelap.eumshoppingmall.core.domain.DiscoveryUseCases
import com.nativelap.eumshoppingmall.core.domain.SupportContentRepository
import com.nativelap.eumshoppingmall.core.domain.auth.AuthRepository
import com.nativelap.eumshoppingmall.core.domain.catalog.CatalogRepository
import com.nativelap.eumshoppingmall.core.domain.catalog.GetProductDetailUseCase
import com.nativelap.eumshoppingmall.core.domain.catalog.GetProductsUseCase
import com.nativelap.eumshoppingmall.core.domain.catalog.GetRelatedProductsUseCase
import com.nativelap.eumshoppingmall.core.domain.catalog.GetShippingLegalDocumentUseCase
import com.nativelap.eumshoppingmall.core.domain.catalog.GetShippingPolicyUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.CreateProductQuestionUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.CreateReviewUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.DeleteProductQuestionUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.DeleteReviewUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.GetProductQuestionPageUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.GetProductQuestionsUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.GetReviewPageUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.GetReviewSummaryUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.GetReviewableItemsUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.GetReviewsUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.ReportReviewUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.ReviewRepository
import com.nativelap.eumshoppingmall.core.domain.reviews.UpdateReviewUseCase
import com.nativelap.eumshoppingmall.core.domain.reviews.UploadReviewImageUseCase
import com.nativelap.eumshoppingmall.core.network.AUTHENTICATED_API_SERVICE
import com.nativelap.eumshoppingmall.core.network.AccountApiService
import com.nativelap.eumshoppingmall.core.network.ApiService
import com.nativelap.eumshoppingmall.core.network.TokenRefreshCoordinator
import org.koin.core.qualifier.named
import org.koin.dsl.module

val dataModule = module {
    single<ReviewRemoteDataSource> {
        ReviewRemoteDataSourceImpl(get(named(AUTHENTICATED_API_SERVICE)), get())
    }
    single<ReviewRepository> {
        ReviewRepositoryImpl(get())
    }
    single<CatalogRemoteDataSource> {
        CatalogRemoteDataSourceImpl(get(), get())
    }
    single<CatalogRepository> {
        CatalogRepositoryImpl(get())
    }
    single<AppAuthRemoteDataSource> { AppAuthRemoteDataSourceImpl(get(), get()) }
    single<com.nativelap.eumshoppingmall.core.domain.AppAuthRepository> {
        AppAuthRepositoryImpl(get(), get(), get(), get())
    }
    single<AccountRemoteDataSource> { AccountRemoteDataSourceImpl(get<AccountApiService>(), get()) }
    single<AccountRepository> { AccountRepositoryImpl(get(), get(), get<TokenRefreshCoordinator>()) }
    single<AuthRemoteDataSource> {
        AuthRemoteDataSourceImpl(get<ApiService>(), get<ApiService>(named(AUTHENTICATED_API_SERVICE)), get())
    }
    single<AuthRepository> { com.nativelap.eumshoppingmall.core.data.auth.AuthRepositoryImpl(get(), get<TokenRefreshCoordinator>()) }
    factory { com.nativelap.eumshoppingmall.core.domain.GetMemberProfileUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.UpdateMemberNameUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.UpdateMemberPasswordUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.SetMarketingConsentUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.GetSocialAccountsUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.LinkSocialAccountUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.UnlinkSocialAccountUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.SaveBusinessProfileUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.DeleteBusinessProfileUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.GetMemberAddressesUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.SaveMemberAddressUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.DeleteMemberAddressUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.GetMemberCouponsUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.GetCouponOffersUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.DownloadCouponUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.RedeemCouponUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.GetMemberPointsUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.GetWithdrawalCheckUseCase(get()) }
    factory { com.nativelap.eumshoppingmall.core.domain.WithdrawMemberUseCase(get()) }

    single<AppConfigRemoteDataSource> { AppConfigRemoteDataSourceImpl(get(), get()) }
    single<AppConfigRepository> { AppConfigRepositoryImpl(get()) }
    factory { GetProductDetailUseCase(get<CatalogRepository>()) }
    factory { GetRelatedProductsUseCase(get<CatalogRepository>()) }
    factory { GetProductsUseCase(get<CatalogRepository>()) }
    factory { GetShippingPolicyUseCase(get<CatalogRepository>()) }
    factory { GetShippingLegalDocumentUseCase(get<CatalogRepository>()) }
    factory { GetReviewSummaryUseCase(get()) }
    factory { GetReviewsUseCase(get()) }
    factory { GetReviewableItemsUseCase(get()) }
    factory { CreateReviewUseCase(get()) }
    factory { UpdateReviewUseCase(get()) }
    factory { DeleteReviewUseCase(get()) }
    factory { ReportReviewUseCase(get()) }
    factory { UploadReviewImageUseCase(get()) }
    factory { GetProductQuestionsUseCase(get()) }
    factory { GetReviewPageUseCase(get()) }
    factory { GetProductQuestionPageUseCase(get()) }
    factory { CreateProductQuestionUseCase(get()) }
    factory { DeleteProductQuestionUseCase(get()) }
    single<DiscoveryRemoteDataSource> { DiscoveryRemoteDataSourceImpl(get(), get()) }
    single<com.nativelap.eumshoppingmall.core.domain.DiscoveryRepository> { DiscoveryRepositoryImpl(get()) }
    single { DiscoveryUseCases(get()) }
}
