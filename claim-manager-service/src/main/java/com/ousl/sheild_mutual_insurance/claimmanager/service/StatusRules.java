package com.ousl.sheild_mutual_insurance.claimmanager.service;

import java.util.Locale;

/**
 * Interpret status text independently of capitalization and common separators.
 */
public final class StatusRules {
    private StatusRules() {
    }

    public static String normalize(String value) {
        if (value == null)
            return "";
        String text = value.strip().toLowerCase(Locale.ROOT)
                .replaceAll("[\\s\\p{Z}\\p{Pd}_]+", "_")
                .replaceAll("^_+|_+$", "");
        return switch (text) {
            case "completed" -> "complete";
            case "invalid", "notvalid" -> "not_valid";
            case "underreview" -> "under_review";
            case "technicalissue" -> "technical_issue";
            case "retryablefailure" -> "retryable_failure";
            case "permanentfailure" -> "permanent_failure";
            default -> text;
        };
    }

    public static boolean same(String first, String second) {
        return normalize(first).equals(normalize(second));
    }

    public static String fromAssessment(String status, boolean review) {
        return "complete".equals(normalize(status))
                ? (review ? "under_review" : "processed")
                : "technical_issue";
    }

    public static boolean acceptsAi(String status) {
        return switch (normalize(status)) {
            case "active", "technical_issue", "under_review", "processed" -> true;
            default -> false;
        };
    }

    public static boolean manualAllowed(String from, String to) {
        String current = normalize(from);
        String next = normalize(to);
        return ("under_review".equals(current) && "processed".equals(next))
                || ("technical_issue".equals(current)
                        && ("active".equals(next) || "under_review".equals(next)));
    }
}
