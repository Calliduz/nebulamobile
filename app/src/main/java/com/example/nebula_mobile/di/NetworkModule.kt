package com.example.nebula_mobile.di

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.example.nebula_mobile.BuildConfig
import com.example.nebula_mobile.data.remote.NebulaApiService
import com.example.nebula_mobile.data.remote.TmdbApiService
import com.example.nebula_mobile.data.repository.MovieRepository
import com.example.nebula_mobile.data.repository.MovieRepositoryImpl
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideMoshi(): Moshi {
        return Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        loggingInterceptor: HttpLoggingInterceptor,
        @ApplicationContext context: Context
    ): OkHttpClient {
        // Create a cache directory for image and HTTP caching
        val cacheSize = 100L * 1024 * 1024 // 100 MB
        val cache = Cache(context.cacheDir, cacheSize)

        return OkHttpClient.Builder()
            .cache(cache)
            .addInterceptor(loggingInterceptor)
            .addInterceptor { chain ->
                val original = chain.request()
                val requestBuilder = original.newBuilder()
                
                // Add Origin header for all backend requests to pass CORS
                requestBuilder.header("Origin", "https://nebula.clev.studio")
                requestBuilder.header("Referer", "https://nebula.clev.studio/")
                
                if (original.url.host.contains("themoviedb.org")) {
                    val token = BuildConfig.TMDB_API_KEY
                    if (token.length > 40) {
                        requestBuilder.header("Authorization", "Bearer $token")
                    } else {
                        val url = original.url.newBuilder()
                            .addQueryParameter("api_key", token)
                            .build()
                        requestBuilder.url(url)
                    }
                }
                
                chain.proceed(requestBuilder.build())
            }
            .build()
    }

    @Provides
    @Singleton
    @Named("NebulaRetrofit")
    fun provideNebulaRetrofit(okHttpClient: OkHttpClient, moshi: Moshi): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    @Provides
    @Singleton
    @Named("TmdbRetrofit")
    fun provideTmdbRetrofit(okHttpClient: OkHttpClient, moshi: Moshi): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://api.themoviedb.org/3/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    @Provides
    @Singleton
    fun provideNebulaApiService(@Named("NebulaRetrofit") retrofit: Retrofit): NebulaApiService {
        return retrofit.create(NebulaApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideTmdbApiService(@Named("TmdbRetrofit") retrofit: Retrofit): TmdbApiService {
        return retrofit.create(TmdbApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideMovieRepository(
        tmdbApi: TmdbApiService,
        nebulaApi: NebulaApiService
    ): MovieRepository {
        return MovieRepositoryImpl(tmdbApi, nebulaApi)
    }
}
