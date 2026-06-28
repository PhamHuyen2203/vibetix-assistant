package com.example.vibetixassistantlab.assistant.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.vibetixassistantlab.assistant.core.AssistantActionHost;
import com.example.vibetixassistantlab.databinding.BottomSheetAssistantBinding;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class AssistantBottomSheetDialogFragment
        extends BottomSheetDialogFragment {

    private BottomSheetAssistantBinding binding;
    private AssistantActionHost actionHost;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);

        if (context instanceof AssistantActionHost) {
            actionHost = (AssistantActionHost) context;
        } else {
            throw new IllegalStateException(
                    "Activity phải implement AssistantActionHost"
            );
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = BottomSheetAssistantBinding.inflate(
                inflater,
                container,
                false
        );

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        setupButtons();
    }

    private void setupButtons() {
        binding.btnSendCommand.setOnClickListener(view -> {
            String command = binding.edtCommand
                    .getText()
                    .toString()
                    .trim();

            if (command.isEmpty()) {
                binding.tvAssistantStatus.setText(
                        "Bạn chưa nhập yêu cầu."
                );
                return;
            }

            /*
             * Tạm kiểm tra Bottom Sheet trước.
             * Sau đó mới nối AssistantManager.
             */
            binding.tvCommandResult.setText(
                    "Đã nhận lệnh:\n" + command
            );

            actionHost.showAssistantMessage(
                    "Assistant đã nhận yêu cầu."
            );
        });

        binding.btnStartVoice.setOnClickListener(view ->
                binding.tvAssistantStatus.setText(
                        "Chức năng microphone sẽ được kết nối ở bước sau."
                )
        );

        binding.btnStopVoice.setOnClickListener(view ->
                binding.tvAssistantStatus.setText(
                        "Đã yêu cầu dừng."
                )
        );

        binding.btnOpenGallery.setOnClickListener(view ->
                binding.tvAssistantStatus.setText(
                        "Gallery sẽ được kết nối ở bước sau."
                )
        );

        binding.btnOpenCamera.setOnClickListener(view ->
                binding.tvAssistantStatus.setText(
                        "Camera sẽ được kết nối ở bước sau."
                )
        );
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    @Override
    public void onDetach() {
        actionHost = null;
        super.onDetach();
    }
}