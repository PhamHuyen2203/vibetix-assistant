package com.example.vibetixassistantlab.assistant.ml;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.google.mlkit.genai.common.DownloadCallback;
import com.google.mlkit.genai.common.FeatureStatus;
import com.google.mlkit.genai.common.GenAiException;
import com.google.mlkit.genai.imagedescription.ImageDescription;
import com.google.mlkit.genai.imagedescription.ImageDescriptionRequest;
import com.google.mlkit.genai.imagedescription.ImageDescriptionResult;
import com.google.mlkit.genai.imagedescription.ImageDescriber;
import com.google.mlkit.genai.imagedescription.ImageDescriberOptions;

import java.io.Closeable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ImageDescriptionManager
        implements Closeable {

    public interface Callback {

        void onStatus(@NonNull String message);

        void onSuccess(@NonNull String description);

        void onError(@NonNull Exception exception);
    }

    private final ImageDescriber imageDescriber;
    private final ExecutorService executorService;
    private final Handler mainHandler;

    public ImageDescriptionManager(
            @NonNull Context context
    ) {
        ImageDescriberOptions options =
                ImageDescriberOptions
                        .builder(
                                context.getApplicationContext()
                        )
                        .build();

        imageDescriber =
                ImageDescription.getClient(options);

        executorService =
                Executors.newSingleThreadExecutor();

        mainHandler =
                new Handler(Looper.getMainLooper());
    }

    public void describe(
            @NonNull Bitmap bitmap,
            @NonNull Callback callback
    ) {
        postStatus(
                callback,
                "Đang kiểm tra Image Description..."
        );

        executorService.execute(() ->
                checkStatusAndRun(bitmap, callback)
        );
    }

    private void checkStatusAndRun(
            @NonNull Bitmap bitmap,
            @NonNull Callback callback
    ) {
        try {
            int featureStatus =
                    imageDescriber
                            .checkFeatureStatus()
                            .get();

            if (featureStatus == FeatureStatus.UNAVAILABLE) {
                postError(
                        callback,
                        new IllegalStateException(
                                "Thiết bị không hỗ trợ "
                                        + "ML Kit Image Description."
                        )
                );
                return;
            }

            if (featureStatus == FeatureStatus.DOWNLOADABLE) {
                downloadFeature(bitmap, callback);
                return;
            }

            if (featureStatus == FeatureStatus.DOWNLOADING
                    || featureStatus
                    == FeatureStatus.AVAILABLE) {

                runInference(bitmap, callback);
                return;
            }

            postError(
                    callback,
                    new IllegalStateException(
                            "Trạng thái model không xác định."
                    )
            );

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            postError(callback, exception);

        } catch (Exception exception) {
            postError(callback, exception);
        }
    }

    private void downloadFeature(
            @NonNull Bitmap bitmap,
            @NonNull Callback callback
    ) {
        postStatus(
                callback,
                "Model chưa có. Đang bắt đầu tải..."
        );

        imageDescriber.downloadFeature(
                new DownloadCallback() {

                    @Override
                    public void onDownloadStarted(
                            long bytesToDownload
                    ) {
                        postStatus(
                                callback,
                                "Bắt đầu tải model: "
                                        + bytesToDownload
                                        + " byte"
                        );
                    }

                    @Override
                    public void onDownloadProgress(
                            long totalBytesDownloaded
                    ) {
                        postStatus(
                                callback,
                                "Đã tải: "
                                        + totalBytesDownloaded
                                        + " byte"
                        );
                    }

                    @Override
                    public void onDownloadCompleted() {
                        postStatus(
                                callback,
                                "Tải model hoàn tất."
                        );

                        executorService.execute(() ->
                                runInference(bitmap, callback)
                        );
                    }

                    @Override
                    public void onDownloadFailed(
                            @NonNull GenAiException exception
                    ) {
                        postError(callback, exception);
                    }
                }
        );
    }

    private void runInference(
            @NonNull Bitmap bitmap,
            @NonNull Callback callback
    ) {
        try {
            postStatus(
                    callback,
                    "Đang tạo mô tả hình ảnh..."
            );

            ImageDescriptionRequest request =
                    ImageDescriptionRequest
                            .builder(bitmap)
                            .build();

            ImageDescriptionResult result =
                    imageDescriber
                            .runInference(request)
                            .get();

            String description =
                    result.getDescription().trim();

            if (description.isEmpty()) {
                postError(
                        callback,
                        new IllegalStateException(
                                "Không tạo được mô tả hình ảnh."
                        )
                );
                return;
            }

            mainHandler.post(() ->
                    callback.onSuccess(description)
            );

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            postError(callback, exception);

        } catch (Exception exception) {
            postError(callback, exception);
        }
    }

    private void postStatus(
            @NonNull Callback callback,
            @NonNull String message
    ) {
        mainHandler.post(() ->
                callback.onStatus(message)
        );
    }

    private void postError(
            @NonNull Callback callback,
            @NonNull Exception exception
    ) {
        mainHandler.post(() ->
                callback.onError(exception)
        );
    }

    @Override
    public void close() {
        imageDescriber.close();
        executorService.shutdownNow();
    }
}