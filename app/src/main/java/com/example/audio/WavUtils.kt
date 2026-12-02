package com.example.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

object WavUtils {

    fun writeMonoWav(file: File, samples: ShortArray, sampleRate: Int) {
        val dataSize = samples.size * 2
        FileOutputStream(file).use { out ->
            out.write(buildWavHeader(dataSize, sampleRate, channels = 1, bitsPerSample = 16))
            val bb = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            for (s in samples) bb.putShort(s)
            out.write(bb.array())
        }
    }

    fun writeStereoWav(file: File, left: FloatArray, right: FloatArray, sampleRate: Int) {
        val frameCount = minOf(left.size, right.size)
        val dataSize = frameCount * 4
        FileOutputStream(file).use { out ->
            out.write(buildWavHeader(dataSize, sampleRate, channels = 2, bitsPerSample = 16))
            val bb = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until frameCount) {
                val l = (left[i].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                val r = (right[i].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                bb.putShort(l)
                bb.putShort(r)
            }
            out.write(bb.array())
        }
    }

    fun readWavAsFloatMono(file: File): Pair<Int, FloatArray>? = runCatching {
        val bytes = file.readBytes()
        if (bytes.size < 44) return@runCatching null
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val channels = bb.getShort(22).toInt().coerceAtLeast(1)
        val sampleRate = bb.getInt(24).coerceAtLeast(8000)
        val pcmBytes = bytes.size - 44
        val totalSamples = pcmBytes / 2
        val frames = totalSamples / channels
        val out = FloatArray(frames)
        bb.position(44)
        for (f in 0 until frames) {
            var sum = 0f
            for (c in 0 until channels) {
                sum += bb.short.toFloat() / 32768f
            }
            out[f] = (sum / channels).coerceIn(-1f, 1f)
        }
        sampleRate to out
    }.getOrNull()

    fun decodeAudioUriToStereoPcm(
        context: Context,
        uri: Uri,
        maxDurationSec: Int = 180,
    ): Triple<Int, FloatArray, FloatArray>? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex == -1 || audioFormat == null) return null

            extractor.selectTrack(audioTrackIndex)
            val mime = audioFormat.getString(MediaFormat.KEY_MIME) ?: return null
            val sampleRate = audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channelCount = audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(audioFormat, null, null, 0)
            codec.start()

            val pcmOut = ByteArrayOutputStream()
            val bufferInfo = MediaCodec.BufferInfo()
            val maxBytes = sampleRate * channelCount * 2 * maxDurationSec
            var inputDone = false
            var outputDone = false

            while (!outputDone && pcmOut.size() < maxBytes) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx) ?: continue
                        val read = extractor.readSampleData(inBuf, 0)
                        if (read < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, read, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFmt = codec.outputFormat
                        if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            val chunk = ByteArray(bufferInfo.size)
                            outBuf.position(bufferInfo.offset)
                            outBuf.get(chunk)
                            pcmOut.write(chunk)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            val raw = pcmOut.toByteArray()
            val totalShorts = raw.size / 2
            val frames = totalShorts / channelCount.coerceAtLeast(1)
            val left = FloatArray(frames)
            val right = FloatArray(frames)
            val bb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until frames) {
                val l = bb.short.toFloat() / 32768f
                val r = if (channelCount >= 2) bb.short.toFloat() / 32768f else l
                for (extra in 2 until channelCount) bb.short
                left[i] = l
                right[i] = r
            }
            Triple(sampleRate, left, right)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun buildWavHeader(
        dataSize: Int,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int,
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + dataSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(1) // PCM
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort(blockAlign)
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize)
        return header.array()
    }
}
