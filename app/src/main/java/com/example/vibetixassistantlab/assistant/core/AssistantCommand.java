package com.example.vibetixassistantlab.assistant.core;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class AssistantCommand {

    private final AssistantCommandType type;
    private final String rawText;
    private final Map<String, String> parameters;

    public AssistantCommand(
            @NonNull AssistantCommandType type,
            @NonNull String rawText,
            @NonNull Map<String, String> parameters
    ) {
        this.type = type;
        this.rawText = rawText;
        this.parameters = new HashMap<>(parameters);
    }

    @NonNull
    public static AssistantCommand unknown(
            @NonNull String rawText
    ) {
        return new AssistantCommand(
                AssistantCommandType.UNKNOWN,
                rawText,
                Collections.emptyMap()
        );
    }

    @NonNull
    public AssistantCommandType getType() {
        return type;
    }

    @NonNull
    public String getRawText() {
        return rawText;
    }

    @NonNull
    public Map<String, String> getParameters() {
        return Collections.unmodifiableMap(parameters);
    }

    @Nullable
    public String getParameter(@NonNull String key) {
        return parameters.get(key);
    }
}