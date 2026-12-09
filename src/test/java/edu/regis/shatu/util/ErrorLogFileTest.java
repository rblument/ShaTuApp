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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the error log file: warnings and errors are written to it, routine
 * messages and secrets aren't, and its size is limited.
 */
@DisplayName("Error log file")
class ErrorLogFileTest {

    @TempDir
    Path tempDir;

    /** A logger with no parents, so the test's handler is the only one. */
    private Logger logger;
    private FileHandler handler;

    @BeforeEach
    void createLogger() {
        logger = Logger.getLogger("ErrorLogFileTest-" + System.nanoTime());
        logger.setUseParentHandlers(false);
        logger.setLevel(Level.ALL);
    }

    @AfterEach
    void closeHandler() {
        if (handler != null) {
            logger.removeHandler(handler);
            handler.close(); // releases the file, so the temp folder can be deleted
        }
    }

    private void open(Path directory, int limit, int count) throws IOException {
        handler = ErrorLogFile.create(directory, limit, count);
        logger.addHandler(handler);
    }

    private String logFileText() throws IOException {
        handler.flush();

        return Files.readString(tempDir.resolve("shatu-error-0.log"));
    }

    private List<Path> logFiles(Path directory) throws IOException {
        handler.flush();

        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(f -> f.getFileName().toString().matches("shatu-error-\\d+\\.log"))
                    .sorted().toList();
        }
    }

    @Test
    @DisplayName("errors and warnings are written to shatu-error-0.log")
    void writesErrorsAndWarnings() throws Exception {
        open(tempDir, ErrorLogFile.LIMIT_BYTES, ErrorLogFile.COUNT);

        logger.severe("Unable to sign in: database is down");
        logger.warning("Unusable reply from the tutor");

        String text = logFileText();

        assertTrue(text.contains("SEVERE  [" + logger.getName() + "] Unable to sign in: database is down"), text);
        assertTrue(text.contains("WARNING [" + logger.getName() + "] Unusable reply from the tutor"), text);
    }

    @Test
    @DisplayName("routine messages are not written")
    void ignoresRoutineMessages() throws Exception {
        open(tempDir, ErrorLogFile.LIMIT_BYTES, ErrorLogFile.COUNT);

        logger.info("ShaTuTutor request :SignIn");
        logger.fine("Sending request: SIGN_IN");
        logger.severe("an error, so the file exists");

        String text = logFileText();

        assertFalse(text.contains(":SignIn"), text);
        assertFalse(text.contains("Sending request"), text);
    }

    @Test
    @DisplayName("the stack trace of a logged exception is written")
    void writesStackTraces() throws Exception {
        open(tempDir, ErrorLogFile.LIMIT_BYTES, ErrorLogFile.COUNT);

        logger.log(Level.SEVERE, "Tutor failed to handle a request", new IllegalStateException("boom"));

        String text = logFileText();

        assertTrue(text.contains("java.lang.IllegalStateException: boom"), text);
        assertTrue(text.contains("at edu.regis.shatu.util.ErrorLogFileTest"), text);
    }

    @Test
    @DisplayName("passwords, tokens and answers are not written")
    void keepsSecretsOut() throws Exception {
        open(tempDir, ErrorLogFile.LIMIT_BYTES, ErrorLogFile.COUNT);

        logger.severe("Request failed: {\"userId\":\"a@regis.edu\",\"password\":\"hunter2-hash\","
                + "\"securityAnswer\":\"denver\",\"securityToken\":\"tok-123456\"}");
        logger.log(Level.SEVERE, "Unable to connect",
                new IllegalStateException("jdbc:mysql://h/db?user=u&password=hunter2-hash"));

        String text = logFileText();

        assertTrue(text.contains("a@regis.edu"), "the user id is still logged: " + text);

        for (String secret : new String[]{"hunter2-hash", "denver", "tok-123456"}) {
            assertFalse(text.contains(secret), "'" + secret + "' is in the log: " + text);
        }
    }

    @Test
    @DisplayName("the log folder is created when it doesn't exist")
    void createsTheFolder() throws Exception {
        Path folder = tempDir.resolve("a").resolve("b").resolve("logs");

        open(folder, ErrorLogFile.LIMIT_BYTES, ErrorLogFile.COUNT);
        logger.severe("an error");

        assertEquals(1, logFiles(folder).size());
    }

    @Test
    @DisplayName("a folder name with a % in it still works")
    void folderNameWithPercent() throws Exception {
        Path folder = tempDir.resolve("100%done");

        open(folder, ErrorLogFile.LIMIT_BYTES, ErrorLogFile.COUNT);
        logger.severe("an error");

        assertEquals(1, logFiles(folder).size());
    }

    @Test
    @DisplayName("the log is limited: no more than the allowed number of files, each about the size limit")
    void sizeIsLimited() throws Exception {
        int limit = 4_000;
        int count = 3;
        String longMessage = "x".repeat(200);

        open(tempDir, limit, count);

        for (int i = 0; i < 500; i++) { // about 110 KB, far more than 3 * 4 KB
            logger.severe("error " + i + " " + longMessage);
        }

        List<Path> files = logFiles(tempDir);

        assertEquals(count, files.size(), "files: " + files);

        for (Path file : files) {
            // A file is closed after the record that takes it over the limit
            assertTrue(Files.size(file) < limit + 1_000, file + " is " + Files.size(file) + " bytes");
        }

        // It's the newest messages that are kept
        assertTrue(Files.readString(files.get(0)).contains("error 499 "), "newest message missing");
    }

    @Test
    @DisplayName("the real log is limited to a size, keeps several files and logs warnings and errors")
    void realSettings() {
        assertTrue(ErrorLogFile.LIMIT_BYTES > 0 && ErrorLogFile.LIMIT_BYTES <= 10_000_000);
        assertTrue(ErrorLogFile.COUNT >= 2);
        assertEquals(Level.WARNING, ErrorLogFile.LEVEL);
        assertTrue(ErrorLogFile.defaultDirectory().startsWith(System.getProperty("user.home")));
    }
}
