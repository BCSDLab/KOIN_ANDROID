package `in`.koreatech.koin.data.di.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import `in`.koreatech.koin.data.dao.ABTestDao
import `in`.koreatech.koin.data.dao.BusDao
import `in`.koreatech.koin.data.dao.CacheMetadataDao
import `in`.koreatech.koin.data.dao.CoopShopDao
import `in`.koreatech.koin.data.dao.DiningDao
import `in`.koreatech.koin.data.dao.NotificationDao
import `in`.koreatech.koin.data.dao.StoreCategoriesDao
import `in`.koreatech.koin.data.dao.WeatherDao
import `in`.koreatech.koin.data.db.AppDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): AppDatabase = Room.databaseBuilder(
        context,
        AppDatabase::class.java,
        "koin_database"
    ).addMigrations(AppDatabase.MIGRATION_2_3).build()

    @Provides
    @Singleton
    fun provideCacheMetadataDao(appDatabase: AppDatabase): CacheMetadataDao = appDatabase.cacheMetadataDao()

    @Provides
    @Singleton
    fun provideStoreCategoriesDao(appDatabase: AppDatabase): StoreCategoriesDao = appDatabase.storeCategoriesDao()

    @Provides
    @Singleton
    fun provideAbTestDao(appDatabase: AppDatabase): ABTestDao = appDatabase.abTestDao()

    @Provides
    @Singleton
    fun provideNotificationDao(appDatabase: AppDatabase): NotificationDao = appDatabase.notificationDao()

    @Provides
    @Singleton
    fun provideWeatherDao(appDatabase: AppDatabase): WeatherDao = appDatabase.weatherDao()

    @Provides
    @Singleton
    fun provideDiningDao(appDatabase: AppDatabase): DiningDao = appDatabase.diningDao()

    @Provides
    @Singleton
    fun provideCoopShopDao(appDatabase: AppDatabase): CoopShopDao = appDatabase.coopShopDao()

    @Provides
    @Singleton
    fun provideBusDao(appDatabase: AppDatabase): BusDao = appDatabase.busDao()
}
