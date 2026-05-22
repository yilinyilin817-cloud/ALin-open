package com.example.ALin.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_24_25 = object : Migration(24, 25) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN enableMultiBubble INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_25_26 = object : Migration(25, 26) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN enableRandomCheckIn INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE characters ADD COLUMN quietModeStart TEXT NOT NULL DEFAULT '23:00'")
        db.execSQL("ALTER TABLE characters ADD COLUMN quietModeEnd TEXT NOT NULL DEFAULT '07:00'")
    }
}

val MIGRATION_26_27 = object : Migration(26, 27) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN contextLimit INTEGER NOT NULL DEFAULT 20")
        db.execSQL("ALTER TABLE characters ADD COLUMN enableLongContext INTEGER NOT NULL DEFAULT 1")
    }
}

val MIGRATION_27_28 = object : Migration(27, 28) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN chatBackgroundUrl TEXT")
        db.execSQL("ALTER TABLE characters ADD COLUMN chatBackgroundOpacity REAL NOT NULL DEFAULT 1.0")
    }
}

val MIGRATION_28_29 = object : Migration(28, 29) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN isMuted INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_29_30 = object : Migration(29, 30) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN coreMemory TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_30_31 = object : Migration(30, 31) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN momentBackgroundUrl TEXT")
    }
}

val MIGRATION_31_32 = object : Migration(31, 32) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN voiceStyle TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE characters ADD COLUMN enableVoiceReply INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_32_33 = object : Migration(32, 33) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN enableVoiceOnlyMode INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE characters ADD COLUMN affinity INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE characters ADD COLUMN showTimestamp INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE characters ADD COLUMN moodScore INTEGER NOT NULL DEFAULT 70")
        db.execSQL("ALTER TABLE characters ADD COLUMN lastMoodEmotion TEXT NOT NULL DEFAULT '开心'")
        db.execSQL("ALTER TABLE characters ADD COLUMN currentOutfitId TEXT")
        db.execSQL("ALTER TABLE characters ADD COLUMN modelUrl TEXT")
    }
}

val MIGRATION_33_34 = object : Migration(33, 34) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tts_providers ADD COLUMN preset TEXT NOT NULL DEFAULT 'balance'")
        db.execSQL("ALTER TABLE tts_providers ADD COLUMN language TEXT NOT NULL DEFAULT 'auto'")
        db.execSQL("ALTER TABLE tts_providers ADD COLUMN vivid INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE tts_providers ADD COLUMN promptId TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_34_35 = object : Migration(34, 35) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. 消息表优化
        db.execSQL("ALTER TABLE chat_messages ADD COLUMN audioDuration INTEGER")

        // 2. 重置并按正确 Schema 重建剧本表 (解决外键/索引缺失及 DefaultValue 差异)
        db.execSQL("DROP TABLE IF EXISTS `scenario_acts` ")
        db.execSQL("DROP TABLE IF EXISTS `scenarios` ")
        db.execSQL("DROP TABLE IF EXISTS `scenario_summaries` ")

        // 创建 scenarios
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `scenarios` (
                `id` TEXT NOT NULL, 
                `title` TEXT NOT NULL, 
                `subtitle` TEXT NOT NULL, 
                `icon` TEXT NOT NULL, 
                `category` TEXT NOT NULL, 
                `difficulty` INTEGER NOT NULL, 
                `estimatedDuration` INTEGER NOT NULL, 
                `totalActs` INTEGER NOT NULL, 
                `isPremium` INTEGER NOT NULL, 
                `unlockRequirement` TEXT NOT NULL, 
                `summaryPrompt` TEXT NOT NULL, 
                PRIMARY KEY(`id`)
            )
        """.trimIndent())

        // 创建 scenario_acts
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `scenario_acts` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                `scenarioId` TEXT NOT NULL, 
                `actIndex` INTEGER NOT NULL, 
                `title` TEXT NOT NULL, 
                `scenePrompt` TEXT NOT NULL, 
                `affinityThreshold` INTEGER NOT NULL, 
                `isCheckpoint` INTEGER NOT NULL, 
                `choicesJson` TEXT NOT NULL, 
                FOREIGN KEY(`scenarioId`) REFERENCES `scenarios`(`id`) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_scenario_acts_scenarioId_actIndex` ON `scenario_acts` (`scenarioId`, `actIndex`)")

        // 创建 scenario_summaries
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `scenario_summaries` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                `characterId` INTEGER NOT NULL, 
                `scenarioId` TEXT NOT NULL, 
                `fromAct` INTEGER NOT NULL, 
                `toAct` INTEGER NOT NULL, 
                `summary` TEXT NOT NULL, 
                `createdAt` INTEGER NOT NULL, 
                FOREIGN KEY(`characterId`) REFERENCES `characters`(`id`) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_scenario_summaries_characterId_scenarioId_fromAct_toAct` ON `scenario_summaries` (`characterId`, `scenarioId`, `fromAct`, `toAct`)")
    }
}

val MIGRATION_35_36 = object : Migration(35, 36) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `scenario_summaries` ")
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `scenario_summaries` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                `characterId` INTEGER NOT NULL, 
                `scenarioId` TEXT NOT NULL, 
                `fromAct` INTEGER NOT NULL, 
                `toAct` INTEGER NOT NULL, 
                `summary` TEXT NOT NULL, 
                `createdAt` INTEGER NOT NULL, 
                FOREIGN KEY(`characterId`) REFERENCES `characters`(`id`) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_scenario_summaries_characterId_scenarioId_fromAct_toAct` ON `scenario_summaries` (`characterId`, `scenarioId`, `fromAct`, `toAct`)")
    }
}

val MIGRATION_36_37 = object : Migration(36, 37) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `scenario_summaries` ")
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `scenario_summaries` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                `characterId` INTEGER NOT NULL, 
                `scenarioId` TEXT NOT NULL, 
                `fromAct` INTEGER NOT NULL, 
                `toAct` INTEGER NOT NULL, 
                `summary` TEXT NOT NULL, 
                `createdAt` INTEGER NOT NULL,
                FOREIGN KEY(`characterId`) REFERENCES `characters`(`id`) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_scenario_summaries_characterId_scenarioId_fromAct_toAct` ON `scenario_summaries` (`characterId`, `scenarioId`, `fromAct`, `toAct`)")
    }
}

val MIGRATION_37_38 = object : Migration(37, 38) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN modelType TEXT NOT NULL DEFAULT '2D_STATIC'")
        db.execSQL("ALTER TABLE characters ADD COLUMN expressionMap TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_38_39 = object : Migration(38, 39) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `roles` (
                `roleId` TEXT NOT NULL PRIMARY KEY,
                `roleName` TEXT NOT NULL,
                `permissions` TEXT NOT NULL DEFAULT '[]',
                `priority` INTEGER NOT NULL DEFAULT 0,
                `description` TEXT NOT NULL DEFAULT '',
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL
            )
        """.trimIndent())
    }
}

val MIGRATION_39_40 = object : Migration(39, 40) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE roles ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1")
    }
}
