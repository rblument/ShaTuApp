package edu.regis.shatu.objectives;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;
import edu.regis.shatu.model.Account;
import edu.regis.shatu.model.KnowledgeComponentKind;
import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.Student;
import edu.regis.shatu.model.aol.ProblemType;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.steps.CompressRoundStep;
import edu.regis.shatu.svc.TutorReply;

class CompressRoundTest {
    private final Gson gson = new Gson();

    private static class CapturingObjective extends CompressRound {
        CompressRoundStep example;
        String expected, actual;

        CapturingObjective(Random random) {
            super(new Student(new Account("test@regis.edu")), random);
        }

        @Override
        public TutorReply genericExample(Object step, StepSubType subType, ProblemType type,
                KnowledgeComponentKind kind, String description) {
            example = (CompressRoundStep) step;
            return new TutorReply(":Success");
        }

        @Override
        public TutorReply genericComplete(String correctAnswer, String studentAnswer, KnowledgeComponentKind kind) {
            expected = correctAnswer;
            actual = studentAnswer;
            return new TutorReply(":Success");
        }
    }

    @Test
    void firstRoundOfAbcMatchesReferenceTemporaryWords() {
        CapturingObjective objective = new CapturingObjective(new Random() {
            @Override public int nextInt() { return 0x61626380; }
        });
        objective.example(null, null);
        assertArrayEquals(new String[] {"54da50e8", "08909ae5"},
                CompressRound.temporaryWords(objective.example));
    }

    @Test
    void studentMustSupplyBothTemporaryWords() {
        CapturingObjective objective = new CapturingObjective(new Random(4));
        objective.example(null, null);
        CompressRoundStep step = objective.example;
        String[] expected = CompressRound.temporaryWords(step);
        StepCompletion completion = new StepCompletion(step, gson.toJson(step));

        objective.completeStep(completion);
        assertNotEquals(objective.expected, objective.actual);

        step.setStudentT1("0x" + expected[0].toUpperCase());
        step.setStudentT2(expected[1].toUpperCase());
        completion = new StepCompletion(step, gson.toJson(step));
        objective.completeStep(completion);
        assertEquals(objective.expected, objective.actual);

        step.setStudentT2("ffffffff");
        completion = new StepCompletion(step, gson.toJson(step));
        objective.completeStep(completion);
        assertNotEquals(objective.expected, objective.actual);
    }
}
