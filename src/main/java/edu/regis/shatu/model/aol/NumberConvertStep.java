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

import java.math.BigInteger;

import edu.regis.shatu.model.KnowledgeComponentKind;

/**
 * Models one Convert Numbers step: an 8-bit whole number (16 to 255) written in
 * one base that the student must write in another base. The step holds the
 * two bases, the number as the student sees it, the answer in its one standard
 * form, a worked example of the conversion and the student's response. It is
 * saved as JSon in the data of a Step and of a StepCompletion.
 *
 * The static methods do all the work with the numbers and the texts, so that
 * the tutor and the view use the same rules and each rule can be tested on its
 * own.
 */
public class NumberConvertStep {

    /**
     * The smallest number that is asked, so that a hex answer always has two
     * digits and the top digit is never 0.
     */
    public static final int MIN_VALUE = 16;

    /**
     * The largest number that is asked, the biggest value of 8 bits.
     */
    public static final int MAX_VALUE = 255;

    /**
     * The most characters an answer may have once spaces and a 0x or 0b prefix
     * are removed. Longer texts are refused without being read.
     */
    private static final int MAX_ANSWER_LENGTH = 16;

    /**
     * The digits of a hex number, in order, so that the digit at position n is
     * the hex digit for the number n.
     */
    private static final String HEX_DIGITS = "0123456789ABCDEF";

    /**
     * The base of the number the student is given.
     */
    private NumberBase from;

    /**
     * The base the student must write the answer in.
     */
    private NumberBase to;

    /**
     * The number to convert, written in the base "from" the way the student
     * sees it (see toText).
     */
    private String value;

    /**
     * The answer, written in the base "to" in its one standard form. The tutor
     * does not read it back when it grades: it works the answer out again from
     * the value.
     */
    private String answer;

    /**
     * A sentence that shows how the conversion is done for this number.
     */
    private String worked;

    /**
     * The student's response, exactly as typed.
     */
    private String userResponse;

    /**
     * Default constructor, used when the step is read from JSon and by the view
     * when it only asks for a direction.
     */
    public NumberConvertStep() {

    }

    /**
     * Create the step for the given number and direction.
     *
     * @param number the number to convert (MIN_VALUE to MAX_VALUE)
     * @param from the base the student is given
     * @param to the base the student must answer in (not the same as from)
     * @throws IllegalArgumentException if the number is out of range or the
     * bases are missing or equal
     */
    public NumberConvertStep(int number, NumberBase from, NumberBase to) {
        requireDirection(from, to);
        requireValue(number);

        this.from = from;
        this.to = to;
        this.value = toText(number, from);
        this.answer = toText(number, to);
        this.worked = worked(number, from, to);
    }

    /**
     * Write a number in the given base in its one standard form: decimal as it
     * is, hex with two upper case digits, binary as 8 bits in two groups of 4.
     *
     * @param number a number from 0 to MAX_VALUE
     * @param base the base to write it in
     * @return the text, for example "200", "C8" or "1100 1000"
     * @throws IllegalArgumentException if the number is not from 0 to 255 or the
     * base is missing
     */
    public static String toText(int number, NumberBase base) {
        if (number < 0 || number > MAX_VALUE) {
            throw new IllegalArgumentException("Only the numbers 0 to " + MAX_VALUE + " can be written here.");
        }
        if (base == null) {
            throw new IllegalArgumentException("A number needs a base to be written in.");
        }

        switch (base) {
            case HEX:
                return String.format("%02X", number);
            case BINARY:
                String bits = String.format("%8s", Integer.toBinaryString(number)).replace(' ', '0');
                return bits.substring(0, 4) + " " + bits.substring(4);
            default:
                return Integer.toString(number);
        }
    }

    /**
     * Read what the student typed as a number in the given base.
     *
     * All spaces are removed first. A leading 0x or 0X is removed for a hex
     * answer and a leading 0b or 0B for a binary answer, and for no other base.
     * What is left must be 1 to 16 characters, each a digit of the base (the
     * letters A to F in either case for hex), and the number must not be
     * more than MAX_VALUE. Leading zeros are allowed. A sign, a decimal point or
     * a letter that is not a digit of the base makes the text invalid.
     *
     * @param typed the text to read, may be null
     * @param target the base the text must be written in
     * @return the number (0 to 255), or -1 if the text is not a valid number
     * in that base. This method never throws.
     */
    public static int parse(String typed, NumberBase target) {
        if (typed == null || target == null) {
            return -1;
        }

        String text = typed.replaceAll("\\s+", "");

        if (target == NumberBase.HEX && (text.startsWith("0x") || text.startsWith("0X"))) {
            text = text.substring(2);
        } else if (target == NumberBase.BINARY && (text.startsWith("0b") || text.startsWith("0B"))) {
            text = text.substring(2);
        }

        if (text.isEmpty() || text.length() > MAX_ANSWER_LENGTH) {
            return -1;
        }

        // Check each character on its own: BigInteger would also accept
        // digits of other alphabets.
        for (int i = 0; i < text.length(); i++) {
            if (!isDigit(text.charAt(i), target.getRadix())) {
                return -1;
            }
        }

        BigInteger number = new BigInteger(text, target.getRadix());
        if (number.compareTo(BigInteger.valueOf(MAX_VALUE)) > 0) {
            return -1;
        }
        return number.intValue();
    }

    /**
     * Return the knowledge component whose progress row a conversion counts
     * for. An answer in hex counts for Encode Hex and an answer in binary for
     * Binary Hex. An answer in decimal counts for the base the number came from.
     *
     * @param from the base the student is given
     * @param to the base the student must answer in
     * @return HEX_CONVERSION or BINARY_CONVERSION
     * @throws IllegalArgumentException if the bases are missing or equal
     */
    public static KnowledgeComponentKind knowledgeComponent(NumberBase from, NumberBase to) {
        requireDirection(from, to);

        if (to == NumberBase.HEX) {
            return KnowledgeComponentKind.HEX_CONVERSION;
        }
        if (to == NumberBase.BINARY) {
            return KnowledgeComponentKind.BINARY_CONVERSION;
        }
        // The answer is decimal, so the number came from hex or from binary.
        return from == NumberBase.HEX
                ? KnowledgeComponentKind.HEX_CONVERSION
                : KnowledgeComponentKind.BINARY_CONVERSION;
    }

    /**
     * Return one sentence that shows how the given number is converted, using
     * the real digits of this number.
     *
     * @param number the number to convert (MIN_VALUE to MAX_VALUE)
     * @param from the base the number is written in
     * @param to the base to convert it to
     * @return the sentence, for example for 200 from decimal to hex: "200 / 16 =
     * 12 remainder 8. 12 is C and 8 is 8, so 200 is C8 in hex."
     * @throws IllegalArgumentException if the number is out of range or the
     * bases are missing or equal
     */
    public static String worked(int number, NumberBase from, NumberBase to) {
        requireDirection(from, to);
        requireValue(number);

        int high = number / 16;
        int low = number % 16;
        String bits = toText(number, NumberBase.BINARY);
        String highBits = bits.substring(0, 4);
        String lowBits = bits.substring(5);
        String hex = toText(number, NumberBase.HEX);
        char highHex = HEX_DIGITS.charAt(high);
        char lowHex = HEX_DIGITS.charAt(low);
        boolean onePlaceValue = Integer.bitCount(number) == 1;

        switch (from) {
            case DECIMAL:
                if (to == NumberBase.HEX) {
                    return number + " / 16 = " + high + " remainder " + low + ". "
                            + high + " is " + highHex + " and " + low + " is " + lowHex
                            + ", so " + number + " is " + hex + " in hex.";
                }
                if (onePlaceValue) {
                    return number + " is itself a place value. Put a 1 there and a 0 at the others: " + bits + ".";
                }
                return "The place values that add up to " + number + " are " + placeValues(number)
                        + ". Put a 1 at each of them and a 0 at the others: " + bits + ".";
            case HEX:
                if (to == NumberBase.DECIMAL) {
                    return highHex + " is " + high + " and " + lowHex + " is " + low + ". "
                            + high + " x 16 + " + low + " = " + number + ".";
                }
                return highHex + " is " + highBits + " and " + lowHex + " is " + lowBits
                        + ", so " + hex + " is " + bits + ".";
            default:
                if (to == NumberBase.HEX) {
                    return highBits + " is " + highHex + " and " + lowBits + " is " + lowHex
                            + ", so " + bits + " is " + hex + " in hex.";
                }
                if (onePlaceValue) {
                    return "The only 1 bit of " + bits + " is at the place value " + number
                            + ", so the number is " + number + ".";
                }
                return "The 1 bits of " + bits + " are at the place values " + placeValues(number)
                        + ". They add up to " + number + ".";
        }
    }

    /**
     * Return the hint for a direction. Each direction has one fixed sentence
     * and only the number to convert, written in the base it is given in,
     * changes from one problem to the next, so a hint never depends on the
     * answer.
     *
     * @param number the number to convert (MIN_VALUE to MAX_VALUE)
     * @param from the base the number is written in
     * @param to the base to convert it to
     * @return the hint text
     * @throws IllegalArgumentException if the number is out of range or the
     * bases are missing or equal
     */
    public static String hint(int number, NumberBase from, NumberBase to) {
        requireDirection(from, to);
        requireValue(number);

        String shown = toText(number, from);

        switch (from) {
            case DECIMAL:
                if (to == NumberBase.HEX) {
                    return "Divide " + shown + " by 16. The quotient is the first hex digit and the remainder "
                            + "is the second. 10 to 15 are written A to F.";
                }
                return "The place values are 128, 64, 32, 16, 8, 4, 2, 1. Start with the largest one that fits in "
                        + shown + ", subtract it, and go on with what is left.";
            case HEX:
                if (to == NumberBase.DECIMAL) {
                    return "Multiply the first digit of " + shown + " by 16 and add the second. "
                            + "A to F stand for 10 to 15.";
                }
                return "Write each hex digit of " + shown + " as 4 bits, using the place values 8, 4, 2, 1.";
            default:
                if (to == NumberBase.HEX) {
                    return "Split " + shown + " into two groups of 4 bits and write each group as one hex digit. "
                            + "10 to 15 are written A to F.";
                }
                return "Add the place values 128, 64, 32, 16, 8, 4, 2, 1 of the bits that are 1 in " + shown + ".";
        }
    }

    /**
     * Return the number to convert as a number.
     *
     * @return the number, or -1 if this step has no valid value
     */
    public int number() {
        return parse(value, from);
    }

    /**
     * Return whether this step holds a complete conversion: two different
     * bases and a value in the base "from" that is from MIN_VALUE to
     * MAX_VALUE. Step data that another screen sent does not.
     *
     * @return true if the step can be shown, hinted and graded
     */
    public boolean isConversion() {
        if (from == null || to == null || from == to) {
            return false;
        }
        return number() >= MIN_VALUE;
    }

    /**
     * Return the question the student sees. Call it only when isConversion() is
     * true.
     *
     * @return for example "Convert 200 (decimal) to hexadecimal."
     */
    public String question() {
        return "Convert " + value + " (" + from.getName() + ") to " + to.getName() + ".";
    }

    /**
     * Return the base the student is given.
     *
     * @return the base of the number to convert
     */
    public NumberBase getFrom() {
        return from;
    }

    /**
     * Set the base the student is given.
     *
     * @param from the base of the number to convert
     */
    public void setFrom(NumberBase from) {
        this.from = from;
    }

    /**
     * Return the base the student must answer in.
     *
     * @return the base of the answer
     */
    public NumberBase getTo() {
        return to;
    }

    /**
     * Set the base the student must answer in.
     *
     * @param to the base of the answer
     */
    public void setTo(NumberBase to) {
        this.to = to;
    }

    /**
     * Return the number to convert as the student sees it.
     *
     * @return the text of the number, in the base "from"
     */
    public String getValue() {
        return value;
    }

    /**
     * Set the number to convert as the student sees it.
     *
     * @param value the text of the number, in the base "from"
     */
    public void setValue(String value) {
        this.value = value;
    }

    /**
     * Return the answer in its one standard form.
     *
     * @return the text of the answer, in the base "to"
     */
    public String getAnswer() {
        return answer;
    }

    /**
     * Set the answer in its one standard form.
     *
     * @param answer the text of the answer, in the base "to"
     */
    public void setAnswer(String answer) {
        this.answer = answer;
    }

    /**
     * Return the sentence that shows how this conversion is done.
     *
     * @return the worked example
     */
    public String getWorked() {
        return worked;
    }

    /**
     * Set the sentence that shows how this conversion is done.
     *
     * @param worked the worked example
     */
    public void setWorked(String worked) {
        this.worked = worked;
    }

    /**
     * Return the student's response.
     *
     * @return the text the student typed, or null if there is none yet
     */
    public String getUserResponse() {
        return userResponse;
    }

    /**
     * Set the student's response.
     *
     * @param userResponse the text the student typed
     */
    public void setUserResponse(String userResponse) {
        this.userResponse = userResponse;
    }

    /**
     * Return the place values of the 1 bits of a number, largest first.
     *
     * @param number the number
     * @return for example "128, 64, 8" for 200
     */
    private static String placeValues(int number) {
        StringBuilder places = new StringBuilder();

        for (int place = 128; place >= 1; place /= 2) {
            if ((number & place) != 0) {
                if (places.length() > 0) {
                    places.append(", ");
                }
                places.append(place);
            }
        }
        return places.toString();
    }

    /**
     * Return whether a character is a digit of a base. Only the digits 0 to 9
     * and the letters A to F, in either case, count.
     *
     * @param c the character
     * @param radix the number of different digits in the base
     * @return true if c is one of the digits of the base
     */
    private static boolean isDigit(char c, int radix) {
        int digit;

        if (c >= '0' && c <= '9') {
            digit = c - '0';
        } else if (c >= 'a' && c <= 'f') {
            digit = c - 'a' + 10;
        } else if (c >= 'A' && c <= 'F') {
            digit = c - 'A' + 10;
        } else {
            return false;
        }
        return digit < radix;
    }

    /**
     * Stop with a plain sentence if the two bases are missing or the same.
     */
    private static void requireDirection(NumberBase from, NumberBase to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("A conversion needs two bases.");
        }
        if (from == to) {
            throw new IllegalArgumentException("A number cannot be converted to the base it is already in.");
        }
    }

    /**
     * Stop with a plain sentence if the number is not one that is asked.
     */
    private static void requireValue(int number) {
        if (number < MIN_VALUE || number > MAX_VALUE) {
            throw new IllegalArgumentException("The number to convert must be from " + MIN_VALUE
                    + " to " + MAX_VALUE + ".");
        }
    }
}
