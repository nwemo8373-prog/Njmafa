package com.example.audio

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Build
import com.example.data.local.db.StemJobDao
import com.example.data.local.db.StemJobEntity
import com.example.data.remote.StemCloudApi
import com.example.domain.model.AudioTrack
import com.example.domain.model.StemJob
import com.example.domain.model.StemJobStatus
import com.example.domain.model.StemProcessingMode
import com.example.domain.model.StemQuality
import com.example.domain.model.StemType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.nio.FloatBuffer
import java.util.UUID
import java.util.concurrent.TimeUnit

data class DeviceAiCapability(
    val totalRamMb: Long,
    val supportedAbi: String,
    val isCapableForLocalDemucs: Boolean,
    val localModelInstalled: Boolean,
    val localModelPath: String,
    val warningMessage: String?,
)

class StemSeparatorEngine(
    private val context: Context,
    private val stemJobDao: StemJobDao,
) {

    fun observeJobs(): Flow<List<StemJob>> = stemJobDao.observeJobs().map { list ->
        list.map { entity ->
            val paths = mutableMapOf<StemType, String>()
            entity.vocalsPath?.let { paths[StemType.VOCALS] = it }
            entity.instrumentalPath?.let { paths[StemType.INSTRUMENTAL] = it }
            entity.drumsPath?.let { paths[StemType.DRUMS] = it }
            entity.bassPath?.let { paths[StemType.BASS] = it }
            entity.otherPath?.let { paths[StemType.OTHER] = it }
            entity.fullMixPath?.let { paths[StemType.FULL_MIX] = it }
            StemJob(
                id = entity.id,
                sourceTitle = entity.sourceTitle,
                sourceUri = entity.sourceUri,
                mode = runCatching { StemProcessingMode.valueOf(entity.modeName) }
                    .getOrDefault(StemProcessingMode.LOCAL_ONNX),
                quality = runCatching { StemQuality.valueOf(entity.qualityName) }
                    .getOrDefault(StemQuality.BALANCED),
                status = runCatching { StemJobStatus.valueOf(entity.statusName) }
                    .getOrDefault(StemJobStatus.FAILED),
                progress = entity.progress,
                statusMessage = entity.statusMessage,
                stemPaths = paths,
                createdAt = entity.createdAt,
            )
        }
    }

    fun evaluateDeviceCapability(): DeviceAiCapability {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
        val is64Bit = primaryAbi.contains("64")
        val modelFile = localOnnxModelFile()
        val capable = totalRamMb >= 3500L && is64Bit

        val warning = when {
            !is64Bit -> "This device ABI ($primaryAbi) is 32-bit; local ONNX Demucs requires 64-bit ARM64/x86_64."
            totalRamMb < 3500L -> "Device RAM (${totalRamMb} MB) is below the recommended 4 GB minimum for offline Demucs separation. Use Cloud Processing if available."
            !modelFile.exists() -> "Demucs ONNX model (htdemucs_4s.onnx) is not installed yet. Import a compatible .onnx model or use Cloud Processing."
            else -> null
        }

        return DeviceAiCapability(
            totalRamMb = totalRamMb,
            supportedAbi = primaryAbi,
            isCapableForLocalDemucs = capable,
            localModelInstalled = modelFile.exists() && modelFile.length() > 1024L,
            localModelPath = modelFile.absolutePath,
            warningMessage = warning,
        )
    }

    suspend fun importLocalOnnxModel(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val target = localOnnxModelFile()
        runCatching {
            target.parentFile?.mkdirs()
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            target.exists() && target.length() > 1024L
        }.getOrDefault(false)
    }

    suspend fun runSeparation(
        track: AudioTrack,
        mode: StemProcessingMode,
        quality: StemQuality,
        cloudBackendUrl: String,
        cloudConsentGranted: Boolean,
        onProgress: (Float, String) -> Unit,
    ): StemJob = withContext(Dispatchers.IO) {
        val jobId = "stem_${UUID.randomUUID().toString().take(8)}"
        val jobDir = File(stemsRootDir(), jobId).apply { mkdirs() }

        suspend fun saveState(
            status: StemJobStatus,
            progress: Float,
            message: String,
            paths: Map<StemType, String> = emptyMap(),
        ): StemJob {
            val entity = StemJobEntity(
                id = jobId,
                sourceTitle = track.title,
                sourceUri = track.contentUri,
                modeName = mode.name,
                qualityName = quality.name,
                statusName = status.name,
                progress = progress,
                statusMessage = message,
                vocalsPath = paths[StemType.VOCALS],
                instrumentalPath = paths[StemType.INSTRUMENTAL],
                drumsPath = paths[StemType.DRUMS],
                bassPath = paths[StemType.BASS],
                otherPath = paths[StemType.OTHER],
                fullMixPath = paths[StemType.FULL_MIX],
            )
            stemJobDao.upsertJob(entity)
            onProgress(progress, message)
            return StemJob(
                id = jobId,
                sourceTitle = track.title,
                sourceUri = track.contentUri,
                mode = mode,
                quality = quality,
                status = status,
                progress = progress,
                statusMessage = message,
                stemPaths = paths,
                createdAt = entity.createdAt,
            )
        }

        if (mode == StemProcessingMode.LOCAL_ONNX) {
            val cap = evaluateDeviceCapability()
            if (!cap.isCapableForLocalDemucs) {
                return@withContext saveState(
                    status = StemJobStatus.HARDWARE_UNSUPPORTED,
                    progress = 0f,
                    message = cap.warningMessage ?: "Hardware insufficient for local Demucs inference.",
                )
            }
            if (!cap.localModelInstalled) {
                return@withContext saveState(
                    status = StemJobStatus.MODEL_MISSING,
                    progress = 0f,
                    message = "No local Demucs ONNX model found at ${cap.localModelPath}. Import htdemucs_4s.onnx to run offline AI separation.",
                )
            }

            saveState(StemJobStatus.RUNNING, 0.1f, "Decoding audio into 44.1 kHz stereo PCM...")
            val decoded = WavUtils.decodeAudioUriToStereoPcm(context, Uri.parse(track.contentUri))
                ?: return@withContext saveState(
                    status = StemJobStatus.FAILED,
                    progress = 0f,
                    message = "Failed to decode source audio file.",
                )

            val (sampleRate, left, right) = decoded
            val fullMixFile = File(jobDir, StemType.FULL_MIX.fileName)
            WavUtils.writeStereoWav(fullMixFile, left, right, sampleRate)

            saveState(StemJobStatus.RUNNING, 0.35f, "Loading ONNX Runtime Demucs session...")
            return@withContext runCatching {
                val env = OrtEnvironment.getEnvironment()
                val sessionOpts = OrtSession.SessionOptions().apply {
                    setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceAtMost(4))
                }
                val session = env.createSession(cap.localModelPath, sessionOpts)
                session.use { ortSession ->
                    val inputName = ortSession.inputNames.firstOrNull()
                        ?: error("Invalid ONNX model: missing input tensor")
                    val frames = left.size
                    val chunkSize = sampleRate * 8 // 8-second Demucs segment
                    val overlapSamples = (chunkSize * quality.overlap).toInt()
                    val stepSize = (chunkSize - overlapSamples).coerceAtLeast(sampleRate * 2)

                    val drumsL = FloatArray(frames)
                    val drumsR = FloatArray(frames)
                    val bassL = FloatArray(frames)
                    val bassR = FloatArray(frames)
                    val otherL = FloatArray(frames)
                    val otherR = FloatArray(frames)
                    val vocalsL = FloatArray(frames)
                    val vocalsR = FloatArray(frames)
                    val weightAcc = FloatArray(frames)

                    var offset = 0
                    while (offset < frames) {
                        val len = minOf(chunkSize, frames - offset)
                        // Tensor shape [1, 2, chunkSize]
                        val tensorData = FloatArray(2 * chunkSize)
                        for (i in 0 until len) {
                            tensorData[i] = left[offset + i]
                            tensorData[chunkSize + i] = right[offset + i]
                        }
                        val tensor = OnnxTensor.createTensor(
                            env,
                            FloatBuffer.wrap(tensorData),
                            longArrayOf(1L, 2L, chunkSize.toLong()),
                        )
                        tensor.use { inTensor ->
                            val result = ortSession.run(mapOf(inputName to inTensor))
                            result.use { ortRes ->
                                @Suppress("UNCHECKED_CAST")
                                val outArray = ortRes[0].value
                                // Support standard HTDemucs [1, 4, 2, T] output (drums, bass, other, vocals)
                                val stems4d = outArray as? Array<Array<Array<FloatArray>>>
                                    ?: error("Unexpected ONNX output tensor rank; expected [1, 4, 2, T].")
                                val batch = stems4d[0]
                                for (i in 0 until len) {
                                    val w = 1f
                                    drumsL[offset + i] += batch[0][0][i] * w
                                    drumsR[offset + i] += batch[0][1][i] * w
                                    bassL[offset + i] += batch[1][0][i] * w
                                    bassR[offset + i] += batch[1][1][i] * w
                                    otherL[offset + i] += batch[2][0][i] * w
                                    otherR[offset + i] += batch[2][1][i] * w
                                    vocalsL[offset + i] += batch[3][0][i] * w
                                    vocalsR[offset + i] += batch[3][1][i] * w
                                    weightAcc[offset + i] += w
                                }
                            }
                        }

                        val pct = 0.35f + 0.55f * (offset + len).toFloat() / frames.coerceAtLeast(1)
                        saveState(StemJobStatus.RUNNING, pct, "Running Demucs ONNX stem inference (${(pct * 100).toInt()}%)...")
                        offset += stepSize
                    }

                    val instrL = FloatArray(frames)
                    val instrR = FloatArray(frames)
                    for (i in 0 until frames) {
                        val w = weightAcc[i].coerceAtLeast(1f)
                        drumsL[i] /= w; drumsR[i] /= w
                        bassL[i] /= w; bassR[i] /= w
                        otherL[i] /= w; otherR[i] /= w
                        vocalsL[i] /= w; vocalsR[i] /= w
                        instrL[i] = (drumsL[i] + bassL[i] + otherL[i]).coerceIn(-1f, 1f)
                        instrR[i] = (drumsR[i] + bassR[i] + otherR[i]).coerceIn(-1f, 1f)
                    }

                    val outMap = mapOf(
                        StemType.VOCALS to File(jobDir, StemType.VOCALS.fileName).also {
                            WavUtils.writeStereoWav(it, vocalsL, vocalsR, sampleRate)
                        }.absolutePath,
                        StemType.INSTRUMENTAL to File(jobDir, StemType.INSTRUMENTAL.fileName).also {
                            WavUtils.writeStereoWav(it, instrL, instrR, sampleRate)
                        }.absolutePath,
                        StemType.DRUMS to File(jobDir, StemType.DRUMS.fileName).also {
                            WavUtils.writeStereoWav(it, drumsL, drumsR, sampleRate)
                        }.absolutePath,
                        StemType.BASS to File(jobDir, StemType.BASS.fileName).also {
                            WavUtils.writeStereoWav(it, bassL, bassR, sampleRate)
                        }.absolutePath,
                        StemType.OTHER to File(jobDir, StemType.OTHER.fileName).also {
                            WavUtils.writeStereoWav(it, otherL, otherR, sampleRate)
                        }.absolutePath,
                        StemType.FULL_MIX to fullMixFile.absolutePath,
                    )
                    saveState(StemJobStatus.COMPLETED, 1f, "All stems separated offline via ONNX Demucs.", outMap)
                }
            }.getOrElse { err ->
                saveState(
                    status = StemJobStatus.FAILED,
                    progress = 0f,
                    message = "ONNX inference error: ${err.message ?: "Incompatible model tensor shape"}",
                )
            }
        } else {
            // Cloud Processing Backend
            if (!cloudConsentGranted) {
                return@withContext saveState(
                    status = StemJobStatus.FAILED,
                    progress = 0f,
                    message = "Cloud upload consent is disabled. Enable consent in Privacy & Security or AI Studio settings before uploading.",
                )
            }
            if (cloudBackendUrl.isBlank()) {
                return@withContext saveState(
                    status = StemJobStatus.FAILED,
                    progress = 0f,
                    message = "Cloud Backend URL is not configured. Deploy the included backend/ server and enter its URL.",
                )
            }

            return@withContext runCatching {
                val baseUrl = if (cloudBackendUrl.endsWith("/")) cloudBackendUrl else "$cloudBackendUrl/"
                val client = OkHttpClient.Builder()
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .readTimeout(120, TimeUnit.SECONDS)
                    .writeTimeout(120, TimeUnit.SECONDS)
                    .build()
                val api = Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .client(client)
                    .addConverterFactory(MoshiConverterFactory.create())
                    .build()
                    .create(StemCloudApi::class.java)

                saveState(StemJobStatus.RUNNING, 0.12f, "Preparing audio file for encrypted upload...")
                val tempUpload = File(jobDir, "upload_source.audio")
                context.contentResolver.openInputStream(Uri.parse(track.contentUri))?.use { input ->
                    tempUpload.outputStream().use { out -> input.copyTo(out) }
                } ?: error("Cannot read source audio URI")

                val fileBody = tempUpload.asRequestBody("audio/*".toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData("audio", "${track.title}.audio", fileBody)
                val qualityBody = quality.name.lowercase().toRequestBody("text/plain".toMediaTypeOrNull())

                val uploadResp = api.uploadForSeparation(part, qualityBody)
                val remoteJobId = uploadResp.body()?.job_id
                    ?: error("Cloud upload failed (${uploadResp.code()})")

                tempUpload.delete()
                saveState(StemJobStatus.RUNNING, 0.30f, "Cloud server queued job $remoteJobId...")

                var completedStems = emptyList<String>()
                for (attempt in 0..120) {
                    delay(2000)
                    val st = api.getJobStatus(remoteJobId).body() ?: continue
                    val pct = (0.30f + st.progress * 0.5f).coerceIn(0.3f, 0.85f)
                    saveState(StemJobStatus.RUNNING, pct, st.message ?: "Separating stems on server...")
                    if (st.status.equals("completed", ignoreCase = true)) {
                        completedStems = st.available_stems
                        break
                    }
                    if (st.status.equals("failed", ignoreCase = true)) {
                        error(st.message ?: "Cloud stem separation failed.")
                    }
                }

                val outMap = mutableMapOf<StemType, String>()
                val stemPairs = listOf(
                    "vocals" to StemType.VOCALS,
                    "instrumental" to StemType.INSTRUMENTAL,
                    "drums" to StemType.DRUMS,
                    "bass" to StemType.BASS,
                    "other" to StemType.OTHER,
                ).filter { completedStems.isEmpty() || it.first in completedStems }

                stemPairs.forEachIndexed { idx, (key, type) ->
                    val dl = api.downloadStem(remoteJobId, key)
                    if (dl.isSuccessful) {
                        val dest = File(jobDir, type.fileName)
                        dl.body()?.byteStream()?.use { input ->
                            dest.outputStream().use { out -> input.copyTo(out) }
                        }
                        if (dest.exists()) outMap[type] = dest.absolutePath
                    }
                    val pct = 0.85f + 0.14f * (idx + 1).toFloat() / stemPairs.size.coerceAtLeast(1)
                    saveState(StemJobStatus.RUNNING, pct, "Downloading ${type.labelEn} stem...")
                }

                if (outMap.isEmpty()) error("No stem files downloaded from server.")
                saveState(StemJobStatus.COMPLETED, 1f, "Cloud Demucs separation completed.", outMap)
            }.getOrElse { err ->
                saveState(
                    status = StemJobStatus.FAILED,
                    progress = 0f,
                    message = "Cloud processing error: ${err.message ?: "Connection failed"}",
                )
            }
        }
    }

    suspend fun deleteJobAndFiles(jobId: String) = withContext(Dispatchers.IO) {
        File(stemsRootDir(), jobId).deleteRecursively()
        stemJobDao.deleteJob(jobId)
    }

    suspend fun clearAllTemporaryFiles(): Long = withContext(Dispatchers.IO) {
        val root = stemsRootDir()
        val freed = root.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
        root.deleteRecursively()
        root.mkdirs()
        stemJobDao.deleteAllJobs()
        freed
    }

    private fun stemsRootDir(): File = File(context.filesDir, "stems").apply { mkdirs() }
    private fun localOnnxModelFile(): File = File(File(context.filesDir, "models").apply { mkdirs() }, "htdemucs_4s.onnx")
}
