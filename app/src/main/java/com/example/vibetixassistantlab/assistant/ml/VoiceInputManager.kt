package com.example.vibetixassistantlab.assistant.ml

import android.annotation.SuppressLint
import android.os.Build
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.audio.AudioSource
import com.google.mlkit.genai.speechrecognition.SpeechRecognition
import com.google.mlkit.genai.speechrecognition.SpeechRecognizer
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerOptions
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerResponse
import com.google.mlkit.genai.speechrecognition.speechRecognizerOptions
import com.google.mlkit.genai.speechrecognition.speechRecognizerRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.io.Closeable
import java.util.Locale

class VoiceInputManager(
    private val listener: Listener
) : Closeable {

    interface Listener {

        fun onVoiceStatus(message: String)

        fun onVoicePartial(text: String)

        fun onVoiceFinal(text: String)

        fun onVoiceCompleted(fullText: String)

        fun onVoiceError(message: String)
    }

    /*
     * Main dispatcher giúp các callback cập nhật giao diện
     * được chạy trên UI thread.
     */
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate
    )

    private var speechRecognizer: SpeechRecognizer? = null

    private var preparationJob: Job? = null
    private var recognitionJob: Job? = null
    private var stopJob: Job? = null

    private val finalTextBuilder = StringBuilder()

    private var isRunning = false

    /**
     * Bắt đầu chuẩn bị model và nhận dạng giọng nói.
     */
    fun start() {
        /*
         * AudioSource.fromMic() chỉ sử dụng được
         * từ Android 12/API 31 trở lên.
         */
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            listener.onVoiceError(
                "Speech Recognition Basic yêu cầu " +
                        "Android 12/API 31 trở lên."
            )
            return
        }

        if (isRunning) {
            listener.onVoiceStatus(
                "Một phiên nhận dạng giọng nói đang chạy."
            )
            return
        }

        releaseCurrentRecognizer()
        finalTextBuilder.clear()

        try {
            /*
             * Dùng Kotlin DSL đúng theo API alpha1.
             * Không dùng setLocale() hoặc setPreferredMode().
             */
            val options = speechRecognizerOptions {
                locale = Locale.forLanguageTag("vi-VN")

                preferredMode =
                    SpeechRecognizerOptions.Mode.MODE_BASIC
            }

            val newRecognizer =
                SpeechRecognition.getClient(options)

            speechRecognizer = newRecognizer

            /*
             * checkStatus() là suspend function,
             * vì vậy phải gọi trong coroutine.
             */
            preparationJob = scope.launch {
                prepareRecognizer(newRecognizer)
            }

        } catch (exception: Exception) {
            listener.onVoiceError(
                exception.message
                    ?: "Không khởi tạo được Speech Recognition."
            )
        }
    }

    /**
     * Kiểm tra model có sẵn hay cần tải.
     */
    private suspend fun prepareRecognizer(
        recognizer: SpeechRecognizer
    ) {
        try {
            listener.onVoiceStatus(
                "Đang kiểm tra model giọng nói..."
            )

            val status = recognizer.checkStatus()

            when (status) {
                FeatureStatus.AVAILABLE -> {
                    listener.onVoiceStatus(
                        "Model giọng nói đã sẵn sàng."
                    )

                    launchRecognition(recognizer)
                }

                FeatureStatus.DOWNLOADABLE -> {
                    listener.onVoiceStatus(
                        "Model chưa có. Đang tải model..."
                    )

                    downloadModel(recognizer)
                }

                FeatureStatus.DOWNLOADING -> {
                    listener.onVoiceStatus(
                        "Model đang được tải. " +
                                "Vui lòng thử lại sau."
                    )
                }

                FeatureStatus.UNAVAILABLE -> {
                    listener.onVoiceError(
                        "Thiết bị không hỗ trợ " +
                                "Speech Recognition với cấu hình này."
                    )
                }

                else -> {
                    listener.onVoiceError(
                        "Không xác định được trạng thái model."
                    )
                }
            }

        } catch (exception: Exception) {
            listener.onVoiceError(
                exception.message
                    ?: "Không kiểm tra được model giọng nói."
            )
        }
    }

    /**
     * Theo dõi quá trình tải model bằng Kotlin Flow.
     */
    private suspend fun downloadModel(
        recognizer: SpeechRecognizer
    ) {
        try {
            recognizer.download().collect { downloadStatus ->

                when (downloadStatus) {
                    is DownloadStatus.DownloadStarted -> {
                        listener.onVoiceStatus(
                            "Bắt đầu tải model giọng nói..."
                        )
                    }

                    is DownloadStatus.DownloadProgress -> {
                        listener.onVoiceStatus(
                            "Đang tải model: " +
                                    downloadStatus
                                        .totalBytesDownloaded +
                                    " byte"
                        )
                    }

                    is DownloadStatus.DownloadCompleted -> {
                        listener.onVoiceStatus(
                            "Tải model giọng nói hoàn tất."
                        )

                        launchRecognition(recognizer)
                    }

                    is DownloadStatus.DownloadFailed -> {
                        listener.onVoiceError(
                            downloadStatus.e.message
                                ?: "Không tải được model giọng nói."
                        )
                    }
                }
            }

        } catch (exception: Exception) {
            listener.onVoiceError(
                exception.message
                    ?: "Lỗi trong quá trình tải model."
            )
        }
    }

    /**
     * Tạo coroutine riêng để nhận dạng.
     */
    private fun launchRecognition(
        recognizer: SpeechRecognizer
    ) {
        if (isRunning) {
            return
        }

        recognitionJob?.cancel()
        finalTextBuilder.clear()

        isRunning = true

        recognitionJob = scope.launch {
            runRecognition(recognizer)
        }
    }

    /**
     * Đã kiểm tra API >= 31 ở start(), vì vậy việc dùng
     * AudioSource.fromMic() tại đây là an toàn.
     */
    @SuppressLint("NewApi", "MissingPermission")
    private suspend fun runRecognition(
        recognizer: SpeechRecognizer
    ) {
        try {
            /*
             * Dùng DSL đúng theo API alpha1.
             * Không dùng setAudioSource().
             */
            val request = speechRecognizerRequest {
                audioSource = AudioSource.fromMic()
            }

            listener.onVoiceStatus(
                "Đang nghe... Hãy bắt đầu nói."
            )

            recognizer
                .startRecognition(request)
                .collect { response ->

                    when (response) {
                        is SpeechRecognizerResponse
                        .PartialTextResponse -> {

                            listener.onVoicePartial(
                                response.text
                            )
                        }

                        is SpeechRecognizerResponse
                        .FinalTextResponse -> {

                            val finalText =
                                response.text.trim()

                            if (finalText.isNotEmpty()) {
                                if (
                                    finalTextBuilder.isNotEmpty()
                                ) {
                                    finalTextBuilder.append(' ')
                                }

                                finalTextBuilder.append(finalText)
                            }

                            listener.onVoiceFinal(finalText)
                        }

                        is SpeechRecognizerResponse
                        .ErrorResponse -> {

                            isRunning = false

                            listener.onVoiceError(
                                response.e.message
                                    ?: "Lỗi nhận dạng giọng nói."
                            )
                        }

                        is SpeechRecognizerResponse
                        .CompletedResponse -> {

                            isRunning = false

                            listener.onVoiceCompleted(
                                finalTextBuilder
                                    .toString()
                                    .trim()
                            )
                        }
                    }
                }

        } catch (exception: Exception) {
            isRunning = false

            listener.onVoiceError(
                exception.message
                    ?: "Không thể nhận dạng giọng nói."
            )
        }
    }

    /**
     * Dừng phiên hiện tại.
     *
     * stopRecognition() là suspend function trong Kotlin,
     * vì vậy phải gọi trong coroutine.
     */
    fun stop() {
        val recognizer = speechRecognizer

        if (recognizer == null) {
            listener.onVoiceStatus(
                "Speech Recognizer chưa được khởi tạo."
            )
            return
        }

        if (!isRunning) {
            listener.onVoiceStatus(
                "Không có phiên nhận dạng đang chạy."
            )
            return
        }

        stopJob?.cancel()

        stopJob = scope.launch {
            try {
                listener.onVoiceStatus(
                    "Đang kết thúc nhận dạng..."
                )

                recognizer.stopRecognition()

            } catch (exception: Exception) {
                isRunning = false

                listener.onVoiceError(
                    exception.message
                        ?: "Không dừng được nhận dạng."
                )
            }
        }
    }

    /**
     * Hủy job và đóng recognizer hiện tại.
     */
    private fun releaseCurrentRecognizer() {
        preparationJob?.cancel()
        preparationJob = null

        recognitionJob?.cancel()
        recognitionJob = null

        stopJob?.cancel()
        stopJob = null

        try {
            speechRecognizer?.close()
        } catch (_: Exception) {
            // Không làm ứng dụng crash khi giải phóng.
        }

        speechRecognizer = null
        isRunning = false
    }

    override fun close() {
        releaseCurrentRecognizer()
        scope.cancel()
    }
}