package com.example

import android.app.Application
import com.example.data.local.MusicDatabase
import com.example.data.local.PreferencesManager
import com.example.data.remote.DownloaderImpl
import com.example.data.repository.MusicRepository
import com.example.data.repository.SettingsRepository
import com.example.data.auth.AuthRepository
import com.example.data.auth.AuthRepositoryImpl
import com.example.data.remote.firestore.UserDataRepository
import com.example.data.remote.firestore.UserDataRepositoryImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import org.schabi.newpipe.extractor.NewPipe
import java.io.File
import java.util.concurrent.TimeUnit
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache

class SktFlowApplication : Application(), ImageLoaderFactory {

    lateinit var database: MusicDatabase
    lateinit var repository: MusicRepository
    lateinit var preferencesManager: PreferencesManager
    lateinit var settingsRepository: SettingsRepository
    lateinit var authRepository: AuthRepository
    lateinit var userDataRepository: UserDataRepository
    lateinit var cloudBackupRepository: com.example.data.repository.CloudBackupRepository
    lateinit var lyricsRepository: com.example.data.repository.LyricsRepository
    lateinit var okHttpClient: OkHttpClient

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(100L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            .respectCacheHeaders(false)
            .okHttpClient { okHttpClient }
            .build()
    }

    private fun getProcessNameCompat(): String? {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            return Application.getProcessName()
        }
        try {
            val privateFlagsField = Application::class.java.getDeclaredField("mLoadedApk")
            privateFlagsField.isAccessible = true
            val loadedApk = privateFlagsField.get(this)
            val activityThreadField = loadedApk.javaClass.getDeclaredField("mActivityThread")
            activityThreadField.isAccessible = true
            val activityThread = activityThreadField.get(loadedApk)
            val getProcessNameMethod = activityThread.javaClass.getDeclaredMethod("getProcessName")
            return getProcessNameMethod.invoke(activityThread) as? String
        } catch (e: Exception) {
            // fallback
        }
        val pid = android.os.Process.myPid()
        val am = getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        am?.runningAppProcesses?.forEach { processInfo ->
            if (processInfo.pid == pid) {
                return processInfo.processName
            }
        }
        return null
    }

    override fun onCreate() {
        super.onCreate()
        
        // Register Global Crash Handler
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val intent = android.content.Intent(this, CrashActivity::class.java).apply {
                    putExtra("exception_type", throwable.javaClass.name)
                    putExtra("error_message", throwable.message ?: "No error message provided")
                    putExtra("stack_trace", android.util.Log.getStackTraceString(throwable))
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                startActivity(intent)
            } catch (e: Exception) {
                defaultHandler?.uncaughtException(thread, throwable)
            }
            android.os.Process.killProcess(android.os.Process.myPid())
            java.lang.System.exit(10)
        }

        // Process check to handle WebView multi-process constraints and avoid waste of resources in :crash process
        val processName = getProcessNameCompat()
        val isMainProcess = processName == null || processName == packageName
        
        if (!isMainProcess) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                try {
                    val suffix = processName?.substringAfter(':') ?: "secondary"
                    android.webkit.WebView.setDataDirectorySuffix(suffix)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            if (processName?.contains(":crash") == true) {
                android.util.Log.d("SktFlowApp", "Early return in crash process: $processName")
                return
            }
        }
        
        // Initialize Firebase automatically from google-services.json
        try {
            if (com.google.firebase.FirebaseApp.getApps(this).isEmpty()) {
                val app = com.google.firebase.FirebaseApp.initializeApp(this)
                android.util.Log.d("SktFlowApp", "FirebaseApp initialized: ${app?.name}, apiKey: ${app?.options?.apiKey}")
            } else {
                val app = com.google.firebase.FirebaseApp.getInstance()
                android.util.Log.d("SktFlowApp", "FirebaseApp already initialized: ${app.name}, apiKey: ${app.options.apiKey}")
            }
        } catch (e: Exception) {
            android.util.Log.e("SktFlowApp", "Error initializing FirebaseApp from google-services.json", e)
        }
        
        // Initialize local storage
        database = MusicDatabase.getDatabase(this)
        repository = MusicRepository(database.musicDao())
        preferencesManager = PreferencesManager(this)
        settingsRepository = SettingsRepository(preferencesManager)
        
        // Initialize Auth and Firestore repositories
        authRepository = AuthRepositoryImpl()
        userDataRepository = UserDataRepositoryImpl()
        cloudBackupRepository = com.example.data.repository.CloudBackupRepository(this, database.musicDao())

        // Observe auth state changes to update active userId across repository
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
            authRepository.currentUserState.collect { firebaseUser ->
                val newUid = firebaseUser?.uid
                repository.updateActiveUserId(newUid)
                if (!newUid.isNullOrBlank()) {
                    repository.migrateLegacyGuestDataToUser(newUid)
                }
            }
        }

        // Initialize Optimized Shared OkHttp Client
        val httpCacheDir = File(cacheDir, "http_cache")
        val httpCache = Cache(httpCacheDir, 50L * 1024 * 1024) // 50MB HTTP cache
        val connectionPool = ConnectionPool(10, 5, TimeUnit.MINUTES)

        okHttpClient = OkHttpClient.Builder()
            .connectionPool(connectionPool)
            .cache(httpCache)
            .followRedirects(true)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()

        lyricsRepository = com.example.data.repository.LyricsRepository(database.musicDao(), okHttpClient)

        // Initialize NewPipe Extractor
        try {
            NewPipe.init(DownloaderImpl(okHttpClient))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
