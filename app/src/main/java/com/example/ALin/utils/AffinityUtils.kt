package com.example.ALin.utils

import androidx.compose.ui.graphics.Color

/**
 * 好感度等级系统
 */
object AffinityUtils {
    data class AffinityLevel(
        val level: Int,
        val name: String,
        val icon: String,
        val color: Color,
        val minPoints: Int,
        val maxPoints: Int,
        val description: String = ""
    )

    val levels = listOf(
        AffinityLevel(0, "陌生人", "🤝", Color(0xFF9E9E9E), 0, 99, "初次相识，保持礼貌距离"),
        AffinityLevel(1, "朋友", "😊", Color(0xFF4CAF50), 100, 299, "开始熟悉彼此，偶尔闲聊"),
        AffinityLevel(2, "知己", "💛", Color(0xFFFFB300), 300, 599, "互相理解，可以分享心事"),
        AffinityLevel(3, "恋人", "💕", Color(0xFFE91E63), 600, 999, "心意相通，难舍难分"),
        AffinityLevel(4, "灵魂伴侣", "💖", Color(0xFF9C27B0), 1000, 1999, "灵魂共鸣，彼此依赖"),
        AffinityLevel(5, "挚爱", "💘", Color(0xFFFF4081), 2000, 4999, "超越一切，永远陪伴"),
        AffinityLevel(6, "命定之人", "✨", Color(0xFFFFD700), 5000, Int.MAX_VALUE, "命中注定，无可替代")
    )

    fun getLevel(affinity: Int): AffinityLevel {
        return levels.lastOrNull { affinity >= it.minPoints } ?: levels[0]
    }

    fun getProgress(affinity: Int): Float {
        val level = getLevel(affinity)
        if (level.maxPoints == Int.MAX_VALUE) return 1f
        val range = level.maxPoints - level.minPoints
        val progress = affinity - level.minPoints
        return (progress.toFloat() / range).coerceIn(0f, 1f)
    }

    /**
     * 获取升级提示文案
     */
    fun getLevelUpReward(level: Int): String {
        return when (level) {
            1 -> "🎉 好感度提升！你们成为了朋友！继续互动解锁更多特权~"
            2 -> "💛 好感度提升！你们成为了知己，关系更近一步！"
            3 -> "💕 好感度提升！恭喜你们成为了恋人~"
            4 -> "💖 好感度提升！你们已升级为灵魂伴侣！"
            5 -> "💘 好感度提升！你们成为了挚爱，这份羁绊无比珍贵！"
            6 -> "✨ 好感度提升！你们已成为命定之人，永远不分离！"
            else -> ""
        }
    }

    /**
     * 每日好感度上限
     */
    const val DAILY_AFFINITY_LIMIT = 50

    /**
     * 不同行为的好感度奖励值
     */
    const val AFFINITY_TEXT_MESSAGE = 1       // 发送文字消息
    const val AFFINITY_IMAGE_MESSAGE = 2      // 发送图片
    const val AFFINITY_VOICE_CALL = 3         // 语音通话
    const val AFFINITY_MOMENT_INTERACTION = 1 // 朋友圈点赞/评论
}
