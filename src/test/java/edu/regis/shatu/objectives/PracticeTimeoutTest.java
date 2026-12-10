package edu.regis.shatu.objectives;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import org.junit.jupiter.api.Test;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.aol.Timeout;
import edu.regis.shatu.model.steps.Step;

/**
 * Checks the timeout that the tutor gives the practice steps it builds.
 *
 * The client reads the seconds and the event of this timeout to remind the
 * student that they can ask for a hint, so both must survive the trip from the
 * tutor to the client as Json.
 */
class PracticeTimeoutTest {

    /** The same plain Gson the client and the tutor use. */
    private static final Gson GSON = new GsonBuilder().create();

    @Test
    void theReminderEventIsTheOneInTheSeededTimeoutRow() {
        assertEquals("Reminder", Timeout.REMINDER_EVENT);
    }

    @Test
    void aPracticeStepTimesOutAfterSixtySecondsWithTheReminderEvent() {
        Timeout timeout = Objective.practiceTimeout();

        assertEquals(60, timeout.getSeconds());
        assertEquals(Timeout.REMINDER_EVENT, timeout.getEvent());
    }

    @Test
    void eachCallReturnsItsOwnTimeout() {
        assertNotSame(Objective.practiceTimeout(), Objective.practiceTimeout());
    }

    @Test
    void aStepKeepsTheSecondsAndTheEventThroughJson() {
        Step step = new Step(1, 0, StepSubType.ENCODE_ASCII);
        step.setTimeout(Objective.practiceTimeout());

        Step sent = GSON.fromJson(GSON.toJson(step), Step.class);

        assertNotNull(sent.getTimeout());
        assertEquals(60, sent.getTimeout().getSeconds());
        assertEquals(Timeout.REMINDER_EVENT, sent.getTimeout().getEvent());
        assertEquals(Objective.practiceTimeout().getType(), sent.getTimeout().getType());
        assertEquals(Objective.practiceTimeout().getText(), sent.getTimeout().getText());
    }
}
