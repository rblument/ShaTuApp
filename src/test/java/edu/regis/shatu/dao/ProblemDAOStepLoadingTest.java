package edu.regis.shatu.dao;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;
import edu.regis.shatu.model.Task;
import edu.regis.shatu.model.aol.Problem;
import edu.regis.shatu.model.steps.EncodeAsciiStep;
import edu.regis.shatu.model.steps.MessageLenStep;
import edu.regis.shatu.model.steps.Pad0Step;

class ProblemDAOStepLoadingTest {
    @Test
    void seededProblemLoadsOrderedStepsAndTheirKnowledgeComponents() throws Exception {
        try (Connection connection = openSeededDatabase()) {
            Problem problem = new ProblemDAO().retrieve(1, connection);
            assertEquals("Regis Computer Science Rocks!", problem.getMessageToHash());
            Task welcome = problem.findTaskBySequence(0);
            Task ascii = problem.findTaskBySequence(1);
            assertEquals(0, welcome.getSteps().get(0).getId());
            assertEquals(10, ascii.getId());
            assertEquals(1, ascii.getSteps().get(0).getId());
            assertEquals(100, ascii.getExercisedComponentIds().get(0).intValue());
            assertEquals(100, ascii.getSteps().get(0).getExercisedComponentIds().get(0).intValue());

            Gson gson = new Gson();
            EncodeAsciiStep encoded = gson.fromJson(ascii.getSteps().get(0).getData(), EncodeAsciiStep.class);
            assertEquals(problem.getMessageToHash(), encoded.getQuestion());
            assertEquals(8 * problem.getMessageToHash().length(), encoded.getResult().length());

            Task pad = problem.findTaskBySequence(3);
            Pad0Step padding = gson.fromJson(pad.getSteps().get(0).getData(), Pad0Step.class);
            assertEquals(problem.getMessageToHash(), padding.getQuestion());
            assertEquals("215", padding.getResult());
            Task length = problem.findTaskBySequence(4);
            MessageLenStep lengthStep = gson.fromJson(length.getSteps().get(0).getData(), MessageLenStep.class);
            assertEquals(problem.getMessageToHash(), lengthStep.getQuestion());
            assertEquals(64, lengthStep.getLengthBits64().length());
        }
    }

    private Connection openSeededDatabase() throws Exception {
        Connection connection;
        try {
            connection = DriverManager.getConnection(MySqlDAO.URL);
        } catch (Exception ex) {
            connection = null;
        }
        assumeTrue(connection != null, "ShaTuDB is not available");
        return connection;
    }
}
