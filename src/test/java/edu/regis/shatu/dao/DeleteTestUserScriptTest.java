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
package edu.regis.shatu.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests deleteTestUser.sql, the script that removes one user from ShaTuDB.
 *
 * The file check only reads text. It accepts exactly these statements and
 * nothing else: one SET @userId line, USE ShaTuDB, and a DELETE from an account
 * or progress table whose condition is the user (or the sessions of the user).
 * The only comments it allows are whole lines that are "--" or start with "-- "
 * (two dashes and a space, the way MySQL reads a comment), and only between
 * statements. A "#" or a slash-star comment, or two dashes followed by anything
 * but a space, are not allowed because MySQL and this check could read them
 * differently.
 *
 * The database test runs the statements the file check accepted, taken from the
 * same method, against a ShaTuDB created with setup_ShaTuDB.sql (skipped when
 * that database is not reachable). It stops before it touches a database when the
 * file check fails, so a script that empties tables or has no condition on the
 * user is never run.
 */
@DisplayName("deleteTestUser.sql tests")
public class DeleteTestUserScriptTest {

    private static final Path SCRIPT = Paths.get("deleteTestUser.sql");

    /** The user the test removes, in place of the user named in the file. */
    private static final String USER_ID = "delete-script-user@regis.edu";

    /** A second user that has to be left alone. */
    private static final String OTHER_ID = "delete-script-other@regis.edu";

    /** The tables that hold accounts and progress. */
    private static final List<String> USER_TABLES = Arrays.asList("Account", "Assessment", "PendingStep",
            "PendingTask", "Student", "LoginHistory", "StudentModel", "DeveloperMode", "TutoringSession",
            "CompletedStep");

    /** The tables that hold course content, which only setup_ShaTuDB.sql fills. */
    private static final List<String> CONTENT_TABLES = Arrays.asList("Course", "ExercisingLocation", "Hint",
            "InfoMsgStep", "KnowledgeComponent", "Problem", "Step", "Task", "Timeout", "Unit");

    /** The user id has no quote and no backslash in it: a backslash would hide the closing quote. */
    private static final Pattern SET_USER = Pattern.compile("SET @userId = '([^'\\\\]+)'");

    private static final String USE_DATABASE = "USE ShaTuDB";

    private static final Pattern DELETE_BY_USER = Pattern.compile("DELETE FROM (\\w+) WHERE UserId = @userId");

    private static final Pattern DELETE_BY_SESSION = Pattern.compile(
            "DELETE FROM (\\w+) WHERE SessionId IN \\(SELECT Id FROM TutoringSession WHERE UserId = @userId\\)");

    /**
     * A script with only the statements the file check allows. The tests below
     * edit copies of it, so they do not depend on the text of the real file.
     */
    private static final String ALLOWED_SCRIPT = String.join("\n",
            "-- Text used to test the file check.",
            "SET @userId = 'someone@example.test';",
            "USE ShaTuDB;",
            "DELETE FROM PendingTask WHERE SessionId IN (SELECT Id FROM TutoringSession WHERE UserId = @userId);",
            "DELETE FROM PendingStep WHERE SessionId IN (SELECT Id FROM TutoringSession WHERE UserId = @userId);",
            "DELETE FROM TutoringSession WHERE UserId = @userId;",
            "DELETE FROM Student WHERE UserId = @userId;",
            "DELETE FROM LoginHistory WHERE UserId = @userId;",
            "DELETE FROM Account WHERE UserId = @userId;",
            "");

    /** The text of deleteTestUser.sql. */
    private static String readScript() throws IOException {
        assertTrue(Files.exists(SCRIPT), "deleteTestUser.sql not found at " + SCRIPT.toAbsolutePath());
        return new String(Files.readAllBytes(SCRIPT), StandardCharsets.UTF_8);
    }

    /** MySQL reads a line as a comment when it is "--" or starts with "-- " (dashes, then a space). */
    private static boolean isCommentLine(String line) {
        return line.equals("--") || line.startsWith("-- ");
    }

    /**
     * The statements of the script in order, each with its white space collapsed
     * to single spaces, so line breaks and indentation do not matter. Comment
     * lines (see isCommentLine) are dropped. One is only allowed between
     * statements; a comment line inside a statement is added to the problems,
     * because dropping it could change what MySQL reads. Any other text, a "#" or
     * slash-star comment for example, stays in its statement.
     */
    private static List<String> statementsOf(String scriptText, List<String> problems) {
        List<String> statements = new ArrayList<>();
        StringBuilder pending = new StringBuilder();
        for (String line : scriptText.split("\\R")) {
            if (isCommentLine(line)) {
                if (!pending.toString().trim().isEmpty()) {
                    problems.add("a comment line inside a statement: " + line);
                }
                continue;
            }
            pending.append(line).append('\n');
            int end = pending.indexOf(";");
            while (end >= 0) {
                addStatement(statements, pending.substring(0, end));
                pending.delete(0, end + 1);
                end = pending.indexOf(";");
            }
        }
        addStatement(statements, pending.toString());
        return statements;
    }

    private static void addStatement(List<String> statements, String text) {
        String collapsed = text.trim().replaceAll("\\s+", " ");
        if (!collapsed.isEmpty()) {
            statements.add(collapsed);
        }
    }

    /**
     * Lists what is wrong with the script. An empty list means every statement
     * is one of these: the first, SET @userId = '<user id>'; USE ShaTuDB; a
     * DELETE FROM an account or progress table WHERE UserId = @userId; or such a
     * DELETE WHERE SessionId IN (SELECT Id FROM TutoringSession WHERE UserId =
     * @userId). Nothing else is allowed.
     */
    private static List<String> problemsIn(String scriptText) {
        List<String> problems = new ArrayList<>();

        String upper = scriptText.toUpperCase(Locale.ROOT);
        if (upper.contains("TRUNCATE")) {
            problems.add("the file contains TRUNCATE, which empties a table for every user");
        }
        if (upper.contains("FOREIGN_KEY_CHECKS")) {
            problems.add("the file contains FOREIGN_KEY_CHECKS, but foreign keys must stay on");
        }

        List<String> statements = statementsOf(scriptText, problems);
        if (statements.isEmpty() || !SET_USER.matcher(statements.get(0)).matches()) {
            problems.add("the first statement must be SET @userId = '<user id>', "
                    + "with no quote and no backslash in the id");
        }

        for (int i = 1; i < statements.size(); i++) {
            String statement = statements.get(i);
            if (statement.equals(USE_DATABASE)) {
                continue;
            }
            Matcher byUser = DELETE_BY_USER.matcher(statement);
            Matcher bySession = DELETE_BY_SESSION.matcher(statement);
            String table = null;
            if (byUser.matches()) {
                table = byUser.group(1);
            } else if (bySession.matches()) {
                table = bySession.group(1);
            }
            if (statement.startsWith("SET ")) {
                problems.add("only the first statement may be a SET: " + statement);
            } else if (table == null) {
                problems.add("not an allowed statement: " + statement);
            } else if (!isUserTable(table)) {
                problems.add("deletes from " + table + ", which is not an account or progress table");
            }
        }
        return problems;
    }

    /**
     * The statements of the script, after the file check has passed. The database
     * test runs these and nothing else, so what runs is what was checked.
     */
    private static List<String> checkedStatements(String scriptText) {
        List<String> problems = problemsIn(scriptText);
        assertTrue(problems.isEmpty(), "Not run, the file check failed: " + String.join("; ", problems));
        return statementsOf(scriptText, new ArrayList<>());
    }

    private static boolean isUserTable(String table) {
        return USER_TABLES.stream().anyMatch(t -> t.equalsIgnoreCase(table));
    }

    private static List<String> allTables() {
        List<String> tables = new ArrayList<>(USER_TABLES);
        tables.addAll(CONTENT_TABLES);
        return tables;
    }

    /** A copy of ALLOWED_SCRIPT with one line replaced. */
    private static String replacingLine(String line, String replacement) {
        assertTrue(ALLOWED_SCRIPT.contains(line + "\n"), "ALLOWED_SCRIPT has no line: " + line);
        return ALLOWED_SCRIPT.replace(line + "\n", replacement + "\n");
    }

    /** Edited copies of ALLOWED_SCRIPT, each of which the file check has to reject. */
    private static Map<String, String> editedScripts() {
        final String setLine = "SET @userId = 'someone@example.test';";
        final String student = "DELETE FROM Student WHERE UserId = @userId;";
        final String account = "DELETE FROM Account WHERE UserId = @userId;";
        final String loginHistory = "DELETE FROM LoginHistory WHERE UserId = @userId;";
        final String pendingTask = "DELETE FROM PendingTask WHERE SessionId IN "
                + "(SELECT Id FROM TutoringSession WHERE UserId = @userId);";
        final String pendingStep = "DELETE FROM PendingStep WHERE SessionId IN "
                + "(SELECT Id FROM TutoringSession WHERE UserId = @userId);";

        Map<String, String> edited = new LinkedHashMap<>();
        edited.put("UserId <> @userId", replacingLine(student, "DELETE FROM Student WHERE UserId <> @userId;"));
        edited.put("UserId = @userId OR 1 = 1",
                replacingLine(account, "DELETE FROM Account WHERE UserId = @userId OR 1 = 1;"));
        edited.put("@userId IS NOT NULL",
                replacingLine(loginHistory, "DELETE FROM LoginHistory WHERE @userId IS NOT NULL;"));
        edited.put("SessionId NOT IN (...)", replacingLine(pendingTask, "DELETE FROM PendingTask WHERE SessionId "
                + "NOT IN (SELECT Id FROM TutoringSession WHERE UserId = @userId);"));
        edited.put("the sessions of every other user", replacingLine(pendingStep, "DELETE FROM PendingStep WHERE "
                + "SessionId IN (SELECT Id FROM TutoringSession WHERE UserId <> @userId);"));
        edited.put("a TRUNCATE", ALLOWED_SCRIPT + "TRUNCATE TABLE Assessment;\n");
        edited.put("a FOREIGN_KEY_CHECKS line",
                replacingLine("USE ShaTuDB;", "USE ShaTuDB;\nSET FOREIGN_KEY_CHECKS = 0;"));
        edited.put("a second SET line", replacingLine("USE ShaTuDB;", "USE ShaTuDB;\nSET @userId = 'other@example.test';"));
        edited.put("a DELETE with no WHERE", replacingLine(student, "DELETE FROM Student;"));
        edited.put("a course content table", replacingLine(student, "DELETE FROM Task WHERE UserId = @userId;"));
        edited.put("a user named in a DELETE",
                replacingLine(account, "DELETE FROM Account WHERE UserId = 'someone@example.test';"));
        edited.put("a second statement on the same line",
                replacingLine(student, "DELETE FROM Student WHERE UserId = @userId; DELETE FROM Account;"));
        edited.put("text after the condition that is not a comment",
                replacingLine(account, "DELETE FROM Account WHERE UserId = @userId --0 OR 1 = 1;"));
        edited.put("no SET line", ALLOWED_SCRIPT.replace(setLine + "\n", ""));

        // Two dashes are a comment for MySQL only when a space follows. Without it the line is
        // part of the DELETE: "@userId --1 OR 1 = 1" reads as "@userId minus -1 OR 1 = 1".
        edited.put("dashes with no space on a line of their own, before the semicolon",
                replacingLine(student, "DELETE FROM Student WHERE UserId = @userId\n--1 OR 1 = 1\n;"));
        edited.put("the same, with --+0 OR TRUE",
                replacingLine(account, "DELETE FROM Account WHERE UserId = @userId\n--+0 OR TRUE\n;"));
        edited.put("dashes and a tab on a line of their own",
                replacingLine(loginHistory, "--\tA note\n" + loginHistory));
        edited.put("a # line hiding a statement", replacingLine(student, "# DELETE FROM Student WHERE UserId = @userId;"));
        edited.put("a # comment after the condition",
                replacingLine(account, "DELETE FROM Account WHERE UserId = @userId # note\n OR 1 = 1;"));
        edited.put("a /* */ comment inside a DELETE",
                replacingLine(student, "DELETE FROM Student /* note */ WHERE UserId = @userId;"));
        edited.put("a comment line inside a DELETE",
                replacingLine(account, "DELETE FROM Account\n-- a note\nWHERE UserId = @userId;"));

        // A backslash makes MySQL read \' as part of the text, so the string goes on to the next
        // quote, which can be inside a line that looks like a comment.
        edited.put("a backslash in the user id", replacingLine(setLine, "SET @userId = 'someone@example.test\\';"));
        edited.put("a backslash that lets a comment line end the user id", replacingLine(setLine,
                "SET @userId = 'someone@example.test\\';\n-- it' ; DELETE FROM ShaTuDB.Account;"));
        return edited;
    }

    @Test
    @DisplayName("the script only deletes the rows of the one user named on its SET line")
    void scriptDeletesOnlyOneUser() throws Exception {
        List<String> problems = problemsIn(readScript());

        assertTrue(problems.isEmpty(), "deleteTestUser.sql: " + String.join("; ", problems));
    }

    @Test
    @DisplayName("the file check accepts the statements the script needs, however they are laid out")
    void fileCheckAcceptsTheAllowedStatements() {
        assertEquals(Collections.emptyList(), problemsIn(ALLOWED_SCRIPT));

        String spread = replacingLine("DELETE FROM Student WHERE UserId = @userId;",
                "DELETE   FROM Student\n    WHERE UserId   = @userId\n;");
        assertEquals(Collections.emptyList(), problemsIn(spread));

        String withComments = replacingLine("USE ShaTuDB;", "USE ShaTuDB;\n--\n-- A note.\n\n--   Another note.");
        assertEquals(Collections.emptyList(), problemsIn(withComments));
    }

    @Test
    @DisplayName("the file check rejects every edit that could reach another user's rows")
    void fileCheckRejectsEditedScripts() {
        List<String> accepted = new ArrayList<>();
        for (Map.Entry<String, String> edit : editedScripts().entrySet()) {
            assertNotEquals(ALLOWED_SCRIPT, edit.getValue(), "the edit changed nothing: " + edit.getKey());
            if (problemsIn(edit.getValue()).isEmpty()) {
                accepted.add(edit.getKey());
            }
        }
        assertTrue(accepted.isEmpty(), "the file check accepted these edited scripts: " + accepted);
    }

    @Test
    @DisplayName("the script removes one user from the 10 account and progress tables and changes nothing else")
    void scriptRemovesOnlyTheNamedUser() throws Exception {
        // Stop here if the file could reach other users' rows, before anything touches a database.
        List<String> statements = checkedStatements(readScript());

        // Run those statements, but for our own user in place of the one in the file.
        // USE ShaTuDB is left out, so the statements run in the database of this test's connection.
        Matcher named = SET_USER.matcher(statements.get(0));
        assertTrue(named.matches());
        String userInFile = named.group(1);

        List<String> toRun = new ArrayList<>(statements);
        toRun.set(0, "SET @userId = '" + USER_ID + "'");
        toRun.remove(USE_DATABASE);
        assertNotEquals(userInFile, USER_ID);
        for (String statement : toRun) {
            assertFalse(statement.contains("'" + userInFile + "'"), "still names the user of the file: " + statement);
            assertFalse(statement.startsWith("USE"), "must not change database: " + statement);
        }

        new AccountDAO(); // sets MySqlDAO.URL from ShaTu.properties
        assumeTrue(allTablesReachable(), "ShaTuDB created with setup_ShaTuDB.sql is not available");

        try {
            removeTestRows();
            addUserWithRows(OTHER_ID);
            Map<String, List<String>> before = snapshot();

            addUserWithRows(USER_ID);
            Map<String, List<String>> withUser = snapshot();
            for (String table : USER_TABLES) {
                assertTrue(withUser.get(table).size() > before.get(table).size(),
                        "the test user has no row in " + table);
            }

            try (Connection conn = DriverManager.getConnection(MySqlDAO.URL);
                    Statement stmt = conn.createStatement()) {
                for (String statement : toRun) {
                    stmt.execute(statement);
                }
            }

            Map<String, List<String>> after = snapshot();
            for (String table : allTables()) {
                assertEquals(before.get(table), after.get(table), "rows of " + table + " after the delete");
            }
        } finally {
            removeTestRows();
        }
    }

    private static boolean allTablesReachable() {
        try (Connection conn = DriverManager.getConnection(MySqlDAO.URL);
                Statement stmt = conn.createStatement()) {
            for (String table : allTables()) {
                stmt.executeQuery("SELECT 1 FROM " + table + " LIMIT 1").close();
            }
            return true;
        } catch (Exception e) {
            return false; // Not reachable, or setup_ShaTuDB.sql has not been run
        }
    }

    /** Every row of every table, as text, sorted so the order of the rows does not matter. */
    private static Map<String, List<String>> snapshot() throws SQLException {
        Map<String, List<String>> tables = new LinkedHashMap<>();
        try (Connection conn = DriverManager.getConnection(MySqlDAO.URL);
                Statement stmt = conn.createStatement()) {
            for (String table : allTables()) {
                List<String> rows = new ArrayList<>();
                try (ResultSet rs = stmt.executeQuery("SELECT * FROM " + table)) {
                    int columns = rs.getMetaData().getColumnCount();
                    while (rs.next()) {
                        StringBuilder row = new StringBuilder();
                        for (int i = 1; i <= columns; i++) {
                            row.append(rs.getString(i)).append('|');
                        }
                        rows.add(row.toString());
                    }
                }
                Collections.sort(rows);
                tables.put(table, rows);
            }
        }
        return tables;
    }

    /** Adds the user with a row in each of the 10 account and progress tables. */
    private static void addUserWithRows(String userId) throws SQLException {
        try (Connection conn = DriverManager.getConnection(MySqlDAO.URL);
                Statement stmt = conn.createStatement()) {
            String user = "'" + userId + "'";
            stmt.executeUpdate("INSERT INTO Account (UserId, Password, FirstName, LastName, Question, Answer, IsStudent) "
                    + "VALUES (" + user + ", 'pw', 'Test', 'User', 0, 'a', 1)");
            stmt.executeUpdate("INSERT INTO Student (UserId, FirstName, LastName) VALUES (" + user + ", 'Test', 'User')");
            stmt.executeUpdate("INSERT INTO StudentModel (UserId, ScaffoldLevel) VALUES (" + user + ", 'LOW')");
            stmt.executeUpdate("INSERT INTO DeveloperMode (UserId, IsEnabled, TutoringMode) VALUES (" + user
                    + ", 1, 'DO_ONE')");
            stmt.executeUpdate("INSERT INTO LoginHistory (UserId, LogoutTime, LoginTime) VALUES (" + user
                    + ", NULL, CURRENT_TIMESTAMP)");
            stmt.executeUpdate("INSERT INTO Assessment (UserId, KnowledgeComponentId, AssessmentLevel, Exposures, "
                    + "Successes, Hints) VALUES (" + user + ", 100, 'LOW', 1, 1, 0)");
            stmt.executeUpdate("INSERT INTO CompletedStep (UserId, UnitId, TaskId, StepId, StepSubType, TutoringMode) "
                    + "VALUES (" + user + ", 0, 10, 1, 'ENCODE_ASCII', 'SEE_ONE')");

            int sessionId = insertAndGetId(stmt, "INSERT INTO TutoringSession (UserId, SecurityToken, IsActive, "
                    + "StartDate, CourseId, UnitId, ProblemId) VALUES (" + user + ", 'token', 1, CURRENT_TIMESTAMP, 1, 0, 1)");
            int pendingStepId = insertAndGetId(stmt, "INSERT INTO PendingStep (SessionId, StepId, CurrentHintIndex) "
                    + "VALUES (" + sessionId + ", 1, 0)");
            stmt.executeUpdate("INSERT INTO PendingTask (SessionId, TaskId, PendingStepId) VALUES (" + sessionId
                    + ", 10, " + pendingStepId + ")");
        }
    }

    private static int insertAndGetId(Statement stmt, String sql) throws SQLException {
        stmt.executeUpdate(sql, Statement.RETURN_GENERATED_KEYS);
        try (ResultSet keys = stmt.getGeneratedKeys()) {
            keys.next();
            return keys.getInt(1);
        }
    }

    /** Removes every row this test made, whatever state the test stopped in. */
    private static void removeTestRows() throws SQLException {
        try (Connection conn = DriverManager.getConnection(MySqlDAO.URL);
                Statement stmt = conn.createStatement()) {
            for (String userId : Arrays.asList(USER_ID, OTHER_ID)) {
                String user = "'" + userId + "'";
                String sessions = "(SELECT Id FROM TutoringSession WHERE UserId = " + user + ")";
                stmt.executeUpdate("DELETE FROM PendingTask WHERE SessionId IN " + sessions);
                stmt.executeUpdate("DELETE FROM PendingStep WHERE SessionId IN " + sessions);
                stmt.executeUpdate("DELETE FROM TutoringSession WHERE UserId = " + user);
                stmt.executeUpdate("DELETE FROM CompletedStep WHERE UserId = " + user);
                stmt.executeUpdate("DELETE FROM Assessment WHERE UserId = " + user);
                stmt.executeUpdate("DELETE FROM DeveloperMode WHERE UserId = " + user);
                stmt.executeUpdate("DELETE FROM LoginHistory WHERE UserId = " + user);
                stmt.executeUpdate("DELETE FROM StudentModel WHERE UserId = " + user);
                stmt.executeUpdate("DELETE FROM Student WHERE UserId = " + user);
                stmt.executeUpdate("DELETE FROM Account WHERE UserId = " + user);
            }
        }
    }
}
