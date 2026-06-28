package com.example.vibetixassistantlab.assistant.ml;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;

import androidx.annotation.NonNull;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.Closeable;
import java.io.IOException;

public final class TextRecognitionManager
        implements Closeable {

    public interface Callback {

        void onSuccess(@NonNull String text);

        void onError(@NonNull Exception exception);
    }

    private final TextRecognizer recognizer;

    public TextRecognitionManager() {
        recognizer = TextRecognition.getClient(
                TextRecognizerOptions.DEFAULT_OPTIONS
        );
    }

    public void recognizeFromUri(
            @NonNull Context context,
            @NonNull Uri uri,
            @NonNull Callback callback
    ) {
        try {
            InputImage image =
                    InputImage.fromFilePath(context, uri);

            process(image, callback);

        } catch (IOException exception) {
            callback.onError(exception);
        }
    }

    public void recognizeFromBitmap(
            @NonNull Bitmap bitmap,
            @NonNull Callback callback
    ) {
        InputImage image =
                InputImage.fromBitmap(bitmap, 0);

        process(image, callback);
    }

    private void process(
            @NonNull InputImage image,
            @NonNull Callback callback
    ) {
        recognizer.process(image)
                .addOnSuccessListener(result -> {
                    String text = result.getText().trim();

                    if (text.isEmpty()) {
                        callback.onError(
                                new IllegalStateException(
                                        "Không tìm thấy văn bản trong ảnh."
                                )
                        );
                        return;
                    }

                    callback.onSuccess(text);
                })
                .addOnFailureListener(callback::onError);
    }

    @Override
    public void close() {
        recognizer.close();
    }
}