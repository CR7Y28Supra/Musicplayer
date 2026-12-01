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
    fun provideTrackDao(db: MusicDatabase) = db.trackDao()

    @Provides
    @Singleton
    fun providePlaylistDao(db: MusicDatabase) = db.playlistDao()

    @Provides
    @Singleton
    fun provideRecentlyPlayedDao(db: MusicDatabase) = db.recentlyPlayedDao()

    @Provides
    @Singleton
    fun provideFavoriteDao(db: MusicDatabase) = db.favoriteDao()

    @Provides
    @Singleton
    fun provideEqualizerPresetDao(db: MusicDatabase) = db.equalizerPresetDao()

    @Provides
    @Singleton
    fun provideSleepTimerDao(db: MusicDatabase) = db.sleepTimerDao()

    @Provides
    @Singleton
    fun provideAppSettingsDao(db: MusicDatabase) = db.appSettingsDao()

    @Provides
    @Singleton
    fun provideContext(@ApplicationContext context: Context): Context = context

    @Provides
    @Singleton
    fun provideMediaScanner(@ApplicationContext context: Context): MediaScanner {
        return MediaScanner(context)
    }

    @Provides
    @Singleton
    fun provideDownloadManager(
        @ApplicationContext context: Context,
        repository: com.example.musicplayer.data.repository.MusicRepository
    ): DownloadManager {
        return DownloadManager(context, repository)
    }
}
