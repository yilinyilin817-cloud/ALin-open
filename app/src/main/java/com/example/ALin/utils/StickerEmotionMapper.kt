package com.example.ALin.utils

import kotlin.random.Random

object StickerEmotionMapper {

    // 核心目录集（与服务器文件夹完全一致）
    private val validFolders = setOf(
        "害怕", "害羞", "尴尬", "开心", "挑衅", "搞怪",
        "摸头", "无语", "点赞", "生气", "疑问", "盯你着",
        "确认", "累了", "难过", "震惊"
    )

    // 情绪关键词映射表：关键词 → 表情包文件夹
    private val emotionKeywords = mapOf(
        "开心" to listOf("开心", "哈哈", "嘿嘿", "嘻嘻", "好耶", "太好了", "高兴", "快乐", "耶", "棒", "赞"),
        "害羞" to listOf("害羞", "脸红", "不好意思", "羞", "红了", "娇羞", "诶嘿"),
        "生气" to listOf("生气", "气死", "讨厌", "烦", "哼", "可恶", "混蛋", "不理你"),
        "难过" to listOf("难过", "伤心", "哭", "呜呜", "委屈", "心疼", "不舍", "想念", "想你"),
        "震惊" to listOf("震惊", "天哪", "不会吧", "真的吗", "居然", "竟然", "离谱"),
        "无语" to listOf("无语", "呃", "额", "emmm", "唉", "好吧", "随便", "算了"),
        "搞怪" to listOf("搞怪", "逗你", "调皮", "嘿嘿嘿", "开玩笑", "整蛊", "皮"),
        "挑衅" to listOf("挑衅", "来啊", "怕你", "才怪", "不行吗", "略略略"),
        "摸头" to listOf("摸头", "乖", "不哭", "安慰", "抱抱", "拍拍"),
        "害怕" to listOf("害怕", "恐惧", "吓", "不敢", "救命", "怕怕"),
        "累了" to listOf("累了", "困", "疲倦", "想睡", "打哈欠", "休息", "晚安"),
        "疑问" to listOf("疑问", "为什么", "怎么", "不确定", "奇怪"),
        "点赞" to listOf("点赞", "不错", "支持", "加油", "厉害", "牛", "666"),
        "尴尬" to listOf("尴尬", "尬", "社死", "啊这"),
        "确认" to listOf("确认", "好的", "收到", "明白", "知道了", "了解", "嗯嗯"),
        "盯你着" to listOf("盯", "看", "注视", "盯着", "凝视")
    )

    /**
     * 将 AI 状态映射为服务器文件夹名称
     */
    fun mapToFolder(aiStatus: String): String {
        val cleanStatus = aiStatus.trim()

        // 1. 如果 AI 输出的词语完全命中文件夹名称，直接返回
        if (validFolders.contains(cleanStatus)) {
            return cleanStatus
        }

        // 2. 容错映射（处理 AI 可能发散的近义词）
        return when (cleanStatus) {
            "委屈", "哭泣", "emo" -> "难过"
            "傲娇", "炸毛", "吃醋" -> "生气"
            "发呆", "无聊" -> "无语"
            "撒娇", "求抱抱", "盯着看", "盯着你" -> "盯你着"
            "乖巧", "听话" -> "摸头"
            "辛苦", "熬夜" -> "累了"
            "不可思议", "惊讶" -> "震惊"
            else -> "盯你着"
        }
    }

    /**
     * 根据 AI 回复文本推断情绪，返回表情包文件夹名或 null
     * 用于 AI 没有显式输出标签时的自动补发
     */
    fun inferEmotionFromText(text: String): String? {
        val cleanText = text.trim()
        if (cleanText.length < 2) return null

        for ((folder, keywords) in emotionKeywords) {
            for (keyword in keywords) {
                if (cleanText.contains(keyword)) {
                    return folder
                }
            }
        }

        return null
    }

    /**
     * 以给定概率尝试自动推断并返回表情包文件夹名
     * @param probability 触发概率，默认 0.45（45%）
     */
    fun maybeInferEmotion(text: String, probability: Float = 0.45f): String? {
        if (Random.nextFloat() > probability) return null
        return inferEmotionFromText(text)
    }
}
