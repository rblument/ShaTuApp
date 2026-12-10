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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.regis.shatu.svc.SHA_256;

/**
 * Checks the text and the numbers of the two lesson pages. Every number the
 * pages print is worked out again here, from the repository's own padding, from
 * BigDecimal square roots and from the JDK's SHA-256, and compared with the
 * constant in LessonContent. No window, database or port is used.
 */
class LessonContentTest {

    private static final byte[] ABC = "abc".getBytes(StandardCharsets.US_ASCII);

    private static final int BLOCK_BITS = 512;

    private static final int WORD_BITS = Integer.SIZE;

    private static final int BLOCK_WORDS = BLOCK_BITS / WORD_BITS;

    private static final int LENGTH_BITS = Long.SIZE;

    // ---- titles and page shape ----

    @Test
    void stepTitlesAreTheSevenOutcomeLinesInOrder() {
        assertEquals(List.of(
                "Convert to ASCII encoded bytes.",
                "Add a single '1' bit.",
                "Pad with '0' till 448 bits.",
                "Add 64-bit message length."), LessonContent.PREPROCESSING_TITLES);
        assertEquals(List.of(
                "Prepare the message schedule.",
                "Initialize the working variables.",
                "Perform sixty-four compression rounds."), LessonContent.HASH_TITLES);
    }

    @Test
    void eachPageHoldsItsTitlesInOrder() {
        assertInOrder(LessonContent.preprocessingPage(), List.of(
                "<h2>Message Preprocessing</h2>",
                "<h3>1. Convert to ASCII encoded bytes.</h3>",
                "<h3>2. Add a single '1' bit.</h3>",
                "<h3>3. Pad with '0' till 448 bits.</h3>",
                "<h3>4. Add 64-bit message length.</h3>"));
        assertInOrder(LessonContent.hashPage(), List.of(
                "<h2>Hash Computation</h2>",
                "<h3>1. Prepare the message schedule.</h3>",
                "<h3>2. Initialize the working variables.</h3>",
                "<h3>3. Perform sixty-four compression rounds.</h3>"));
    }

    @Test
    void bothPagesAreAscii() {
        assertTrue(StandardCharsets.US_ASCII.newEncoder().canEncode(LessonContent.preprocessingPage()));
        assertTrue(StandardCharsets.US_ASCII.newEncoder().canEncode(LessonContent.hashPage()));
    }

    @Test
    void eachPageEndsWithItsPracticeScreenLine() {
        assertTrue(LessonContent.preprocessingPage().endsWith(
                "<p>Steps 1 to 4 each have their own practice screen in the step list.</p>\n</body></html>"));
        assertTrue(LessonContent.hashPage().endsWith(
                "<p>Steps 1 to 3 each have their own practice screen in the step list.</p>\n</body></html>"));
    }

    @Test
    void theStandardsNamesAreGivenOnce() {
        String both = LessonContent.preprocessingPage() + LessonContent.hashPage();
        assertEquals(1, count(both, "iteration"));
        assertEquals(1, count(both, "message digest"));
        assertEquals(1, count(both, "start as copies of them"));
        assertEquals(0, count(LessonContent.preprocessingPage(), "FIPS 180-4"));
    }

    // ---- the worked example "abc", recomputed ----

    @Test
    void bytesOfTheExampleMessageMatchTheConstants() {
        assertEquals("abc", LessonContent.MESSAGE);
        List<String> hex = new ArrayList<>();
        List<String> bits = new ArrayList<>();
        for (byte value : ABC) {
            hex.add(String.format("%02x", value));
            bits.add(String.format("%8s", Integer.toBinaryString(value)).replace(' ', '0'));
        }
        assertEquals(hex, LessonContent.MESSAGE_HEX);
        assertEquals(bits, LessonContent.MESSAGE_BINARY);
        assertEquals(List.of("61", "62", "63"), hex);
        assertEquals(ABC.length * Byte.SIZE, LessonContent.MESSAGE_BITS);
        assertEquals(24, LessonContent.MESSAGE_BITS);
    }

    @Test
    void paddedExampleIsOneBlockWithTheStatedPieces() {
        int[] words = SHA_256.instance().pad(ABC);
        assertEquals(BLOCK_WORDS, words.length);
        assertEquals(LessonContent.BLOCK_BITS, words.length * WORD_BITS);

        // The last two words hold the length of the message in bits.
        long length = ((long) words[words.length - 2] << 32) | (words[words.length - 1] & 0xffffffffL);
        assertEquals(LessonContent.MESSAGE_BITS, length);
        assertEquals(LessonContent.LENGTH_FIELD_HEX,
                String.format("%08x%08x", words[words.length - 2], words[words.length - 1]));

        // Message bits, then a 1 bit, then the zeros, then the 64-bit length.
        String message = String.join("", LessonContent.MESSAGE_BINARY);
        String zeros = "0".repeat(LessonContent.ZERO_BITS);
        String lengthField = new BigInteger(LessonContent.LENGTH_FIELD_HEX, 16).toString(2);
        lengthField = "0".repeat(LENGTH_BITS - lengthField.length()) + lengthField;
        assertEquals(message + "1" + zeros + lengthField, bitString(words));

        // 423 comes from 512 - 64 - 1 - 24.
        assertEquals(BLOCK_BITS - LENGTH_BITS - 1 - ABC.length * Byte.SIZE, LessonContent.ZERO_BITS);
        assertEquals(423, LessonContent.ZERO_BITS);
    }

    @Test
    void padTargetsFollowTheMessageSize() {
        int maxOneBlock = -1;
        int minTwoBlocks = -1;
        int maxTwoBlocks = -1;
        for (int bytes = 0; bytes <= 300; bytes++) {
            int[] words = SHA_256.instance().pad(new byte[bytes]);
            int blocks = words.length / BLOCK_WORDS;
            int beforeLength = words.length * WORD_BITS - LENGTH_BITS;
            if (blocks == 1) {
                maxOneBlock = bytes;
                assertEquals(448, beforeLength, bytes + " bytes");
            }
            if (blocks == 2) {
                if (minTwoBlocks < 0) {
                    minTwoBlocks = bytes;
                }
                maxTwoBlocks = bytes;
                assertEquals(960, beforeLength, bytes + " bytes");
            }
        }
        assertEquals(55, maxOneBlock);
        assertEquals(56, minTwoBlocks);
        assertEquals(119, maxTwoBlocks);
        assertEquals(3, SHA_256.instance().pad(new byte[120]).length / BLOCK_WORDS);

        assertEquals(maxOneBlock, LessonContent.MAX_ONE_BLOCK_BYTES);
        assertEquals(minTwoBlocks, LessonContent.MIN_TWO_BLOCK_BYTES);
        assertEquals(maxTwoBlocks, LessonContent.MAX_TWO_BLOCK_BYTES);
        assertEquals(448, LessonContent.PAD_TARGET_BITS);
        assertEquals(960, LessonContent.LONG_PAD_TARGET_BITS);
        assertEquals(BLOCK_BITS - LENGTH_BITS, LessonContent.PAD_TARGET_BITS);
        assertEquals(LessonContent.PAD_TARGET_BITS + BLOCK_BITS, LessonContent.LONG_PAD_TARGET_BITS);
    }

    @Test
    void fixedSizesAreTheStandardsSizes() throws Exception {
        assertEquals(Byte.SIZE, LessonContent.BYTE_BITS);
        assertEquals(Integer.SIZE, LessonContent.WORD_BITS);
        assertEquals(BLOCK_BITS, LessonContent.BLOCK_BITS);
        assertEquals(BLOCK_WORDS, LessonContent.WORDS_PER_BLOCK);
        assertEquals(Long.SIZE, LessonContent.LENGTH_FIELD_BITS);
        assertEquals(MessageDigest.getInstance("SHA-256").getDigestLength() * Byte.SIZE,
                LessonContent.HASH_BITS);
        assertEquals(LessonContent.WORD_BITS / 4, LessonContent.HEX_DIGITS_PER_WORD);

        // One constant K for each of the rounds, and one schedule word for each round.
        assertEquals(sha256Constant("K").length, LessonContent.ROUNDS);
        assertEquals(LessonContent.ROUNDS, LessonContent.SCHEDULE_WORDS);
        assertEquals(64, LessonContent.ROUNDS);
    }

    @Test
    void startingValuesAreTheSquareRootsOfTheFirstEightPrimes() {
        List<Integer> primes = new ArrayList<>();
        for (int candidate = 2; primes.size() < 8; candidate++) {
            boolean isPrime = true;
            for (int divisor = 2; divisor * divisor <= candidate; divisor++) {
                if (candidate % divisor == 0) {
                    isPrime = false;
                    break;
                }
            }
            if (isPrime) {
                primes.add(candidate);
            }
        }
        assertEquals(primes, LessonContent.PRIMES);
        assertEquals(List.of(2, 3, 5, 7, 11, 13, 17, 19), primes);

        // First 32 bits of the fractional part of each square root.
        BigDecimal twoToThe32 = new BigDecimal(BigInteger.ONE.shiftLeft(32));
        List<String> values = new ArrayList<>();
        for (int prime : primes) {
            BigDecimal root = BigDecimal.valueOf(prime).sqrt(new MathContext(60));
            BigDecimal fraction = root.subtract(new BigDecimal(root.toBigInteger()));
            values.add(String.format("%08x", fraction.multiply(twoToThe32).toBigInteger()));
        }
        assertEquals(values, LessonContent.START_VALUES);
    }

    @Test
    void startingValuesMatchTheRepositorysOwnSha256() throws Exception {
        int[] own = sha256Constant("H0");
        assertEquals(own.length, LessonContent.START_VALUES.size());
        for (int i = 0; i < own.length; i++) {
            assertEquals(String.format("%08x", own[i]), LessonContent.START_VALUES.get(i));
        }
    }

    @Test
    void hashOfTheExampleStartsWithTheConstant() throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(ABC);
        StringBuilder firstWord = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            firstWord.append(String.format("%02x", digest[i]));
        }
        assertEquals(firstWord.toString(), LessonContent.MESSAGE_HASH_START);
        assertEquals("ba7816bf", LessonContent.MESSAGE_HASH_START);
        assertEquals(LessonContent.HEX_DIGITS_PER_WORD, LessonContent.MESSAGE_HASH_START.length());
    }

    // ---- the items on the Message Preprocessing page ----

    @Test
    void preprocessingPageHoldsEachItem() {
        String page = LessonContent.preprocessingPage();
        String bits = "01100001 01100010 01100011";

        // why the message is padded
        assertTrue(page.contains("They end with a padded message whose length is a multiple of 512 bits."));
        // step 1: one byte for an ASCII character, the bytes of abc, 24 bits
        assertTrue(page.contains("For ASCII characters, each character becomes one byte (8 bits): its ASCII code."));
        assertTrue(page.contains("The message <tt>abc</tt> becomes the bytes <tt>61 62 63</tt> in hex"));
        assertTrue(page.contains("the length of the message in bits is 24."));
        // step 2: the 1 bit goes after the last bit
        assertTrue(page.contains("A single 1 bit is added right after the last bit of the message."));
        assertTrue(page.contains("<tt>" + bits + " 1</tt>"));
        // step 3: the rule, the 423, and the 448 and 960 cases
        assertTrue(page.contains("as few as possible, so that the length (the message, the 1 bit and the zeros"
                + " together) is 448 more than a multiple of 512 bits."));
        assertTrue(page.contains("<tt>abc</tt> that is 448 - (24 + 1) = 423 zero bits."));
        assertTrue(page.contains("add up to 448 bits."));
        assertTrue(page.contains("A message of up to 55 bytes comes to 448 bits this way, like <tt>abc</tt>."));
        assertTrue(page.contains("A message of 56 to 119 bytes comes to 960 bits instead (448 + 512)."));
        // step 4: the length field, and one block
        assertTrue(page.contains("The last 64 bits hold the length of the original message in bits,"
                + " written as a binary number with the most significant bit on the left."));
        assertTrue(page.contains("the length is 24, so these 64 bits are <tt>0000000000000018</tt> in hex."));
        assertTrue(page.contains("Now the padded message is a multiple of 512 bits long."));
        assertTrue(page.contains("24 + 1 + 423 + 64 = 512, so it is exactly one 512-bit block."));
    }

    @Test
    void byteRowsHoldEachCharacterItsHexAndItsBits() {
        String page = LessonContent.preprocessingPage();
        String[] hex = {"61", "62", "63"};
        String[] bits = {"01100001", "01100010", "01100011"};
        for (int i = 0; i < ABC.length; i++) {
            String row = LessonContent.byteRow(i);
            assertEquals("<tr><td><tt>" + (char) ABC[i] + "</tt></td><td><tt>" + hex[i]
                    + "</tt></td><td><tt>" + bits[i] + "</tt></td></tr>", row);
            assertTrue(page.contains(row));
        }
    }

    // ---- the items on the Hash Computation page ----

    @Test
    void hashPageHoldsEachItem() {
        String page = LessonContent.hashPage();

        // the blocks, and the steps run once for each
        assertTrue(page.contains("The padded message is split into 512-bit blocks."));
        assertTrue(page.contains("Each block is processed in order, from the first to the last. The three"
                + " numbered steps below, and the addition after the rounds, run once for each block."));
        // the starting values and where they come from
        assertTrue(page.contains("Before the first block, H0 to H7 are set to eight fixed starting values."));
        assertTrue(page.contains("the first 32 bits of the fractional part of the square root of each of the"
                + " first eight prime numbers."));
        // step 1: the schedule
        assertTrue(page.contains("The message schedule is a list of 64 words, W0 to W63, each 32 bits long."));
        assertTrue(page.contains("W0 to W15 are the 16 words of the block itself, in order."));
        assertTrue(page.contains("Each of W16 to W63 (call it W<sub>t</sub>) is computed from the four earlier"
                + " words W<sub>t-2</sub>, W<sub>t-7</sub>, W<sub>t-15</sub> and W<sub>t-16</sub>."));
        assertTrue(page.contains("That gives one word for each of the 64 rounds."));
        // step 2: a to h from H0 to H7, first block and later blocks, the names
        assertTrue(page.contains("the eight working variables a to h are set from H0 to H7:"));
        assertTrue(page.contains("For the first block, H0 to H7 hold the starting values from the table above."
                + " For every later block, they hold the values the block before it left."));
        assertTrue(page.contains("In the standard, the eight working variables are a to h. H0 to H7 are the"
                + " eight words of the hash value, and a to h start as copies of them."));
        // step 3: round t
        assertTrue(page.contains("Round t, for t from 0 to 63, uses the schedule word W<sub>t</sub> and a"
                + " constant K<sub>t</sub>, and updates all eight of a to h. The rounds run in order, 64 in all."));
        // after the rounds: the additions, the hash, H0 for abc
        assertTrue(page.contains("When round 63 is done, a to h are added to H0 to H7: <tt>H0 = H0 + a</tt>,"
                + " <tt>H1 = H1 + b</tt>, and so on up to <tt>H7 = H7 + h</tt>."
                + " Each addition is modulo 2 to the power 32."));
        assertTrue(page.contains("After the last block, H0 to H7 written one after another, H0 first, are the"
                + " 256-bit hash."));
        assertTrue(page.contains("For <tt>abc</tt>, H0 ends as <tt>ba7816bf</tt>, the first 8 hex digits of the"
                + " SHA-256 hash of <tt>abc</tt>."));
        // the standard's own words, once
        assertTrue(page.contains("the standard (FIPS 180-4) calls a round an iteration and the 256-bit hash the"
                + " message digest."));
    }

    @Test
    void startingValueTableHoldsEveryPrimeNameAndValue() {
        String page = LessonContent.hashPage();
        int[] primes = {2, 3, 5, 7, 11, 13, 17, 19};
        String[] values = {"6a09e667", "bb67ae85", "3c6ef372", "a54ff53a",
            "510e527f", "9b05688c", "1f83d9ab", "5be0cd19"};
        for (int i = 0; i < 8; i++) {
            String row = LessonContent.startingValueRow(i);
            assertEquals("<tr><td>" + primes[i] + "</td><td>H" + i + "</td><td><tt>" + values[i]
                    + "</tt></td></tr>", row);
            assertTrue(page.contains(row));
        }
    }

    @Test
    void workingVariableTableHoldsAllEightRows() {
        String page = LessonContent.hashPage();
        for (int i = 0; i < 8; i++) {
            String row = LessonContent.workingVariableRow(i);
            assertEquals("<tr><td><tt>" + (char) ('a' + i) + " = H" + i + "</tt></td></tr>", row);
            assertTrue(page.contains(row));
        }
    }

    // ---- helpers ----

    private static void assertInOrder(String page, List<String> parts) {
        int from = 0;
        for (String part : parts) {
            int at = page.indexOf(part, from);
            assertTrue(at >= 0, "missing or out of order: " + part);
            from = at + part.length();
        }
    }

    private static int count(String text, String part) {
        int found = 0;
        for (int at = text.indexOf(part); at >= 0; at = text.indexOf(part, at + part.length())) {
            found++;
        }
        return found;
    }

    private static String bitString(int[] words) {
        StringBuilder bits = new StringBuilder();
        for (int word : words) {
            String binary = Integer.toBinaryString(word);
            bits.append("0".repeat(WORD_BITS - binary.length())).append(binary);
        }
        return bits.toString();
    }

    private static int[] sha256Constant(String name) throws Exception {
        Field field = SHA_256.class.getDeclaredField(name);
        field.setAccessible(true);
        return (int[]) field.get(null);
    }
}
