package com.example.vibetixassistantlab.assistant.core;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.Normalizer;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class AssistantManager {

    public interface Host {

        void onSearchEvent(@NonNull String query);

        void onOpenEvent(@NonNull String eventName);

        void onReadDetails(@NonNull String content);

        void onSelectOption(@NonNull String option);

        void onBookOrConfirm();

        void onUnknownCommand(@NonNull String message);
    }

    private final Host host;
    private ScreenContext screenContext;

    public AssistantManager(@NonNull Host host) {
        this.host = host;
        this.screenContext = ScreenContext.lab();
    }

    @NonNull
    public AssistantCommand handleText(@Nullable String input) {
        AssistantCommand command = parse(input);
        route(command);

        return command;
    }

    @NonNull
    public AssistantCommand handlePosterText(
            @Nullable String ocrText
    ) {
        if (ocrText == null || ocrText.trim().isEmpty()) {
            return handleText("");
        }

        String firstLine = firstUsefulLine(ocrText);

        if (firstLine.isEmpty()) {
            return handleText("");
        }

        return handleText("Tìm sự kiện " + firstLine);
    }

    public void updateScreenContext(
            @NonNull ScreenContext context
    ) {
        this.screenContext = context;
    }

    @NonNull
    private AssistantCommand parse(@Nullable String input) {
        if (input == null || input.trim().isEmpty()) {
            return AssistantCommand.unknown("");
        }

        String rawText = input.trim();
        String normalized = normalize(rawText);

        if (normalized.startsWith("tim ")
                || normalized.startsWith("tim kiem ")
                || normalized.startsWith("search ")) {

            Map<String, String> parameters = new HashMap<>();

            parameters.put(
                    "query",
                    rawText.replaceFirst(
                            "(?iu)^\\s*"
                                    + "(tìm|tim|search)"
                                    + "(\\s+kiếm|\\s+kiem)?"
                                    + "(\\s+sự\\s+kiện"
                                    + "|\\s+su\\s+kien"
                                    + "|\\s+event)?"
                                    + "\\s*",
                            ""
                    ).trim()
            );

            return new AssistantCommand(
                    AssistantCommandType.SEARCH_EVENT,
                    rawText,
                    parameters
            );
        }

        if (normalized.startsWith("mo su kien")
                || normalized.startsWith("mo event")
                || normalized.startsWith("open event")) {

            Map<String, String> parameters = new HashMap<>();

            parameters.put(
                    "event_name",
                    rawText.replaceFirst(
                            "(?iu)^\\s*"
                                    + "(mở|mo|open)"
                                    + "\\s+"
                                    + "(sự\\s+kiện"
                                    + "|su\\s+kien"
                                    + "|event)"
                                    + "\\s*",
                            ""
                    ).trim()
            );

            return new AssistantCommand(
                    AssistantCommandType.OPEN_EVENT,
                    rawText,
                    parameters
            );
        }

        if (normalized.contains("doc chi tiet")
                || normalized.contains("xem chi tiet")
                || normalized.contains("read details")) {

            return new AssistantCommand(
                    AssistantCommandType.READ_DETAILS,
                    rawText,
                    Collections.emptyMap()
            );
        }

        if (normalized.startsWith("chon ")
                || normalized.startsWith("select ")) {

            Map<String, String> parameters = new HashMap<>();

            parameters.put(
                    "option",
                    rawText.replaceFirst(
                            "(?iu)^\\s*"
                                    + "(chọn|chon|select)"
                                    + "\\s*",
                            ""
                    ).trim()
            );

            return new AssistantCommand(
                    AssistantCommandType.SELECT_OPTION,
                    rawText,
                    parameters
            );
        }

        if (normalized.contains("dat ve")
                || normalized.contains("mua ve")
                || normalized.contains("xac nhan")
                || normalized.contains("book ticket")
                || normalized.contains("confirm booking")) {

            return new AssistantCommand(
                    AssistantCommandType.BOOK_CONFIRM,
                    rawText,
                    Collections.emptyMap()
            );
        }

        return AssistantCommand.unknown(rawText);
    }

    private void route(@NonNull AssistantCommand command) {
        switch (command.getType()) {
            case SEARCH_EVENT:
                String query = command.getParameter("query");

                if (query == null || query.trim().isEmpty()) {
                    host.onUnknownCommand(
                            "Bạn muốn tìm sự kiện nào?"
                    );
                } else {
                    host.onSearchEvent(query);
                }
                break;

            case OPEN_EVENT:
                String eventName =
                        command.getParameter("event_name");

                if (eventName == null
                        || eventName.trim().isEmpty()) {

                    host.onUnknownCommand(
                            "Bạn muốn mở sự kiện nào?"
                    );
                } else {
                    host.onOpenEvent(eventName);
                }
                break;

            case READ_DETAILS:
                String readableText =
                        screenContext.getReadableText();

                if (readableText == null
                        || readableText.trim().isEmpty()) {

                    host.onUnknownCommand(
                            "Màn hình hiện tại chưa có nội dung để đọc."
                    );
                } else {
                    host.onReadDetails(readableText);
                }
                break;

            case SELECT_OPTION:
                String option =
                        command.getParameter("option");

                if (option == null
                        || option.trim().isEmpty()) {

                    host.onUnknownCommand(
                            "Bạn muốn chọn tùy chọn nào?"
                    );
                } else {
                    host.onSelectOption(option);
                }
                break;

            case BOOK_CONFIRM:
                host.onBookOrConfirm();
                break;

            case UNKNOWN:
            default:
                host.onUnknownCommand(
                        "Chưa hiểu yêu cầu: "
                                + command.getRawText()
                );
                break;
        }
    }

    @NonNull
    public String formatForDebug(
            @NonNull AssistantCommand command
    ) {
        StringBuilder builder = new StringBuilder();

        builder.append("Loại lệnh: ")
                .append(command.getType())
                .append("\n\n");

        builder.append("Văn bản: ")
                .append(command.getRawText())
                .append("\n\n");

        builder.append("Màn hình: ")
                .append(screenContext.getScreen())
                .append("\n\n");

        if (command.getParameters().isEmpty()) {
            builder.append("Tham số: Không có");
        } else {
            builder.append("Tham số:");

            for (Map.Entry<String, String> entry
                    : command.getParameters().entrySet()) {

                builder.append("\n- ")
                        .append(entry.getKey())
                        .append(": ")
                        .append(entry.getValue());
            }
        }

        return builder.toString();
    }

    @NonNull
    private String normalize(@NonNull String text) {
        String normalized = Normalizer.normalize(
                text,
                Normalizer.Form.NFD
        );

        return normalized
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }

    @NonNull
    private String firstUsefulLine(
            @NonNull String text
    ) {
        String[] lines = text.split("\\R");

        for (String line : lines) {
            String value = line.trim();

            if (value.length() >= 3) {
                return value;
            }
        }

        return "";
    }
}