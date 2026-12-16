package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.AppConfigRepository
import com.nativelap.eumshoppingmall.core.domain.DiscoveryUseCases
import com.nativelap.eumshoppingmall.core.domain.SupportContentRepository
import org.koin.dsl.module

val dataModule = module {
    single<AppAuthRemoteDataSource> { AppAuthRemoteDataSourceImpl(get(), get()) }
    single<com.nativelap.eumshoppingmall.core.domain.AppAuthRepository> { AppAuthRepositoryImpl(get(), get(), get()) }
    single<AccountRemoteDataSource> { AccountRemoteDataSourceImpl(get(), get()) }
    single<com.nativelap.eumshoppingmall.core.domain.AccountRepository> { AccountRepositoryImpl(get()) }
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
    single<DiscoveryRemoteDataSource> { DiscoveryRemoteDataSourceImpl(get(), get()) }
    single<com.nativelap.eumshoppingmall.core.domain.DiscoveryRepository> { DiscoveryRepositoryImpl(get()) }
    single { DiscoveryUseCases(get()) }
    single<SupportContentRemoteDataSource> { SupportContentRemoteDataSourceImpl(get(), get()) }
    single<SupportContentRepository> { SupportContentRepositoryImpl(get()) }
}
