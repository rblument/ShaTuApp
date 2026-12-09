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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

import edu.regis.shatu.dao.MySqlDAO;
import edu.regis.shatu.dao.SessionDAO;
import edu.regis.shatu.model.Account;
import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.Task;
import edu.regis.shatu.model.TutoringSession;
import edu.regis.shatu.model.aol.BitOpStep;
import edu.regis.shatu.model.aol.PendingTask;
import edu.regis.shatu.model.aol.ProblemType;
import edu.regis.shatu.model.steps.ChoiceFunctionStep;
import edu.regis.shatu.model.steps.EncodeAsciiStep;
import edu.regis.shatu.model.steps.Step;
import edu.regis.shatu.model.steps.StepCompletionReply;
import edu.regis.shatu.model.steps.ShaOneStep;

/**
 * Drives the real tutor, through ShaTuTutor.request() like the GUI does, to
 * check how a student moves through the course: forward when the pending task
 * is mastered, not at all when an earlier task is practiced again, one step at
 * a time through a task with several steps, and back to the saved place after
 * signing in again.
 *
 * Needs a ShaTuDB created with setup_ShaTuDB.sql, otherwise the tests are
 * skipped.
 */
@DisplayName("Lesson progression through the tutor")
class LessonProgressTutorTest {

    private static final String USER_ID = "lesson-progress-test@regis.edu";
    private static final String PASSWORD = "pw";

    // Task ids of the seeded course (setup_ShaTuDB.sql)
    private static final int WELCOME = 0;
    private static final int ASCII = 10;
    private static final int ADD_ONE = 20;
    private static final int CHOICE = 110;
    private static final int MAJORITY = 120;
    private static final int SHA_ONE = 230;
    private static final int ADD_BITS = 240;

    /** Correct answers needed before the student model says a task is mastered. */
    private static final int ANSWERS_TO_MASTER = 4;

    private final Gson gson = new Gson();
    private ShaTuTutor tutor;
    private String token;

    /** Where a student is in the course: the saved task and step. */
    private record Position(int taskId, int stepId) {
    }

    @BeforeEach
    void createStudent() {
        tutor = new ShaTuTutor();

        boolean ready = false;
        try {
            cleanUp();
            ready = "Created".equals(tutor.createAccount(
                    gson.toJson(new Account(USER_ID, PASSWORD, "Lesson", "Tester", 0, "answer"))).getStatus());
        } catch (Exception | Error e) {
            // No database
        }
        assumeTrue(ready, "ShaTuDB is not available");

        token = signIn().getSecurityToken();
    }

    /** Removes the test student from every table, with or without cascading foreign keys. */
    @AfterEach
    void cleanUp() {
        if (MySqlDAO.URL == null) {
            return;
        }
        String[] deletes = {
            "DELETE FROM PendingStep WHERE SessionId IN (SELECT Id FROM TutoringSession WHERE UserId = ?)",
            "DELETE FROM PendingTask WHERE SessionId IN (SELECT Id FROM TutoringSession WHERE UserId = ?)",
            "DELETE FROM TutoringSession WHERE UserId = ?",
            "DELETE FROM CompletedStep WHERE UserId = ?",
            "DELETE FROM Assessment WHERE UserId = ?",
            "DELETE FROM LoginHistory WHERE UserId = ?",
            "DELETE FROM DeveloperMode WHERE UserId = ?",
            "DELETE FROM StudentModel WHERE UserId = ?",
            "DELETE FROM Student WHERE UserId = ?",
            "DELETE FROM Account WHERE UserId = ?"};

        try (Connection conn = DriverManager.getConnection(MySqlDAO.URL)) {
            for (String sql : deletes) {
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, USER_ID);
                    stmt.executeUpdate();
                } catch (Exception e) {
                    // The table doesn't exist in an older database
                }
            }
        } catch (Exception e) {
            // Database unavailable, in which case the tests were skipped
        }
    }

    // ------------------------------------------------------------------ helpers

    private ClientRequest request(ServerRequestType type, String data) {
        ClientRequest request = new ClientRequest(type);
        request.setUserId(USER_ID);
        request.setSecurityToken(token);
        request.setData(data);
        return request;
    }

    /** Sign in with a new tutor, as when the app is started again. */
    private TutoringSession signIn() {
        ClientRequest request = new ClientRequest(ServerRequestType.SIGN_IN);
        request.setData(gson.toJson(new Account(USER_ID, PASSWORD)));

        TutorReply reply = new ShaTuTutor().request(request);

        assertEquals("Authenticated", reply.getStatus(), reply.getErrorMessage());
        return gson.fromJson(reply.getData(), TutoringSession.class);
    }

    private Position position() {
        PendingTask pending = signIn().currentTask();

        return new Position(pending.getTask().getId(), pending.getCurrentStep().getStep().getId());
    }

    private TutorReply complete(StepCompletion completion) {
        return tutor.request(request(ServerRequestType.COMPLETED_STEP, gson.toJson(completion)));
    }

    private StepCompletion acknowledgeWelcome() {
        Step welcome = signIn().getProblem().findTaskById(WELCOME).getSteps().get(0);

        return new StepCompletion(welcome, null);
    }

    private StepCompletion asciiAnswer(boolean correct) {
        Step step = signIn().getProblem().findTaskById(ASCII).getSteps().get(0);
        EncodeAsciiStep question = gson.fromJson(step.getData(), EncodeAsciiStep.class);

        question.setAscii(correct ? question.getResult() : "0");
        return new StepCompletion(step, gson.toJson(question));
    }

    private StepCompletion choiceAnswer(Position position) {
        Step step = signIn().getProblem().findTaskById(position.taskId()).findStepById(position.stepId());
        ChoiceFunctionStep question = gson.fromJson(step.getData(), ChoiceFunctionStep.class);

        assertNotNull(question, "the saved question for step " + position.stepId() + " is missing");
        // The saved question holds the correct answer in its result
        return new StepCompletion(step, gson.toJson(question));
    }

    private StepCompletion shaOneAnswer() {
        Step step = signIn().getProblem().findTaskById(SHA_ONE).getSteps().get(0);
        ShaOneStep question = gson.fromJson(step.getData(), ShaOneStep.class);

        assertNotNull(question, "the saved question for SHA Sum 1 is missing");
        return new StepCompletion(step, gson.toJson(question));
    }

    private StepCompletion addBitsAnswer() {
        Step step = signIn().getProblem().findTaskById(ADD_BITS).getSteps().get(0);
        BitOpStep question = gson.fromJson(step.getData(), BitOpStep.class);

        assertNotNull(question, "the saved question for Add Bits is missing");
        return new StepCompletion(step, gson.toJson(question));
    }

    /** Move the saved place to the given task and step, as if the student had worked up to it. */
    private void startAt(int taskId, int stepId) throws Exception {
        int sessionId = signIn().getId();

        ((SessionDAO) ServiceFactory.findSessionSvc()).updatePendingTask(sessionId, position().taskId(), taskId, stepId);
        assertEquals(new Position(taskId, stepId), position());
    }

    private void moveToAddOne() {
        complete(acknowledgeWelcome());
        assertEquals(ASCII, position().taskId());
        complete(asciiAnswer(true));
        assertEquals(new Position(ADD_ONE, 2), position());
    }

    private static boolean isCompletionReply(TutorReply reply, Gson gson) {
        PendingTask task = gson.fromJson(reply.getData(), PendingTask.class);

        return task != null && task.getTask().getType() == ProblemType.STEP_COMPLETION_REPLY;
    }

    // ------------------------------------------------------------------- tests

    @Test
    @DisplayName("a new student starts at the welcome message")
    void startsAtTheWelcome() {
        assertEquals(new Position(WELCOME, 0), position());
    }

    @Test
    @DisplayName("acknowledging the welcome moves the student to Encode ASCII, and it's saved")
    void welcomeMovesToEncodeAscii() {
        TutorReply reply = complete(acknowledgeWelcome());

        assertEquals(":Success", reply.getStatus(), reply.getErrorMessage());
        assertEquals(ASCII, gson.fromJson(reply.getData(), PendingTask.class).getTask().getId());
        assertEquals(new Position(ASCII, 1), position());
    }

    @Test
    @DisplayName("a correct answer to the pending task moves the student to the next task")
    void correctAnswerMovesToTheNextTask() {
        moveToAddOne();

        assertEquals(ADD_ONE, position().taskId());
    }

    @Test
    @DisplayName("a wrong answer to the pending task leaves the student where they are")
    void wrongAnswerDoesNotMove() {
        complete(acknowledgeWelcome());

        TutorReply reply = complete(asciiAnswer(false));

        assertTrue(isCompletionReply(reply, gson), "a wrong answer gets a completion reply");
        assertEquals(new Position(ASCII, 1), position());
    }

    @Test
    @DisplayName("practicing an earlier task again does not skip the task the student is on")
    void repeatingAnEarlierTaskDoesNotMoveTheStudent() {
        moveToAddOne();

        // Back to Encode ASCII, which is already done. Do it enough times to be mastered.
        for (int i = 0; i < ANSWERS_TO_MASTER + 1; i++) {
            TutorReply reply = complete(asciiAnswer(true));

            assertEquals(":Success", reply.getStatus(), reply.getErrorMessage());
            assertTrue(isCompletionReply(reply, gson), "answer " + (i + 1) + " should get a completion reply");
            assertEquals(new Position(ADD_ONE, 2), position(), "moved after answer " + (i + 1));
        }
    }

    @Test
    @DisplayName("practicing a task that is further ahead does not skip the task the student is on")
    void practicingATaskAheadDoesNotMoveTheStudent() {
        moveToAddOne();

        for (int i = 0; i < ANSWERS_TO_MASTER; i++) {
            complete(shaOneAnswer());
        }

        assertEquals(new Position(ADD_ONE, 2), position());
    }

    @Test
    @DisplayName("the same welcome acknowledgement sent again does not skip a task")
    void welcomeSentAgainDoesNotMove() {
        moveToAddOne();

        TutorReply reply = complete(acknowledgeWelcome());

        assertEquals(":Success", reply.getStatus(), reply.getErrorMessage());
        assertEquals(new Position(ADD_ONE, 2), position());
    }

    @Test
    @DisplayName("signing in again partway through the course resumes the saved task with its question")
    void signingBackInResumesTheSavedTask() {
        moveToAddOne();

        // A new tutor, as after restarting the app
        PendingTask pending = signIn().currentTask();

        assertEquals(ADD_ONE, pending.getTask().getId());
        assertEquals(2, pending.getCurrentStep().getStep().getId());
        assertFalse(pending.getCurrentStep().getStep().getData() == null
                || pending.getCurrentStep().getStep().getData().isBlank(), "the saved question has no data");
    }

    @Test
    @DisplayName("signing in again after practicing an earlier task still resumes the task the student is on")
    void signingBackInAfterRepeatingResumesTheSameTask() {
        moveToAddOne();
        complete(asciiAnswer(true));

        assertEquals(new Position(ADD_ONE, 2), position());
    }

    @Test
    @DisplayName("a task with several steps is finished only after all its steps, one step at a time")
    void severalStepsAreFinishedBeforeTheNextTask() throws Exception {
        startAt(CHOICE, 110);

        // Master the first step: the student moves to the task's second step, not the next task
        for (int i = 0; i < ANSWERS_TO_MASTER; i++) {
            assertEquals(new Position(CHOICE, 110), position(), "left the first step early, after answer " + i);
            TutorReply reply = complete(choiceAnswer(position()));
            assertEquals(":Success", reply.getStatus(), reply.getErrorMessage());
        }
        assertEquals(new Position(CHOICE, 111), position());
        assertSavedQuestionIsLoaded();

        // Second step, then the third
        complete(choiceAnswer(position()));
        assertEquals(new Position(CHOICE, 112), position());
        assertSavedQuestionIsLoaded();

        // Only after the last step does the student move to the next task
        complete(choiceAnswer(position()));
        assertEquals(new Position(MAJORITY, 120), position());
    }

    @Test
    @DisplayName("signing in again between the steps of a task resumes the step the student is on")
    void signingBackInBetweenStepsResumesTheStep() throws Exception {
        startAt(CHOICE, 111);

        assertEquals(new Position(CHOICE, 111), position());
        assertSavedQuestionIsLoaded();
    }

    @Test
    @DisplayName("at the last step of the course the student stays where they are")
    void endOfTheCourseStaysPut() throws Exception {
        startAt(ADD_BITS, ADD_BITS);

        for (int i = 0; i < ANSWERS_TO_MASTER + 1; i++) {
            TutorReply reply = complete(addBitsAnswer());

            assertEquals(":Success", reply.getStatus(), reply.getErrorMessage());
        }

        assertEquals(new Position(ADD_BITS, ADD_BITS), position());
    }

    @Test
    @DisplayName("moving to the next task gives the tutoring mode of that task, not of the one just finished")
    void nextTaskGetsItsOwnTutoringMode() {
        complete(acknowledgeWelcome());

        TutorReply reply = complete(asciiAnswer(true));

        // Add One Bit has never been practiced, so the student watches first
        assertEquals(edu.regis.shatu.model.aol.TutoringMode.SEE_ONE, reply.getTutoringMode());
    }

    private void assertSavedQuestionIsLoaded() {
        PendingTask pending = signIn().currentTask();
        String data = pending.getCurrentStep().getStep().getData();

        assertFalse(data == null || data.isBlank(), "the saved question has no data");
        assertNotEquals(StepCompletionReply.class.getSimpleName(), pending.getTask().getType().name());

        Task task = pending.getTask();
        assertNotNull(task.findStepById(pending.getCurrentStep().getStep().getId()));
    }
}
