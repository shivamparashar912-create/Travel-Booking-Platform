package com.Travel.util;

/**
 * Utility for safely formatting RFC 4180 CSV cells with spreadsheet formula neutralization.
 */
public final class CsvUtil {

    private CsvUtil() {
        // Utility class; prevent instantiation
    }

    /**
     * Escapes a single cell value for safe CSV export.
     * Neutralizes leading spreadsheet formula triggers ({@code =}, {@code +}, {@code -}, {@code @})
     * and wraps fields containing commas, quotes, or newlines in double quotes.
     *
     * @param value raw cell value (may be {@code null})
     * @return RFC 4180 escaped CSV field
     */
    public static String escapeCell(String value) {
        if (value == null) {
            return "";
        }
        String sanitized = value;
        if (!sanitized.isEmpty()) {
            char first = sanitized.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                sanitized = "'" + sanitized;
            }
        }
        boolean needsQuotes = sanitized.indexOf(',') >= 0
                || sanitized.indexOf('"') >= 0
                || sanitized.indexOf('\n') >= 0
                || sanitized.indexOf('\r') >= 0
                || sanitized.startsWith("'");
        if (!needsQuotes) {
            return sanitized;
        }
        return "\"" + sanitized.replace("\"", "\"\"") + "\"";
    }
}
