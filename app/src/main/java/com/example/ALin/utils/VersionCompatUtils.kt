package com.example.ALin.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Log

object VersionCompatUtils {
    private const val TAG = "VersionCompatUtils"
    private const val PREFS_NAME = "alin_version_prefs"
    private const val KEY_LAST_VERSION = "last_app_version"
    private const val KEY_MIGRATION_FLAGS = "migration_flags"
    private const val CURRENT_VERSION_CODE = 41

    fun checkAndPerformMigration(context: Context): MigrationResult {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastVersion = prefs.getInt(KEY_LAST_VERSION, 0)
        val migrationFlags = prefs.getStringSet(KEY_MIGRATION_FLAGS, emptySet()) ?: emptySet()

        Log.d(TAG, "Current version: $CURRENT_VERSION_CODE, Last version: $lastVersion")

        if (lastVersion == CURRENT_VERSION_CODE) {
            return MigrationResult.SKIP
        }

        val result = performMigration(context, lastVersion, migrationFlags)

        if (result == MigrationResult.SUCCESS) {
            prefs.edit()
                .putInt(KEY_LAST_VERSION, CURRENT_VERSION_CODE)
                .apply()
        }

        return result
    }

    private fun performMigration(context: Context, lastVersion: Int, migrationFlags: Set<String>): MigrationResult {
        return try {
            when {
                lastVersion == 0 -> {
                    handleFreshInstall(context)
                    MigrationResult.SUCCESS
                }
                lastVersion < CURRENT_VERSION_CODE -> {
                    handleMinorUpgrade(context, lastVersion)
                    MigrationResult.SUCCESS
                }
                else -> {
                    MigrationResult.SKIP
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Migration failed", e)
            MigrationResult.FAILURE
        }
    }

    private fun handleFreshInstall(context: Context) {
        Log.d(TAG, "Handling fresh install")
    }

    private fun handleMinorUpgrade(context: Context, fromVersion: Int) {
        Log.d(TAG, "Handling minor upgrade from version $fromVersion")
    }

    fun verifyDataConsistency(): ConsistencyResult {
        return ConsistencyResult(
            isConsistent = true,
            issues = emptyList()
        )
    }

    fun isFirstLaunchAfterUpgrade(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastVersion = prefs.getInt(KEY_LAST_VERSION, 0)
        return lastVersion != CURRENT_VERSION_CODE
    }

    fun getCurrentVersionCode(): Int {
        return CURRENT_VERSION_CODE
    }

    fun getLastVersionCode(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_LAST_VERSION, 0)
    }

    enum class MigrationResult {
        SUCCESS,
        FAILURE,
        SKIP
    }

    data class ConsistencyResult(
        val isConsistent: Boolean,
        val issues: List<String>
    )
}