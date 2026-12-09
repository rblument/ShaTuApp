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

/**
 * Counts the consecutive wrong passwords entered at sign-in.
 *
 * The count only means something while the wrong passwords are consecutive,
 * so it must be started over (see reset()) as soon as the user signs in with
 * a correct password.
 */
class SignInAttempts {

    /** The number of wrong passwords allowed before the user is locked out. */
    private final int maxAttempts;

    /** The number of consecutive wrong passwords entered so far. */
    private int wrongPasswords = 0;

    /**
     * Create a counter with no wrong passwords recorded.
     *
     * @param maxAttempts the number of wrong passwords allowed
     */
    SignInAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    /**
     * Check whether the allowed wrong passwords have all been used.
     *
     * @return true if one more wrong password locks the user out
     */
    boolean isExhausted() {
        return wrongPasswords >= maxAttempts;
    }

    /**
     * Record a wrong password.
     *
     * @return the number of consecutive wrong passwords, including this one
     */
    int recordWrongPassword() {
        wrongPasswords++;

        return wrongPasswords;
    }

    /**
     * Start the count over, because the user signed in with a correct password.
     */
    void reset() {
        wrongPasswords = 0;
    }

    /**
     * @return the number of consecutive wrong passwords entered so far
     */
    int count() {
        return wrongPasswords;
    }
}
