package com.example.ALin.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.media.MediaPlayer
import android.util.Log
import coil.ImageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.Closeable
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream

object ResourceManager {
    private const val TAG = "ResourceManager"
    
    fun safeClose(closeable: Closeable?) {
        if (closeable != null) {
            try {
                closeable.close()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to close resource", e)
            }
        }
    }
    
    fun safeClose(vararg closeables: Closeable?) {
        closeables.forEach { safeClose(it) }
    }
    
    fun safeReleaseMediaPlayer(mediaPlayer: MediaPlayer?) {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying) {
                    mediaPlayer.stop()
                }
                mediaPlayer.release()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to release MediaPlayer", e)
            }
        }
    }
    
    fun safeRecycleBitmap(bitmap: Bitmap?) {
        if (bitmap != null && !bitmap.isRecycled) {
            try {
                bitmap.recycle()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to recycle bitmap", e)
            }
        }
    }
    
    fun safeRecycleDrawable(drawable: Drawable?) {
        if (drawable != null) {
            try {
                drawable.callback = null
            } catch (e: Exception) {
                Log.w(TAG, "Failed to recycle drawable", e)
            }
        }
    }
    
    fun safeDeleteFile(file: File?): Boolean {
        if (file != null && file.exists()) {
            return try {
                file.delete()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to delete file: ${file.path}", e)
                false
            }
        }
        return false
    }
    
    fun safeDeleteFiles(vararg files: File?): Int {
        var deletedCount = 0
        files.forEach { file ->
            if (safeDeleteFile(file)) {
                deletedCount++
            }
        }
        return deletedCount
    }
    
    fun withFileInputStream(file: File, block: (InputStream) -> Unit) {
        var inputStream: FileInputStream? = null
        try {
            inputStream = FileInputStream(file)
            block(inputStream)
        } catch (e: Exception) {
            Log.e(TAG, "Error reading file: ${file.path}", e)
        } finally {
            safeClose(inputStream)
        }
    }
    
    fun withFileOutputStream(file: File, append: Boolean = false, block: (OutputStream) -> Unit) {
        var outputStream: FileOutputStream? = null
        try {
            outputStream = FileOutputStream(file, append)
            block(outputStream)
        } catch (e: Exception) {
            Log.e(TAG, "Error writing file: ${file.path}", e)
        } finally {
            safeClose(outputStream)
        }
    }
    
    fun clearCache(context: Context) {
        try {
            val cacheDir = context.cacheDir
            if (cacheDir.exists()) {
                cacheDir.listFiles()?.forEach { file ->
                    safeDeleteFile(file)
                }
                Log.d(TAG, "Cache cleared successfully")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear cache", e)
        }
    }
    
    fun clearOldCacheFiles(context: Context, maxAgeDays: Int = 7) {
        try {
            val cacheDir = context.cacheDir
            if (cacheDir.exists()) {
                val maxAgeMillis = maxAgeDays.toLong() * 24 * 60 * 60 * 1000
                val now = System.currentTimeMillis()
                
                cacheDir.listFiles()?.forEach { file ->
                    if (now - file.lastModified() > maxAgeMillis) {
                        safeDeleteFile(file)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear old cache files", e)
        }
    }
    
    fun cancelImageRequest(context: Context, requestId: String) {
        try {
            val imageLoader = coil.ImageLoader(context)
            imageLoader.diskCache?.remove(requestId)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to cancel image request", e)
        }
    }
    
    fun preloadImages(context: Context, urls: List<String>, scope: CoroutineScope) {
        scope.launch(Dispatchers.IO) {
            val imageLoader = coil.ImageLoader(context)
            urls.forEach { url ->
                try {
                    val request = ImageRequest.Builder(context)
                        .data(url)
                        .build()
                    imageLoader.enqueue(request)
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to preload image: $url", e)
                }
            }
        }
    }
    
    fun getFileSize(file: File?): Long {
        return try {
            file?.length() ?: 0L
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get file size", e)
            0L
        }
    }
    
    fun getDirectorySize(directory: File?): Long {
        if (directory == null || !directory.isDirectory) {
            return 0L
        }
        
        var totalSize = 0L
        try {
            directory.listFiles()?.forEach { file ->
                totalSize += if (file.isDirectory) {
                    getDirectorySize(file)
                } else {
                    file.length()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get directory size", e)
        }
        return totalSize
    }
}