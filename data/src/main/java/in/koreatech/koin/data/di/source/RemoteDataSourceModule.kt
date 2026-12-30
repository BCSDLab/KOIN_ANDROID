package `in`.koreatech.koin.data.di.source

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import `in`.koreatech.koin.data.api.ArticleApi
import `in`.koreatech.koin.data.api.BannerApi
import `in`.koreatech.koin.data.api.ChatApi
import `in`.koreatech.koin.data.api.ClubApi
import `in`.koreatech.koin.data.api.CoopShopApi
import `in`.koreatech.koin.data.api.DeptApi
import `in`.koreatech.koin.data.api.DiningApi
import `in`.koreatech.koin.data.api.LandApi
import `in`.koreatech.koin.data.api.OwnerApi
import `in`.koreatech.koin.data.api.PreSignedUrlApi
import `in`.koreatech.koin.data.api.StoreApi
import `in`.koreatech.koin.data.api.TimetableApi
import `in`.koreatech.koin.data.api.UploadUrlApi
import `in`.koreatech.koin.data.api.UserApi
import `in`.koreatech.koin.data.api.VersionApi
import `in`.koreatech.koin.data.api.auth.ArticleAuthApi
import `in`.koreatech.koin.data.api.auth.ChatAuthApi
import `in`.koreatech.koin.data.api.auth.ClubAuthApi
import `in`.koreatech.koin.data.api.auth.DiningAuthApi
import `in`.koreatech.koin.data.api.auth.OwnerAuthApi
import `in`.koreatech.koin.data.api.auth.StoreAuthApi
import `in`.koreatech.koin.data.api.auth.TimetableAuthApi
import `in`.koreatech.koin.data.api.auth.UserAuthApi
import `in`.koreatech.koin.data.source.remote.ArticleRemoteDataSource
import `in`.koreatech.koin.data.source.remote.BannerRemoteDataSource
import `in`.koreatech.koin.data.source.remote.ChatRemoteDataSource
import `in`.koreatech.koin.data.source.remote.ClubRemoteDataSource
import `in`.koreatech.koin.data.source.remote.CoopShopRemoteDataSource
import `in`.koreatech.koin.data.source.remote.DeptRemoteDataSource
import `in`.koreatech.koin.data.source.remote.DiningRemoteDataSource
import `in`.koreatech.koin.data.source.remote.LandRemoteDataSource
import `in`.koreatech.koin.data.source.remote.NotificationRemoteDataSource
import `in`.koreatech.koin.data.source.remote.OwnerRemoteDataSource
import `in`.koreatech.koin.data.source.remote.PreSignedUrlRemoteDataSource
import `in`.koreatech.koin.data.source.remote.StoreRemoteDataSource
import `in`.koreatech.koin.data.source.remote.TimetableRemoteDataSource
import `in`.koreatech.koin.data.source.remote.UploadUrlRemoteDataSource
import `in`.koreatech.koin.data.source.remote.UserRemoteDataSource
import `in`.koreatech.koin.data.source.remote.VersionRemoteDataSource
import `in`.koreatech.koin.data.stomp.KoinStomp
import javax.inject.Singleton
import kotlinx.serialization.json.Json

@Module
@InstallIn(SingletonComponent::class)
object RemoteDataSourceModule {
    @Provides
    @Singleton
    fun provideNotificationRemoteDataSource(userAuthApi: UserAuthApi): NotificationRemoteDataSource = NotificationRemoteDataSource(userAuthApi)

    @Provides
    @Singleton
    fun provideUserRemoteDataSource(
        userApi: UserApi,
        userAuthApi: UserAuthApi
    ): UserRemoteDataSource = UserRemoteDataSource(userApi, userAuthApi)

    @Provides
    @Singleton
    fun provideOwnerRemoteDataSource(
        ownerApi: OwnerApi,
        ownerAuthApi: OwnerAuthApi
    ): OwnerRemoteDataSource = OwnerRemoteDataSource(ownerApi, ownerAuthApi)

    @Provides
    @Singleton
    fun provideUploadUrlRemoteDataSource(uploadUrlApi: UploadUrlApi): UploadUrlRemoteDataSource = UploadUrlRemoteDataSource(uploadUrlApi)

    @Provides
    @Singleton
    fun provideVersionRemoteDataSource(versionApi: VersionApi): VersionRemoteDataSource = VersionRemoteDataSource(versionApi)

    @Provides
    @Singleton
    fun provideDeptRemoteDataSource(deptApi: DeptApi): DeptRemoteDataSource = DeptRemoteDataSource(deptApi)

    @Provides
    @Singleton
    fun provideDiningRemoteDataSource(diningApi: DiningApi, diningAuthApi: DiningAuthApi): DiningRemoteDataSource = DiningRemoteDataSource(diningApi, diningAuthApi)

    @Provides
    @Singleton
    fun provideStoreRemoteDataSource(
        storeApi: StoreApi,
        storeAuthApi: StoreAuthApi,
        userAuthApi: UserAuthApi
    ): StoreRemoteDataSource = StoreRemoteDataSource(storeApi, storeAuthApi, userAuthApi)

    @Provides
    @Singleton
    fun provideLandRemoteDataSource(landApi: LandApi): LandRemoteDataSource = LandRemoteDataSource(landApi)

    @Provides
    @Singleton
    fun providePreSignedUrlRemoteDataSource(preSignedUrlApi: PreSignedUrlApi): PreSignedUrlRemoteDataSource = PreSignedUrlRemoteDataSource(preSignedUrlApi)

    @Provides
    @Singleton
    fun provideArticleRemoteDataSource(
        articleApi: ArticleApi,
        articleAuthApi: ArticleAuthApi
    ): ArticleRemoteDataSource = ArticleRemoteDataSource(articleApi, articleAuthApi)

    @Provides
    @Singleton
    fun provideCoopShopRemoteDataSource(coopShopApi: CoopShopApi): CoopShopRemoteDataSource = CoopShopRemoteDataSource(coopShopApi)

    @Provides
    @Singleton
    fun provideTimetableRemoteDataSource(
        timetableApi: TimetableApi,
        timetableAuthApi: TimetableAuthApi
    ): TimetableRemoteDataSource = TimetableRemoteDataSource(timetableApi, timetableAuthApi)

    @Provides
    @Singleton
    fun provideChatRemoteDataSource(
        chatApi: ChatApi,
        chatAuthApi: ChatAuthApi,
        koinStomp: KoinStomp,
        json: Json
    ): ChatRemoteDataSource = ChatRemoteDataSource(chatApi, chatAuthApi, koinStomp, json)

    @Provides
    @Singleton
    fun provideBannerRemoteDataSource(
        bannerApi: BannerApi
    ): BannerRemoteDataSource = BannerRemoteDataSource(bannerApi)

    @Provides
    @Singleton
    fun provideClubRemoteDataSource(
        clubApi: ClubApi,
        clubAuthApi: ClubAuthApi
    ): ClubRemoteDataSource = ClubRemoteDataSource(clubApi, clubAuthApi)
}
