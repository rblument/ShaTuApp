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
package edu.regis.shatu.view;

import java.util.List;

/**
 * The text of the two lesson pages (Message Preprocessing and Hash
 * Computation) and the numbers shown on them. Every number is a constant
 * here and is put into the page by the code, so a test can recompute each one
 * and compare it with what the student reads. This class has no Swing code.
 */
public final class LessonContent {

    // Sizes fixed by the SHA-256 standard (FIPS 180-4).

    /** Bits in a byte. */
    public static final int BYTE_BITS = 8;

    /** Bits in a word. */
    public static final int WORD_BITS = 32;

    /** Words in a message block (W0 to W15). */
    public static final int WORDS_PER_BLOCK = 16;

    /** Bits in a message block. */
    public static final int BLOCK_BITS = 512;

    /** Bits in the message length that ends the padded message. */
    public static final int LENGTH_FIELD_BITS = 64;

    /** Words in the message schedule (W0 to W63). */
    public static final int SCHEDULE_WORDS = 64;

    /** Rounds for one block (t from 0 to 63). */
    public static final int ROUNDS = 64;

    /** Bits in the hash. */
    public static final int HASH_BITS = 256;

    /** Hex digits in one word. */
    public static final int HEX_DIGITS_PER_WORD = 8;

    /** Length the message, the 1 bit and the zeros reach when the message is short. */
    public static final int PAD_TARGET_BITS = 448;

    /** The same length one block later, for a message of 56 to 119 bytes. */
    public static final int LONG_PAD_TARGET_BITS = 960;

    /** The longest message, in bytes, whose padded form is one block. */
    public static final int MAX_ONE_BLOCK_BYTES = 55;

    /** The shortest message, in bytes, that needs a second block. */
    public static final int MIN_TWO_BLOCK_BYTES = 56;

    /** The longest message, in bytes, whose padded form is two blocks. */
    public static final int MAX_TWO_BLOCK_BYTES = 119;

    // The worked example.

    /** The message followed through both lessons. */
    public static final String MESSAGE = "abc";

    /** The ASCII code of each character of the message, in hex. */
    public static final List<String> MESSAGE_HEX = List.of("61", "62", "63");

    /** The ASCII code of each character of the message, in bits. */
    public static final List<String> MESSAGE_BINARY
            = List.of("01100001", "01100010", "01100011");

    /** The length of the message in bits. */
    public static final int MESSAGE_BITS = 24;

    /** The zero bits added to the message. */
    public static final int ZERO_BITS = 423;

    /** The last 64 bits of the padded message, in hex. */
    public static final String LENGTH_FIELD_HEX = "0000000000000018";

    /** H0 after the one block of the message, the start of its hash. */
    public static final String MESSAGE_HASH_START = "ba7816bf";

    /** The names of the eight working variables, in order. */
    public static final String WORKING_VARIABLES = "abcdefgh";

    // The starting values H0 to H7.

    /** The first eight primes. */
    public static final List<Integer> PRIMES = List.of(2, 3, 5, 7, 11, 13, 17, 19);

    /**
     * The first 32 bits of the fractional part of the square root of each of
     * the primes above, in hex. These are H0 to H7 before the first block.
     */
    public static final List<String> START_VALUES = List.of(
            "6a09e667", "bb67ae85", "3c6ef372", "a54ff53a",
            "510e527f", "9b05688c", "1f83d9ab", "5be0cd19");

    // The step titles, in the words of the course outcomes.

    /** The titles of the steps of Message Preprocessing, in order. */
    public static final List<String> PREPROCESSING_TITLES = List.of(
            "Convert to ASCII encoded bytes.",
            "Add a single '1' bit.",
            "Pad with '0' till " + PAD_TARGET_BITS + " bits.",
            "Add " + LENGTH_FIELD_BITS + "-bit message length.");

    /** The titles of the steps of Hash Computation, in order. */
    public static final List<String> HASH_TITLES = List.of(
            "Prepare the message schedule.",
            "Initialize the working variables.",
            "Perform sixty-four compression rounds.");

    private LessonContent() {
    }

    /**
     * Build the Message Preprocessing page.
     *
     * @return the page as HTML
     */
    public static String preprocessingPage() {
        String bits = String.join(" ", MESSAGE_BINARY);
        StringBuilder page = new StringBuilder("<html><body>\n");

        page.append("<h2>Message Preprocessing</h2>\n");
        page.append(p("Before the hash is computed, the message goes through the steps below."
                + " They end with a padded message whose length is a multiple of " + BLOCK_BITS
                + " bits. Each step is shown with the message " + tt(MESSAGE) + "."));

        page.append(stepHeading(1, PREPROCESSING_TITLES.get(0)));
        page.append(p("For ASCII characters, each character becomes one byte (" + BYTE_BITS
                + " bits): its ASCII code. The message " + tt(MESSAGE) + " becomes the bytes "
                + tt(String.join(" ", MESSAGE_HEX)) + " in hex, which in bits are:"));
        page.append("<table border=\"1\" cellpadding=\"4\">\n");
        page.append("<tr><td><b>Character</b></td><td><b>Hex</b></td><td><b>Bits</b></td></tr>\n");
        for (int i = 0; i < MESSAGE.length(); i++) {
            page.append(byteRow(i)).append("\n");
        }
        page.append("</table>\n");
        page.append(p("For " + tt(MESSAGE) + ", the length of the message in bits is "
                + MESSAGE_BITS + "."));

        page.append(stepHeading(2, PREPROCESSING_TITLES.get(1)));
        page.append(p("A single 1 bit is added right after the last bit of the message. For "
                + tt(MESSAGE) + " that gives " + tt(bits + " 1") + ", where the last 1 is the"
                + " new bit."));

        page.append(stepHeading(3, PREPROCESSING_TITLES.get(2)));
        page.append(p("Next, 0 bits are added after the 1 bit, as few as possible, so that the"
                + " length (the message, the 1 bit and the zeros together) is " + PAD_TARGET_BITS
                + " more than a multiple of " + BLOCK_BITS + " bits."));
        page.append(p("For " + tt(MESSAGE) + " that is " + PAD_TARGET_BITS + " - ("
                + MESSAGE_BITS + " + 1) = " + ZERO_BITS + " zero bits. The message, the 1 bit and"
                + " the zeros then add up to " + PAD_TARGET_BITS + " bits."));
        page.append(p("A message of up to " + MAX_ONE_BLOCK_BYTES + " bytes comes to "
                + PAD_TARGET_BITS + " bits this way, like " + tt(MESSAGE) + ". A message of "
                + MIN_TWO_BLOCK_BYTES + " to " + MAX_TWO_BLOCK_BYTES + " bytes comes to "
                + LONG_PAD_TARGET_BITS + " bits instead (" + PAD_TARGET_BITS + " + "
                + BLOCK_BITS + ")."));

        page.append(stepHeading(4, PREPROCESSING_TITLES.get(3)));
        page.append(p("The last " + LENGTH_FIELD_BITS + " bits hold the length of the original"
                + " message in bits, written as a binary number with the most significant bit on"
                + " the left. For " + tt(MESSAGE) + " the length is " + MESSAGE_BITS + ", so these "
                + LENGTH_FIELD_BITS + " bits are " + tt(LENGTH_FIELD_HEX) + " in hex."));
        page.append(p("Now the padded message is a multiple of " + BLOCK_BITS + " bits long. For "
                + tt(MESSAGE) + ", " + MESSAGE_BITS + " + 1 + " + ZERO_BITS + " + "
                + LENGTH_FIELD_BITS + " = " + BLOCK_BITS + ", so it is exactly one " + BLOCK_BITS
                + "-bit block."));

        page.append(p("Steps 1 to " + PREPROCESSING_TITLES.size() + " each have their own practice"
                + " screen in the step list."));
        page.append("</body></html>");
        return page.toString();
    }

    /**
     * Build the Hash Computation page.
     *
     * @return the page as HTML
     */
    public static String hashPage() {
        StringBuilder page = new StringBuilder("<html><body>\n");

        page.append("<h2>Hash Computation</h2>\n");
        page.append(p("The padded message is split into " + BLOCK_BITS + "-bit blocks. Each block"
                + " is processed in order, from the first to the last. The three numbered steps below,"
                + " and the addition after the rounds, run once for each block. The padded message for "
                + tt(MESSAGE) + " is one block, so they run once."));

        page.append("<h3>The starting values H0 to H7</h3>\n");
        page.append(p("Before the first block, H0 to H7 are set to eight fixed starting values."
                + " They were obtained by taking the first " + WORD_BITS + " bits of the fractional"
                + " part of the square root of each of the first eight prime numbers. In hex they"
                + " are:"));
        page.append("<table border=\"1\" cellpadding=\"4\">\n");
        page.append("<tr><td><b>Prime</b></td><td><b>Name</b></td><td><b>Value (hex)</b></td></tr>\n");
        for (int i = 0; i < START_VALUES.size(); i++) {
            page.append(startingValueRow(i)).append("\n");
        }
        page.append("</table>\n");

        page.append(stepHeading(1, HASH_TITLES.get(0)));
        page.append(p("The message schedule is a list of " + SCHEDULE_WORDS + " words, W0 to W"
                + (SCHEDULE_WORDS - 1) + ", each " + WORD_BITS + " bits long. W0 to W"
                + (WORDS_PER_BLOCK - 1) + " are the " + WORDS_PER_BLOCK + " words of the block"
                + " itself, in order. Each of W" + WORDS_PER_BLOCK + " to W"
                + (SCHEDULE_WORDS - 1) + " (call it W" + sub("t") + ") is computed from the four"
                + " earlier words W" + sub("t-2") + ", W" + sub("t-7") + ", W" + sub("t-15")
                + " and W" + sub("t-16") + ". That gives one word for each of the " + ROUNDS
                + " rounds."));

        page.append(stepHeading(2, HASH_TITLES.get(1)));
        page.append(p("At the start of each block, the eight working variables a to h are set"
                + " from H0 to H7:"));
        page.append("<table border=\"1\" cellpadding=\"4\">\n");
        for (int i = 0; i < WORKING_VARIABLES.length(); i++) {
            page.append(workingVariableRow(i)).append("\n");
        }
        page.append("</table>\n");
        page.append(p("For the first block, H0 to H7 hold the starting values from the table"
                + " above. For every later block, they hold the values the block before it left."
                + " In the standard, the eight working variables are a to h. H0 to H7 are the"
                + " eight words of the hash value, and a to h start as copies of them."));

        page.append(stepHeading(3, HASH_TITLES.get(2)));
        page.append(p("Round t, for t from 0 to " + (ROUNDS - 1) + ", uses the schedule word W"
                + sub("t") + " and a constant K" + sub("t") + ", and updates all eight of a to h."
                + " The rounds run in order, " + ROUNDS + " in all."));

        page.append("<h3>After the rounds</h3>\n");
        page.append(p("When round " + (ROUNDS - 1) + " is done, a to h are added to H0 to H7: "
                + tt("H0 = H0 + a") + ", " + tt("H1 = H1 + b") + ", and so on up to "
                + tt("H7 = H7 + h") + ". Each addition is modulo 2 to the power " + WORD_BITS + "."));
        page.append(p("After the last block, H0 to H7 written one after another, H0 first, are the "
                + HASH_BITS + "-bit hash. For " + tt(MESSAGE) + ", H0 ends as "
                + tt(MESSAGE_HASH_START) + ", the first " + HEX_DIGITS_PER_WORD
                + " hex digits of the SHA-256 hash of " + tt(MESSAGE) + "."));

        page.append(p("A note on names: the standard (FIPS 180-4) calls a round an iteration and"
                + " the " + HASH_BITS + "-bit hash the message digest."));
        page.append(p("Steps 1 to " + HASH_TITLES.size() + " each have their own practice screen"
                + " in the step list."));
        page.append("</body></html>");
        return page.toString();
    }

    /**
     * One row of the table of the bytes of the message.
     *
     * @param i the position of the character in the message
     * @return the table row
     */
    static String byteRow(int i) {
        return "<tr><td>" + tt(String.valueOf(MESSAGE.charAt(i))) + "</td><td>"
                + tt(MESSAGE_HEX.get(i)) + "</td><td>" + tt(MESSAGE_BINARY.get(i))
                + "</td></tr>";
    }

    /**
     * One row of the table of starting values.
     *
     * @param i the index of the value, 0 for H0
     * @return the table row
     */
    static String startingValueRow(int i) {
        return "<tr><td>" + PRIMES.get(i) + "</td><td>H" + i + "</td><td>"
                + tt(START_VALUES.get(i)) + "</td></tr>";
    }

    /**
     * One row of the table that sets a to h from H0 to H7.
     *
     * @param i the index of the working variable, 0 for a
     * @return the table row
     */
    static String workingVariableRow(int i) {
        return "<tr><td>" + tt(WORKING_VARIABLES.charAt(i) + " = H" + i) + "</td></tr>";
    }

    private static String stepHeading(int number, String title) {
        return "<h3>" + number + ". " + title + "</h3>\n";
    }

    private static String p(String text) {
        return "<p>" + text + "</p>\n";
    }

    private static String tt(String text) {
        return "<tt>" + text + "</tt>";
    }

    private static String sub(String text) {
        return "<sub>" + text + "</sub>";
    }
}
