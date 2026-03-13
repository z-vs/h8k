package com.example.h8k

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.delay

class CompressWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val statusText = "Сжимаем фото..."

        for (i in 0..100 step 20) {
            setProgress(workDataOf("STATUS" to statusText, "PROGRESS" to i))
            delay(500)
        }
        val output = workDataOf("FILE_PATH" to "compressed_photo.jpg")
        return Result.success(output)
    }
}

class WatermarkWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val statusText = "Добавляем водяной знак..."
        val inputFile = inputData.getString("FILE_PATH") ?: "unknown.jpg"

        for (i in 0..100 step 20) {
            setProgress(workDataOf("STATUS" to statusText, "PROGRESS" to i))
            delay(500)
        }

        val output = workDataOf("FILE_PATH" to "watermark_$inputFile")
        return Result.success(output)
    }
}

class UploadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val statusText = "Загружаем в облако..."
        val inputFile = inputData.getString("FILE_PATH") ?: "unknown.jpg"

        for (i in 0..100 step 20) {
            setProgress(workDataOf("STATUS" to statusText, "PROGRESS" to i))
            delay(500)
        }

        val finalUrl = "https://cloud.example.com/$inputFile"
        val output = workDataOf("FINAL_URL" to finalUrl)

        return Result.success(output)
    }
}