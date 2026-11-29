package com.Travel.util;

/**
 * Escaping utility for rendering untrusted values safely in HTML and JavaScript contexts.
 */
public final class HtmlEscapeUtil {

    private HtmlEscapeUtil() {
        // Utility class; prevent instantiation
    }

    /**
     * Escapes HTML special characters to prevent reflected and stored XSS in JSP output.
     *
     * @param input raw string (may be {@code null})
     * @return HTML-escaped string, or {@code ""} if {@code input} is {@code null}
     */
    public static String escapeHtml(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length() + 16);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                case '/' -> sb.append("&#x2F;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Escapes a string for safe embedding inside a double-quoted JavaScript string literal.
     *
     * @param input raw string (may be {@code null})
     * @return JavaScript-escaped string, or {@code ""} if {@code input} is {@code null}
     */
    public static String escapeJs(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length() + 16);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '"' -> sb.append("\\\"");
                case '\'' -> sb.append("\\'");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '<' -> sb.append("\\u003C");
                case '>' -> sb.append("\\u003E");
                case '&' -> sb.append("\\u0026");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
