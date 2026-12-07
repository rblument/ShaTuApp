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
 *
 * @author chand
 */
public class CompressRoundStep extends Step {
    private int round;
    private int a, b, c, d, e, f, g, h;
    private int scheduleWord;
    private int roundConstant;
    private String studentT1;
    private String studentT2;

    public CompressRoundStep() {
        super(1, 0, StepSubType.COMPRESS_ROUND);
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
    public String getStudentT1() { return studentT1; }
    public void setStudentT1(String studentT1) { this.studentT1 = studentT1; }
    public String getStudentT2() { return studentT2; }
    public void setStudentT2(String studentT2) { this.studentT2 = studentT2; }
}
