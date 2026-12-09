package edu.regis.shatu.objectives;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;
import edu.regis.shatu.model.Account;
import edu.regis.shatu.model.KnowledgeComponentKind;
import edu.regis.shatu.model.Student;
import edu.regis.shatu.model.aol.Assessment;
import edu.regis.shatu.model.aol.AssessmentLevel;
import edu.regis.shatu.model.aol.BitOpExample;
import edu.regis.shatu.model.aol.BitOpStep;
import edu.regis.shatu.model.aol.ProblemType;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.svc.TutorReply;

class AddBitsExampleTest {
    private final Gson gson = new Gson();

    private static class CapturingAddBits extends AddBits {
        private BitOpStep generated;
        private String expected;
        private String actual;

        CapturingAddBits(Student student, Random random) {
            super(student, random);
        }

        @Override
        public TutorReply genericComplete(String correctAnswer, String studentAnswer, KnowledgeComponentKind kind) {
            expected = correctAnswer;
            actual = studentAnswer;
            return new TutorReply(":Success");
        }

        @Override
        public TutorReply genericExample(Object step, StepSubType subType, ProblemType type,
                KnowledgeComponentKind kind, String description) {
            generated = (BitOpStep) step;
            return new TutorReply(":Success");
        }
    }

    private Student student(AssessmentLevel level) {
        Student student = new Student(new Account("test@regis.edu"));
        student.getStudentModel().addAssessment(KnowledgeComponentKind.ADD_BITS.dbId(),
                new Assessment(null, level));
        return student;
    }

    private String request(int width) {
        BitOpExample example = new BitOpExample();
        example.setPreSize(width);
        return gson.toJson(example);
    }

    @Test
    void fullUnsigned32BitRangeAndOverflowAreUsed() {
        Random edgeValues = new Random() {
            private int calls;
            @Override public long nextLong(long bound) {
                assertEquals(1L << 32, bound);
                return calls++ == 0 ? bound - 1 : 1;
            }
        };
        CapturingAddBits objective = new CapturingAddBits(student(AssessmentLevel.HIGH), edgeValues);
        assertEquals(":Success", objective.example(null, request(32)).getStatus());
        BitOpExample example = objective.generated.getExample();
        assertEquals(0xFFFFFFFFL, example.getOperand1Val());
        assertEquals("1".repeat(32), example.getOperand1());
        assertEquals(0, example.getResultVal());
        assertEquals("0".repeat(32), example.getResult());
        assertEquals(32, example.getPostSize());
    }

    @Test
    void defaultWidthAndScaffoldingFollowAssessment() {
        for (var sample : new Object[][] {
                {AssessmentLevel.NOT_STARTED, 4, true, 600},
                {AssessmentLevel.MEDIUM, 8, true, 420},
                {AssessmentLevel.HIGH, 16, false, 300},
                {AssessmentLevel.COMPLETED, 32, false, 300}}) {
            CapturingAddBits objective = new CapturingAddBits(student((AssessmentLevel) sample[0]), new Random(9));
            assertEquals(":Success", objective.example(null, request(0)).getStatus());
            BitOpExample example = objective.generated.getExample();
            assertEquals((int) sample[1], example.getPreSize());
            assertEquals((boolean) sample[2], objective.generated.isMultiStep());
            assertEquals((int) sample[3], example.getTimeOut());
        }
    }

    @Test
    void explicitlyChosenWidthIsKeptAndInvalidWidthsAreRejected() {
        CapturingAddBits objective = new CapturingAddBits(student(AssessmentLevel.NOT_STARTED), new Random(3));
        assertEquals(":Success", objective.example(null, request(16)).getStatus());
        assertEquals(16, objective.generated.getExample().getPreSize());
        for (String data : new String[] {null, request(-1), request(33)}) {
            objective.generated = null;
            TutorReply reply = objective.example(null, data);
            assertEquals(":ERR", reply.getStatus());
            assertEquals("Select a bit width between 1 and 32.", reply.getErrorMessage());
            assertNull(objective.generated);
        }
    }

    private String gradedAnswer(CapturingAddBits objective, long first, long second, int width, String answer) {
        BitOpExample example = new BitOpExample();
        example.setPreSize(width);
        example.setPostSize(width);
        example.setOperand1Val(first);
        example.setOperand2Val(second);
        example.setResult(answer);
        BitOpStep step = new BitOpStep();
        step.setExample(example);

        objective.completeStep(new edu.regis.shatu.model.StepCompletion(
                new edu.regis.shatu.model.steps.Step(1, 0, StepSubType.ADD_BITS), gson.toJson(step)));
        return objective.expected;
    }

    @Test
    void explicitlyChosenWidthsAtBothEndsAreKept() {
        for (int width : new int[] {1, 4, 8, 16, 31, 32}) {
            CapturingAddBits objective = new CapturingAddBits(student(AssessmentLevel.COMPLETED), new Random(width));
            assertEquals(":Success", objective.example(null, request(width)).getStatus(), "width " + width);
            BitOpExample example = objective.generated.getExample();
            assertEquals(width, example.getPreSize());
            assertEquals(width, example.getPostSize());
            assertEquals(width, example.getOperand1().length());
            assertEquals(width, example.getOperand2().length());
            assertEquals(width, example.getResult().length());
            assertTrue(example.getOperand1Val() < (1L << width), "operand 1 too big for " + width + " bits");
            assertTrue(example.getOperand2Val() < (1L << width), "operand 2 too big for " + width + " bits");
        }
    }

    @Test
    void thirtyTwoBitOperandsUseTheWholeUnsignedRangeAndTheResultWrapsAt2To32() {
        CapturingAddBits objective = new CapturingAddBits(student(AssessmentLevel.HIGH), new Random(2026));
        boolean beyondSignedInt = false;
        boolean wrapped = false;

        for (int i = 0; i < 2000; i++) {
            objective.example(null, request(32));
            BitOpExample example = objective.generated.getExample();
            long first = example.getOperand1Val();
            long second = example.getOperand2Val();

            assertTrue(first >= 0 && first <= 0xFFFFFFFFL, "operand 1 out of range: " + first);
            assertTrue(second >= 0 && second <= 0xFFFFFFFFL, "operand 2 out of range: " + second);
            assertEquals((first + second) % (1L << 32), example.getResultVal());
            assertEquals(Long.parseLong(example.getResult(), 2), example.getResultVal());
            assertEquals(Long.parseLong(example.getOperand1(), 2), first);
            beyondSignedInt |= first > Integer.MAX_VALUE || second > Integer.MAX_VALUE;
            wrapped |= first + second > 0xFFFFFFFFL;
        }

        // The old int arithmetic could produce neither
        assertTrue(beyondSignedInt, "no operand was above 2^31 - 1");
        assertTrue(wrapped, "no sum needed to wrap around");
    }

    @Test
    void gradingUsesTheWidthAndWrapsAroundAtTheTop() {
        CapturingAddBits objective = new CapturingAddBits(student(AssessmentLevel.NOT_STARTED), new Random(5));

        // 2^32 - 1 + 1 = 0 (mod 2^32)
        assertEquals("0".repeat(32), gradedAnswer(objective, 0xFFFFFFFFL, 1, 32, "0".repeat(32)));
        assertEquals(objective.expected, objective.actual);
        // 2^32 - 1 + 2^32 - 1 = 2^32 - 2
        assertEquals("1".repeat(31) + "0", gradedAnswer(objective, 0xFFFFFFFFL, 0xFFFFFFFFL, 32, "1".repeat(31) + "0"));
        // A 33 bit answer is not the answer
        gradedAnswer(objective, 0xFFFFFFFFL, 1, 32, "1" + "0".repeat(32));
        assertNotEquals(objective.expected, objective.actual);

        // The same idea at 4 and 16 bits
        assertEquals("0000", gradedAnswer(objective, 15, 1, 4, "0000"));
        assertEquals("0010", gradedAnswer(objective, 9, 9, 4, "0010"));
        assertEquals("0".repeat(16), gradedAnswer(objective, 0xFFFF, 1, 16, "0".repeat(16)));
        assertEquals("1".repeat(15) + "0", gradedAnswer(objective, 0xFFFF, 0xFFFF, 16, ""));
    }
}
