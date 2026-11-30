package com.example.musicplayer.di

import android.content.Context
import com.example.musicplayer.data.database.MusicDatabase
import com.example.musicplayer.data.repository.MediaScanner
import com.example.musicplayer.download.DownloadManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MusicDatabase {
        return MusicDatabase.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideMediaScanner(@ApplicationContext context: Context): MediaScanner {
        return MediaScanner(context)
    }

    @Provides
    @Singleton
    fun provideDownloadManager(
        @ApplicationContext context: Context,
        repository: com.example.musicplayer.data.repository.MusicRepository,
        okHttpClient: OkHttpClient
    ): DownloadManager {
        return DownloadManager(context, repository, okHttpClient)
    }
}
