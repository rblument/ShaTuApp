package edu.regis.shatu.objectives;

import java.math.BigInteger;
import java.util.Random;

import edu.regis.shatu.model.KnowledgeComponentKind;
import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.Student;
import edu.regis.shatu.model.TutoringSession;
import edu.regis.shatu.model.aol.BitOpExample;
import edu.regis.shatu.model.aol.BitOpStep;
import edu.regis.shatu.model.aol.Assessment;
import edu.regis.shatu.model.aol.AssessmentLevel;
import edu.regis.shatu.model.aol.ProblemType;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.svc.TutorReply;

public class AddBits extends Objective {

    private static final int MAX_BITS_SIZE = 32;
    private final Random random;

    public AddBits(Student student) {
        this(student, new Random());
    }

    AddBits(Student student, Random random) {
        super(student);
        this.random = random;
    }

    @Override
    public TutorReply hint(StepCompletion completion) {
        return genericHint(completion, KnowledgeComponentKind.ADD_BITS,
                "Add the bits as unsigned integers, discarding any overflow beyond the problem's bit width");
    }

    /**
     * Handles client requests for a new add bits example.
     *
     * Generates two operands with pre-size n bits. These are added together
     * using modulo-preSize arithmetic. For example, with preSize 8 bits:</br>
     * Operand1: 11100111:231 </br>
     * Operand2: 10101111:175 </br>
     * Intermediate: 110010110:406 </br>
     * Result: 10010110:150 (e.g., 406 % 256)
     *
     * @param session  the current tutoring session.
     * @param jsonData a BitOpExample encoded object
     * @return a TutorReply
     */
    @Override
    public TutorReply example(TutoringSession session, String jsonData) {
        BitOpExample example = gson.fromJson(jsonData, BitOpExample.class);
        if (example == null) {
            return createError("Select a bit width between 1 and 32.", null);
        }
        int size = example.getPreSize();
        if (size < 0 || size > MAX_BITS_SIZE) {
            return createError("Select a bit width between 1 and 32.", null);
        }
        Assessment assessment = studentModel == null ? null
                : studentModel.findAssessment(KnowledgeComponentKind.ADD_BITS.dbId());
        AssessmentLevel level = assessment == null ? AssessmentLevel.NOT_STARTED : assessment.getAssessment();
        if (size == 0) {
            size = defaultWidth(level);
        }
        example.setPreSize(size);
        example.setTimeOut(level == AssessmentLevel.NOT_STARTED || level == AssessmentLevel.VERY_LOW
                || level == AssessmentLevel.LOW ? 600 : level == AssessmentLevel.MEDIUM ? 420 : 300);

        long modulus = 1L << size; // 2^32 fits in a long, unlike an int.
        long operand1 = random.nextLong(modulus);
        example.setOperand1Val(operand1);
        long operand2 = random.nextLong(modulus);
        example.setOperand2Val(operand2);
        example.setPostSize(size);
        example.setResultVal((operand1 + operand2) % modulus);

        BitOpStep subStep = new BitOpStep();
        subStep.setExample(example);
        subStep.setMultiStep(level == AssessmentLevel.NOT_STARTED || level == AssessmentLevel.VERY_LOW
                || level == AssessmentLevel.LOW || level == AssessmentLevel.MEDIUM);

        return genericExample(subStep, StepSubType.ADD_BITS, ProblemType.ADD_BITS, KnowledgeComponentKind.ADD_BITS,
                "Add two binary words modulo 2^" + size);
    }

    private int defaultWidth(AssessmentLevel level) {
        if (level == AssessmentLevel.HIGH) return 16;
        if (level == AssessmentLevel.VERY_HIGH || level == AssessmentLevel.COMPLETED) return 32;
        if (level == AssessmentLevel.MEDIUM || level == AssessmentLevel.IN_PROGRESS) return 8;
        return 4;
    }

    /**
     * Handler for completion of Step within the Add Bits View
     * Grades the answer and updates the Assessment table (exposures, successes, hints).
     * The completed Step is persisted for the student, in the Unit matching their
     * tutoring mode (See One, Do One, Teach One), by ShaTuTutor.completedStep() using
     * CompletedStepSvc.
     *
     * @param completion The StepCompletion that has occurred
     * @return Returns a TutorReply which tells which tasks the user has left
     */
    @Override
    public TutorReply completeStep(StepCompletion completion) {
        System.out.println("Tutor completeAddBitsStep");

        BitOpStep example = gson.fromJson(completion.getData(), BitOpStep.class);

        String result = example.getExample().getResult();

        String expectedResult = expectedResult(example.getExample());

        return genericComplete(expectedResult, result, KnowledgeComponentKind.ADD_BITS);
    }

    /**
     * Return the correct answer for the given example: the sum of its two
     * operands modulo 2^n, where n is the width of the problem.
     *
     * The width is the post size set in example(). If it is missing, the
     * width of the operands is used, since they are padded to the problem size.
     *
     * @param example the example the student answered
     * @return the expected answer as exactly n binary digits
     */
    private String expectedResult(BitOpExample example) {
        String operand1 = example.getOperand1();
        String operand2 = example.getOperand2();

        int width = example.getPostSize();
        if (width <= 0 && operand1 != null) {
            width = operand1.length();
        }

        return addBitsFunction(operand1, operand2, width);
    }

    /**
     * Performs binary addition modulo 2^m
     *
     * @param operand1 The binary string for operand 1.
     * @param operand2 The binary string for operand 2.
     * @param m        The int for calculating the modulo
     * @return The binary string result after adding two bits
     */
    private String addBitsFunction(String operand1, String operand2, int m) {

        if (operand1 == null || operand1.isEmpty()) {
            return "";
        }
        if (operand2 == null || operand2.isEmpty()) {
            return "";
        }

        // Convert binary strings to BigIntegers
        BigInteger num1 = new BigInteger(operand1, 2);
        BigInteger num2 = new BigInteger(operand2, 2);

        // Perform addition
        BigInteger sum = num1.add(num2);

        // Calculate the result modulo 2^m
        BigInteger modulo = new BigInteger("2").pow(m);
        BigInteger result = sum.mod(modulo);

        // Convert the result back to a binary string
        String resultBinary = result.toString(2);

        // Ensure the binary string has m bits (pad with leading zeros if necessary)
        while (resultBinary.length() < m) {
            resultBinary = "0" + resultBinary;
        }

        return resultBinary;
    }
}
