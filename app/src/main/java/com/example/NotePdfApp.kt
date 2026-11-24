package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.data.local.AppDatabase
import com.example.data.local.NotePdfRepository
import com.example.data.preferences.SettingsRepository
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotePdfApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var repository: NotePdfRepository
        private set

    lateinit var settingsRepository: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        installCrashLogger()
        runCatching {
            cacheDir.mkdirs()
            System.setProperty("java.io.tmpdir", cacheDir.absolutePath)
        }
        PDFBoxResourceLoader.init(applicationContext)
        database = AppDatabase.getInstance(applicationContext)
        settingsRepository = SettingsRepository(applicationContext)
        repository = NotePdfRepository(applicationContext, database)
        createNotificationChannels()
    }

    private fun installCrashLogger() {
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val logFile = File(filesDir, "crash_log.txt")
                if (logFile.exists() && logFile.length() > 256 * 1024L) {
                    logFile.writeText("")
                }
                val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                logFile.appendText("[$stamp] Thread=${thread.name}\n${throwable.stackTraceToString()}\n---\n")
            }
            prevHandler?.uncaughtException(thread, throwable)
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "Document Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Reminders for scheduled PDF notes and study revisions"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val REMINDER_CHANNEL_ID = "notepdf_reminders"
    }
}
