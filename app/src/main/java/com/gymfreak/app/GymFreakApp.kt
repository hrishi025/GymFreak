package com.gymfreak.app

import android.app.Application
import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.Build
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import okio.Path.Companion.toOkioPath
import com.gymfreak.app.data.ImageStore
import com.gymfreak.app.data.backup.BackupManager
import com.gymfreak.app.data.db.AppDatabase
import com.gymfreak.app.data.health.HealthRepository
import com.gymfreak.app.data.repo.ExerciseRepository
import com.gymfreak.app.data.repo.GamificationRepository
import com.gymfreak.app.data.repo.PlanRepository
import com.gymfreak.app.data.repo.SessionRepository
import com.gymfreak.app.data.repo.SettingsRepository
import com.gymfreak.app.data.seed.Seeder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Manual dependency container. Swap for Hilt/Koin if the graph grows. */
class AppContainer(context: Context, scope: CoroutineScope) {
    val db = AppDatabase.build(context)
    val images = ImageStore(context)
    val exercises = ExerciseRepository(db, images)
    val plans = PlanRepository(db)
    val settings = SettingsRepository(db)
    val profile = com.gymfreak.app.data.repo.ProfileRepository(db)
    val gamification = GamificationRepository(db, settings)
    val sessions = SessionRepository(db, gamification)
    val restTimer = RestTimerController(context, sessions, settings)
    val backup = BackupManager(context, db, images)
    val seeder = Seeder(context, db)
    val haptics = Haptics(context)
    val health = HealthRepository(context, db, scope)
    val premium: com.gymfreak.app.data.premium.PremiumEntitlementProvider =
        com.gymfreak.app.data.premium.PremiumRepository(db)
}

class Haptics(private val context: Context) {
    fun restFinished() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION") context.getSystemService(Vibrator::class.java)
        }
        vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 250, 120, 250, 120, 400), -1))
    }
}

class GymFreakApp : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set
    val appScope = CoroutineScope(SupervisorJob())

    /** GIF-capable image loader with a 150 MB disk cache so animations work offline after first view. */
    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .components {
            add(OkHttpNetworkFetcherFactory())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) add(AnimatedImageDecoder.Factory()) else add(GifDecoder.Factory())
        }
        .diskCache { DiskCache.Builder().directory(context.cacheDir.resolve("media").toOkioPath()).maxSizeBytes(150L * 1024 * 1024).build() }
        .crossfade(true)
        .build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this, appScope)
        appScope.launch {
            container.seeder.run()
            container.restTimer.restoreActive()
            if (container.health.connect.isAvailable) container.health.syncHealthConnect()
        }
    }
}
