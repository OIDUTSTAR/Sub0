package com.example

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.SvgDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.di.AppContainer
import com.example.util.NotificationHelper
import com.example.worker.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.crashlytics.crashlytics

class Sub0Application : Application(), ImageLoaderFactory, Configuration.Provider {
    lateinit var container: AppContainer
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(if (BuildConfig.DEBUG) Log.DEBUG else Log.ERROR)
            .build()

    override fun onCreate() {
        super.onCreate()
        runCatching {
            Firebase.crashlytics.apply {
                isCrashlyticsCollectionEnabled = !BuildConfig.DEBUG
                setCustomKey("app_version", BuildConfig.VERSION_NAME)
            }
        }
        container = AppContainer(this)
        NotificationHelper.ensureChannel(this)
        ReminderScheduler.schedulePeriodicReminders(this)
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components {
            add(SvgDecoder.Factory())
        }
        .memoryCache {
            MemoryCache.Builder(this)
                .maxSizePercent(0.20)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("coil_logo_cache"))
                .maxSizeBytes(50L * 1024L * 1024L)
                .build()
        }
        .crossfade(true)
        .build()
}
