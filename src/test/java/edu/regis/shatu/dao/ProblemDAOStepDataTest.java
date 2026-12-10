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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

import edu.regis.shatu.err.InconsistentDBException;
import edu.regis.shatu.model.Task;
import edu.regis.shatu.model.aol.BitOpStep;
import edu.regis.shatu.model.aol.Problem;
import edu.regis.shatu.model.aol.RotateStep;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.steps.AddOneStep;
import edu.regis.shatu.model.steps.BitShiftStep;
import edu.regis.shatu.model.steps.ChoiceFunctionStep;
import edu.regis.shatu.model.steps.CompressRoundStep;
import edu.regis.shatu.model.steps.EncodeAsciiStep;
import edu.regis.shatu.model.steps.MajorityStep;
import edu.regis.shatu.model.steps.MessageLenStep;
import edu.regis.shatu.model.steps.Pad0Step;
import edu.regis.shatu.model.steps.PrepScheduleStep;
import edu.regis.shatu.model.steps.ShaOneStep;
import edu.regis.shatu.model.steps.ShaZeroStep;
import edu.regis.shatu.model.steps.Step;

/**
 * Checks the data ProblemDAO loads for the steps of a problem: that every
 * practice step of the seeded course gets its question, that each task has the
 * knowledge components its steps exercise, and that a step type with no loader
 * is an error and not an empty question.
 */
@DisplayName("ProblemDAO step data")
class ProblemDAOStepDataTest {

    private static final Gson GSON = new Gson();
    private static final String MESSAGE = "Regis Computer Science Rocks!";

    /** The knowledge component each task of the seeded course exercises (setup_ShaTuDB.sql). */
    private static final Map<Integer, Integer> KNOWLEDGE_COMPONENT_OF_TASK = Map.ofEntries(
            Map.entry(0, 0), Map.entry(10, 100), Map.entry(20, 110), Map.entry(30, 120), Map.entry(40, 130),
            Map.entry(50, 140), Map.entry(60, 150), Map.entry(70, 160), Map.entry(80, 170), Map.entry(90, 180),
            Map.entry(100, 190), Map.entry(110, 210), Map.entry(120, 200), Map.entry(130, 100),
            Map.entry(140, 230), Map.entry(230, 240), Map.entry(240, 220));

    /** Calls the private method that loads the data of a step, which needs no database for a practice step. */
    private static String extract(StepSubType type, String message, int sequenceIndex) throws Throwable {
        Method method = ProblemDAO.class.getDeclaredMethod("extractStepSubTypeData",
                StepSubType.class, int.class, String.class, int.class, Connection.class);
        method.setAccessible(true);

        try {
            return (String) method.invoke(new ProblemDAO(), type, 0, message, sequenceIndex, null);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    // ---------------------------------------------------- without a database

    @Test
    @DisplayName("every practice step type used in the course loads a question, none is empty")
    void everyPracticeTypeLoadsAQuestion() throws Throwable {
        for (StepSubType type : new StepSubType[]{StepSubType.ENCODE_ASCII, StepSubType.ADD_ONE_BIT,
            StepSubType.PAD_ZEROS, StepSubType.ADD_MSG_LENGTH, StepSubType.PREPARE_SCHEDULE,
            StepSubType.INITIALIZE_VARS, StepSubType.COMPRESS_ROUND, StepSubType.ROTATE_BITS,
            StepSubType.SHIFT_BITS, StepSubType.XOR_BITS, StepSubType.ADD_BITS, StepSubType.CHOICE_FUNCTION,
            StepSubType.MAJORITY_FUNCTION, StepSubType.SHA_ZERO, StepSubType.SHA_ONE}) {

            String data = extract(type, MESSAGE, 0);

            assertNotNull(data, type.name());
            assertTrue(data.startsWith("{") && data.endsWith("}"), type.name() + " has no question: '" + data + "'");
        }
    }

    @Test
    @DisplayName("a step type that can't be a saved practice step is an error that names the type")
    void unsupportedTypeIsAnError() {
        for (StepSubType type : new StepSubType[]{StepSubType.GUI_ACTION, StepSubType.ENCODE_BINARY,
            StepSubType.ENCODE_HEX, StepSubType.STEP_COMPLETION_REPLY, StepSubType.REQUEST_HINT}) {

            InconsistentDBException error = assertThrows(InconsistentDBException.class,
                    () -> extract(type, MESSAGE, 0), type.name());

            assertTrue(error.getMessage().contains("No data loader for step type " + type.name()), error.getMessage());
        }
    }

    @Test
    @DisplayName("a practice step of a problem with no message is an error that says so")
    void missingMessageIsAnError() {
        for (StepSubType type : new StepSubType[]{StepSubType.ENCODE_ASCII, StepSubType.ADD_ONE_BIT,
            StepSubType.PAD_ZEROS, StepSubType.ADD_MSG_LENGTH, StepSubType.SHA_ZERO, StepSubType.COMPRESS_ROUND}) {

            for (String message : new String[]{null, ""}) {
                InconsistentDBException error = assertThrows(InconsistentDBException.class,
                        () -> extract(type, message, 0), type.name());

                assertTrue(error.getMessage().contains(type.name()), error.getMessage());
                assertTrue(error.getMessage().contains("message"), error.getMessage());
            }
        }
    }

    @Test
    @DisplayName("a saved question loads with the same data every time")
    void sameDataEveryTime() throws Throwable {
        for (StepSubType type : new StepSubType[]{StepSubType.ENCODE_ASCII, StepSubType.PAD_ZEROS,
            StepSubType.CHOICE_FUNCTION, StepSubType.COMPRESS_ROUND}) {

            assertEquals(extract(type, MESSAGE, 1), extract(type, MESSAGE, 1), type.name());
        }
    }

    // ----------------------------------------------------- with the seeded database

    private Problem loadSeededProblem() throws Exception {
        ProblemDAO dao = new ProblemDAO(); // Sets MySqlDAO.URL
        Connection connection;

        try {
            connection = DriverManager.getConnection(MySqlDAO.URL);
        } catch (Exception ex) {
            connection = null;
        }
        assumeTrue(connection != null, "ShaTuDB is not available");

        try (Connection conn = connection) {
            return dao.retrieve(1, conn);
        }
    }

    private static Class<?> stepClassOf(StepSubType type) {
        switch (type) {
            case ENCODE_ASCII: return EncodeAsciiStep.class;
            case ADD_ONE_BIT: return AddOneStep.class;
            case PAD_ZEROS: return Pad0Step.class;
            case ADD_MSG_LENGTH: return MessageLenStep.class;
            case PREPARE_SCHEDULE: return PrepScheduleStep.class;
            case COMPRESS_ROUND: return CompressRoundStep.class;
            case ROTATE_BITS: return RotateStep.class;
            case SHIFT_BITS: return BitShiftStep.class;
            case XOR_BITS:
            case ADD_BITS: return BitOpStep.class;
            case CHOICE_FUNCTION: return ChoiceFunctionStep.class;
            case MAJORITY_FUNCTION: return MajorityStep.class;
            case SHA_ZERO: return ShaZeroStep.class;
            case SHA_ONE: return ShaOneStep.class;
            default: return null; // The welcome message and the initial variables are checked on their own
        }
    }

    @Test
    @DisplayName("every step of the seeded course loads data its step class can read")
    void everySeededStepHasData() throws Exception {
        Problem problem = loadSeededProblem();
        int steps = 0;

        for (Task task : problem.getTasks()) {
            for (Step step : task.getSteps()) {
                steps++;
                String where = "task " + task.getId() + " step " + step.getId() + " " + step.getSubType();

                assertNotNull(step.getData(), where);
                assertFalse(step.getData().isBlank(), where + " has no question");

                Class<?> stepClass = stepClassOf(step.getSubType());
                if (stepClass != null) {
                    assertNotNull(GSON.fromJson(step.getData(), stepClass), where + " can't be read as " + stepClass.getSimpleName());
                }
            }
        }

        assertTrue(steps >= 18, "only " + steps + " steps were loaded");
    }

    @Test
    @DisplayName("a task loads the knowledge components its steps exercise")
    void tasksHaveTheirKnowledgeComponents() throws Exception {
        Problem problem = loadSeededProblem();

        for (Task task : problem.getTasks()) {
            Integer expected = KNOWLEDGE_COMPONENT_OF_TASK.get(task.getId());

            assertNotNull(expected, "unexpected task " + task.getId());
            assertEquals(List.of(expected), new ArrayList<>(task.getExercisedComponentIds()),
                    "task " + task.getId() + " " + task.getTitle());

            for (Step step : task.getSteps()) {
                assertEquals(List.of(expected), new ArrayList<>(step.getExercisedComponentIds()),
                        "step " + step.getId() + " of task " + task.getId());
            }
        }
    }

    @Test
    @DisplayName("the steps of a task are in sequence and each has its own question")
    void stepsAreInSequenceWithDifferentQuestions() throws Exception {
        Task choice = loadSeededProblem().findTaskById(110);

        assertEquals(List.of(110, 111, 112), choice.getSteps().stream().map(Step::getId).toList());
        assertEquals(List.of(0, 1, 2), choice.getSteps().stream().map(Step::getSequenceIndex).toList());
        assertEquals(3, choice.getSteps().stream().map(Step::getData).distinct().count(),
                "each step of the task needs its own question");
    }

    @Test
    @DisplayName("the seeded question loads with the same data as the same step built directly")
    void seededQuestionMatchesTheLoader() throws Exception {
        Problem problem = loadSeededProblem();
        Step first = problem.findTaskById(110).getSteps().get(0);
        Step second = problem.findTaskById(110).getSteps().get(1);

        assertEquals(SavedQuestions.load(StepSubType.CHOICE_FUNCTION, problem.getMessageToHash(), 0, GSON), first.getData());
        assertEquals(SavedQuestions.load(StepSubType.CHOICE_FUNCTION, problem.getMessageToHash(), 1, GSON), second.getData());
        assertEquals(MESSAGE, problem.getMessageToHash());
    }
}
