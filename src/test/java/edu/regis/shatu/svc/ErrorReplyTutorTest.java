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
package edu.regis.shatu.svc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.net.ServerSocket;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

import edu.regis.shatu.dao.MySqlDAO;
import edu.regis.shatu.err.NonRecoverableException;
import edu.regis.shatu.model.Account;
import edu.regis.shatu.model.KnowledgeComponentKind;
import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.TutoringSession;
import edu.regis.shatu.model.aol.NewExampleRequest;
import edu.regis.shatu.model.aol.ProblemType;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.steps.AddOneStep;
import edu.regis.shatu.model.steps.ChoiceFunctionStep;
import edu.regis.shatu.model.steps.ShaOneStep;
import edu.regis.shatu.model.steps.Step;

/**
 * Checks the error replies of ShaTuTutor.request(): the student gets a plain
 * sentence, and the details of what went wrong go to the log.
 *
 * Needs a ShaTuDB created with setup_ShaTuDB.sql, otherwise the tests that use
 * the database are skipped.
 */
@DisplayName("ShaTuTutor error replies")
public class ErrorReplyTutorTest {

    private static final String USER_ID = "error-reply-tutor-test@regis.edu";
    private static final String PASSWORD = "pw";
    private static final Gson GSON = new Gson();

    /** Text that should never reach the student. */
    private static final String[] NOT_FOR_STUDENTS = {"Exception", "Cannot invoke", "java.", "edu.regis",
        "com.mysql", "completedStep", "newExample", "signIn", "signOut", "saveSession", "verifyUser", "verifyPassword",
        "updateAccount"};

    private ShaTuTutor tutor;
    private String token;

    /** True once the test account exists, so only then is there something to delete. */
    private boolean accountCreated;

    private Logger tutorLogger;
    private Handler logHandler;
    private final List<LogRecord> records = new ArrayList<>();

    @BeforeEach
    void listenToTheLog() {
        tutor = new ShaTuTutor();
        accountCreated = false;
        records.clear();

        tutorLogger = Logger.getLogger(ShaTuTutor.class.getName());
        logHandler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                records.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        tutorLogger.addHandler(logHandler);
    }

    @AfterEach
    void cleanUp() throws Exception {
        tutorLogger.removeHandler(logHandler);

        // Without a database the tests were skipped and there is nothing to delete.
        if (accountCreated) {
            removeTestUser();
        }
    }

    /**
     * Creates the test account and signs it in through request(), the way the
     * client does. Skips the test when there is no database.
     */
    private void startSession() throws Exception {
        try {
            AccountSvc accountSvc = ServiceFactory.findAccountSvc();
            accountSvc.exists(accountSvc.getPrimaryKey(), USER_ID);
        } catch (Exception | Error e) {
            assumeTrue(false, "No database available: " + e);
        }

        removeTestUser(); // left over from a run that was stopped
        accountCreated = true;

        Account account = new Account(USER_ID, PASSWORD, "Test", "User", 0, "a");
        assertEquals("Created", tutor.createAccount(GSON.toJson(account)).getStatus());

        TutorReply reply = send(ServerRequestType.SIGN_IN, GSON.toJson(new Account(USER_ID, PASSWORD)), null);
        assertEquals("Authenticated", reply.getStatus(), "sign in: " + reply.getData());
        token = GSON.fromJson(reply.getData(), TutoringSession.class).getSecurityToken();

        records.clear();
    }

    private void removeTestUser() throws Exception {
        try (Connection conn = DriverManager.getConnection(MySqlDAO.URL)) {
            // LoginHistory has no foreign key to Account, so it is named here.
            // Account cascades to Assessment, TutoringSession, etc.
            for (String table : new String[]{"LoginHistory", "StudentModel", "Student", "Account"}) {
                try (PreparedStatement stmt = conn.prepareStatement("DELETE FROM " + table + " WHERE UserId = ?")) {
                    stmt.setString(1, USER_ID);
                    stmt.executeUpdate();
                }
            }
        }
    }

    private TutorReply send(ServerRequestType type, String data, String securityToken) {
        ClientRequest request = new ClientRequest(type);
        request.setUserId(USER_ID);
        request.setSecurityToken(securityToken);
        request.setData(data);

        return tutor.request(request);
    }

    /**
     * Runs the given action while every database connection of the tutor is
     * refused, then points the DAOs back at the real database.
     */
    private TutorReply whileDatabaseIsDown(Supplier<TutorReply> action) throws Exception {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort(); // nothing listens here once the socket is closed
        }

        String realUrl = MySqlDAO.URL;
        MySqlDAO.URL = realUrl.replaceFirst("//[^/]+/", "//127.0.0.1:" + closedPort + "/");
        try {
            return action.get();
        } finally {
            MySqlDAO.URL = realUrl;
        }
    }

    private String completionOf(StepSubType markedAs, Object stepData) {
        return GSON.toJson(new StepCompletion(new Step(1, 0, markedAs), GSON.toJson(stepData)));
    }

    private void assertPlainError(String expected, TutorReply reply) {
        assertEquals(":ERR", reply.getStatus());
        assertEquals(expected, reply.getData());

        for (String text : NOT_FOR_STUDENTS) {
            assertFalse(reply.getData().contains(text), "reply contains \"" + text + "\": " + reply.getData());
        }
    }

    /**
     * The one SEVERE record the tutor logged since the last records.clear(),
     * which must carry the exception that was thrown.
     */
    private LogRecord theSevereRecord() {
        List<LogRecord> severe = records.stream().filter(r -> r.getLevel() == Level.SEVERE).toList();

        assertEquals(1, severe.size(), "SEVERE records from the tutor: " + severe.size());
        assertNotNull(severe.get(0).getThrown(), "the SEVERE record has no exception");

        return severe.get(0);
    }

    private void assertLogged(Class<? extends Throwable> thrownType, String detailPrefix) {
        LogRecord record = theSevereRecord();

        assertEquals(thrownType, record.getThrown().getClass());
        assertEquals(detailPrefix + record.getThrown().getMessage(), record.getMessage());
    }

    @Test
    @DisplayName("the two plain sentences read as agreed")
    void plainSentences() {
        assertEquals("ShaTu had a problem with that request. Please try again.",
                ShaTuTutor.UNEXPECTED_ERROR_MESSAGE);
        assertEquals("ShaTu had a problem with its database. Please try again. "
                + "If it keeps happening, check that MySQL is running.", ShaTuTutor.DATABASE_ERROR_MESSAGE);
    }

    @Test
    @DisplayName("a step sent with another screen's data gets the plain sentence, and the log gets the details")
    void completedStepWithWrongDataIsPlain() throws Exception {
        startSession();

        // The step says XOR, the data is an Add One Bit answer with no XOR example in it.
        AddOneStep addOne = new AddOneStep();
        addOne.setQuestion("ab");
        addOne.setUserAnswer("0");

        TutorReply reply = send(ServerRequestType.COMPLETED_STEP, completionOf(StepSubType.XOR_BITS, addOne), token);

        assertPlainError(ShaTuTutor.UNEXPECTED_ERROR_MESSAGE, reply);
        assertLogged(NullPointerException.class, "Unable to complete completedStep: ");
    }

    @Test
    @DisplayName("a new example without the student's Assessment row gets the plain sentence, and the log gets the details")
    void newExampleWithoutAssessmentRowIsPlain() throws Exception {
        startSession();

        NewExampleRequest xor = new NewExampleRequest();
        xor.setExampleType(ProblemType.XOR_BITS);
        xor.setData("{}");

        // With the row in place the same request works.
        TutorReply before = send(ServerRequestType.NEW_EXAMPLE, GSON.toJson(xor), token);
        assertEquals(":Success", before.getStatus(), "before the row is removed: " + before.getData());

        try (Connection conn = DriverManager.getConnection(MySqlDAO.URL);
                PreparedStatement stmt = conn.prepareStatement(
                        "DELETE FROM Assessment WHERE UserId = ? AND KnowledgeComponentId = ?")) {
            stmt.setString(1, USER_ID);
            stmt.setInt(2, KnowledgeComponentKind.XOR_BITS.dbId());
            assertEquals(1, stmt.executeUpdate());
        }
        records.clear();

        TutorReply reply = send(ServerRequestType.NEW_EXAMPLE, GSON.toJson(xor), token);

        assertPlainError(ShaTuTutor.UNEXPECTED_ERROR_MESSAGE, reply);
        assertLogged(NullPointerException.class, "Unable to complete newExample: ");
    }

    @Test
    @DisplayName("a number that cannot be read gets the plain sentence, not the Java message")
    void unreadableNumberIsPlain() throws Exception {
        startSession();

        // NumberFormatException is an IllegalArgumentException, but it comes from Java, not from ShaTu.
        ShaOneStep sigma = new ShaOneStep();
        sigma.setOperandA("abc");
        sigma.setBitLength(32);

        TutorReply reply = send(ServerRequestType.COMPLETED_STEP, completionOf(StepSubType.SHA_ONE, sigma), token);

        assertPlainError(ShaTuTutor.UNEXPECTED_ERROR_MESSAGE, reply);
        assertLogged(NumberFormatException.class, "Unable to complete completedStep: ");
    }

    @Test
    @DisplayName("a sentence written by ShaTu's own validation reaches the student alone")
    void validationSentenceIsKept() throws Exception {
        startSession();

        // A Choice Function answer with no bit length: ChoiceFunction.java rejects it with its own sentence.
        TutorReply reply = send(ServerRequestType.COMPLETED_STEP,
                completionOf(StepSubType.CHOICE_FUNCTION, new ChoiceFunctionStep()), token);

        assertEquals(":ERR", reply.getStatus());
        assertEquals("Choice problems must be 4, 8, 16, or 32 bits", reply.getData());
        assertFalse(reply.getData().contains("Unable to complete"));

        assertLogged(IllegalArgumentException.class, "Unable to complete completedStep: ");
    }

    @Test
    @DisplayName("sign in with the database down gets the database sentence, and the log gets the details")
    void signInWithDatabaseDownIsPlain() throws Exception {
        startSession();

        TutorReply reply = whileDatabaseIsDown(
                () -> send(ServerRequestType.SIGN_IN, GSON.toJson(new Account(USER_ID, PASSWORD)), null));

        assertPlainError(ShaTuTutor.DATABASE_ERROR_MESSAGE, reply);
        assertLogged(NonRecoverableException.class, "Unable to sign in: ");
    }

    @Test
    @DisplayName("verify user with the database down gets the database sentence, and the log gets the details")
    void verifyUserWithDatabaseDownIsPlain() throws Exception {
        startSession();

        Account account = new Account(USER_ID, PASSWORD, "Test", "User", 0, "a");
        TutorReply reply = whileDatabaseIsDown(
                () -> send(ServerRequestType.VERIFY_USER, GSON.toJson(account), null));

        assertPlainError(ShaTuTutor.DATABASE_ERROR_MESSAGE, reply);
        assertLogged(NonRecoverableException.class, "Unable to complete verifyUser: ");
    }

    @Test
    @DisplayName("verify password with the database down gets the database sentence, and the log gets the details")
    void verifyPasswordWithDatabaseDownIsPlain() throws Exception {
        startSession();

        TutorReply reply = whileDatabaseIsDown(
                () -> send(ServerRequestType.VERIFY_PASSWORD, GSON.toJson(new Account(USER_ID, PASSWORD)), null));

        assertPlainError(ShaTuTutor.DATABASE_ERROR_MESSAGE, reply);
        assertLogged(NonRecoverableException.class, "Unable to verify password: ");
    }

    @Test
    @DisplayName("a request that needs the security token, with the database down, gets the database sentence")
    void tokenCheckWithDatabaseDownIsPlain() throws Exception {
        startSession();

        NewExampleRequest xor = new NewExampleRequest();
        xor.setExampleType(ProblemType.XOR_BITS);
        xor.setData("{}");

        TutorReply reply = whileDatabaseIsDown(
                () -> send(ServerRequestType.NEW_EXAMPLE, GSON.toJson(xor), token));

        assertPlainError(ShaTuTutor.DATABASE_ERROR_MESSAGE, reply);

        LogRecord record = theSevereRecord();
        assertEquals(NonRecoverableException.class, record.getThrown().getClass());
        assertEquals(record.getThrown().toString(), record.getMessage());
    }

    @Test
    @DisplayName("update account with the database down gets the database sentence, and the log gets the details")
    void updateAccountWithDatabaseDownIsPlain() throws Exception {
        startSession();

        Account account = new Account(USER_ID, PASSWORD, "Test", "User", 0, "a");
        TutorReply reply = whileDatabaseIsDown(() -> tutor.updateAccount(GSON.toJson(account)));

        assertPlainError(ShaTuTutor.DATABASE_ERROR_MESSAGE, reply);
        assertLogged(NonRecoverableException.class, "Unable to update account: ");
    }

    @Test
    @DisplayName("sign out with the database down gets the database sentence, and the log gets the details")
    void signOutWithDatabaseDownIsPlain() throws Exception {
        startSession();

        TutorReply reply = whileDatabaseIsDown(
                () -> send(ServerRequestType.SIGN_OUT, GSON.toJson(new Account(USER_ID, PASSWORD)), token));

        assertPlainError(ShaTuTutor.DATABASE_ERROR_MESSAGE, reply);
        assertLogged(NonRecoverableException.class, "Unable to sign out: ");
    }

    @Test
    @DisplayName("save session with the database down gets the database sentence, and the log gets the details")
    void saveSessionWithDatabaseDownIsPlain() throws Exception {
        startSession();

        // request() would stop at the security token check when the database is down,
        // so the handler is called directly, like updateAccount above. The client sends the account.
        Account account = new Account(USER_ID, PASSWORD, "Test", "User", 0, "a");
        TutorReply reply = whileDatabaseIsDown(() -> tutor.saveSession(GSON.toJson(account)));

        assertPlainError(ShaTuTutor.DATABASE_ERROR_MESSAGE, reply);
        assertLogged(NonRecoverableException.class, "Unable to save the session: ");
    }

    @Test
    @DisplayName("plainMessageFor picks the sentence that matches the exception")
    void plainMessageForPicksBySource() {
        // From ShaTu, with a message: the message itself.
        IllegalArgumentException fromShaTu = new IllegalArgumentException("Pick a size from 1 to 5.");
        assertEquals("Pick a size from 1 to 5.", ShaTuTutor.plainMessageFor(fromShaTu));

        // From Java: the message would show Java text.
        assertEquals(ShaTuTutor.UNEXPECTED_ERROR_MESSAGE,
                ShaTuTutor.plainMessageFor(illegalArgumentFromJava()));

        // From ShaTu, but no message, or no stack to look at.
        assertEquals(ShaTuTutor.UNEXPECTED_ERROR_MESSAGE,
                ShaTuTutor.plainMessageFor(new IllegalArgumentException()));

        IllegalArgumentException noFrames = new IllegalArgumentException("Pick a size from 1 to 5.");
        noFrames.setStackTrace(new StackTraceElement[0]);
        assertEquals(ShaTuTutor.UNEXPECTED_ERROR_MESSAGE, ShaTuTutor.plainMessageFor(noFrames));

        // Any other exception, even from ShaTu code, is not for the student to read.
        assertEquals(ShaTuTutor.UNEXPECTED_ERROR_MESSAGE,
                ShaTuTutor.plainMessageFor(new IllegalStateException("Pick a size from 1 to 5.")));

        // The database.
        assertEquals(ShaTuTutor.DATABASE_ERROR_MESSAGE,
                ShaTuTutor.plainMessageFor(new NonRecoverableException("AccountDAO-ERR-5")));
    }

    /** An IllegalArgumentException whose first stack frame is inside the JDK. */
    private IllegalArgumentException illegalArgumentFromJava() {
        try {
            Integer.parseInt("abc");
        } catch (NumberFormatException e) {
            assertTrue(e.getStackTrace()[0].getClassName().startsWith("java."));
            return e;
        }
        throw new AssertionError("parseInt accepted abc");
    }
}
