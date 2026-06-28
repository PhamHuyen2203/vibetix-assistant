package com.example.vibetixassistantlab;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.vibetixassistantlab.assistant.core.AssistantActionHost;
import com.example.vibetixassistantlab.assistant.ui
        .AssistantBottomSheetDialogFragment;
import com.example.vibetixassistantlab.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity
        implements AssistantActionHost {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        binding.fabAssistant.setOnClickListener(view ->
                openAssistant()
        );
    }

    private void openAssistant() {
        AssistantBottomSheetDialogFragment bottomSheet =
                new AssistantBottomSheetDialogFragment();

        bottomSheet.show(
                getSupportFragmentManager(),
                "VibeTixAssistant"
        );
    }

    @Override
    public void searchEvent(@NonNull String query) {
        showMessage("Tìm sự kiện: " + query);
    }

    @Override
    public void openEvent(@NonNull String eventName) {
        showMessage("Mở sự kiện: " + eventName);
    }

    @Override
    public void readCurrentScreen() {
        showMessage("Đọc nội dung màn hình hiện tại");
    }

    @Override
    public void selectOption(@NonNull String option) {
        showMessage("Chọn: " + option);
    }

    @Override
    public void bookOrConfirm() {
        showMessage("Mở bước xác nhận đặt vé");
    }

    @Override
    public void showAssistantMessage(
            @NonNull String message
    ) {
        showMessage(message);
    }

    private void showMessage(@NonNull String message) {
        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    @Override
    protected void onDestroy() {
        binding = null;
        super.onDestroy();
    }
}