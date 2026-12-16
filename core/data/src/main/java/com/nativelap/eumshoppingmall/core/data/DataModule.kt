package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.data.auth.AuthRemoteDataSource
import com.nativelap.eumshoppingmall.core.data.auth.AuthRemoteDataSourceImpl
import com.nativelap.eumshoppingmall.core.domain.AccountRepository
import com.nativelap.eumshoppingmall.core.domain.AppConfigRepository
import com.nativelap.eumshoppingmall.core.domain.DiscoveryUseCases
import com.nativelap.eumshoppingmall.core.domain.auth.AuthRepository
import com.nativelap.eumshoppingmall.core.network.AUTHENTICATED_API_SERVICE
import com.nativelap.eumshoppingmall.core.network.AccountApiService
import com.nativelap.eumshoppingmall.core.network.ApiService
import com.nativelap.eumshoppingmall.core.network.TokenRefreshCoordinator
import org.koin.core.qualifier.named
import org.koin.dsl.module

val dataModule = module {
    single<AppAuthRemoteDataSource> { AppAuthRemoteDataSourceImpl(get(), get()) }
    single<com.nativelap.eumshoppingmall.core.domain.AppAuthRepository> {
        AppAuthRepositoryImpl(get(), get(), get(), get())
    }
    single<AccountRemoteDataSource> { AccountRemoteDataSourceImpl(get<AccountApiService>(), get()) }
    single<AccountRepository> { AccountRepositoryImpl(get()) }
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
}
