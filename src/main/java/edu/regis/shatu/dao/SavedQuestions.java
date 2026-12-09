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

import java.math.BigInteger;

import com.google.gson.Gson;

import edu.regis.shatu.model.aol.BitOpExample;
import edu.regis.shatu.model.aol.BitOpStep;
import edu.regis.shatu.model.aol.ProblemType;
import edu.regis.shatu.model.aol.RotateStep;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.steps.BitShiftStep;
import edu.regis.shatu.model.steps.ChoiceFunctionStep;
import edu.regis.shatu.model.steps.CompressRoundStep;
import edu.regis.shatu.model.steps.MajorityStep;
import edu.regis.shatu.model.steps.ShaOneStep;
import edu.regis.shatu.model.steps.ShaZeroStep;

/**
 * Builds the question a saved practice step shows, for the practice step types
 * whose questions are made from the problem's message (the message that is
 * being hashed).
 *
 * The Step table only says which kind of step it is, so the question is built
 * again every time the step is loaded. It is always the same for the same
 * message and the same step, so a student who signs in again partway through a
 * task gets the question that was saved. The step data has the same fields, and
 * the same expected answer, as the data an objective's example() makes for a
 * new question of that type.
 *
 * Operands are the bytes of the message, so the questions are about the
 * message the student is hashing. A task with several steps gives each step
 * its own operands (see the step's sequence index).
 */
final class SavedQuestions {

    private static final int BYTE_BITS = 8;
    private static final int WORD_BITS = 32;

    private SavedQuestions() {
    }

    /**
     * Check whether the question of the given step type is built by this class.
     *
     * @param subType a step type
     * @return true if load() can build its question
     */
    static boolean supports(StepSubType subType) {
        switch (subType) {
            case COMPRESS_ROUND:
            case ROTATE_BITS:
            case SHIFT_BITS:
            case XOR_BITS:
            case ADD_BITS:
            case CHOICE_FUNCTION:
            case MAJORITY_FUNCTION:
            case SHA_ZERO:
            case SHA_ONE:
                return true;
            default:
                return false;
        }
    }

    /**
     * Build the question of a saved step.
     *
     * @param subType the step type, which must be one that supports() accepts
     * @param message the message of the problem, which must not be empty
     * @param sequenceIndex the sequence index of the step within its task
     * @param gson used to encode the step data
     * @return the JSon encoded step data
     * @throws IllegalArgumentException the step type isn't supported or there
     * is no message
     */
    static String load(StepSubType subType, String message, int sequenceIndex, Gson gson) {
        if (!supports(subType)) {
            throw new IllegalArgumentException("No saved question for step type " + subType.name());
        }
        if (message == null || message.isEmpty()) {
            throw new IllegalArgumentException("A " + subType.name() + " question needs the problem's message");
        }

        switch (subType) {
            case COMPRESS_ROUND:
                return gson.toJson(CompressRoundStep.firstRound(scheduleWord(message, sequenceIndex)));
            case ROTATE_BITS:
                return gson.toJson(rotate(message, sequenceIndex));
            case SHIFT_BITS:
                return gson.toJson(shift(message, sequenceIndex));
            case XOR_BITS:
                return gson.toJson(bitOperation(message, sequenceIndex, ProblemType.XOR_BITS));
            case ADD_BITS:
                return gson.toJson(bitOperation(message, sequenceIndex, ProblemType.ADD_BITS));
            case CHOICE_FUNCTION:
                return gson.toJson(choice(message, sequenceIndex));
            case MAJORITY_FUNCTION:
                return gson.toJson(majority(message, sequenceIndex));
            case SHA_ZERO:
                return gson.toJson(sigmaZero(message, sequenceIndex));
            default: // SHA_ONE
                return gson.toJson(sigmaOne(message, sequenceIndex));
        }
    }

    // ------------------------------------------------------------ the questions

    private static RotateStep rotate(String message, int variant) {
        RotateStep step = new RotateStep();

        step.setDirection(RotateStep.Direction.RIGHT);
        step.setLength(WORD_BITS);
        step.setAmount(2); // The first rotation of the Σ0 function
        step.setData(word(message, variant));

        return step;
    }

    private static BitShiftStep shift(String message, int variant) {
        BitShiftStep step = new BitShiftStep();
        String operand = word(message, variant);

        step.setBitLength(WORD_BITS);
        step.setOperand(operand);
        step.setShiftLength(3); // The shift of the σ0 function
        step.setShiftRight(true);
        step.setResult(shiftRight(operand, 3));

        return step;
    }

    /** Two bytes of the message, which are XOR'd or added modulo 2^8. */
    private static BitOpStep bitOperation(String message, int variant, ProblemType operation) {
        long first = byteValue(message, 2 * variant);
        long second = byteValue(message, 2 * variant + 1);

        BitOpExample example = new BitOpExample();
        example.setOperation(operation);
        example.setPreSize(BYTE_BITS);
        example.setPostSize(BYTE_BITS);
        example.setOperand1Val(first);
        example.setOperand2Val(second);
        example.setResultVal(operation == ProblemType.XOR_BITS ? first ^ second : (first + second) % (1L << BYTE_BITS));

        BitOpStep step = new BitOpStep();
        step.setExample(example);
        step.setMultiStep(false);

        return step;
    }

    private static ChoiceFunctionStep choice(String message, int variant) {
        ChoiceFunctionStep step = new ChoiceFunctionStep();
        String x = bits(message, 3 * variant, 1);
        String y = bits(message, 3 * variant + 1, 1);
        String z = bits(message, 3 * variant + 2, 1);

        step.setBitLength(BYTE_BITS);
        step.setOperand1(x);
        step.setOperand2(y);
        step.setOperand3(z);

        StringBuilder result = new StringBuilder();
        for (int i = 0; i < BYTE_BITS; i++) {
            result.append(x.charAt(i) == '1' ? y.charAt(i) : z.charAt(i)); // x chooses between y and z
        }
        step.setResult(result.toString());

        return step;
    }

    private static MajorityStep majority(String message, int variant) {
        MajorityStep step = new MajorityStep();
        String a = bits(message, 3 * variant, 1);
        String b = bits(message, 3 * variant + 1, 1);
        String c = bits(message, 3 * variant + 2, 1);

        step.setBitLength(BYTE_BITS);
        step.setOperandA(a);
        step.setOperandB(b);
        step.setOperandC(c);

        StringBuilder result = new StringBuilder();
        for (int i = 0; i < BYTE_BITS; i++) {
            int ones = (a.charAt(i) - '0') + (b.charAt(i) - '0') + (c.charAt(i) - '0');
            result.append(ones >= 2 ? '1' : '0');
        }
        step.setResult(result.toString());

        return step;
    }

    private static ShaZeroStep sigmaZero(String message, int variant) {
        ShaZeroStep step = new ShaZeroStep();
        String operand = word(message, variant);

        step.setBitLength(WORD_BITS);
        step.setOperandA(operand);
        step.setResult(sigma(operand, 2, 13, 22));

        return step;
    }

    private static ShaOneStep sigmaOne(String message, int variant) {
        ShaOneStep step = new ShaOneStep();
        String operand = word(message, variant);

        step.setBitLength(WORD_BITS);
        step.setOperandA(operand);
        step.setResult(sigma(operand, 6, 11, 25));

        return step;
    }

    // --------------------------------------------------------------- bit helpers

    /** The 8 bit ASCII code of the given character of the message, which repeats if needed. */
    private static long byteValue(String message, int index) {
        return message.charAt(Math.floorMod(index, message.length())) & 0xFF;
    }

    /** The bits of the given number of characters of the message, 8 bits for each. */
    private static String bits(String message, int firstChar, int chars) {
        StringBuilder bits = new StringBuilder();

        for (int i = 0; i < chars; i++) {
            bits.append(String.format("%8s", Long.toBinaryString(byteValue(message, firstChar + i))).replace(' ', '0'));
        }

        return bits.toString();
    }

    /** A 32 bit word: 4 characters of the message, a different 4 for each variant. */
    private static String word(String message, int variant) {
        return bits(message, 4 * variant, WORD_BITS / BYTE_BITS);
    }

    /**
     * A word of the message schedule: 4 bytes of the padded message, where the
     * message is followed by the byte 0x80 and then by zeros.
     */
    private static int scheduleWord(String message, int index) {
        int word = 0;

        for (int i = 0; i < 4; i++) {
            int position = 4 * index + i;
            int value = position < message.length() ? message.charAt(position) & 0xFF
                    : position == message.length() ? 0x80 : 0;

            word = (word << 8) | value;
        }

        return word;
    }

    private static String shiftRight(String bits, int places) {
        return String.format("%" + bits.length() + "s", new BigInteger(bits, 2).shiftRight(places).toString(2))
                .replace(' ', '0');
    }

    /** The XOR of three right rotations of the given word, which is Σ0 or Σ1. */
    private static String sigma(String bits, int first, int second, int third) {
        int word = new BigInteger(bits, 2).intValue();
        int result = Integer.rotateRight(word, first) ^ Integer.rotateRight(word, second)
                ^ Integer.rotateRight(word, third);

        return String.format("%32s", Integer.toBinaryString(result)).replace(' ', '0');
    }
}
