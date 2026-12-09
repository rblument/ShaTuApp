package edu.regis.shatu.view.act;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.aol.Timeout;
import edu.regis.shatu.model.aol.TutoringMode;
import edu.regis.shatu.model.steps.Step;
import edu.regis.shatu.view.StepSelection;

/**
 * Checks when the reminder that the student can ask for a hint is shown.
 *
 * The tests give the reminder one second at a time, with count(...), and use
 * a reminder that counts how often it would open the dialog. No window, view,
 * timer or database is used.
 *
 * The second in which a step is first seen is not counted, so a step with a
 * timeout of LIMIT seconds is first seen once and then needs LIMIT more seconds.
 */
class HintReminderTest {

    /** Seconds of the timeouts used by the tests. */
    private static final int LIMIT = 3;

    /** A reminder that counts the dialogs it would show. */
    private static class CountingReminder extends HintReminder {
        int reminders = 0;

        /** The step to ask about while the dialog would be open. */
        Step stepShown;

        /** What isShown said for stepShown while the dialog would be open. */
        boolean shownWhileReminding = false;

        @Override
        void showReminder() {
            reminders++;

            if (stepShown != null) {
                shownWhileReminding = isShown(stepShown);
            }
        }
    }

    /** A practice step on the Encode screen with the given timeout. */
    private static Step stepWith(Timeout timeout) {
        Step step = new Step(1, 0, StepSubType.ENCODE_ASCII);
        step.setTimeout(timeout);
        return step;
    }

    /** A practice step with a reminder after LIMIT seconds. */
    private static Step reminderStep() {
        return stepWith(new Timeout("Complete Step", LIMIT, Timeout.REMINDER_EVENT,
                "You can ask for a hint."));
    }

    /** The second in which the reminder first sees the step. It counts nothing. */
    private static void firstSeen(HintReminder reminder, Step step) {
        reminder.count(step, true);
    }

    /** Give the reminder this many counted seconds on the step. */
    private static void seconds(HintReminder reminder, Step step, int n) {
        for (int i = 0; i < n; i++) {
            reminder.count(step, true);
        }
    }

    @Test
    void remindsOnceOnTheLastSecondOfTheTimeout() {
        CountingReminder reminder = new CountingReminder();
        Step step = reminderStep();

        firstSeen(reminder, step);
        seconds(reminder, step, LIMIT - 1);
        assertEquals(0, reminder.reminders);
        assertFalse(reminder.isShown(step));

        seconds(reminder, step, 1);
        assertEquals(1, reminder.reminders);
        assertTrue(reminder.isShown(step));

        seconds(reminder, step, 20);
        assertEquals(1, reminder.reminders);
        assertTrue(reminder.isShown(step));
    }

    @Test
    void theSecondInWhichAStepIsFirstSeenCountsNothing() {
        CountingReminder reminder = new CountingReminder();
        Step step = stepWith(new Timeout("Complete Step", 1, Timeout.REMINDER_EVENT, "text"));

        firstSeen(reminder, step);
        assertEquals(0, reminder.reminders);
        assertFalse(reminder.isShown(step));

        reminder.count(step, true);
        assertEquals(1, reminder.reminders);
    }

    @Test
    void watchSaysWhetherItStartedANewStep() {
        CountingReminder reminder = new CountingReminder();
        Step first = reminderStep();
        Step second = reminderStep();

        assertFalse(reminder.watch(null));
        assertTrue(reminder.watch(first));
        assertFalse(reminder.watch(first));
        assertFalse(reminder.watch(null));
        assertFalse(reminder.watch(first));
        assertTrue(reminder.watch(second));
        assertTrue(reminder.watch(first));
    }

    @Test
    void theReminderIsMarkedShownBeforeTheDialogOpens() {
        CountingReminder reminder = new CountingReminder();
        Step step = reminderStep();
        reminder.stepShown = step;

        firstSeen(reminder, step);
        seconds(reminder, step, LIMIT);

        assertEquals(1, reminder.reminders);
        assertTrue(reminder.shownWhileReminding);
    }

    @Test
    void anotherStepStartsOverAndCanBeRemindedAgain() {
        CountingReminder reminder = new CountingReminder();
        Step first = reminderStep();
        Step second = reminderStep();

        firstSeen(reminder, first);
        seconds(reminder, first, LIMIT);
        assertEquals(1, reminder.reminders);

        firstSeen(reminder, second);
        seconds(reminder, second, LIMIT - 1);
        assertEquals(1, reminder.reminders);
        assertFalse(reminder.isShown(second));

        seconds(reminder, second, 1);
        assertEquals(2, reminder.reminders);
        assertTrue(reminder.isShown(second));
    }

    @Test
    void aNullStepPausesTheCountInsteadOfResettingIt() {
        CountingReminder reminder = new CountingReminder();
        Step step = reminderStep();

        firstSeen(reminder, step);
        seconds(reminder, step, LIMIT - 1);
        // The student is on another page for a while
        for (int i = 0; i < 10; i++) {
            reminder.count(null, true);
        }
        assertEquals(0, reminder.reminders);

        seconds(reminder, step, 1);
        assertEquals(1, reminder.reminders);
    }

    @Test
    void aNullStepDoesNotAllowASecondReminderForTheSameStep() {
        CountingReminder reminder = new CountingReminder();
        Step step = reminderStep();

        firstSeen(reminder, step);
        seconds(reminder, step, LIMIT);
        assertEquals(1, reminder.reminders);

        for (int i = 0; i < 10; i++) {
            reminder.count(null, true);
        }
        seconds(reminder, step, 10);

        assertEquals(1, reminder.reminders);
        assertTrue(reminder.isShown(step));
    }

    @Test
    void watchingNullChangesNothing() {
        CountingReminder reminder = new CountingReminder();
        Step step = reminderStep();

        firstSeen(reminder, step);
        seconds(reminder, step, LIMIT);
        reminder.watch(null);

        assertTrue(reminder.isShown(step));
        seconds(reminder, step, 10);
        assertEquals(1, reminder.reminders);
    }

    @Test
    void secondsThatMayNotRemindAreNotCountedAndAreNotLost() {
        CountingReminder reminder = new CountingReminder();
        Step step = reminderStep();

        firstSeen(reminder, step);
        seconds(reminder, step, LIMIT - 1);

        // Another dialog is open, or the window is in the background
        for (int i = 0; i < 30; i++) {
            reminder.count(step, false);
        }
        assertEquals(0, reminder.reminders);
        assertFalse(reminder.isShown(step));

        seconds(reminder, step, 1);
        assertEquals(1, reminder.reminders);
    }

    @Test
    void aTimeoutOfZeroSecondsNeverReminds() {
        CountingReminder reminder = new CountingReminder();
        Step step = stepWith(new Timeout("Complete Step", 0, Timeout.REMINDER_EVENT, "text"));

        seconds(reminder, step, 100);

        assertEquals(0, reminder.reminders);
        assertFalse(reminder.isShown(step));
    }

    @Test
    void aTimeoutWithAnotherEventNeverReminds() {
        CountingReminder reminder = new CountingReminder();
        Step noOp = stepWith(new Timeout("Complete Step", LIMIT, ":No-Op", "Exceed time"));
        Step noEvent = stepWith(new Timeout("Complete Step", LIMIT, null, "text"));

        seconds(reminder, noOp, 100);
        seconds(reminder, noEvent, 100);

        assertEquals(0, reminder.reminders);
    }

    @Test
    void aStepWithoutATimeoutNeverReminds() {
        CountingReminder reminder = new CountingReminder();
        Step step = stepWith(null);

        seconds(reminder, step, 100);

        assertEquals(0, reminder.reminders);
        assertFalse(reminder.isShown(step));
    }

    @Test
    void aHintBeforeTheLimitMeansNoReminderOnThatStep() {
        CountingReminder reminder = new CountingReminder();
        Step step = reminderStep();

        firstSeen(reminder, step);
        seconds(reminder, step, LIMIT - 1);
        reminder.hintAsked(step);
        seconds(reminder, step, 20);

        assertEquals(0, reminder.reminders);
        assertFalse(reminder.isShown(step));
    }

    @Test
    void aHintOnOneStepDoesNotStopTheReminderOnTheNextStep() {
        CountingReminder reminder = new CountingReminder();
        Step first = reminderStep();
        Step second = reminderStep();

        reminder.hintAsked(first);
        seconds(reminder, first, 20);
        assertEquals(0, reminder.reminders);

        firstSeen(reminder, second);
        seconds(reminder, second, LIMIT);
        assertEquals(1, reminder.reminders);
    }

    @Test
    void aHintAfterTheReminderKeepsTheStepFlaggedAsReminded() {
        CountingReminder reminder = new CountingReminder();
        Step step = reminderStep();

        firstSeen(reminder, step);
        seconds(reminder, step, LIMIT);
        reminder.hintAsked(step);
        seconds(reminder, step, 20);

        assertEquals(1, reminder.reminders);
        assertTrue(reminder.isShown(step));
    }

    @Test
    void aScreenWithNoStepOfItsOwnIsNeverFlagged() {
        CountingReminder reminder = new CountingReminder();
        Step step = reminderStep();

        firstSeen(reminder, step);
        seconds(reminder, step, LIMIT);

        assertFalse(reminder.isShown(null));
    }

    @Test
    void aNewStepThatWasNotCountedYetIsNotFlaggedAfterAnotherWasReminded() {
        CountingReminder reminder = new CountingReminder();
        Step first = reminderStep();
        Step second = reminderStep();

        firstSeen(reminder, first);
        seconds(reminder, first, LIMIT);
        assertTrue(reminder.isShown(first));

        // New Example, and Check before the next second has been counted
        assertFalse(reminder.isShown(second));
        assertEquals(1, reminder.reminders);
    }

    @Test
    void aStepBelongsToTheScreenOfItsSubType() {
        Step ascii = new Step(1, 0, StepSubType.ENCODE_ASCII);
        Step addOne = new Step(1, 0, StepSubType.ADD_ONE_BIT);

        assertTrue(HintReminder.isStepOfScreen(ascii, StepSelection.ENCODE));
        assertTrue(HintReminder.isStepOfScreen(addOne, StepSelection.ADD1));
    }

    @Test
    void aStepDoesNotBelongToAnotherScreen() {
        Step ascii = new Step(1, 0, StepSubType.ENCODE_ASCII);
        Step addOne = new Step(1, 0, StepSubType.ADD_ONE_BIT);

        assertFalse(HintReminder.isStepOfScreen(ascii, StepSelection.ADD1));
        assertFalse(HintReminder.isStepOfScreen(addOne, StepSelection.ENCODE));
    }

    @Test
    void nullsAndSubTypesWithoutAScreenBelongNowhere() {
        Step noSubType = new Step(1, 0, null);
        Step infoMessage = new Step(1, 0, StepSubType.INFO_MESSAGE);

        assertFalse(HintReminder.isStepOfScreen(null, StepSelection.ENCODE));
        assertFalse(HintReminder.isStepOfScreen(noSubType, StepSelection.ENCODE));
        assertFalse(HintReminder.isStepOfScreen(infoMessage, StepSelection.ENCODE));
        // Both the sub type's screen and the shown screen are null here, which
        // is no reason to say the step belongs.
        assertFalse(HintReminder.isStepOfScreen(infoMessage, null));
        assertFalse(HintReminder.isStepOfScreen(new Step(1, 0, StepSubType.ENCODE_ASCII), null));
    }

    @Test
    void onlyOneCombinationMayRemind() {
        TutoringMode[] modes = {TutoringMode.SEE_ONE, TutoringMode.DO_ONE,
            TutoringMode.TEACH_ONE, null};
        boolean[] flag = {false, true};
        int mayRemind = 0;

        for (boolean windowActive : flag) {
            for (boolean viewShowing : flag) {
                for (boolean hintEnabled : flag) {
                    for (TutoringMode mode : modes) {
                        boolean expected = windowActive && viewShowing && hintEnabled
                                && mode == TutoringMode.DO_ONE;

                        assertEquals(expected, HintReminder.mayRemind(
                                windowActive, viewShowing, hintEnabled, mode),
                                windowActive + " " + viewShowing + " " + hintEnabled + " " + mode);
                        if (expected) {
                            mayRemind++;
                        }
                    }
                }
            }
        }

        assertEquals(1, mayRemind);
        assertTrue(HintReminder.mayRemind(true, true, true, TutoringMode.DO_ONE));
    }
}
