package com.bahoz.voyager.di

import com.bahoz.voyager.data.remote.FlixbusApiService
import com.bahoz.voyager.data.remote.TransitousApi
import com.bahoz.voyager.data.repository.JourneyRepositoryImpl
import com.bahoz.voyager.data.repository.RealBusPricingRepository
import com.bahoz.voyager.domain.repository.BusPricingRepository
import com.bahoz.voyager.domain.repository.JourneyRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkModule {

    @Binds
    @Singleton
    abstract fun bindJourneyRepository(
        journeyRepositoryImpl: JourneyRepositoryImpl
    ): JourneyRepository

    @Binds
    @Singleton
    abstract fun bindBusPricingRepository(
        realBusPricingRepository: RealBusPricingRepository
    ): BusPricingRepository

    companion object {
        @Provides
        @Singleton
        fun provideLoggingInterceptor(): HttpLoggingInterceptor {
            return HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }
        }

        @Provides
        @Singleton
        fun provideOkHttpClient(loggingInterceptor: HttpLoggingInterceptor): OkHttpClient {
            return OkHttpClient.Builder()
                .addInterceptor(loggingInterceptor)
                .build()
        }

        @Provides
        @Singleton
        fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
            return Retrofit.Builder()
                .baseUrl(TransitousApi.BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }

        @Provides
        @Singleton
        fun provideTransitousApi(retrofit: Retrofit): TransitousApi {
            return retrofit.create(TransitousApi::class.java)
        }

        @Provides
        @Singleton
        fun provideFlixbusApiService(okHttpClient: OkHttpClient): FlixbusApiService {
            val flixClient = okHttpClient.newBuilder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(request)
                }
                .build()

            return Retrofit.Builder()
                .baseUrl(FlixbusApiService.BASE_URL)
                .client(flixClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(FlixbusApiService::class.java)
        }

        @Provides
        @Singleton
        fun provideOsrmApiService(okHttpClient: OkHttpClient): com.bahoz.voyager.data.remote.OsrmApiService {
            return Retrofit.Builder()
                .baseUrl(com.bahoz.voyager.data.remote.OsrmApiService.BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(com.bahoz.voyager.data.remote.OsrmApiService::class.java)
        }

        @Provides
        @Singleton
        fun provideRegioJetApiService(okHttpClient: OkHttpClient): com.bahoz.voyager.data.remote.RegioJetApiService {
            val regioClient = okHttpClient.newBuilder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                        .header("Accept", "application/json")
                        .header("x-currency", "EUR")
                        .header("x-lang", "en")
                        .build()
                    chain.proceed(request)
                }
                .build()

            return Retrofit.Builder()
                .baseUrl(com.bahoz.voyager.data.remote.RegioJetApiService.BASE_URL)
                .client(regioClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(com.bahoz.voyager.data.remote.RegioJetApiService::class.java)
        }

        @Provides
        @Singleton
        fun provideItabusApiService(okHttpClient: OkHttpClient): com.bahoz.voyager.data.remote.ItabusApiService {
            val itabusClient = okHttpClient.newBuilder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(request)
                }
                .build()

            return Retrofit.Builder()
                .baseUrl("https://www.itabus.it/")
                .client(itabusClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(com.bahoz.voyager.data.remote.ItabusApiService::class.java)
        }
    }
}
