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

/**
 * The three ways a whole number is written in the Convert Numbers practice
 * problem: decimal, hexadecimal and binary.
 */
public enum NumberBase {
    /**
     * Base 10, written with the digits 0 to 9.
     */
    DECIMAL(10, "decimal"),

    /**
     * Base 16, written with the digits 0 to 9 and A to F.
     */
    HEX(16, "hexadecimal"),

    /**
     * Base 2, written with the digits 0 and 1.
     */
    BINARY(2, "binary");

    /**
     * The number of different digits in this base (10, 16 or 2).
     */
    private final int radix;

    /**
     * The name of this base as it is written in a question for the student.
     */
    private final String name;

    /**
     * Initialize this enum object with its radix and its displayable name.
     *
     * @param radix the number of different digits in this base
     * @param name the name shown to the student, in lower case
     */
    NumberBase(int radix, String name) {
        this.radix = radix;
        this.name = name;
    }

    /**
     * Return the number of different digits in this base.
     *
     * @return 10 for decimal, 16 for hexadecimal, 2 for binary
     */
    public int getRadix() {
        return radix;
    }

    /**
     * Return the name of this base as it is written in a question.
     *
     * @return "decimal", "hexadecimal" or "binary"
     */
    public String getName() {
        return name;
    }
}
