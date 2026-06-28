package com.example.vibetixassistantlab.assistant.core;

import androidx.annotation.NonNull;

public interface AssistantActionHost {

    void searchEvent(@NonNull String query);

    void openEvent(@NonNull String eventName);

    void readCurrentScreen();

    void selectOption(@NonNull String option);

    void bookOrConfirm();

    void showAssistantMessage(@NonNull String message);
}