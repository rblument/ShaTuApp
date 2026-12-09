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
package edu.regis.shatu.objectives;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

import edu.regis.shatu.model.Account;
import edu.regis.shatu.model.KnowledgeComponent;
import edu.regis.shatu.model.KnowledgeComponentKind;
import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.Student;
import edu.regis.shatu.model.aol.Assessment;
import edu.regis.shatu.model.aol.AssessmentLevel;
import edu.regis.shatu.model.aol.NumberBase;
import edu.regis.shatu.model.aol.NumberConvertStep;
import edu.regis.shatu.model.aol.PendingTask;
import edu.regis.shatu.model.aol.ProblemType;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.steps.EncodeAsciiStep;
import edu.regis.shatu.model.steps.Step;
import edu.regis.shatu.model.steps.StepCompletionReply;
import edu.regis.shatu.svc.TutorReply;

/**
 * Unit tests for how {@link NumberConvert} makes an example, gives a hint and
 * grades an answer.
 *
 * The generic methods of Objective write the student model to the database, so
 * every objective here overrides them to keep what they were given and skip the
 * database. Only the wrong-answer test calls the real grading, whose wrong
 * branch does not touch the database.
 *
 * @see NumberConvert
 */
@DisplayName("NumberConvert tests")
public class NumberConvertTest {

    private static final NumberBase DEC = NumberBase.DECIMAL;
    private static final NumberBase HEX = NumberBase.HEX;
    private static final NumberBase BIN = NumberBase.BINARY;

    /** The six directions, as {from, to} pairs. */
    private static final NumberBase[][] DIRECTIONS = {
        {DEC, HEX}, {BIN, HEX}, {HEX, DEC}, {DEC, BIN}, {HEX, BIN}, {BIN, DEC}
    };

    private final Gson gson = new Gson();

    // What the overridden generic methods were given.
    private NumberConvertStep builtStep;
    private StepSubType builtSubType;
    private ProblemType builtProblemType;
    private KnowledgeComponentKind builtKind;
    private String builtDescription;
    private KnowledgeComponentKind hintKind;
    private String hintText;
    private StepCompletion hintCompletion;
    private String gradedAnswer;
    private String gradedStudent;
    private KnowledgeComponentKind gradedKind;
    private int genericCalls;

    /**
     * Data with no direction gives a direction of the lesson and a number from 16 to 255.
     */
    @Test
    @DisplayName("data with no direction gives a direction of the lesson and a number from 16 to 255")
    void blankDataMakesARandomExampleOfTheLesson() {
        for (ProblemType type : new ProblemType[] {ProblemType.HEX_CONVERT, ProblemType.BINARY_CONVERT}) {
            KnowledgeComponentKind component = type == ProblemType.HEX_CONVERT
                    ? KnowledgeComponentKind.HEX_CONVERSION : KnowledgeComponentKind.BINARY_CONVERSION;
            StepSubType subType = type == ProblemType.HEX_CONVERT ? StepSubType.ENCODE_HEX : StepSubType.ENCODE_BINARY;
            NumberConvert objective = objective(type, 7L, KnowledgeComponentKind.HEX_CONVERSION,
                    KnowledgeComponentKind.BINARY_CONVERSION);

            Set<String> seen = new HashSet<>();
            int smallest = Integer.MAX_VALUE;
            int largest = Integer.MIN_VALUE;
            String[] blanks = {null, "", "   ", "{}"};

            for (int run = 0; run < 3000; run++) {
                reset();
                TutorReply reply = objective.example(null, blanks[run % blanks.length]);

                assertEquals(":Success", reply.getStatus());
                assertNotNull(builtStep, "no step was built");
                assertTrue(builtStep.isConversion(), "the step is not a conversion");
                assertEquals(component, NumberConvertStep.knowledgeComponent(builtStep.getFrom(), builtStep.getTo()));
                assertEquals(subType, builtSubType);
                assertEquals(type, builtProblemType);
                assertEquals(component, builtKind);
                assertFalse(builtDescription == null || builtDescription.isBlank());

                int number = builtStep.number();
                assertTrue(number >= 16 && number <= 255, "number " + number);
                assertEquals(NumberConvertStep.toText(number, builtStep.getFrom()), builtStep.getValue());
                assertEquals(NumberConvertStep.toText(number, builtStep.getTo()), builtStep.getAnswer());
                assertEquals(NumberConvertStep.worked(number, builtStep.getFrom(), builtStep.getTo()),
                        builtStep.getWorked());
                assertNull(builtStep.getUserResponse());

                seen.add(builtStep.getFrom() + ">" + builtStep.getTo());
                smallest = Math.min(smallest, number);
                largest = Math.max(largest, number);
            }

            assertEquals(3, seen.size(), "directions made for " + type + ": " + seen);
            assertEquals(16, smallest);
            assertEquals(255, largest);
        }
    }

    /**
     * The same random numbers make the same example.
     */
    @Test
    @DisplayName("the same random numbers make the same example")
    void sameRandomMakesTheSameExample() {
        NumberConvert first = objective(ProblemType.HEX_CONVERT, 99L, KnowledgeComponentKind.HEX_CONVERSION);
        first.example(null, null);
        String firstJson = gson.toJson(builtStep);

        reset();
        NumberConvert second = objective(ProblemType.HEX_CONVERT, 99L, KnowledgeComponentKind.HEX_CONVERSION);
        second.example(null, null);

        assertEquals(firstJson, gson.toJson(builtStep));
    }

    /**
     * A direction named in the request is kept, in each of the six directions.
     */
    @Test
    @DisplayName("a direction named in the request is kept, in each of the six directions")
    void namedDirectionIsKept() {
        for (NumberBase[] direction : DIRECTIONS) {
            ProblemType type = problemTypeOf(direction);
            NumberConvert objective = objective(type, 3L, KnowledgeComponentKind.HEX_CONVERSION,
                    KnowledgeComponentKind.BINARY_CONVERSION);

            for (int run = 0; run < 50; run++) {
                reset();
                NumberConvertStep request = new NumberConvertStep();
                request.setFrom(direction[0]);
                request.setTo(direction[1]);

                TutorReply reply = objective.example(null, gson.toJson(request));

                assertEquals(":Success", reply.getStatus());
                assertEquals(direction[0], builtStep.getFrom());
                assertEquals(direction[1], builtStep.getTo());
                assertEquals(type, builtProblemType);
                assertTrue(builtStep.isConversion());
            }
        }
    }

    /**
     * A direction that counts for the other lesson is refused with a sentence.
     */
    @Test
    @DisplayName("a direction that counts for the other lesson is refused with a sentence")
    void foreignDirectionIsRefused() {
        NumberBase[][] binaryOnes = {{DEC, BIN}, {HEX, BIN}, {BIN, DEC}};
        NumberBase[][] hexOnes = {{DEC, HEX}, {BIN, HEX}, {HEX, DEC}};
        ForeignCase[] cases = {
            new ForeignCase(ProblemType.HEX_CONVERT, binaryOnes, "Encode Hex"),
            new ForeignCase(ProblemType.BINARY_CONVERT, hexOnes, "Binary Hex")
        };

        for (ForeignCase testCase : cases) {
            NumberConvert objective = objective(testCase.type, 1L, KnowledgeComponentKind.HEX_CONVERSION,
                    KnowledgeComponentKind.BINARY_CONVERSION);

            for (NumberBase[] direction : testCase.foreign) {
                reset();
                NumberConvertStep request = new NumberConvertStep();
                request.setFrom(direction[0]);
                request.setTo(direction[1]);

                IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
                        () -> objective.example(null, gson.toJson(request)));

                assertEquals("Converting from " + direction[0].getName() + " to " + direction[1].getName()
                        + " does not count for " + testCase.title + ".", refused.getMessage());
                assertNull(builtStep, "an example was built for " + direction[0] + " to " + direction[1]);
                assertEquals(0, genericCalls);
            }
        }
    }

    /**
     * Naming only one base, or the same base twice, is refused with a sentence.
     */
    @Test
    @DisplayName("naming only one base, or the same base twice, is refused with a sentence")
    void incompleteDirectionIsRefused() {
        NumberConvert objective = objective(ProblemType.HEX_CONVERT, 1L, KnowledgeComponentKind.HEX_CONVERSION,
                KnowledgeComponentKind.BINARY_CONVERSION);

        for (String json : new String[] {
            "{\"from\":\"HEX\",\"to\":\"HEX\"}", "{\"from\":\"DECIMAL\"}", "{\"to\":\"HEX\"}",
            "{\"from\":\"BINARY\",\"to\":\"BINARY\"}"}) {
            IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
                    () -> objective.example(null, json), json);

            assertEquals("Choose two different bases to convert between.", refused.getMessage(), json);
        }
        assertNull(builtStep);
        assertEquals(0, genericCalls);
    }

    /**
     * Request data that cannot be read gives an error reply.
     */
    @Test
    @DisplayName("request data that cannot be read gives an error reply")
    void unreadableRequestGivesAnErrorReply() {
        NumberConvert objective = objective(ProblemType.BINARY_CONVERT, 1L, KnowledgeComponentKind.HEX_CONVERSION,
                KnowledgeComponentKind.BINARY_CONVERSION);

        for (String json : new String[] {"{not json", "7", "[1,2]", "{\"from\":{\"a\":1}}"}) {
            reset();
            TutorReply reply = objective.example(null, json);

            assertEquals(":ERR", reply.getStatus(), json);
            assertNull(builtStep, json);
        }
    }

    /**
     * An account without the progress row gets a sentence from example, hint and complete step.
     */
    @Test
    @DisplayName("an account without the progress row gets a sentence from example, hint and complete step")
    void missingAssessmentGivesTheSentence() {
        String hexSentence = "No progress record for Encode Hex on this account.";
        String binarySentence = "No progress record for Binary Hex on this account.";

        // No rows at all.
        NumberConvert none = objective(ProblemType.HEX_CONVERT, 1L);
        assertEquals(hexSentence, assertThrows(IllegalArgumentException.class,
                () -> none.example(null, null)).getMessage());
        NumberConvert noneBinary = objective(ProblemType.BINARY_CONVERT, 1L);
        assertEquals(binarySentence, assertThrows(IllegalArgumentException.class,
                () -> noneBinary.example(null, null)).getMessage());

        for (NumberBase[] direction : DIRECTIONS) {
            StepCompletion completion = completion(new NumberConvertStep(200, direction[0], direction[1]));
            String expected = problemTypeOf(direction) == ProblemType.HEX_CONVERT ? hexSentence : binarySentence;

            assertEquals(expected, assertThrows(IllegalArgumentException.class,
                    () -> none.hint(completion)).getMessage());
            assertEquals(expected, assertThrows(IllegalArgumentException.class,
                    () -> none.completeStep(completion)).getMessage());
        }

        // Only the Encode Hex row: Binary Hex still gives the sentence, Encode Hex works.
        NumberConvert onlyHex = objective(ProblemType.HEX_CONVERT, 1L, KnowledgeComponentKind.HEX_CONVERSION);
        NumberConvert onlyHexBinary = objective(ProblemType.BINARY_CONVERT, 1L, KnowledgeComponentKind.HEX_CONVERSION);

        assertEquals(binarySentence, assertThrows(IllegalArgumentException.class,
                () -> onlyHexBinary.example(null, null)).getMessage());
        StepCompletion toBinary = completion(new NumberConvertStep(200, DEC, BIN));
        assertEquals(binarySentence, assertThrows(IllegalArgumentException.class,
                () -> onlyHex.hint(toBinary)).getMessage());
        assertEquals(binarySentence, assertThrows(IllegalArgumentException.class,
                () -> onlyHex.completeStep(toBinary)).getMessage());

        assertEquals(":Success", onlyHex.example(null, null).getStatus());
        assertEquals(":Success", onlyHex.hint(completion(new NumberConvertStep(200, DEC, HEX))).getStatus());

        // Nothing was handed to a generic method for the refused requests.
        assertEquals(2, genericCalls);
    }

    /**
     * A wrong answer passes the typed text and a right one the standard form, in each direction.
     */
    @Test
    @DisplayName("a wrong answer passes the typed text and a right one the standard form, in each direction")
    void gradingPassesTheRightTexts() {
        for (NumberBase[] direction : DIRECTIONS) {
            NumberConvert objective = objective(problemTypeOf(direction), 1L, KnowledgeComponentKind.HEX_CONVERSION,
                    KnowledgeComponentKind.BINARY_CONVERSION);
            KnowledgeComponentKind component = NumberConvertStep.knowledgeComponent(direction[0], direction[1]);

            for (int number = 16; number <= 255; number++) {
                String where = number + " " + direction[0] + " to " + direction[1];
                String canonical = NumberConvertStep.toText(number, direction[1]);

                for (String right : rightForms(number, direction[1])) {
                    reset();
                    objective.completeStep(answered(number, direction, right));

                    assertEquals(canonical, gradedAnswer, where);
                    assertEquals(canonical, gradedStudent, where + " typed [" + right + "]");
                    assertEquals(component, gradedKind, where);
                }

                // Wrong: the next number, the number as it was given, and the text of the other bases.
                int other = number == 255 ? 16 : number + 1;
                String[] wrong = {
                    NumberConvertStep.toText(other, direction[1]),
                    NumberConvertStep.toText(number, direction[0]),
                    NumberConvertStep.toText(number, third(direction)),
                    "0x", "", "  ", "-" + canonical, canonical + "0000000000000000"
                };
                for (String typed : wrong) {
                    reset();
                    objective.completeStep(answered(number, direction, typed));

                    assertEquals(canonical, gradedAnswer, where);
                    assertEquals(typed.trim(), gradedStudent, where + " typed [" + typed + "]");
                    assertEquals(component, gradedKind, where);
                }
            }
        }
    }

    /**
     * An answer that was never typed is a wrong answer, not a crash.
     */
    @Test
    @DisplayName("an answer that was never typed is a wrong answer, not a crash")
    void missingResponseIsWrong() {
        NumberConvert objective = objective(ProblemType.HEX_CONVERT, 1L, KnowledgeComponentKind.HEX_CONVERSION);

        StepCompletion completion = completion(new NumberConvertStep(200, DEC, HEX));
        TutorReply reply = objective.completeStep(completion);

        assertEquals(":Success", reply.getStatus());
        assertEquals("C8", gradedAnswer);
        assertEquals("", gradedStudent);
    }

    /**
     * The answer stored in the step is not trusted, it is worked out again.
     */
    @Test
    @DisplayName("the answer stored in the step is not trusted, it is worked out again")
    void storedAnswerIsNotUsed() {
        NumberConvert objective = objective(ProblemType.HEX_CONVERT, 1L, KnowledgeComponentKind.HEX_CONVERSION);
        NumberConvertStep step = new NumberConvertStep(200, DEC, HEX);
        step.setAnswer("C9");
        step.setUserResponse("C9");

        objective.completeStep(completion(step));

        assertEquals("C8", gradedAnswer);
        assertEquals("C9", gradedStudent);
    }

    /**
     * The hint passed on names the number and is the hint of the direction.
     */
    @Test
    @DisplayName("the hint passed on names the number and is the hint of the direction")
    void hintNamesTheNumber() {
        for (NumberBase[] direction : DIRECTIONS) {
            NumberConvert objective = objective(problemTypeOf(direction), 1L, KnowledgeComponentKind.HEX_CONVERSION,
                    KnowledgeComponentKind.BINARY_CONVERSION);

            for (int number : new int[] {16, 100, 175, 200, 255}) {
                reset();
                StepCompletion completion = completion(new NumberConvertStep(number, direction[0], direction[1]));

                TutorReply reply = objective.hint(completion);

                assertEquals(":Success", reply.getStatus());
                assertEquals(NumberConvertStep.knowledgeComponent(direction[0], direction[1]), hintKind);
                assertEquals(NumberConvertStep.hint(number, direction[0], direction[1]), hintText);
                assertTrue(hintText.contains(NumberConvertStep.toText(number, direction[0])), hintText);
                assertSame(completion, hintCompletion);
            }
        }
    }

    /**
     * Step data of another kind gives an error reply and no generic method is called.
     */
    @Test
    @DisplayName("step data of another kind gives an error reply and no generic method is called")
    void stepDataOfAnotherKindGivesAnErrorReply() {
        NumberConvert objective = objective(ProblemType.HEX_CONVERT, 1L, KnowledgeComponentKind.HEX_CONVERSION,
                KnowledgeComponentKind.BINARY_CONVERSION);

        EncodeAsciiStep ascii = new EncodeAsciiStep();
        ascii.setQuestion("A");
        ascii.setAscii("01000001");

        NumberConvertStep sameBase = new NumberConvertStep(200, DEC, HEX);
        sameBase.setTo(DEC);
        NumberConvertStep tooSmall = new NumberConvertStep(200, DEC, HEX);
        tooSmall.setValue("15");
        NumberConvertStep notDecimal = new NumberConvertStep(200, DEC, HEX);
        notDecimal.setValue("C8");
        NumberConvertStep noValue = new NumberConvertStep(200, DEC, HEX);
        noValue.setValue(null);

        String[] data = {
            gson.toJson(ascii), null, "", "   ", "{}", "{not json", "[]", "7",
            gson.toJson(sameBase), gson.toJson(tooSmall), gson.toJson(notDecimal), gson.toJson(noValue),
            "{\"from\":\"DECIMAL\",\"to\":\"HEX\",\"value\":{\"a\":1}}"
        };

        for (String json : data) {
            Step step = new Step(1, 0, StepSubType.ENCODE_HEX);
            StepCompletion completion = new StepCompletion(step, json);

            assertEquals(":ERR", objective.hint(completion).getStatus(), "hint for " + json);
            assertEquals(":ERR", objective.completeStep(completion).getStatus(), "complete for " + json);
        }

        // No completion at all, and a completion with data but no step.
        assertEquals(":ERR", objective.hint(null).getStatus());
        assertEquals(":ERR", objective.completeStep(null).getStatus());
        StepCompletion noStep = new StepCompletion(null, gson.toJson(new NumberConvertStep(200, DEC, HEX)));
        assertEquals(":ERR", objective.hint(noStep).getStatus());

        assertEquals(0, genericCalls);
    }

    /**
     * The real grading marks a wrong answer wrong and gives the standard answer.
     */
    @Test
    @DisplayName("the real grading marks a wrong answer wrong and gives the standard answer")
    void realGradingOfAWrongAnswer() {
        Student student = studentWith(KnowledgeComponentKind.HEX_CONVERSION, KnowledgeComponentKind.BINARY_CONVERSION);
        NumberConvert objective = new NumberConvert(student, ProblemType.HEX_CONVERT);

        NumberConvertStep step = new NumberConvertStep(200, DEC, HEX);
        step.setUserResponse(" c9 ");
        TutorReply reply = objective.completeStep(completion(step));

        PendingTask task = gson.fromJson(reply.getData(), PendingTask.class);
        StepCompletionReply graded = gson.fromJson(task.getCurrentStep().getStep().getData(),
                StepCompletionReply.class);

        assertEquals(":Success", reply.getStatus());
        assertFalse(graded.isCorrect());
        assertEquals("C8", graded.getCorrectAnswer());
        assertEquals("c9", graded.getStudentAnswer());
    }

    /**
     * The objective is only made for the two conversion problem types.
     */
    @Test
    @DisplayName("the objective is only made for the two conversion problem types")
    void otherProblemTypesAreRefused() {
        Student student = studentWith(KnowledgeComponentKind.HEX_CONVERSION);

        for (ProblemType type : ProblemType.values()) {
            if (type == ProblemType.HEX_CONVERT || type == ProblemType.BINARY_CONVERT) {
                assertNotNull(new NumberConvert(student, type));
            } else {
                assertThrows(IllegalArgumentException.class, () -> new NumberConvert(student, type), type.name());
            }
        }
    }

    /** The problem type of the lesson a direction counts for. */
    private static ProblemType problemTypeOf(NumberBase[] direction) {
        return NumberConvertStep.knowledgeComponent(direction[0], direction[1])
                == KnowledgeComponentKind.HEX_CONVERSION ? ProblemType.HEX_CONVERT : ProblemType.BINARY_CONVERT;
    }

    /** The base that is neither the source nor the answer of a direction. */
    private static NumberBase third(NumberBase[] direction) {
        Set<NumberBase> rest = EnumSet.allOf(NumberBase.class);
        rest.remove(direction[0]);
        rest.remove(direction[1]);
        return rest.iterator().next();
    }

    /** Forms of the right answer that the tutor accepts, for the given answer base. */
    private static String[] rightForms(int number, NumberBase to) {
        String canonical = NumberConvertStep.toText(number, to);
        String noSpaces = canonical.replace(" ", "");

        switch (to) {
            case HEX:
                return new String[] {canonical, canonical.toLowerCase(Locale.ROOT), "0x" + canonical,
                    "0X00" + canonical.toLowerCase(Locale.ROOT), "  " + canonical + "\t"};
            case BINARY:
                return new String[] {canonical, noSpaces, "0b" + noSpaces, "0000" + noSpaces, " " + canonical + " "};
            default:
                return new String[] {canonical, "0" + canonical, " " + canonical + " ", "000" + canonical};
        }
    }

    /** A completion for a conversion step in which the student typed the given answer. */
    private StepCompletion answered(int number, NumberBase[] direction, String typed) {
        NumberConvertStep step = new NumberConvertStep(number, direction[0], direction[1]);
        step.setUserResponse(typed);
        return completion(step);
    }

    /** The completion the Convert Numbers screen sends for a step. */
    private StepCompletion completion(NumberConvertStep step) {
        Step clientStep = new Step(1, 0, StepSubType.ENCODE_HEX);
        clientStep.setData(gson.toJson(step));
        return new StepCompletion(clientStep, gson.toJson(step));
    }

    /** Forget what the overridden generic methods were given. */
    private void reset() {
        builtStep = null;
        builtSubType = null;
        builtProblemType = null;
        builtKind = null;
        builtDescription = null;
        hintKind = null;
        hintText = null;
        hintCompletion = null;
        gradedAnswer = null;
        gradedStudent = null;
        gradedKind = null;
    }

    /** A student with a progress row for each of the given components. */
    private static Student studentWith(KnowledgeComponentKind... rows) {
        Student student = new Student(new Account("test@regis.edu"));
        for (KnowledgeComponentKind row : rows) {
            student.getStudentModel().addAssessment(row.dbId(),
                    new Assessment(new KnowledgeComponent(row.dbId()), AssessmentLevel.NOT_STARTED));
        }
        return student;
    }

    /**
     * An objective whose generic methods keep what they are given and skip the
     * database.
     */
    private NumberConvert objective(ProblemType type, long seed, KnowledgeComponentKind... rows) {
        return new NumberConvert(studentWith(rows), type, new Random(seed)) {
            @Override
            public TutorReply genericExample(Object subStep, StepSubType subType, ProblemType probType,
                    KnowledgeComponentKind kind, String description) {
                genericCalls++;
                builtStep = (NumberConvertStep) subStep;
                builtSubType = subType;
                builtProblemType = probType;
                builtKind = kind;
                builtDescription = description;
                return new TutorReply(":Success");
            }

            @Override
            public TutorReply genericHint(StepCompletion completion, KnowledgeComponentKind stepName,
                    String text) {
                genericCalls++;
                hintCompletion = completion;
                hintKind = stepName;
                hintText = text;
                return new TutorReply(":Success");
            }

            @Override
            public TutorReply genericComplete(String correctAnswer, String studentAnswer,
                    KnowledgeComponentKind stepName) {
                genericCalls++;
                gradedAnswer = correctAnswer;
                gradedStudent = studentAnswer;
                gradedKind = stepName;
                return new TutorReply(":Success");
            }
        };
    }

    /** A lesson, the directions that do not count for it, and its title in the sentence. */
    private static class ForeignCase {
        final ProblemType type;
        final NumberBase[][] foreign;
        final String title;

        /**
         * Keep the lesson, its foreign directions and its title.
         */
        ForeignCase(ProblemType type, NumberBase[][] foreign, String title) {
            this.type = type;
            this.foreign = foreign;
            this.title = title;
        }
    }
}
