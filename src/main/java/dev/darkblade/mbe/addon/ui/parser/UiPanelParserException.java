package dev.darkblade.mbe.addon.ui.parser;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;

import java.util.List;

public final class UiPanelParserException extends RuntimeException {
    private final List<UiPanelModel.ValidationIssue> issues;

    public UiPanelParserException(String panelId, List<UiPanelModel.ValidationIssue> issues) {
        super(buildMessage(panelId, issues));
        this.issues = List.copyOf(issues);
    }

    public List<UiPanelModel.ValidationIssue> issues() {
        return issues;
    }

    private static String buildMessage(String panelId, List<UiPanelModel.ValidationIssue> issues) {
        StringBuilder builder = new StringBuilder("Panel inválido: ").append(panelId == null ? "<unknown>" : panelId);
        for (UiPanelModel.ValidationIssue issue : issues) {
            builder.append(System.lineSeparator())
                .append("- ")
                .append(issue.path())
                .append(": ")
                .append(issue.message());
        }
        return builder.toString();
    }
}
