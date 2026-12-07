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

        CapturingAddBits(Student student, Random random) {
            super(student, random);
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
}
