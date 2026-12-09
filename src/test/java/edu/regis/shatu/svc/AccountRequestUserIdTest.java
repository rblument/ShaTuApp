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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

import edu.regis.shatu.dao.MySqlDAO;
import edu.regis.shatu.model.Account;

/**
 * Checks that ":ResetPassword" and ":UpdateAccount" requests are rejected when
 * the Account in the request data is not for the request's user id, which is
 * the user the security token is checked for.
 */
@DisplayName("Reset password and update account check the request's user id")
public class AccountRequestUserIdTest {

    private static final String USER_ID = "user-id-check-test@regis.edu";
    private static final String OTHER_USER_ID = "user-id-check-other@regis.edu";
    private static final String PASSWORD = "password-hash";
    private static final String NEW_PASSWORD = "new-password-hash";
    private static final Gson GSON = new Gson();

    private static ClientRequest request(ServerRequestType type, String userId, String token, Account data) {
        ClientRequest request = new ClientRequest(type);
        request.setUserId(userId);
        request.setSecurityToken(token);
        request.setData(GSON.toJson(data));
        return request;
    }

    private static void assertRejected(TutorReply reply) {
        assertEquals(":ERR", reply.getStatus());
        assertTrue(reply.getErrorMessage().contains("does not belong to user"),
                "Unexpected error: " + reply.getErrorMessage());
    }

    /**
     * The check runs before the security token is verified, so these need no
     * database and also run on the GitHub runner.
     */
    @Nested
    @DisplayName("without a database")
    class WithoutDatabase {

        @Test
        @DisplayName("reset password for another user's account is rejected")
        void resetPasswordForAnotherUserIsRejected() {
            TutorReply reply = new ShaTuTutor().request(request(ServerRequestType.RESET_PASSWORD,
                    USER_ID, "any-token", new Account(OTHER_USER_ID, NEW_PASSWORD)));

            assertRejected(reply);
        }

        @Test
        @DisplayName("update account for another user's account is rejected")
        void updateAccountForAnotherUserIsRejected() {
            TutorReply reply = new ShaTuTutor().request(request(ServerRequestType.UPDATE_ACCOUNT,
                    USER_ID, "any-token", new Account(OTHER_USER_ID, PASSWORD, "New", "Name", 1, "a")));

            assertRejected(reply);
        }

        @Test
        @DisplayName("a request without a user id is rejected")
        void missingUserIdIsRejected() {
            TutorReply reply = new ShaTuTutor().request(request(ServerRequestType.RESET_PASSWORD,
                    null, "any-token", new Account(null, NEW_PASSWORD)));

            assertRejected(reply);
        }
    }

    /**
     * Uses a real security token for one user and tries to change another
     * user's account with it. Needs a ShaTuDB created with setup_ShaTuDB.sql,
     * otherwise these are skipped.
     */
    @Nested
    @DisplayName("with a database")
    class WithDatabase {

        private String token;

        private void createAccounts() throws Exception {
            boolean reachable = false;
            try {
                cleanUp();
                ShaTuTutor tutor = new ShaTuTutor();
                reachable = "Created".equals(tutor.createAccount(GSON.toJson(
                        new Account(USER_ID, PASSWORD, "Test", "User", 1, "answer"))).getStatus())
                        && "Created".equals(tutor.createAccount(GSON.toJson(
                        new Account(OTHER_USER_ID, PASSWORD, "Other", "User", 1, "answer"))).getStatus());
                token = ServiceFactory.findSessionSvc().retrieveSecurityToken(USER_ID);
            } catch (Exception | Error e) {
                reachable = false;
            }
            assumeTrue(reachable, "ShaTuDB is not available");
        }

        @AfterEach
        void cleanUp() {
            if (MySqlDAO.URL == null) {
                return;
            }
            try (Connection conn = DriverManager.getConnection(MySqlDAO.URL)) {
                for (String table : new String[]{"StudentModel", "Student", "Account"}) {
                    try (PreparedStatement stmt = conn.prepareStatement("DELETE FROM " + table + " WHERE UserId IN (?, ?)")) {
                        stmt.setString(1, USER_ID); // Account cascades to TutoringSession, etc.
                        stmt.setString(2, OTHER_USER_ID);
                        stmt.executeUpdate();
                    }
                }
            } catch (Exception e) {
                // Database unavailable, in which case the tests were skipped
            }
        }

        @Test
        @DisplayName("reset password with one user's token leaves another user's password unchanged")
        void resetPasswordCannotChangeAnotherUser() throws Exception {
            createAccounts();

            TutorReply reply = new ShaTuTutor().request(request(ServerRequestType.RESET_PASSWORD,
                    USER_ID, token, new Account(OTHER_USER_ID, NEW_PASSWORD)));

            assertRejected(reply);
            assertEquals(PASSWORD, ServiceFactory.findAccountSvc().retrieve(OTHER_USER_ID).getPassword());
        }

        @Test
        @DisplayName("reset password for the token's own user still works (Change and Forgot Password)")
        void resetPasswordForOwnAccountWorks() throws Exception {
            createAccounts();

            TutorReply reply = new ShaTuTutor().request(request(ServerRequestType.RESET_PASSWORD,
                    USER_ID, token, new Account(USER_ID, NEW_PASSWORD)));

            assertEquals("PasswordReset", reply.getStatus());
            assertEquals(NEW_PASSWORD, ServiceFactory.findAccountSvc().retrieve(USER_ID).getPassword());
        }

        @Test
        @DisplayName("update account with one user's token leaves another user's account unchanged")
        void updateAccountCannotChangeAnotherUser() throws Exception {
            createAccounts();

            TutorReply reply = new ShaTuTutor().request(request(ServerRequestType.UPDATE_ACCOUNT,
                    USER_ID, token, new Account(OTHER_USER_ID, NEW_PASSWORD, "Changed", "Name", 1, "answer")));

            assertRejected(reply);
            Account other = ServiceFactory.findAccountSvc().retrieve(OTHER_USER_ID);
            assertEquals("Other", other.getFirstName());
            assertEquals(PASSWORD, other.getPassword());
        }

        @Test
        @DisplayName("update account for the token's own user still works (Edit Account)")
        void updateAccountForOwnAccountWorks() throws Exception {
            createAccounts();

            TutorReply reply = new ShaTuTutor().request(request(ServerRequestType.UPDATE_ACCOUNT,
                    USER_ID, token, new Account(USER_ID, PASSWORD, "Changed", "Name", 1, "answer")));

            assertEquals("Success", reply.getStatus());
            assertEquals("Changed", ServiceFactory.findAccountSvc().retrieve(USER_ID).getFirstName());
        }
    }
}
