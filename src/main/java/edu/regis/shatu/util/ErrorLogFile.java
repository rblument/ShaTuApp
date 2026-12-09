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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The error log file, which keeps the warnings and errors logged by the
 * application (the SRS requires an error log). Routine messages only go to
 * the console.
 *
 * The file is limited in size: when shatu-error-0.log reaches LIMIT_BYTES it
 * is renamed to shatu-error-1.log (and so on), and the oldest of the COUNT
 * files is deleted. So the log never takes more than about COUNT *
 * LIMIT_BYTES. Passwords, security tokens and security answers are masked
 * (see RedactingFormatter).
 */
public final class ErrorLogFile {

    /** The size at which the current log file is closed and a new one started. */
    public static final int LIMIT_BYTES = 1_000_000;

    /** The number of log files kept (the current one and the older ones). */
    public static final int COUNT = 3;

    /** The least severe messages written to the file. */
    public static final Level LEVEL = Level.WARNING;

    /** The name of the log files, where %g is the number of the file. */
    static final String FILE_PATTERN = "shatu-error-%g.log";

    private static final Logger LOGGER = Logger.getLogger(ErrorLogFile.class.getName());

    private ErrorLogFile() {
    }

    /**
     * The folder the error log is written to: .shatu/logs in the user's home
     * folder, which is writable wherever the jar is started from.
     *
     * @return the log folder
     */
    public static Path defaultDirectory() {
        return Paths.get(System.getProperty("user.home"), ".shatu", "logs");
    }

    /**
     * Start writing warnings and errors to the error log in the default folder.
     * The application keeps running, without a log file, if the file can't be
     * opened.
     *
     * @return true if the log file is being written
     */
    public static boolean install() {
        try {
            Logger.getLogger("").addHandler(create(defaultDirectory(), LIMIT_BYTES, COUNT));

            return true;
        } catch (IOException | SecurityException ex) {
            LOGGER.log(Level.WARNING, "Unable to write the error log file in " + defaultDirectory(), ex);

            return false;
        }
    }

    /**
     * Create a handler that writes warnings and errors to size limited log
     * files in the given folder, which is created if it doesn't exist.
     *
     * @param directory where the log files are written
     * @param limitBytes the size at which a new log file is started
     * @param count the number of log files kept
     * @return the handler, which the caller adds to a logger and closes
     * @throws IOException the folder or file couldn't be created
     */
    public static FileHandler create(Path directory, int limitBytes, int count) throws IOException {
        Files.createDirectories(directory);

        // The pattern uses / on every platform, and %% is a literal % (only
        // the folder is escaped, %g in the file name is the file number)
        String pattern = directory.toAbsolutePath().toString()
                .replace("\\", "/").replace("%", "%%") + "/" + FILE_PATTERN;

        FileHandler handler = new FileHandler(pattern, limitBytes, count, true);

        handler.setEncoding(StandardCharsets.UTF_8.name());
        handler.setLevel(LEVEL);
        handler.setFormatter(new RedactingFormatter());

        return handler;
    }
}
