package com.example.vibetixassistantlab.assistant.core;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class ScreenContext {

    public enum Screen {
        LAB,
        HOME,
        SEARCH,
        EVENT_DETAIL,
        TICKET_SELECTION,
        CHECKOUT,
        UNKNOWN
    }

    private final Screen screen;
    private final String currentEventId;
    private final String readableText;

    public ScreenContext(
            @NonNull Screen screen,
            @Nullable String currentEventId,
            @Nullable String readableText
    ) {
        this.screen = screen;
        this.currentEventId = currentEventId;
        this.readableText = readableText;
    }

    @NonNull
    public static ScreenContext lab() {
        return new ScreenContext(
                Screen.LAB,
                null,
                "Màn hình kiểm thử VibeTix Assistant"
        );
    }

    @NonNull
    public Screen getScreen() {
        return screen;
    }

    @Nullable
    public String getCurrentEventId() {
        return currentEventId;
    }

    @Nullable
    public String getReadableText() {
        return readableText;
    }
}