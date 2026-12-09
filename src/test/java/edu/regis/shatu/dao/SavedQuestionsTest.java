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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

import edu.regis.shatu.model.Account;
import edu.regis.shatu.model.KnowledgeComponentKind;
import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.Student;
import edu.regis.shatu.model.aol.BitOpStep;
import edu.regis.shatu.model.aol.RotateStep;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.steps.BitShiftStep;
import edu.regis.shatu.model.steps.ChoiceFunctionStep;
import edu.regis.shatu.model.steps.CompressRoundStep;
import edu.regis.shatu.model.steps.MajorityStep;
import edu.regis.shatu.model.steps.ShaOneStep;
import edu.regis.shatu.model.steps.ShaZeroStep;
import edu.regis.shatu.model.steps.Step;
import edu.regis.shatu.objectives.AddBits;
import edu.regis.shatu.objectives.ChoiceFunction;
import edu.regis.shatu.objectives.CompressRound;
import edu.regis.shatu.objectives.MajorityFunction;
import edu.regis.shatu.objectives.RotateBits;
import edu.regis.shatu.objectives.ShaOne;
import edu.regis.shatu.objectives.ShaZero;
import edu.regis.shatu.objectives.ShiftBits;
import edu.regis.shatu.objectives.XorBits;
import edu.regis.shatu.svc.TutorReply;

/**
 * Checks the questions of the saved practice steps, without a database.
 *
 * Besides known values, each question is handed to the objective that grades
 * that type of step, to check that the answer saved with the question is the
 * answer the objective expects.
 */
@DisplayName("Saved practice questions")
class SavedQuestionsTest {

    private static final String MESSAGE = "Regis Computer Science Rocks!";
    private static final Gson GSON = new Gson();

    private final Student student = new Student(new Account("test@regis.edu"));

    private static String load(StepSubType type, int variant) {
        return SavedQuestions.load(type, MESSAGE, variant, GSON);
    }

    /** What an objective expected and what it was given when it graded an answer. */
    private static final class Graded {
        String expected;
        String actual;
    }

    private static TutorReply record(Graded graded, String expected, String actual) {
        graded.expected = expected;
        graded.actual = actual;
        return new TutorReply(":Success");
    }

    private static StepCompletion completion(StepSubType type, String data) {
        return new StepCompletion(new Step(1, 0, type), data);
    }

    private static String bits(int word) {
        return String.format("%32s", Integer.toBinaryString(word)).replace(' ', '0');
    }

    // ------------------------------------------------- known values: the message

    @Test
    @DisplayName("the operands are the bytes of the message")
    void operandsAreTheBytesOfTheMessage() {
        // 'R' 'e' 'g' are 01010010 01100101 01100111
        ChoiceFunctionStep choice = GSON.fromJson(load(StepSubType.CHOICE_FUNCTION, 0), ChoiceFunctionStep.class);
        assertEquals(8, choice.getBitLength());
        assertEquals("01010010", choice.getOperand1());
        assertEquals("01100101", choice.getOperand2());
        assertEquals("01100111", choice.getOperand3());

        MajorityStep majority = GSON.fromJson(load(StepSubType.MAJORITY_FUNCTION, 0), MajorityStep.class);
        assertEquals("01010010", majority.getOperandA());
        assertEquals("01100101", majority.getOperandB());
        assertEquals("01100111", majority.getOperandC());
    }

    @Test
    @DisplayName("Choice Function: each bit comes from y where x is 1 and from z where x is 0")
    void choiceFunctionAnswer() {
        ChoiceFunctionStep step = GSON.fromJson(load(StepSubType.CHOICE_FUNCTION, 0), ChoiceFunctionStep.class);
        StringBuilder expected = new StringBuilder();

        for (int i = 0; i < 8; i++) {
            expected.append(step.getOperand1().charAt(i) == '1' ? step.getOperand2().charAt(i) : step.getOperand3().charAt(i));
        }

        assertEquals(expected.toString(), step.getResult());
        // x=01010010 y=01100101 z=01100111: positions 1, 3 and 6 have x=1, so they take y's bits (1, 0, 0)
        // and the rest take z's (0, 1, 0, 1, 1)... which is 0 1 1 0 0 1 0 1
        assertEquals("01100101", step.getResult());
    }

    @Test
    @DisplayName("Majority: each bit is the one that at least two of the operands have")
    void majorityAnswer() {
        MajorityStep step = GSON.fromJson(load(StepSubType.MAJORITY_FUNCTION, 0), MajorityStep.class);

        assertEquals("01100111", step.getResult()); // 01010010, 01100101, 01100111
    }

    @Test
    @DisplayName("Σ0 and Σ1 of the first word of the message, 'Regi'")
    void sigmaAnswers() {
        int word = 0x52656769; // 'R' 'e' 'g' 'i'
        ShaZeroStep zero = GSON.fromJson(load(StepSubType.SHA_ZERO, 0), ShaZeroStep.class);
        ShaOneStep one = GSON.fromJson(load(StepSubType.SHA_ONE, 0), ShaOneStep.class);

        assertEquals(32, zero.getBitLength());
        assertEquals(bits(word), zero.getOperandA());
        assertEquals(bits(Integer.rotateRight(word, 2) ^ Integer.rotateRight(word, 13) ^ Integer.rotateRight(word, 22)),
                zero.getResult());
        assertEquals(bits(word), one.getOperandA());
        assertEquals(bits(Integer.rotateRight(word, 6) ^ Integer.rotateRight(word, 11) ^ Integer.rotateRight(word, 25)),
                one.getResult());
    }

    @Test
    @DisplayName("rotate: the first word of the message, rotated right by 2")
    void rotateQuestion() {
        RotateStep step = GSON.fromJson(load(StepSubType.ROTATE_BITS, 0), RotateStep.class);

        assertEquals(32, step.getLength());
        assertEquals(2, step.getAmount());
        assertEquals(RotateStep.Direction.RIGHT, step.getDirection());
        assertEquals(bits(0x52656769), step.getData());
    }

    @Test
    @DisplayName("shift: the first word of the message, shifted right by 3, with its answer")
    void shiftQuestion() {
        BitShiftStep step = GSON.fromJson(load(StepSubType.SHIFT_BITS, 0), BitShiftStep.class);

        assertEquals(32, step.getBitLength());
        assertEquals(3, step.getShiftLength());
        assertTrue(step.isShiftRight());
        assertEquals(bits(0x52656769), step.getOperand());
        assertEquals(bits(0x52656769 >>> 3), step.getResult());
    }

    @Test
    @DisplayName("XOR and add: two bytes of the message, with their answers modulo 2^8")
    void bitOperationQuestions() {
        BitOpStep xor = GSON.fromJson(load(StepSubType.XOR_BITS, 0), BitOpStep.class);
        BitOpStep add = GSON.fromJson(load(StepSubType.ADD_BITS, 0), BitOpStep.class);

        assertEquals("01010010", xor.getExample().getOperand1()); // 'R'
        assertEquals("01100101", xor.getExample().getOperand2()); // 'e'
        assertEquals("00110111", xor.getExample().getResult());   // 0x52 ^ 0x65
        assertEquals("10110111", add.getExample().getResult());   // (0x52 + 0x65) mod 256
        assertEquals(8, add.getExample().getPostSize());
    }

    @Test
    @DisplayName("compression round 0 of the message: a known first round and the expected T1 and T2")
    void compressionRoundQuestion() {
        // The first word of "abc" padded is 0x61626380, whose round 0 has these T1 and T2
        CompressRoundStep abc = GSON.fromJson(SavedQuestions.load(StepSubType.COMPRESS_ROUND, "abc", 0, GSON),
                CompressRoundStep.class);

        assertEquals(0x61626380, abc.getScheduleWord());
        assertEquals("54da50e8", abc.getExpectedT1());
        assertEquals("08909ae5", abc.getExpectedT2());
        assertTrue(abc.hasFirstRoundInputs());

        CompressRoundStep question = GSON.fromJson(load(StepSubType.COMPRESS_ROUND, 0), CompressRoundStep.class);

        assertEquals(0x52656769, question.getScheduleWord()); // "Regi"
        assertEquals(CompressRoundStep.toHex(question.calculateT1()), question.getExpectedT1());
        assertEquals(CompressRoundStep.toHex(question.calculateT2()), question.getExpectedT2());
    }

    // ------------------------------------------------ graded by the real objectives

    @Test
    @DisplayName("the saved answers are what the objectives expect, for every supported type")
    void savedAnswersAreWhatTheObjectivesExpect() {
        Graded graded = new Graded();

        new ShiftBits(student) {
            @Override
            public TutorReply genericComplete(String expected, String actual, KnowledgeComponentKind kind) {
                return record(graded, expected, actual);
            }
        }.completeStep(completion(StepSubType.SHIFT_BITS, load(StepSubType.SHIFT_BITS, 0)));
        assertEquals(graded.expected, graded.actual, "shift");

        new XorBits(student) {
            @Override
            public TutorReply genericComplete(String expected, String actual, KnowledgeComponentKind kind) {
                return record(graded, expected, actual);
            }
        }.completeStep(completion(StepSubType.XOR_BITS, load(StepSubType.XOR_BITS, 0)));
        assertEquals(graded.expected, graded.actual, "xor");

        new AddBits(student) {
            @Override
            public TutorReply genericComplete(String expected, String actual, KnowledgeComponentKind kind) {
                return record(graded, expected, actual);
            }
        }.completeStep(completion(StepSubType.ADD_BITS, load(StepSubType.ADD_BITS, 0)));
        assertEquals(graded.expected, graded.actual, "add bits");

        for (int variant = 0; variant < 3; variant++) {
            new ChoiceFunction(student) {
                @Override
                public TutorReply genericComplete(String expected, String actual, KnowledgeComponentKind kind) {
                    return record(graded, expected, actual);
                }
            }.completeStep(completion(StepSubType.CHOICE_FUNCTION, load(StepSubType.CHOICE_FUNCTION, variant)));
            assertEquals(graded.expected, graded.actual, "choice function " + variant);

            new MajorityFunction(student) {
                @Override
                public TutorReply genericComplete(String expected, String actual, KnowledgeComponentKind kind) {
                    return record(graded, expected, actual);
                }
            }.completeStep(completion(StepSubType.MAJORITY_FUNCTION, load(StepSubType.MAJORITY_FUNCTION, variant)));
            assertEquals(graded.expected, graded.actual, "majority " + variant);

            new ShaZero(student) {
                @Override
                public TutorReply genericComplete(String expected, String actual, KnowledgeComponentKind kind) {
                    return record(graded, expected, actual);
                }
            }.completeStep(completion(StepSubType.SHA_ZERO, load(StepSubType.SHA_ZERO, variant)));
            assertEquals(graded.expected, graded.actual, "sigma 0 " + variant);

            new ShaOne(student) {
                @Override
                public TutorReply genericComplete(String expected, String actual, KnowledgeComponentKind kind) {
                    return record(graded, expected, actual);
                }
            }.completeStep(completion(StepSubType.SHA_ONE, load(StepSubType.SHA_ONE, variant)));
            assertEquals(graded.expected, graded.actual, "sigma 1 " + variant);
        }
    }

    @Test
    @DisplayName("the rotate question is graded with the rotation the question says")
    void rotateIsGradedByTheObjective() {
        Graded graded = new Graded();
        RotateStep question = GSON.fromJson(load(StepSubType.ROTATE_BITS, 0), RotateStep.class);
        String expected = bits(Integer.rotateRight(0x52656769, 2));

        question.setUserResponse(expected);
        new RotateBits(student) {
            @Override
            public TutorReply genericComplete(String expected, String actual, KnowledgeComponentKind kind) {
                return record(graded, expected, actual);
            }
        }.completeStep(completion(StepSubType.ROTATE_BITS, GSON.toJson(question)));

        assertEquals(expected, graded.expected);
        assertEquals(graded.expected, graded.actual);
    }

    @Test
    @DisplayName("the compression round is graded with the T1 and T2 saved with the question")
    void compressionRoundIsGradedByTheObjective() {
        Graded graded = new Graded();
        CompressRoundStep question = GSON.fromJson(load(StepSubType.COMPRESS_ROUND, 0), CompressRoundStep.class);

        question.setStudentT1(question.getExpectedT1());
        question.setStudentT2(question.getExpectedT2());
        new CompressRound(student) {
            @Override
            public TutorReply genericComplete(String expected, String actual, KnowledgeComponentKind kind) {
                return record(graded, expected, actual);
            }
        }.completeStep(completion(StepSubType.COMPRESS_ROUND, GSON.toJson(question)));

        assertEquals(question.getExpectedT1() + ":" + question.getExpectedT2(), graded.expected);
        assertEquals(graded.expected, graded.actual);
    }

    // ---------------------------------------------------------- the same each time

    @Test
    @DisplayName("a question is the same every time it is loaded")
    void sameQuestionEveryTime() {
        for (StepSubType type : new StepSubType[]{StepSubType.COMPRESS_ROUND, StepSubType.ROTATE_BITS,
            StepSubType.SHIFT_BITS, StepSubType.XOR_BITS, StepSubType.ADD_BITS, StepSubType.CHOICE_FUNCTION,
            StepSubType.MAJORITY_FUNCTION, StepSubType.SHA_ZERO, StepSubType.SHA_ONE}) {

            assertTrue(SavedQuestions.supports(type));
            assertEquals(load(type, 1), load(type, 1), type.name());
            assertNotEquals(load(type, 0), load(type, 1), type.name() + " steps need different questions");
        }
    }

    @Test
    @DisplayName("the questions follow the message and also work for a very short message")
    void followsTheMessage() {
        assertNotEquals(load(StepSubType.CHOICE_FUNCTION, 0),
                SavedQuestions.load(StepSubType.CHOICE_FUNCTION, "Another message", 0, GSON));

        for (StepSubType type : new StepSubType[]{StepSubType.COMPRESS_ROUND, StepSubType.ROTATE_BITS,
            StepSubType.SHIFT_BITS, StepSubType.XOR_BITS, StepSubType.ADD_BITS, StepSubType.CHOICE_FUNCTION,
            StepSubType.MAJORITY_FUNCTION, StepSubType.SHA_ZERO, StepSubType.SHA_ONE}) {

            // One character is shorter than every operand
            assertTrue(SavedQuestions.load(type, "A", 2, GSON).length() > 2, type.name());
        }
    }

    // ----------------------------------------------------------------- no loader

    @Test
    @DisplayName("a step type that isn't a practice step has no loader, and says so")
    void unsupportedTypesAreRejected() {
        for (StepSubType type : new StepSubType[]{StepSubType.GUI_ACTION, StepSubType.ENCODE_BINARY,
            StepSubType.ENCODE_HEX, StepSubType.STEP_COMPLETION_REPLY, StepSubType.REQUEST_HINT}) {

            assertEquals(false, SavedQuestions.supports(type), type.name());
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> load(type, 0));
            assertTrue(error.getMessage().contains(type.name()), error.getMessage());
        }
    }

    @Test
    @DisplayName("a question can't be made without a message")
    void noMessage() {
        for (String message : new String[]{null, ""}) {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> SavedQuestions.load(StepSubType.SHA_ONE, message, 0, GSON));

            assertTrue(error.getMessage().contains("message"), error.getMessage());
        }
    }
}
