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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Checks the count of consecutive wrong passwords at sign-in. MainFrame can't
 * be created without a display, so its counter is tested on its own.
 * MainFrame.setModel() resets it on every good sign-in.
 */
@DisplayName("Sign-in attempts")
class SignInAttemptsTest {

    private final SignInAttempts attempts = new SignInAttempts(MainFrame.MAX_SIGNIN_ATTEMPTS);

    private void wrongPasswords(int times) {
        for (int i = 0; i < times; i++) {
            assertFalse(attempts.isExhausted(), "locked out too early, at wrong password " + (i + 1));
            attempts.recordWrongPassword();
        }
    }

    @Test
    @DisplayName("counts consecutive wrong passwords and locks out after the maximum")
    void locksOutAfterTheMaximum() {
        wrongPasswords(MainFrame.MAX_SIGNIN_ATTEMPTS);

        // "attempt 3 of 3" was shown, the next wrong password closes the app
        assertEquals(MainFrame.MAX_SIGNIN_ATTEMPTS, attempts.count());
        assertTrue(attempts.isExhausted());
    }

    @Test
    @DisplayName("three wrong passwords, a good sign-in, then one wrong password is attempt 1, not a lock out")
    void goodSignInStartsTheCountOver() {
        wrongPasswords(3);
        assertTrue(attempts.isExhausted());

        attempts.reset(); // good sign-in

        assertEquals(0, attempts.count());
        assertFalse(attempts.isExhausted());
        assertEquals(1, attempts.recordWrongPassword());
        assertFalse(attempts.isExhausted());
    }

    @Test
    @DisplayName("two wrong passwords, a good sign-in, then one wrong password is attempt 1, not attempt 3")
    void goodSignInForgetsEarlierWrongPasswords() {
        wrongPasswords(2);

        attempts.reset(); // good sign-in

        assertEquals(1, attempts.recordWrongPassword());
    }

    @Test
    @DisplayName("a full set of wrong passwords is allowed again after each good sign-in")
    void repeatedSignInsEachGetAFullSet() {
        for (int round = 0; round < 3; round++) {
            wrongPasswords(MainFrame.MAX_SIGNIN_ATTEMPTS);
            attempts.reset();
        }

        assertEquals(0, attempts.count());
    }
}
