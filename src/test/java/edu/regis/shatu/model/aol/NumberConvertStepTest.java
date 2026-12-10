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
package edu.regis.shatu.model.aol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

import edu.regis.shatu.model.KnowledgeComponentKind;
import edu.regis.shatu.view.StepSelection;

/**
 * Unit tests for the number and text rules of {@link NumberConvertStep}. They
 * need no window, no database and no port.
 */
@DisplayName("NumberConvertStep tests")
public class NumberConvertStepTest {

    private static final NumberBase DEC = NumberBase.DECIMAL;
    private static final NumberBase HEX = NumberBase.HEX;
    private static final NumberBase BIN = NumberBase.BINARY;

    /** The six directions, as {from, to} pairs. */
    private static final NumberBase[][] DIRECTIONS = {
        {DEC, HEX}, {DEC, BIN}, {HEX, DEC}, {HEX, BIN}, {BIN, HEX}, {BIN, DEC}
    };

    private final Gson gson = new Gson();

    /**
     * 16, 200 and 255 are written in standard form in all three bases.
     */
    @Test
    @DisplayName("16, 200 and 255 are written in standard form in all three bases")
    void standardFormOfThreeNumbers() {
        assertEquals("16", NumberConvertStep.toText(16, DEC));
        assertEquals("10", NumberConvertStep.toText(16, HEX));
        assertEquals("0001 0000", NumberConvertStep.toText(16, BIN));

        assertEquals("200", NumberConvertStep.toText(200, DEC));
        assertEquals("C8", NumberConvertStep.toText(200, HEX));
        assertEquals("1100 1000", NumberConvertStep.toText(200, BIN));

        assertEquals("255", NumberConvertStep.toText(255, DEC));
        assertEquals("FF", NumberConvertStep.toText(255, HEX));
        assertEquals("1111 1111", NumberConvertStep.toText(255, BIN));

        assertEquals("0A", NumberConvertStep.toText(10, HEX));
        assertEquals("0000 0000", NumberConvertStep.toText(0, BIN));
    }

    /**
     * 16, 200 and 255 are read back from their standard form.
     */
    @Test
    @DisplayName("16, 200 and 255 are read back from their standard form")
    void threeNumbersAreReadBack() {
        for (int number : new int[] {16, 200, 255}) {
            for (NumberBase base : NumberBase.values()) {
                assertEquals(number, NumberConvertStep.parse(NumberConvertStep.toText(number, base), base),
                        number + " in " + base);
            }
        }
    }

    /**
     * Every number from 16 to 255 survives a round trip in all three bases.
     */
    @Test
    @DisplayName("every number from 16 to 255 survives a round trip in all three bases")
    void everyNumberRoundTrips() {
        int checked = 0;

        for (int number = NumberConvertStep.MIN_VALUE; number <= NumberConvertStep.MAX_VALUE; number++) {
            for (NumberBase base : NumberBase.values()) {
                String text = NumberConvertStep.toText(number, base);
                assertEquals(number, NumberConvertStep.parse(text, base), number + " in " + base + " as " + text);
                checked++;
            }
        }
        assertEquals(240 * 3, checked);
    }

    /**
     * ToText refuses a number that is not from 0 to 255 and a missing base.
     */
    @Test
    @DisplayName("toText refuses a number that is not from 0 to 255 and a missing base")
    void toTextRefusesOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> NumberConvertStep.toText(-1, DEC));
        assertThrows(IllegalArgumentException.class, () -> NumberConvertStep.toText(256, HEX));
        assertThrows(IllegalArgumentException.class, () -> NumberConvertStep.toText(200, null));
    }

    /**
     * The forms that are accepted as 200.
     */
    @Test
    @DisplayName("the forms that are accepted as 200")
    void acceptTable() {
        String[] hexForms = {"c8", "C8", "0xC8", "0X00c8", " c8 "};
        String[] binaryForms = {"11001000", "1100 1000", "0b11001000", "011001000", "0B 1100 1000", "\t1100\n1000 "};
        String[] decimalForms = {"200", "0200", " 2 0 0 "};

        for (String text : hexForms) {
            assertEquals(200, NumberConvertStep.parse(text, HEX), "[" + text + "] as hex");
        }
        for (String text : binaryForms) {
            assertEquals(200, NumberConvertStep.parse(text, BIN), "[" + text + "] as binary");
        }
        for (String text : decimalForms) {
            assertEquals(200, NumberConvertStep.parse(text, DEC), "[" + text + "] as decimal");
        }
    }

    /**
     * The forms that are refused are -1 or not 200.
     */
    @Test
    @DisplayName("the forms that are refused are -1 or not 200")
    void rejectTable() {
        // Texts that are not a number in the base at all.
        Object[][] invalid = {
            {"", HEX}, {"", BIN}, {"", DEC}, {"   ", DEC},
            {"0x", HEX}, {"0X", HEX}, {"0b", BIN}, {"0B", BIN},
            {"11001000", HEX},         // 0x11001000 is more than 255
            {"0xC8", DEC},             // the prefix is only taken off a hex answer
            {"0xC8", BIN},
            {"0b11001000", HEX},       // 0b is only taken off a binary answer
            {"0b11001000", DEC},
            {"-200", DEC}, {"+200", DEC}, {"200.0", DEC}, {"c8h", HEX}, {"-C8", HEX},
            {"99999999999", DEC}, {"FFFFFFFFF", HEX}, {"256", DEC}, {"100", HEX},
            {"1 0000 0000", BIN},      // 256
            {"0x0xC8", HEX}, {"C 8 x", HEX}, {"2", BIN}, {"1100 1002", BIN},
            {"G8", HEX},
            {"\u0662\u0660\u0660", DEC},   // Arabic-Indic digits for 200
            {"\uff23\uff18", HEX},         // full width C8
            {"\u00a0200", DEC},            // a no-break space is not a space that is removed
            {"00000000000000200", DEC},    // 17 digits
            {"0000000011001000" + "0", BIN}, // 17 digits
        };

        for (Object[] row : invalid) {
            assertEquals(-1, NumberConvertStep.parse((String) row[0], (NumberBase) row[1]),
                    "[" + row[0] + "] as " + row[1]);
        }

        // Texts that are a number in the base, but not 200.
        assertEquals(201, NumberConvertStep.parse("C9", HEX));
        assertEquals(18, NumberConvertStep.parse("12", HEX));
        assertEquals(12, NumberConvertStep.parse("12", DEC));
        assertEquals(199, NumberConvertStep.parse("1100 0111", BIN));

        // 16 digits is the longest text that is read, and it can still be 200.
        assertEquals(200, NumberConvertStep.parse("0000000011001000", BIN));
        assertEquals(200, NumberConvertStep.parse("00000000000000C8", HEX));
        assertEquals(-1, NumberConvertStep.parse(null, DEC));
        assertEquals(-1, NumberConvertStep.parse("200", null));
    }

    /**
     * A number written in one base is never read as the same number in another base.
     */
    @Test
    @DisplayName("a number written in one base is never read as the same number in another base")
    void crossBaseRule() {
        int checked = 0;

        for (int number = NumberConvertStep.MIN_VALUE; number <= NumberConvertStep.MAX_VALUE; number++) {
            for (NumberBase source : NumberBase.values()) {
                for (NumberBase target : NumberBase.values()) {
                    if (source == target) {
                        continue;
                    }
                    String text = NumberConvertStep.toText(number, source);
                    int read = NumberConvertStep.parse(text, target);
                    assertTrue(read != number, number + " written in " + source + " is [" + text
                            + "] and was read in " + target + " as " + read);
                    checked++;
                }
            }
        }
        assertEquals(240 * 6, checked);

        // Examples named in the rule: -1 or another number.
        assertEquals(153, NumberConvertStep.parse("99", HEX));
        assertEquals(-1, NumberConvertStep.parse("C8", DEC));
    }

    /**
     * Parse never throws and agrees with a regular expression for any text.
     */
    @Test
    @DisplayName("parse never throws and agrees with a regular expression for any text")
    void parseNeverThrows() {
        String alphabet = "0123456789abcdefABCDEFxXbB .+-\t\n\u00a0\u0662\uff11gzh";
        Random random = new Random(20240601L);
        Pattern decimal = Pattern.compile("[0-9]{1,16}");
        Pattern hex = Pattern.compile("[0-9a-fA-F]{1,16}");
        Pattern binary = Pattern.compile("[01]{1,16}");

        for (int run = 0; run < 30000; run++) {
            int length = random.nextInt(24);
            StringBuilder typed = new StringBuilder();
            for (int i = 0; i < length; i++) {
                typed.append(alphabet.charAt(random.nextInt(alphabet.length())));
            }

            for (NumberBase base : NumberBase.values()) {
                int result = NumberConvertStep.parse(typed.toString(), base);

                String text = typed.toString().replaceAll("\\s+", "");
                if (base == HEX && text.matches("^0[xX].*")) {
                    text = text.substring(2);
                } else if (base == BIN && text.matches("^0[bB].*")) {
                    text = text.substring(2);
                }
                Pattern allowed = base == DEC ? decimal : base == HEX ? hex : binary;
                int expected = -1;
                if (allowed.matcher(text).matches()) {
                    BigInteger number = new BigInteger(text, base.getRadix());
                    if (number.compareTo(BigInteger.valueOf(255)) <= 0) {
                        expected = number.intValue();
                    }
                }
                assertEquals(expected, result, "[" + typed + "] as " + base);
            }
        }

        // A very long text is refused without being read.
        assertEquals(-1, NumberConvertStep.parse("1".repeat(100000), BIN));
    }

    /**
     * An answer in hex or binary counts for that component, a decimal answer for the base it came from.
     */
    @Test
    @DisplayName("an answer in hex or binary counts for that component, a decimal answer for the base it came from")
    void componentRule() {
        assertEquals(KnowledgeComponentKind.HEX_CONVERSION, NumberConvertStep.knowledgeComponent(DEC, HEX));
        assertEquals(KnowledgeComponentKind.HEX_CONVERSION, NumberConvertStep.knowledgeComponent(BIN, HEX));
        assertEquals(KnowledgeComponentKind.HEX_CONVERSION, NumberConvertStep.knowledgeComponent(HEX, DEC));

        assertEquals(KnowledgeComponentKind.BINARY_CONVERSION, NumberConvertStep.knowledgeComponent(DEC, BIN));
        assertEquals(KnowledgeComponentKind.BINARY_CONVERSION, NumberConvertStep.knowledgeComponent(HEX, BIN));
        assertEquals(KnowledgeComponentKind.BINARY_CONVERSION, NumberConvertStep.knowledgeComponent(BIN, DEC));

        assertEquals(101, KnowledgeComponentKind.HEX_CONVERSION.dbId());
        assertEquals(102, KnowledgeComponentKind.BINARY_CONVERSION.dbId());
        assertEquals("Encode Hex", KnowledgeComponentKind.HEX_CONVERSION.title());
        assertEquals("Binary Hex", KnowledgeComponentKind.BINARY_CONVERSION.title());

        assertThrows(IllegalArgumentException.class, () -> NumberConvertStep.knowledgeComponent(HEX, HEX));
        assertThrows(IllegalArgumentException.class, () -> NumberConvertStep.knowledgeComponent(null, HEX));
        assertThrows(IllegalArgumentException.class, () -> NumberConvertStep.knowledgeComponent(DEC, null));
    }

    /**
     * The six worked sentences for 200 are exactly these texts.
     */
    @Test
    @DisplayName("the six worked sentences for 200 are exactly these texts")
    void workedSentencesForTwoHundred() {
        assertEquals("200 / 16 = 12 remainder 8. 12 is C and 8 is 8, so 200 is C8 in hex.",
                NumberConvertStep.worked(200, DEC, HEX));
        assertEquals("The place values that add up to 200 are 128, 64, 8. "
                + "Put a 1 at each of them and a 0 at the others: 1100 1000.",
                NumberConvertStep.worked(200, DEC, BIN));
        assertEquals("C is 12 and 8 is 8. 12 x 16 + 8 = 200.",
                NumberConvertStep.worked(200, HEX, DEC));
        assertEquals("C is 1100 and 8 is 1000, so C8 is 1100 1000.",
                NumberConvertStep.worked(200, HEX, BIN));
        assertEquals("1100 is C and 1000 is 8, so 1100 1000 is C8 in hex.",
                NumberConvertStep.worked(200, BIN, HEX));
        assertEquals("The 1 bits of 1100 1000 are at the place values 128, 64, 8. They add up to 200.",
                NumberConvertStep.worked(200, BIN, DEC));
    }

    /**
     * A number that is one place value by itself has its own wording.
     */
    @Test
    @DisplayName("a number that is one place value by itself has its own wording")
    void workedSentencesForOnePlaceValue() {
        assertEquals("16 is itself a place value. Put a 1 there and a 0 at the others: 0001 0000.",
                NumberConvertStep.worked(16, DEC, BIN));
        assertEquals("The only 1 bit of 0001 0000 is at the place value 16, so the number is 16.",
                NumberConvertStep.worked(16, BIN, DEC));
        assertEquals("128 is itself a place value. Put a 1 there and a 0 at the others: 1000 0000.",
                NumberConvertStep.worked(128, DEC, BIN));
        assertEquals("The only 1 bit of 0100 0000 is at the place value 64, so the number is 64.",
                NumberConvertStep.worked(64, BIN, DEC));

        // The other four directions read the same for these numbers as for any other.
        assertEquals("32 / 16 = 2 remainder 0. 2 is 2 and 0 is 0, so 32 is 20 in hex.",
                NumberConvertStep.worked(32, DEC, HEX));
        assertEquals("2 is 2 and 0 is 0. 2 x 16 + 0 = 32.", NumberConvertStep.worked(32, HEX, DEC));
    }

    /**
     * Every worked sentence has the number, the right digits in between and the answer.
     */
    @Test
    @DisplayName("every worked sentence has the number, the right digits in between and the answer")
    void workedSentenceForEveryNumberAndDirection() {
        int checked = 0;

        for (int number = NumberConvertStep.MIN_VALUE; number <= NumberConvertStep.MAX_VALUE; number++) {
            for (NumberBase[] direction : DIRECTIONS) {
                NumberBase from = direction[0];
                NumberBase to = direction[1];
                String actual = NumberConvertStep.worked(number, from, to);

                assertEquals(expectedWorked(number, from, to), actual, number + " " + from + " to " + to);

                // The answer is in the sentence, and so is the number, except that a hex number
                // is named digit by digit when it is turned into decimal.
                assertTrue(actual.contains(NumberConvertStep.toText(number, to)), actual);
                if (!(from == HEX && to == DEC)) {
                    assertTrue(actual.contains(NumberConvertStep.toText(number, from)), actual);
                }
                // It ends with a full stop and has no leftover text from a template.
                assertTrue(actual.endsWith("."), actual);
                assertFalse(actual.contains("null") || actual.contains("%") || actual.contains("{"), actual);
                checked++;
            }
        }
        assertEquals(240 * 6, checked);
    }

    /**
     * The six hints for 200 are exactly these texts.
     */
    @Test
    @DisplayName("the six hints for 200 are exactly these texts")
    void hintsForTwoHundred() {
        assertEquals("Divide 200 by 16. The quotient is the first hex digit and the remainder is the second. "
                + "10 to 15 are written A to F.", NumberConvertStep.hint(200, DEC, HEX));
        assertEquals("The place values are 128, 64, 32, 16, 8, 4, 2, 1. Start with the largest one that fits "
                + "in 200, subtract it, and go on with what is left.", NumberConvertStep.hint(200, DEC, BIN));
        assertEquals("Multiply the first digit of C8 by 16 and add the second. A to F stand for 10 to 15.",
                NumberConvertStep.hint(200, HEX, DEC));
        assertEquals("Write each hex digit of C8 as 4 bits, using the place values 8, 4, 2, 1.",
                NumberConvertStep.hint(200, HEX, BIN));
        assertEquals("Split 1100 1000 into two groups of 4 bits and write each group as one hex digit. "
                + "10 to 15 are written A to F.", NumberConvertStep.hint(200, BIN, HEX));
        assertEquals("Add the place values 128, 64, 32, 16, 8, 4, 2, 1 of the bits that are 1 in 1100 1000.",
                NumberConvertStep.hint(200, BIN, DEC));
    }

    /**
     * A hint depends on nothing but the number to convert.
     */
    @Test
    @DisplayName("a hint depends on nothing but the number to convert")
    void hintDependsOnlyOnTheNumberToConvert() {
        for (NumberBase[] direction : DIRECTIONS) {
            NumberBase from = direction[0];
            NumberBase to = direction[1];

            // Cut the number out of the hint for 200 and what is left is the fixed sentence.
            String shown200 = NumberConvertStep.toText(200, from);
            String hint200 = NumberConvertStep.hint(200, from, to);
            int at = hint200.indexOf(shown200);
            assertTrue(at >= 0, "the hint for 200 does not name " + shown200 + ": " + hint200);
            assertEquals(at, hint200.lastIndexOf(shown200), "the number is named twice: " + hint200);
            String before = hint200.substring(0, at);
            String after = hint200.substring(at + shown200.length());

            // None of the texts of 200, in any base, is part of the fixed sentence.
            for (String text : new String[] {"200", "C8", "1100 1000"}) {
                assertFalse(before.contains(text) || after.contains(text),
                        "the fixed sentence holds " + text + ": " + hint200);
            }

            for (int number = NumberConvertStep.MIN_VALUE; number <= NumberConvertStep.MAX_VALUE; number++) {
                assertEquals(before + NumberConvertStep.toText(number, from) + after,
                        NumberConvertStep.hint(number, from, to), number + " " + from + " to " + to);
            }
        }
    }

    /**
     * The hex to binary and binary to hex hints do not hold the answer, also for the numbers whose
     * hex digits are only A and F.
     */
    @Test
    @DisplayName("the hex to binary and binary to hex hints do not hold the answer")
    void hintsDoNotHoldTheAnswer() {
        // The numbers 170, 175, 250 and 255 have only A and F as hex digits. Hint examples that
        // spelled out A as 1010 and F as 1111 gave the whole answer for them.
        assertEquals("Write each hex digit of AF as 4 bits, using the place values 8, 4, 2, 1.",
                NumberConvertStep.hint(175, HEX, BIN));
        assertEquals("Split 1010 1111 into two groups of 4 bits and write each group as one hex digit. "
                + "10 to 15 are written A to F.", NumberConvertStep.hint(175, BIN, HEX));

        for (int number = NumberConvertStep.MIN_VALUE; number <= NumberConvertStep.MAX_VALUE; number++) {
            String hexToBinary = NumberConvertStep.hint(number, HEX, BIN);
            String binaryToHex = NumberConvertStep.hint(number, BIN, HEX);
            String binaryAnswer = NumberConvertStep.toText(number, BIN);
            String hexAnswer = NumberConvertStep.toText(number, HEX);

            // The answer, as a whole word, is not in the hint.
            assertFalse(containsWholeWord(hexToBinary, binaryAnswer), hexToBinary);

            // The one exception: the fixed words "10 to 15" of the binary to hex hint are the whole word
            // 10 or 15, and those are the hex answers for 16 and 21. That is the range of the letters,
            // not an answer, so the check is only meaningful for the other numbers.
            boolean hexAnswerIsAFixedWord = hexAnswer.equals("10") || hexAnswer.equals("15");
            assertEquals(hexAnswerIsAFixedWord, containsWholeWord(binaryToHex, hexAnswer), binaryToHex);

            // No group of 4 bits is written in the fixed words of either hint. The number to convert
            // is cut out first: in the binary to hex hint it is made of such groups.
            assertFalse(containsFourBits(hexToBinary), hexToBinary);
            assertFalse(containsFourBits(binaryToHex.replace(binaryAnswer, "")), binaryToHex);
        }
    }

    /**
     * Worked, hint and the constructor refuse a number that is not asked and a bad direction.
     */
    @Test
    @DisplayName("worked, hint and the constructor refuse a number that is not asked and a bad direction")
    void badArgumentsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> NumberConvertStep.worked(15, DEC, HEX));
        assertThrows(IllegalArgumentException.class, () -> NumberConvertStep.hint(256, DEC, HEX));
        assertThrows(IllegalArgumentException.class, () -> NumberConvertStep.worked(200, HEX, HEX));
        assertThrows(IllegalArgumentException.class, () -> NumberConvertStep.hint(200, null, HEX));
        assertThrows(IllegalArgumentException.class, () -> NumberConvertStep.hint(200, HEX, null));
        assertThrows(IllegalArgumentException.class, () -> NumberConvertStep.worked(200, null, null));
        assertThrows(IllegalArgumentException.class, () -> new NumberConvertStep(15, DEC, HEX));
        assertThrows(IllegalArgumentException.class, () -> new NumberConvertStep(200, BIN, BIN));
    }

    /**
     * The constructor fills every field of the step.
     */
    @Test
    @DisplayName("the constructor fills every field of the step")
    void constructorFillsTheStep() {
        NumberConvertStep step = new NumberConvertStep(200, DEC, HEX);

        assertEquals(DEC, step.getFrom());
        assertEquals(HEX, step.getTo());
        assertEquals("200", step.getValue());
        assertEquals("C8", step.getAnswer());
        assertEquals(NumberConvertStep.worked(200, DEC, HEX), step.getWorked());
        assertNull(step.getUserResponse());
        assertEquals(200, step.number());
        assertTrue(step.isConversion());
        assertEquals("Convert 200 (decimal) to hexadecimal.", step.question());

        NumberConvertStep binary = new NumberConvertStep(200, BIN, DEC);
        assertEquals("1100 1000", binary.getValue());
        assertEquals("200", binary.getAnswer());
        assertEquals("Convert 1100 1000 (binary) to decimal.", binary.question());
    }

    /**
     * Step data that holds no conversion is not a conversion.
     */
    @Test
    @DisplayName("step data that holds no conversion is not a conversion")
    void incompleteStepsAreNotConversions() {
        assertFalse(new NumberConvertStep().isConversion());
        assertEquals(-1, new NumberConvertStep().number());

        NumberConvertStep step = new NumberConvertStep(200, DEC, HEX);
        step.setTo(null);
        assertFalse(step.isConversion());

        step = new NumberConvertStep(200, DEC, HEX);
        step.setTo(DEC);
        assertFalse(step.isConversion());

        step = new NumberConvertStep(200, DEC, HEX);
        step.setValue(null);
        assertFalse(step.isConversion());

        step = new NumberConvertStep(200, DEC, HEX);
        step.setValue("15");
        assertFalse(step.isConversion());

        step = new NumberConvertStep(200, DEC, HEX);
        step.setValue("C8");
        assertFalse(step.isConversion(), "C8 is not a decimal number");

        // Step data of another screen: JSon with other fields only.
        NumberConvertStep other = gson.fromJson("{\"question\":\"A\",\"ascii\":\"01000001\"}", NumberConvertStep.class);
        assertFalse(other.isConversion());
    }

    /**
     * A step keeps all its fields through JSon.
     */
    @Test
    @DisplayName("a step keeps all its fields through JSon")
    void gsonRoundTrip() {
        NumberConvertStep step = new NumberConvertStep(175, BIN, HEX);
        step.setUserResponse("af");

        String json = gson.toJson(step);
        NumberConvertStep back = gson.fromJson(json, NumberConvertStep.class);

        assertEquals(BIN, back.getFrom());
        assertEquals(HEX, back.getTo());
        assertEquals("1010 1111", back.getValue());
        assertEquals("AF", back.getAnswer());
        assertEquals(step.getWorked(), back.getWorked());
        assertEquals("af", back.getUserResponse());
        assertEquals(175, back.number());
        assertTrue(back.isConversion());
        assertTrue(json.contains("\"from\":\"BINARY\""), json);
    }

    /**
     * The hex and binary step types show the Convert Numbers screen and ASCII still shows Encode.
     */
    @Test
    @DisplayName("the hex and binary step types show the Convert Numbers screen and ASCII still shows Encode")
    void screenOfTheStepTypes() {
        assertEquals(StepSelection.NUMBER_CONVERT, StepSubType.ENCODE_HEX.getViewName());
        assertEquals(StepSelection.NUMBER_CONVERT, StepSubType.ENCODE_BINARY.getViewName());
        assertEquals(StepSelection.ENCODE, StepSubType.ENCODE_ASCII.getViewName());
    }

    /**
     * The first 18 problem types keep their order and the two new ones come after them.
     */
    @Test
    @DisplayName("the first 18 problem types keep their order and the two new ones come after them")
    void problemTypeOrderIsKept() {
        ProblemType[] expected = {
            ProblemType.ALL, ProblemType.ASCII_ENCODE, ProblemType.ADD_ONE_BIT, ProblemType.PAD_ZEROS,
            ProblemType.ADD_MSG_LENGTH, ProblemType.PREPARE_SCHEDULE, ProblemType.INITIALIZE_VARS,
            ProblemType.COMPRESS_ROUND, ProblemType.ROTATE_BITS, ProblemType.SHIFT_BITS, ProblemType.XOR_BITS,
            ProblemType.ADD_BITS, ProblemType.MAJORITY_FUNCTION, ProblemType.CHOICE_FUNCTION,
            ProblemType.SHA_ZERO, ProblemType.SHA_ONE, ProblemType.STEP_COMPLETION_REPLY, ProblemType.REQUEST_HINT
        };
        ProblemType[] actual = ProblemType.values();

        assertEquals(20, actual.length);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], actual[i], "position " + i);
        }
        assertEquals(ProblemType.HEX_CONVERT, actual[18]);
        assertEquals(ProblemType.BINARY_CONVERT, actual[19]);
        assertEquals("Encode Hex", ProblemType.HEX_CONVERT.getRequestName());
        assertEquals("Binary Hex", ProblemType.BINARY_CONVERT.getRequestName());
    }

    /**
     * Whether a text holds the word as a whole word: a token that has no letter or digit
     * directly before or after it.
     */
    private static boolean containsWholeWord(String text, String word) {
        return Pattern.compile("(?<![A-Za-z0-9])" + Pattern.quote(word) + "(?![A-Za-z0-9])").matcher(text).find();
    }

    /**
     * Whether a text holds a whole word of exactly four 0 and 1 digits, a group of 4 bits.
     */
    private static boolean containsFourBits(String text) {
        return Pattern.compile("(?<![A-Za-z0-9])[01]{4}(?![A-Za-z0-9])").matcher(text).find();
    }

    /**
     * The worked sentence for a number and a direction, built here from
     * Integer's own conversions and not from the code under test.
     */
    private static String expectedWorked(int v, NumberBase from, NumberBase to) {
        int high = v >> 4;
        int low = v & 15;
        String bits = Integer.toBinaryString(v + 256).substring(1);
        String highBits = bits.substring(0, 4);
        String lowBits = bits.substring(4);
        String grouped = highBits + " " + lowBits;
        String hex = Integer.toHexString(v).toUpperCase();
        String highHex = Integer.toHexString(high).toUpperCase();
        String lowHex = Integer.toHexString(low).toUpperCase();
        List<Integer> places = new ArrayList<>();
        for (int bit = 7; bit >= 0; bit--) {
            if ((v & (1 << bit)) != 0) {
                places.add(1 << bit);
            }
        }
        String placeList = places.toString().replace("[", "").replace("]", "");
        boolean single = places.size() == 1;

        if (from == DEC && to == HEX) {
            return v + " / 16 = " + high + " remainder " + low + ". " + high + " is " + highHex + " and "
                    + low + " is " + lowHex + ", so " + v + " is " + hex + " in hex.";
        }
        if (from == DEC && to == BIN) {
            return single
                    ? v + " is itself a place value. Put a 1 there and a 0 at the others: " + grouped + "."
                    : "The place values that add up to " + v + " are " + placeList
                    + ". Put a 1 at each of them and a 0 at the others: " + grouped + ".";
        }
        if (from == HEX && to == DEC) {
            return highHex + " is " + high + " and " + lowHex + " is " + low + ". " + high + " x 16 + "
                    + low + " = " + v + ".";
        }
        if (from == HEX && to == BIN) {
            return highHex + " is " + highBits + " and " + lowHex + " is " + lowBits + ", so " + hex
                    + " is " + grouped + ".";
        }
        if (from == BIN && to == HEX) {
            return highBits + " is " + highHex + " and " + lowBits + " is " + lowHex + ", so " + grouped
                    + " is " + hex + " in hex.";
        }
        return single
                ? "The only 1 bit of " + grouped + " is at the place value " + v + ", so the number is " + v + "."
                : "The 1 bits of " + grouped + " are at the place values " + placeList + ". They add up to "
                + v + ".";
    }
}
