package com.example.data.downloads

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.model.DownloadStatus
import com.example.data.model.StreamItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class ActiveDownloadProgress(
    val contentId: String,
    val progress: Float,
    val bytesRead: Long,
    val totalBytes: Long,
    val status: DownloadStatus
)

class OfflineDownloadManager(
    context: Context,
    private val scope: CoroutineScope
) {
    private val offlineDir: File = File(context.applicationContext.filesDir, "offline_media").apply {
        if (!exists()) mkdirs()
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val activeJobs = mutableMapOf<String, Job>()

    private val _progressMap = MutableStateFlow<Map<String, ActiveDownloadProgress>>(emptyMap())
    val progressMap: StateFlow<Map<String, ActiveDownloadProgress>> = _progressMap.asStateFlow()

    fun fileNameFor(contentId: String): String =
        "${contentId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}.mp4"

    fun localFileFor(contentId: String): File = File(offlineDir, fileNameFor(contentId))

    fun localUriIfCompleted(contentId: String): Uri? {
        val file = localFileFor(contentId)
        return if (file.exists() && file.length() > 1024L) Uri.fromFile(file) else null
    }

    fun totalUsedBytes(): Long =
        offlineDir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    fun startDownload(
        item: StreamItem,
        onStatusChanged: suspend (localFileName: String, sizeBytes: Long, status: DownloadStatus) -> Unit
    ) {
        val url = item.downloadUrl ?: return
        if (activeJobs[item.id]?.isActive == true) return
        val fileName = fileNameFor(item.id)
        val target = localFileFor(item.id)
        val tempFile = File(offlineDir, "$fileName.part")

        _progressMap.update {
            it + (item.id to ActiveDownloadProgress(item.id, 0f, 0L, 0L, DownloadStatus.DOWNLOADING))
        }

        val job = scope.launch(Dispatchers.IO) {
            try {
                onStatusChanged(fileName, 0L, DownloadStatus.DOWNLOADING)
                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("HTTP ${response.code}")
                    }
                    val body = response.body ?: error("Empty response body")
                    val total = body.contentLength().coerceAtLeast(0L)
                    var readTotal = 0L
                    var lastEmitMs = 0L
                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                readTotal += read
                                val now = System.currentTimeMillis()
                                if (now - lastEmitMs > 180L || readTotal == total) {
                                    lastEmitMs = now
                                    val fraction = if (total > 0L) (readTotal.toFloat() / total).coerceIn(0f, 1f) else 0.5f
                                    _progressMap.update {
                                        it + (item.id to ActiveDownloadProgress(
                                            contentId = item.id,
                                            progress = fraction,
                                            bytesRead = readTotal,
                                            totalBytes = total,
                                            status = DownloadStatus.DOWNLOADING
                                        ))
                                    }
                                }
                            }
                            output.flush()
                        }
                    }
                    if (target.exists()) target.delete()
                    tempFile.renameTo(target)
                    val finalSize = target.length()
                    _progressMap.update {
                        it + (item.id to ActiveDownloadProgress(
                            contentId = item.id,
                            progress = 1f,
                            bytesRead = finalSize,
                            totalBytes = finalSize,
                            status = DownloadStatus.COMPLETED
                        ))
                    }
                    onStatusChanged(fileName, finalSize, DownloadStatus.COMPLETED)
                }
            } catch (e: CancellationException) {
                tempFile.delete()
                _progressMap.update { it - item.id }
                throw e
            } catch (e: Exception) {
                Log.w("OfflineDownload", "Failed downloading ${item.id}: ${e.message}")
                tempFile.delete()
                _progressMap.update {
                    it + (item.id to ActiveDownloadProgress(item.id, 0f, 0L, 0L, DownloadStatus.FAILED))
                }
                onStatusChanged(fileName, 0L, DownloadStatus.FAILED)
            } finally {
                activeJobs.remove(item.id)
            }
        }
        activeJobs[item.id] = job
    }

    fun cancelDownload(contentId: String) {
        activeJobs[contentId]?.cancel()
        activeJobs.remove(contentId)
        File(offlineDir, "${fileNameFor(contentId)}.part").delete()
        _progressMap.update { it - contentId }
    }

    fun deleteLocalFile(contentId: String) {
        cancelDownload(contentId)
        localFileFor(contentId).delete()
        _progressMap.update { it - contentId }
    }

    fun clearActiveJobs() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
    }
}
