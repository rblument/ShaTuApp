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

    /** Grades with the real genericComplete, which only the database part of it needs, replaced. */
    private static String gradedAs(CapturingObjective objective, CompressRoundStep step) {
        objective.completeStep(new StepCompletion(step, new Gson().toJson(step)));
        return objective.expected.equals(objective.actual) ? "correct" : "wrong";
    }

    @Test
    void exampleHasTheInputsAndTheExpectedOutputsOfRoundZero() {
        CapturingObjective objective = new CapturingObjective(new Random(11));
        objective.example(null, null);
        CompressRoundStep step = objective.example;

        assertTrue(step.hasFirstRoundInputs());
        assertEquals(0x428a2f98, step.getRoundConstant());
        assertEquals(CompressRoundStep.toHex(step.calculateT1()), step.getExpectedT1());
        assertEquals(CompressRoundStep.toHex(step.calculateT2()), step.getExpectedT2());
        assertNull(step.getStudentT1());
    }

    @Test
    void aKnownRoundIsCalculatedCorrectly() {
        // Round 0 of "abc": the first schedule word is the message with its padding bit, 0x61626380
        CompressRoundStep abc = CompressRoundStep.firstRound(0x61626380);

        assertEquals("54da50e8", abc.getExpectedT1());
        assertEquals("08909ae5", abc.getExpectedT2());
        assertEquals(0x54da50e8, abc.calculateT1());
        assertEquals(0x08909ae5, abc.calculateT2());
        // The sums wrap around at 32 bits
        CompressRoundStep wraps = CompressRoundStep.firstRound(0xFFFFFFFF);
        assertEquals(CompressRoundStep.toHex(wraps.calculateT1()).length(), 8);
        assertEquals(abc.calculateT1() - 0x61626380 - 1, wraps.calculateT1());
    }

    @Test
    void correctAnswerIsGradedCorrect() {
        CapturingObjective objective = new CapturingObjective(new Random(21));
        objective.example(null, null);
        CompressRoundStep step = objective.example;

        step.setStudentT1(step.getExpectedT1());
        step.setStudentT2(step.getExpectedT2());

        assertEquals("correct", gradedAs(objective, step));
    }

    @Test
    void wrongAnswersAreGradedWrong() {
        CapturingObjective objective = new CapturingObjective(new Random(22));
        objective.example(null, null);
        CompressRoundStep step = objective.example;

        // Only one of the two words right
        step.setStudentT1(step.getExpectedT1());
        step.setStudentT2("00000000".equals(step.getExpectedT2()) ? "00000001" : "00000000");
        assertEquals("wrong", gradedAs(objective, step));

        step.setStudentT1("00000000".equals(step.getExpectedT1()) ? "00000001" : "00000000");
        step.setStudentT2(step.getExpectedT2());
        assertEquals("wrong", gradedAs(objective, step));

        // Swapped words, nothing, and something that isn't hex
        step.setStudentT1(step.getExpectedT2());
        step.setStudentT2(step.getExpectedT1());
        assertEquals("wrong", gradedAs(objective, step));
        step.setStudentT1(null);
        step.setStudentT2(null);
        assertEquals("wrong", gradedAs(objective, step));
        step.setStudentT1("not hex!");
        step.setStudentT2("zzzzzzzz");
        assertEquals("wrong", gradedAs(objective, step));
    }

    @Test
    void anAnswerMayHaveAPrefixCapitalsOrLeadingZerosLeftOut() {
        CompressRoundStep step = CompressRoundStep.firstRound(0x61626380); // T2 is 08909ae5
        CapturingObjective objective = new CapturingObjective(new Random(1));

        step.setStudentT1("0X54DA50E8");
        step.setStudentT2("8909AE5");
        assertEquals("correct", gradedAs(objective, step));
    }

    @Test
    void expectedOutputsSentBackByTheScreenAreNotTrusted() {
        CapturingObjective objective = new CapturingObjective(new Random(31));
        objective.example(null, null);
        CompressRoundStep step = objective.example;
        CompressRoundStep tampered = new Gson().fromJson(
                new Gson().toJson(step).replace(step.getExpectedT1(), "deadbeef"), CompressRoundStep.class);

        assertEquals("deadbeef", tampered.getExpectedT1());
        tampered.setStudentT1("deadbeef");
        tampered.setStudentT2(step.getExpectedT2());

        assertEquals("wrong", gradedAs(objective, tampered));
        assertEquals(step.getExpectedT1() + ":" + step.getExpectedT2(), objective.expected);
    }

    @Test
    void aRoundWithChangedInputsIsRefused() {
        CompressRound objective = new CompressRound(new Student(new Account("test@regis.edu")));
        CompressRoundStep step = CompressRoundStep.firstRound(5);

        step.setWorkingVariables(1, 2, 3, 4, 5, 6, 7, 8);
        TutorReply reply = objective.completeStep(new StepCompletion(step, new Gson().toJson(step)));
        assertEquals(":ERR", reply.getStatus());

        reply = objective.completeStep(new StepCompletion(step, "{ not json"));
        assertEquals(":ERR", reply.getStatus());

        reply = objective.completeStep(new StepCompletion(step, null));
        assertEquals(":ERR", reply.getStatus());
    }
}
