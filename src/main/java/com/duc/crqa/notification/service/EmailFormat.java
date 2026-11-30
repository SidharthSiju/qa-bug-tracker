package com.duc.crqa.notification.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a plain-text notification email into its HTML version: the text is escaped, line breaks become
 * {@code <br>}, the footer's "CR Issue Tracker" becomes a link to the application, and any other web address is made
 * clickable. Shared by the SMTP sender (which sends both versions) and the SOAP adapter (which sends HTML).
 */
public final class EmailFormat {

    /** The application's name as it appears in the footer, linked in the HTML version. */
    public static final String APP_NAME = "CR Issue Tracker";
    private static final String FOOTER_TEXT = " - sign in to see the details";

    /** The footer with the application address ({@link #footer}), or any other web address. */
    private static final Pattern LINKS = Pattern.compile(
            Pattern.quote(APP_NAME + FOOTER_TEXT) + ": (https?://[^\\s<]+)|(https?://[^\\s<]+)");

    private EmailFormat() {
    }

    /** The plain-text footer: "CR Issue Tracker - sign in to see the details: https://...". */
    public static String footer(String appUrl) {
        return appUrl == null || appUrl.isBlank()
                ? APP_NAME + FOOTER_TEXT + "."
                : APP_NAME + FOOTER_TEXT + ": " + appUrl.trim();
    }

    /** The HTML version of a plain-text email body. */
    public static String toHtml(String text) {
        String escaped = escape(text == null ? "" : text).replace("\r\n", "\n");
        Matcher matcher = LINKS.matcher(escaped);
        StringBuilder html = new StringBuilder();
        while (matcher.find()) {
            String replacement;
            if (matcher.group(1) != null) {
                replacement = "<a href=\"" + matcher.group(1) + "\">" + APP_NAME + "</a>" + FOOTER_TEXT + ".";
            } else {
                replacement = "<a href=\"" + matcher.group(2) + "\">" + matcher.group(2) + "</a>";
            }
            matcher.appendReplacement(html, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(html);
        return html.toString().replace("\n", "<br>\n");
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
