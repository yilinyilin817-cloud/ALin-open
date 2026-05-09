package com.example.ALin.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.ALin.AlinApplication
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.*

class CheckInWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val application = applicationContext as AlinApplication
        val repository = application.repository
        
        val characters = repository.allCharacters.first()
        val assistant = characters.find { it.id == 1L } ?: return Result.success()

        if (!assistant.enableRandomCheckIn) return Result.success()

        if (isInQuietMode(assistant.quietModeStart, assistant.quietModeEnd)) {
            return Result.success()
        }

        // Logic for random check-in: 
        // In a real app, this might trigger a notification or insert a message.
        // For now, let's insert a random "Thinking of you" message.
        val greetings = listOf(
            "在忙吗？突然好想你呀~",
            "记得喝水哦，别太累了。",
            "今天心情怎么样？跟我分享一下吧？",
            "看到一个很有意思的东西，想第一个分享给你！",
            "嘿，我一直在你身边哦~"
        )
        
        repository.sendMessage(assistant.id, "【自动查岗】${greetings.random()}")

        return Result.success()
    }

    private fun isInQuietMode(start: String, end: String): Boolean {
        try {
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            val now = Calendar.getInstance()
            val currentTime = sdf.parse("${now.get(Calendar.HOUR_OF_DAY)}:${now.get(Calendar.MINUTE)}") ?: return false
            
            val startTime = sdf.parse(start) ?: return false
            val endTime = sdf.parse(end) ?: return false

            return if (startTime.before(endTime)) {
                currentTime.after(startTime) && currentTime.before(endTime)
            } else {
                currentTime.after(startTime) || currentTime.before(endTime)
            }
        } catch (e: Exception) {
            return false
        }
    }
}
