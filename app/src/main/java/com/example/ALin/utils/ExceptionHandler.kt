package com.example.ALin.utils

import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

object ExceptionHandler {
    private const val TAG = "ExceptionHandler"
    
    val coroutineExceptionHandler = CoroutineExceptionHandler { context, exception ->
        logException("Coroutine error in ${context[CoroutineExceptionHandler]}", exception)
    }
    
    fun logException(message: String, exception: Throwable) {
        Log.e(TAG, message, exception)
        trackException(exception)
    }
    
    fun logWarning(message: String, exception: Throwable? = null) {
        if (exception != null) {
            Log.w(TAG, message, exception)
        } else {
            Log.w(TAG, message)
        }
    }
    
    fun handleNetworkException(exception: Throwable): String {
        val message = when (exception) {
            is java.net.SocketTimeoutException -> "网络连接超时，请检查网络后重试"
            is java.net.ConnectException -> "无法连接到服务器，请检查网络连接"
            is java.net.UnknownHostException -> "无法解析服务器地址，请检查网络"
            is javax.net.ssl.SSLHandshakeException -> "SSL连接失败，请检查网络安全设置"
            else -> "网络请求失败: ${exception.message}"
        }
        logException("Network error", exception)
        return message
    }
    
    fun handleDatabaseException(exception: Throwable): String {
        logException("Database error", exception)
        return "数据操作失败: ${exception.message}"
    }
    
    fun handleApiException(exception: Throwable): String {
        logException("API error", exception)
        return "服务请求失败: ${exception.message}"
    }
    
    fun trackException(exception: Throwable) {
        try {
            val stackTrace = exception.stackTrace.joinToString("\n") { "\tat ${it.className}.${it.methodName}(${it.fileName}:${it.lineNumber})" }
            Log.e(TAG, "Exception tracking:\n${exception.javaClass.name}: ${exception.message}\n$stackTrace")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to track exception", e)
        }
    }
    
    fun safeRun(block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            logException("Safe run error", e)
        }
    }
    
    suspend fun <T> safeRunSuspend(block: suspend () -> T?): T? {
        return try {
            block()
        } catch (e: Exception) {
            logException("Safe suspend run error", e)
            null
        }
    }
    
    fun <T> safeRunWithDefault(defaultValue: T, block: () -> T): T {
        return try {
            block()
        } catch (e: Exception) {
            logException("Safe run with default error", e)
            defaultValue
        }
    }
    
    suspend fun <T> safeRunSuspendWithDefault(defaultValue: T, block: suspend () -> T): T {
        return try {
            block()
        } catch (e: Exception) {
            logException("Safe suspend run with default error", e)
            defaultValue
        }
    }
}