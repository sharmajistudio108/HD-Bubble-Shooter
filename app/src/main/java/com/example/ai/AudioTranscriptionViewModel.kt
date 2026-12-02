package com.example.ai

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "AudioTranscribeVM"
private const val MAX_INLINE_AUDIO_BYTES = 18 * 1024 * 1024

enum class VoiceGameAction(val label: String) {
    PLAY_ENDLESS("Start Endless Arcade"),
    ACTIVATE_BOMB("Arm Bomb Bubble"),
    ACTIVATE_COLOR_BOMB("Arm Colour Bomber"),
    ACTIVATE_RAINBOW("Arm Rainbow Wild"),
    SWAP_BUBBLE("Swap Bubble")
}

sealed interface TranscribeUiState {
    data object Idle : TranscribeUiState
    data class Recording(val elapsedSeconds: Int, val level: Float) : TranscribeUiState
    data object Transcribing : TranscribeUiState
    data class Success(
        val transcript: String,
        val suggestedAction: VoiceGameAction? = null
    ) : TranscribeUiState
    data class Error(val message: String) : TranscribeUiState
}

class AudioTranscriptionViewModel(
    appContext: Context
) : ViewModel() {

    private val recorder = AudioRecorderHelper(appContext.applicationContext)
    private var meterJob: Job? = null

    private val model by lazy {
        Firebase.ai.generativeModel("gemini-3.5-transcribe")
    }

    private val _uiState = MutableStateFlow<TranscribeUiState>(TranscribeUiState.Idle)
    val uiState: StateFlow<TranscribeUiState> = _uiState.asStateFlow()

    fun startRecording() {
        val result = recorder.startRecording()
        if (result.isFailure) {
            val msg = result.exceptionOrNull()?.localizedMessage ?: "Could not access microphone."
            Log.e(TAG, "Failed to start recording", result.exceptionOrNull())
            _uiState.value = TranscribeUiState.Error(msg)
            return
        }

        meterJob?.cancel()
        meterJob = viewModelScope.launch {
            var ticks = 0
            while (isActive) {
                val amp = recorder.getMaxAmplitude()
                val normalized = (amp / 16000f).coerceIn(0.05f, 1f)
                _uiState.value = TranscribeUiState.Recording(
                    elapsedSeconds = ticks / 10,
                    level = normalized
                )
                delay(100L)
                ticks++
            }
        }
    }

    fun stopAndTranscribe() {
        meterJob?.cancel()
        meterJob = null

        viewModelScope.launch {
            _uiState.value = TranscribeUiState.Transcribing
            val bytesResult = withContext(Dispatchers.IO) {
                recorder.stopAndReadBytes()
            }
            val audioBytes = bytesResult.getOrElse { err ->
                Log.e(TAG, "Failed to capture recorded audio", err)
                _uiState.value = TranscribeUiState.Error(
                    err.localizedMessage ?: "Recording failed. Please try again."
                )
                return@launch
            }

            if (audioBytes.size > MAX_INLINE_AUDIO_BYTES) {
                _uiState.value = TranscribeUiState.Error(
                    "Audio clip is too large (must be under 18 MB). Please record a shorter clip."
                )
                return@launch
            }

            try {
                val response = withTimeout(60_000L) {
                    model.generateContent(
                        content {
                            inlineData(audioBytes, "audio/mp4")
                            text("Transcribe the spoken audio verbatim into clean plain text.")
                        }
                    )
                }
                val transcript = response.text?.trim().orEmpty()
                if (transcript.isNotBlank()) {
                    _uiState.value = TranscribeUiState.Success(
                        transcript = transcript,
                        suggestedAction = detectVoiceAction(transcript)
                    )
                } else {
                    _uiState.value = TranscribeUiState.Error(
                        "No speech was detected in the recording."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Audio transcription timed out", e)
                _uiState.value = TranscribeUiState.Error(
                    "Transcription timed out after 60 seconds. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio transcription failed", e)
                _uiState.value = TranscribeUiState.Error(
                    e.localizedMessage ?: "Audio transcription failed."
                )
            }
        }
    }

    fun reset() {
        meterJob?.cancel()
        meterJob = null
        recorder.stopAndRelease()
        _uiState.value = TranscribeUiState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        meterJob?.cancel()
        recorder.stopAndRelease()
    }

    private fun detectVoiceAction(transcript: String): VoiceGameAction? {
        val lower = transcript.lowercase()
        return when {
            "colour" in lower || "color" in lower -> VoiceGameAction.ACTIVATE_COLOR_BOMB
            "bomb" in lower -> VoiceGameAction.ACTIVATE_BOMB
            "wild" in lower || "rainbow" in lower -> VoiceGameAction.ACTIVATE_RAINBOW
            "swap" in lower || "switch" in lower -> VoiceGameAction.SWAP_BUBBLE
            "endless" in lower -> VoiceGameAction.PLAY_ENDLESS
            else -> null
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AudioTranscriptionViewModel(context) as T
        }
    }
}
