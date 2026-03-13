package com.example.h8k

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.h8k.ui.theme.h8kTheme
import kotlinx.coroutines.flow.Flow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            h8kTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen()
                }
            }
        }
    }
}

@Composable
fun MainScreen(viewModel: ImageProcessingViewModel = viewModel()) {
    val workInfos by viewModel.workInfosFlow.collectAsState(initial = emptyList())

    var isProcessing = false
    var currentStatusText = "Готов к работе"
    var currentProgress = 0f
    var resultMessage = ""


    val runningWork = workInfos.find { it.state == WorkInfo.State.RUNNING }
    val failedWork = workInfos.find { it.state == WorkInfo.State.FAILED || it.state == WorkInfo.State.CANCELLED }
    val finalUploadWork = workInfos.find { it.tags.contains("UPLOAD") }

    if (runningWork != null) {
        isProcessing = true
        currentStatusText = runningWork.progress.getString("STATUS") ?: "Обработка..."
        currentProgress = runningWork.progress.getInt("PROGRESS", 0) / 100f
        resultMessage = ""
    } else if (failedWork != null) {
        currentStatusText = "Ошибка!"
        resultMessage = "Один из шагов не удался. Цепочка прервана."
    } else if (finalUploadWork != null && finalUploadWork.state == WorkInfo.State.SUCCEEDED) {
        currentStatusText = "Завершено!"
        val url = finalUploadWork.outputData.getString("FINAL_URL") ?: "неизвестно"
        resultMessage = "Готово! Фото загружено:\n$url"
    } else if (workInfos.any { it.state == WorkInfo.State.ENQUEUED }) {
        isProcessing = true
        currentStatusText = "Ожидание..."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = currentStatusText,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        if (isProcessing) {
            LinearProgressIndicator(
                progress = { currentProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
            )
            Text(
                text = "${(currentProgress * 100).toInt()}%",
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = { viewModel.startProcessing() },
            enabled = !isProcessing
        ) {
            Text("Начать обработку и загрузку")
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (resultMessage.isNotEmpty()) {
            Text(
                text = resultMessage,
                color = if (failedWork != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                fontSize = 16.sp
            )
        }
    }
}

class ImageProcessingViewModel(application: Application) : AndroidViewModel(application) {
    private val workManager = WorkManager.getInstance(application)

    private val workName = "ImageUploadChain"

    val workInfosFlow: Flow<List<WorkInfo>> = workManager.getWorkInfosForUniqueWorkFlow(workName)

    fun startProcessing() {
        val compressRequest = OneTimeWorkRequestBuilder<CompressWorker>()
            .addTag("COMPRESS")
            .build()

        val watermarkRequest = OneTimeWorkRequestBuilder<WatermarkWorker>()
            .addTag("WATERMARK")
            .build()

        val uploadRequest = OneTimeWorkRequestBuilder<UploadWorker>()
            .addTag("UPLOAD")
            .build()

        workManager.beginUniqueWork(
            workName,
            ExistingWorkPolicy.REPLACE,
            compressRequest
        )
            .then(watermarkRequest)
            .then(uploadRequest)
            .enqueue()
    }
}