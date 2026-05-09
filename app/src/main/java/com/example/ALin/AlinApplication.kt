package com.example.ALin

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.db.AppDatabase
import com.example.ALin.worker.CheckInWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import android.os.Build

class AlinApplication : Application(), ImageLoaderFactory {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val database by lazy { AppDatabase.getDatabase(this) }
    val repository by lazy {
        AlinRepository(
            this,
            database.providerDao(),
            database.aiModelDao(),
            database.characterDao(),
            database.chatMessageDao(),
            database.momentDao(),
            database.ttsProviderDao()
        )
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        
        // 初始化默认数据 (异步执行)
        applicationScope.launch {
            repository.initializeDefaultData()
        }

        setupRandomCheckIn()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            applicationScope.launch(Dispatchers.IO) {
                if (repository.isAutoBackup.first()) {
                    val user = repository.currentUsername.first()
                    if (user != "alin_user_default") {
                        repository.uploadChatCloud(user)
                        repository.uploadMomentsCloud(user)
                    }
                }
            }
        }
    }

    private fun setupRandomCheckIn() {
        val checkInRequest = PeriodicWorkRequestBuilder<CheckInWorker>(
            2, TimeUnit.HOURS // Check every 2 hours
        ).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "RandomCheckIn",
            ExistingPeriodicWorkPolicy.KEEP,
            checkInRequest
        )
    }
}

