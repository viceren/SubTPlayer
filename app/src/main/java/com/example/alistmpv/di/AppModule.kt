package com.example.alistmpv.di

import com.example.alistmpv.database.AppDatabase
import com.example.alistmpv.domain.danmu.DanmakuRepository
import com.example.alistmpv.domain.danmu.DanmakuRepositoryImpl
import com.example.alistmpv.domain.danmu.DanmakuServerRepository
import com.example.alistmpv.domain.danmu.DanmakuServerRepositoryImpl
import com.example.alistmpv.domain.danmu.DandanplayClient
import com.example.alistmpv.domain.library.LibraryClient
import com.example.alistmpv.domain.library.FeiniuClient
import com.example.alistmpv.domain.network.NetworkRepository
import com.example.alistmpv.domain.subtitle.OnlineSubtitleRepository
import com.example.alistmpv.domain.subtitle.SubdlRepository
import com.example.alistmpv.prefs.AdvancedPreferences
import com.example.alistmpv.prefs.AudioPreferences
import com.example.alistmpv.prefs.DanmakuPreferences
import com.example.alistmpv.prefs.DecoderPreferences
import com.example.alistmpv.prefs.LibraryPreferences
import com.example.alistmpv.prefs.PlayerPreferences
import com.example.alistmpv.prefs.SubtitlePreferences
import com.example.alistmpv.prefs.UiPreferences
import kotlinx.coroutines.flow.first
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val appModule = module {
    single { PlayerPreferences(androidContext()) }
    single { DecoderPreferences(androidContext()) }
    single { SubtitlePreferences(androidContext()) }
    single { AudioPreferences(androidContext()) }
    single { AdvancedPreferences(androidContext()) }
    single { DanmakuPreferences(androidContext()) }
    single { UiPreferences(androidContext()) }
    single { LibraryPreferences(androidContext()) }
    single { LibraryClient(get()) }
    single { FeiniuClient(get()) }

    single { DandanplayClient.defaultHttpClient() }

    single { AppDatabase.build(androidContext()) }
    single { get<AppDatabase>().danmakuServerDao() }
    single { get<AppDatabase>().danmakuMatchCacheDao() }
    single { get<AppDatabase>().playbackStateDao() }
    single { get<AppDatabase>().recentPlayedDao() }
    single { get<AppDatabase>().networkConnectionDao() }
    single { get<AppDatabase>().downloadTaskDao() }
    single { get<AppDatabase>().musicPlaylistDao() }

    single<DanmakuServerRepository> { DanmakuServerRepositoryImpl(get(), androidContext()) }
    single<DanmakuRepository> { DanmakuRepositoryImpl(get(), get()) }
    single { SubdlRepository(get()) }
    single { NetworkRepository(get(), get()) }
    single {
        val prefs = get<AdvancedPreferences>()
        OnlineSubtitleRepository(
            client = get(),
            subdlKey = { kotlinx.coroutines.runBlocking { prefs.subdlApiKey.first() } },
            openSubtitlesKey = { kotlinx.coroutines.runBlocking { prefs.openSubtitlesApiKey.first() } },
            wyzieKey = { kotlinx.coroutines.runBlocking { prefs.wyzieApiKey.first() } }
        )
    }
}
