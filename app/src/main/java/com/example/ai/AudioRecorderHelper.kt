package com.example.ai

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class AudioRecorderHelper(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    fun startRecording(): Result<File> = runCatching {
        stopAndRelease()
        val file = File(context.cacheDir, "voice_transcribe_${System.currentTimeMillis()}.m4a")
        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mediaRecorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(64000)
            setAudioSamplingRate(44100)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = mediaRecorder
        outputFile = file
        file
    }

    fun getMaxAmplitude(): Int {
        return runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
    }

    fun stopAndReadBytes(): Result<ByteArray> = runCatching {
        val file = outputFile ?: error("No active recording file")
        recorder?.apply {
            runCatching { stop() }
            release()
        }
        recorder = null
        val bytes = file.readBytes()
        file.delete()
        outputFile = null
        require(bytes.isNotEmpty()) { "Recorded audio is empty" }
        bytes
    }

    fun stopAndRelease() {
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
        outputFile?.delete()
        outputFile = null
    }
}
