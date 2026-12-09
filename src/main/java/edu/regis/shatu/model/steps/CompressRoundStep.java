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
package edu.regis.shatu.model.steps;

import edu.regis.shatu.model.aol.StepSubType;

/**
 * One round of the SHA-256 compression function, as a practice problem.
 *
 * The step holds the inputs of the round (the working variables a through h,
 * the round constant K and the message schedule word W), the two temporary
 * words T1 and T2 the student is asked to compute from them, and the student's
 * answer:
 *
 * <pre>
 *   T1 = h + Σ1(e) + Ch(e,f,g) + K + W
 *   T2 = Σ0(a) + Maj(a,b,c)
 * </pre>
 *
 * All additions are modulo 2^32. The expected words are worked out from the
 * inputs, so a step can always be checked again from its inputs alone, and the
 * tutor never has to trust the expected words sent back by the GUI.
 *
 * @author chand
 */
public class CompressRoundStep extends Step {
    /** The initial hash value H0 through H7, which are a through h in round 0. */
    private static final int[] INITIAL_HASH = {
        0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
        0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19};

    /** The round constant K0, which is used in round 0. */
    public static final int ROUND_ZERO_CONSTANT = 0x428a2f98;

    private int round;
    private int a, b, c, d, e, f, g, h;
    private int scheduleWord;
    private int roundConstant;

    /** The expected T1 and T2 as 8 hex digits, which are shown in See One. */
    private String expectedT1;
    private String expectedT2;

    private String studentT1;
    private String studentT2;

    public CompressRoundStep() {
        super(1, 0, StepSubType.COMPRESS_ROUND);
    }

    /**
     * Create the first round (round 0) of a message whose first schedule word
     * is the given one.
     *
     * @param scheduleWord W0, the first 32 bits of the padded message
     * @return a step with the inputs and the expected outputs of round 0
     */
    public static CompressRoundStep firstRound(int scheduleWord) {
        CompressRoundStep step = new CompressRoundStep();

        step.setRound(0);
        step.setWorkingVariables(INITIAL_HASH[0], INITIAL_HASH[1], INITIAL_HASH[2], INITIAL_HASH[3],
                INITIAL_HASH[4], INITIAL_HASH[5], INITIAL_HASH[6], INITIAL_HASH[7]);
        step.setRoundConstant(ROUND_ZERO_CONSTANT);
        step.setScheduleWord(scheduleWord);
        step.setExpectedOutputs();

        return step;
    }

    /**
     * Check whether this step has the inputs of round 0 of SHA-256, apart from
     * the schedule word, which depends on the message.
     *
     * @return true if the round, the working variables and the round constant
     * are the ones of round 0
     */
    public boolean hasFirstRoundInputs() {
        return round == 0 && roundConstant == ROUND_ZERO_CONSTANT
                && a == INITIAL_HASH[0] && b == INITIAL_HASH[1] && c == INITIAL_HASH[2] && d == INITIAL_HASH[3]
                && e == INITIAL_HASH[4] && f == INITIAL_HASH[5] && g == INITIAL_HASH[6] && h == INITIAL_HASH[7];
    }

    /**
     * Calculate T1 = h + Σ1(e) + Ch(e,f,g) + K + W modulo 2^32.
     *
     * @return T1 as a 32 bit word
     */
    public int calculateT1() {
        int sigma1 = Integer.rotateRight(e, 6) ^ Integer.rotateRight(e, 11) ^ Integer.rotateRight(e, 25);
        int choice = (e & f) ^ (~e & g);

        return h + sigma1 + choice + roundConstant + scheduleWord;
    }

    /**
     * Calculate T2 = Σ0(a) + Maj(a,b,c) modulo 2^32.
     *
     * @return T2 as a 32 bit word
     */
    public int calculateT2() {
        int sigma0 = Integer.rotateRight(a, 2) ^ Integer.rotateRight(a, 13) ^ Integer.rotateRight(a, 22);
        int majority = (a & b) ^ (a & c) ^ (b & c);

        return sigma0 + majority;
    }

    /** Work out the expected T1 and T2 from the inputs and keep them in the step. */
    public final void setExpectedOutputs() {
        expectedT1 = toHex(calculateT1());
        expectedT2 = toHex(calculateT2());
    }

    /**
     * Format a word as the 8 lower case hex digits the student is asked for.
     *
     * @param word a 32 bit word
     * @return e.g., "0000ff0a"
     */
    public static String toHex(int word) {
        return String.format("%08x", word);
    }

    public int getRound() { return round; }
    public void setRound(int round) { this.round = round; }
    public void setWorkingVariables(int a, int b, int c, int d, int e, int f, int g, int h) {
        this.a = a; this.b = b; this.c = c; this.d = d;
        this.e = e; this.f = f; this.g = g; this.h = h;
    }
    public int getA() { return a; }
    public int getB() { return b; }
    public int getC() { return c; }
    public int getD() { return d; }
    public int getE() { return e; }
    public int getF() { return f; }
    public int getG() { return g; }
    public int getH() { return h; }
    public int getScheduleWord() { return scheduleWord; }
    public void setScheduleWord(int scheduleWord) { this.scheduleWord = scheduleWord; }
    public int getRoundConstant() { return roundConstant; }
    public void setRoundConstant(int roundConstant) { this.roundConstant = roundConstant; }
    public String getExpectedT1() { return expectedT1; }
    public String getExpectedT2() { return expectedT2; }
    public String getStudentT1() { return studentT1; }
    public void setStudentT1(String studentT1) { this.studentT1 = studentT1; }
    public String getStudentT2() { return studentT2; }
    public void setStudentT2(String studentT2) { this.studentT2 = studentT2; }
}
