package com.example.ALin.utils

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Debug
import android.util.Log
import kotlinx.coroutines.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

object RuntimeMonitor {
    private const val TAG = "RuntimeMonitor"
    private val executionTimes = ConcurrentHashMap<String, MutableList<Long>>()
    private val requestCounts = ConcurrentHashMap<String, AtomicLong>()
    private val errorCounts = ConcurrentHashMap<String, AtomicLong>()
    private var monitorJob: Job? = null
    
    fun startMonitoring(context: Context) {
        stopMonitoring()
        
        monitorJob = CoroutineScope(Dispatchers.Default).launch {
            while (isActive) {
                logMemoryInfo(context)
                logCpuInfo()
                delay(60000)
            }
        }
    }
    
    fun stopMonitoring() {
        monitorJob?.cancel()
        monitorJob = null
    }
    
    fun logMemoryInfo(context: Context) {
        try {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memoryInfo)
            
            val maxMemory = Runtime.getRuntime().maxMemory() / (1024 * 1024)
            val usedMemory = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024)
            val availableMemory = memoryInfo.availMem / (1024 * 1024)
            val isLowMemory = memoryInfo.lowMemory
            
            Log.d(TAG, "Memory - Max: ${maxMemory}MB, Used: ${usedMemory}MB, Available: ${availableMemory}MB, LowMemory: $isLowMemory")
            
            if (isLowMemory) {
                Log.w(TAG, "Low memory condition detected!")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to log memory info", e)
        }
    }
    
    fun logCpuInfo() {
        try {
            val cpuUsage = getCpuUsage()
            Log.d(TAG, "CPU Usage: ${cpuUsage}%")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to log CPU info", e)
        }
    }
    
    private fun getCpuUsage(): Double {
        return try {
            val processStats = Debug.MemoryInfo()
            Debug.getMemoryInfo(processStats)
            processStats.dalvikPss.toDouble() / 1024.0
        } catch (e: Exception) {
            0.0
        }
    }
    
    fun logThreadInfo() {
        try {
            val threadCount = Thread.activeCount()
            val threadGroup = Thread.currentThread().threadGroup
            val threads = arrayOfNulls<Thread>(threadGroup.activeCount())
            threadGroup.enumerate(threads)
            
            Log.d(TAG, "Active threads: $threadCount")
            threads.forEach { thread ->
                if (thread != null) {
                    Log.d(TAG, "Thread: ${thread.name} (${if (thread.isDaemon) "Daemon" else "User"}, Priority: ${thread.priority})")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to log thread info", e)
        }
    }
    
    fun <T> measureTime(tag: String, block: () -> T): T {
        val startTime = System.currentTimeMillis()
        try {
            return block()
        } finally {
            val duration = System.currentTimeMillis() - startTime
            executionTimes.computeIfAbsent(tag) { mutableListOf() }.add(duration)
            
            if (duration > 1000) {
                Log.w(TAG, "Slow operation detected: $tag took ${duration}ms")
            }
        }
    }
    
    suspend fun <T> measureTimeSuspend(tag: String, block: suspend () -> T): T {
        val startTime = System.currentTimeMillis()
        try {
            return block()
        } finally {
            val duration = System.currentTimeMillis() - startTime
            executionTimes.computeIfAbsent(tag) { mutableListOf() }.add(duration)
            
            if (duration > 1000) {
                Log.w(TAG, "Slow suspend operation detected: $tag took ${duration}ms")
            }
        }
    }
    
    fun incrementRequestCount(tag: String) {
        requestCounts.computeIfAbsent(tag) { AtomicLong(0) }.incrementAndGet()
    }
    
    fun incrementErrorCount(tag: String) {
        errorCounts.computeIfAbsent(tag) { AtomicLong(0) }.incrementAndGet()
    }
    
    fun getPerformanceReport(): PerformanceReport {
        val avgTimes = executionTimes.mapValues { (tag, times) ->
            if (times.isNotEmpty()) times.average().toLong() else 0L
        }
        
        return PerformanceReport(
            requestCounts = requestCounts.mapValues { it.value.get() },
            errorCounts = errorCounts.mapValues { it.value.get() },
            averageExecutionTimes = avgTimes,
            peakExecutionTimes = executionTimes.mapValues { (_, times) -> times.maxOrNull() ?: 0L }
        )
    }
    
    fun resetCounters() {
        executionTimes.clear()
        requestCounts.clear()
        errorCounts.clear()
    }
    
    fun validateEnvironment(): EnvironmentValidation {
        val issues = mutableListOf<String>()
        
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            issues.add("SDK version below Android 8.0 may have compatibility issues")
        }
        
        val maxMemoryMB = Runtime.getRuntime().maxMemory() / (1024 * 1024)
        if (maxMemoryMB < 256) {
            issues.add("Low heap memory available: ${maxMemoryMB}MB")
        }
        
        return EnvironmentValidation(
            isHealthy = issues.isEmpty(),
            issues = issues,
            sdkVersion = Build.VERSION.SDK_INT,
            maxMemoryMB = maxMemoryMB,
            model = Build.MODEL,
            manufacturer = Build.MANUFACTURER
        )
    }
    
    data class PerformanceReport(
        val requestCounts: Map<String, Long>,
        val errorCounts: Map<String, Long>,
        val averageExecutionTimes: Map<String, Long>,
        val peakExecutionTimes: Map<String, Long>
    )
    
    data class EnvironmentValidation(
        val isHealthy: Boolean,
        val issues: List<String>,
        val sdkVersion: Int,
        val maxMemoryMB: Long,
        val model: String,
        val manufacturer: String
    )
}