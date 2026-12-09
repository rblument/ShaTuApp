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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.logging.Level;
import java.util.logging.LogRecord;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

import edu.regis.shatu.model.Account;
import edu.regis.shatu.svc.ClientRequest;
import edu.regis.shatu.svc.ServerRequestType;

/**
 * Checks that passwords, security tokens and security answers don't get into
 * the error log file, and that the file's lines say when, what and where.
 */
@DisplayName("Error log formatting")
class RedactingFormatterTest {

    private static final String SECRET = "s3cr3t-Value_42";

    private final RedactingFormatter formatter = new RedactingFormatter();

    private static void assertNoSecret(String text) {
        assertFalse(text.contains(SECRET), "secret was not masked: " + text);
    }

    @Test
    @DisplayName("a JSon encoded Account loses its password and security answer")
    void account() {
        Account account = new Account("a@regis.edu", SECRET, "A", "B", 2, SECRET + "-answer");

        String text = RedactingFormatter.redact(new Gson().toJson(account));

        assertNoSecret(text);
        assertTrue(text.contains("a@regis.edu"), "the user id is kept: " + text);
        assertTrue(text.contains("\"password\":\"" + RedactingFormatter.MASK + "\""), text);
        assertTrue(text.contains("\"securityAnswer\":\"" + RedactingFormatter.MASK + "\""), text);
    }

    @Test
    @DisplayName("a pretty printed JSon request loses its security token")
    void request() {
        ClientRequest request = new ClientRequest(ServerRequestType.SIGN_IN);
        request.setUserId("a@regis.edu");
        request.setSecurityToken(SECRET);

        String text = RedactingFormatter.redact(
                new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(request));

        assertNoSecret(text);
        assertTrue(text.contains("a@regis.edu"), text);
    }

    @Test
    @DisplayName("name=value, name: value and a JDBC URL lose the value")
    void nameAndValue() {
        assertNoSecret(RedactingFormatter.redact("password=" + SECRET));
        assertNoSecret(RedactingFormatter.redact("Security Token: " + SECRET));
        assertNoSecret(RedactingFormatter.redact("securityAnswer = " + SECRET));
        assertNoSecret(RedactingFormatter.redact("token:" + SECRET + ", user=x"));
        assertNoSecret(RedactingFormatter.redact(
                "jdbc:mysql://localhost:3306/ShaTuDB?user=ShaTuTs&password=" + SECRET + "&useSSL=false"));
    }

    @Test
    @DisplayName("what follows a masked value is kept")
    void textAroundTheValueIsKept() {
        assertEquals("user=ShaTuTs&password=" + RedactingFormatter.MASK + "&useSSL=false",
                RedactingFormatter.redact("user=ShaTuTs&password=" + SECRET + "&useSSL=false"));
    }

    @Test
    @DisplayName("ordinary messages are unchanged")
    void ordinaryMessagesAreUnchanged() {
        for (String message : new String[]{
            "Invalid Password attempt 2 of 3",
            "Illegal Security Token",
            "No token verification required",
            "Session verified for a@regis.edu",
            "Failed to record correct answer request: :ERR",
            "Account not found for: a@regis.edu"}) {

            assertEquals(message, RedactingFormatter.redact(message));
        }
    }

    @Test
    @DisplayName("null stays null and masking twice changes nothing more")
    void nullAndRepeat() {
        assertNull(RedactingFormatter.redact(null));

        String once = RedactingFormatter.redact("password=" + SECRET);
        assertEquals(once, RedactingFormatter.redact(once));
    }

    @Test
    @DisplayName("a secret in an exception message and stack trace is masked")
    void exceptionMessageAndStackTrace() {
        LogRecord record = new LogRecord(Level.SEVERE, "Unable to connect");
        record.setLoggerName("edu.regis.shatu.dao.MySqlDAO");
        record.setThrown(new IllegalStateException("bad URL jdbc:mysql://h/db?user=u&password=" + SECRET));

        String text = formatter.format(record);

        assertNoSecret(text);
        assertTrue(text.contains("IllegalStateException"), "the stack trace is kept: " + text);
        assertTrue(text.contains("at edu.regis.shatu.util.RedactingFormatterTest"), text);
    }

    @Test
    @DisplayName("a line starts with the time, then the level, and has the logger and message")
    void lineLayout() {
        LogRecord record = new LogRecord(Level.WARNING, "Request {0} failed");
        record.setParameters(new Object[]{":SignIn"});
        record.setLoggerName("edu.regis.shatu.svc.ShaTuTutor");

        String line = formatter.format(record);

        assertTrue(line.matches("(?s)\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.*Z WARNING \\[edu\\.regis\\.shatu\\.svc\\.ShaTuTutor\\] "
                + "Request :SignIn failed" + System.lineSeparator()), line);
    }

    @Test
    @DisplayName("the request's toString has neither the security token nor the data")
    void requestToString() {
        ClientRequest request = new ClientRequest(ServerRequestType.RESET_PASSWORD);
        request.setUserId("a@regis.edu");
        request.setSecurityToken(SECRET);
        request.setData(new Gson().toJson(new Account("a@regis.edu", SECRET)));

        String text = request.toString();

        assertNoSecret(text);
        assertTrue(text.contains("a@regis.edu"), text);
    }
}
