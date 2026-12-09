/*
 * SHATU: SHA-256 Tutor
 *
 *  (C) Johanna & Richard Blumenthal, All rights reserved
 *
 *  Unauthorized use, duplication or distribution without the authors'
 *  permission is strictly prohibited.
 *
 *  Unless required by applicable law or agreed to in writing, this
 *  software is distributed on an "AS IS" basis without warranties
 *  or conditions of any kind, either expressed or implied.
 */
package edu.regis.shatu.util;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.format.DateTimeFormatter;
import java.util.logging.Formatter;
import java.util.logging.LogRecord;
import java.util.regex.Pattern;

/**
 * Formats a log record as a timestamped line for the error log file, and
 * masks passwords, security tokens and security answers in it.
 *
 * Nothing is supposed to log those values. This is a safety net for the ones
 * that get in anyway, e.g., in an exception message, a stack trace or a JSon
 * encoded request or Account that someone logs later.
 */
public class RedactingFormatter extends Formatter {

    /** What replaces a masked value. */
    public static final String MASK = "[REDACTED]";

    /**
     * The names of the values to mask, e.g., the Account's password and
     * securityAnswer fields and the request's securityToken field. A name
     * can have a prefix, e.g., "securityAnswer" or "Security Token".
     */
    private static final String NAMES
            = "password|passwd|pwd|answer|(?:security[ _-]?)?token";

    /** A JSon member, e.g., "password": "abc" */
    private static final Pattern JSON_MEMBER = Pattern.compile(
            "(\"[A-Za-z_ ]*(?:" + NAMES + ")\"\\s*:\\s*)\"(?:[^\"\\\\]|\\\\.)*\"",
            Pattern.CASE_INSENSITIVE);

    /** A name and value, e.g., password=abc, answer: abc or Security Token: abc */
    private static final Pattern NAME_VALUE = Pattern.compile(
            "(\\b[A-Za-z_]*(?:" + NAMES + ")\\s*[=:]\\s*)(?!\\[REDACTED\\])[^\\s,;&}\\]\"')]+",
            Pattern.CASE_INSENSITIVE);

    /**
     * Replace the passwords, security tokens and security answers in the given
     * text with MASK.
     *
     * @param text any text, e.g., a formatted log record
     * @return the text without those values
     */
    public static String redact(String text) {
        if (text == null) {
            return null;
        }

        String result = JSON_MEMBER.matcher(text).replaceAll("$1\"" + MASK + "\"");

        return NAME_VALUE.matcher(result).replaceAll("$1" + MASK);
    }

    /**
     * Format the given record as its time, level, logger, message and stack
     * trace (if any), with the sensitive values masked.
     *
     * @param record the record to format
     * @return the formatted record, which ends with a line separator
     */
    @Override
    public String format(LogRecord record) {
        StringBuilder text = new StringBuilder();

        text.append(DateTimeFormatter.ISO_INSTANT.format(record.getInstant()))
                .append(' ')
                .append(String.format("%-7s", record.getLevel().getName()))
                .append(" [").append(record.getLoggerName()).append("] ")
                .append(formatMessage(record))
                .append(System.lineSeparator());

        if (record.getThrown() != null) {
            StringWriter trace = new StringWriter();

            record.getThrown().printStackTrace(new PrintWriter(trace));
            text.append(trace);
        }

        return redact(text.toString());
    }
}
