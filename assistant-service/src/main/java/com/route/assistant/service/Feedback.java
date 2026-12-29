package com.route.assistant.service;

import java.util.List;

/**
 * The shape of the feedback that the model must return. It has no score, because only the instructor grades.
 */
record Feedback(List<String> strengths, List<String> problems, String suggestion) {

    String toText() {
        return "Strengths:\n" + bullets(strengths)
                + "\n\nProblems:\n" + bullets(problems)
                + "\n\nSuggestion:\n" + suggestion;
    }

    private static String bullets(List<String> items) {
        return items == null || items.isEmpty() ? "- None" : "- " + String.join("\n- ", items);
    }
}
