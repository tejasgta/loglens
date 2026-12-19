package io.github.tejasgta.loglens.common.model;

/** Severity of a log event. Parsing is lenient — unknown values fall back to INFO. */
public enum LogLevel {
    TRACE, DEBUG, INFO, WARN, ERROR, FATAL;

    public static LogLevel from(String value) {
        if (value == null || value.isBlank()) {
            return INFO;
        }
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return switch (value.trim().toUpperCase()) {
                case "WARNING" -> WARN;
                case "CRITICAL", "SEVERE" -> FATAL;
                case "FINE", "FINER", "FINEST" -> DEBUG;
                default -> INFO;
            };
        }
    }
}
