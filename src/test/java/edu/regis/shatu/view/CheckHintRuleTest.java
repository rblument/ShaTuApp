package edu.regis.shatu.view;

import static edu.regis.shatu.view.CheckHintStepScreenTest.assertNoProblems;
import static edu.regis.shatu.view.CheckHintStepScreenTest.expectBoth;
import static edu.regis.shatu.view.CheckHintStepScreenTest.onEdt;
import static edu.regis.shatu.view.CheckHintStepScreenTest.session;
import static edu.regis.shatu.view.CheckHintStepScreenTest.sessionWithout;
import static edu.regis.shatu.view.CheckHintStepScreenTest.stepOf;
import static edu.regis.shatu.view.CheckHintStepScreenTest.task;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.TutoringSession;
import edu.regis.shatu.model.aol.NewExampleRequest;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.aol.TutoringMode;
import edu.regis.shatu.view.CheckHintStepScreenTest.Missing;

/**
 * The check on the current step in UserRequestView, tried on a small view of
 * its own so that updateView does only what the test says.
 */
class CheckHintRuleTest {

    /**
     * updateView turns Check and Hint on and then throws. The exception has to
     * reach the caller unchanged, and Check and Hint have to be off afterwards.
     * TestScreenView does not call resetButtonListeners, so only the finally
     * block in setModel and in setCurrentTask can turn the buttons off here.
     */
    @Test
    void updateViewThatThrowsStillLeavesCheckAndHintOff() {
        List<String> problems = new ArrayList<>();
        onEdt(() -> {
            TestScreenView view = new TestScreenView();

            view.failing = true;
            TutoringSession anotherScreen = session(TutoringMode.DO_ONE, StepSubType.XOR_BITS);
            IllegalStateException fromSetModel = assertThrows(IllegalStateException.class,
                    () -> view.setModel(anotherScreen));
            assertSame(view.failure, fromSetModel);
            expectBoth(problems, "setModel with another screen's step, updateView threw", view, false);

            // setCurrentTask asks MainFrame for the model when the view has none, and MainFrame
            // builds the whole window. So the view gets a model first, with its own step, which
            // keeps Check and Hint on.
            view.failing = false;
            view.setModel(session(TutoringMode.DO_ONE, StepSubType.ADD_ONE_BIT));
            expectBoth(problems, "own step before setCurrentTask", view, true);

            view.failing = true;
            IllegalStateException fromSetCurrentTask = assertThrows(IllegalStateException.class,
                    () -> view.setCurrentTask(task(stepOf(StepSubType.XOR_BITS))));
            assertSame(view.failure, fromSetCurrentTask);
            expectBoth(problems, "setCurrentTask with another screen's step, updateView threw", view, false);
        });
        assertNoProblems(problems);
    }

    /**
     * With no task, no step, no Step or no StepSubType the check has nothing to
     * read. updateView of TestScreenView never throws, so an exception from
     * setModel here can only come from the check itself.
     */
    @Test
    void missingTaskStepOrSubTypeDoesNotMakeTheCheckThrow() {
        List<String> problems = new ArrayList<>();
        onEdt(() -> {
            for (TutoringMode mode : new TutoringMode[] { TutoringMode.DO_ONE, TutoringMode.TEACH_ONE }) {
                for (Missing missing : Missing.values()) {
                    String where = "view with a screen " + mode + " " + missing.text;
                    TestScreenView view = new TestScreenView();
                    try {
                        view.setModel(sessionWithout(mode, missing));
                    } catch (RuntimeException ex) {
                        problems.add(where + ": setModel threw " + ex);
                        continue;
                    }
                    expectBoth(problems, where, view, false);
                }
            }
        });
        assertNoProblems(problems);
    }

    /**
     * A view with a screen (Add '1' bit) and a small updateView: it turns Check
     * and Hint on and, when failing is set, throws the exception in failure.
     */
    private static class TestScreenView extends UserRequestView {
        final IllegalStateException failure = new IllegalStateException("updateView failed");
        boolean failing;

        @Override
        public NewExampleRequest newRequest() {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public StepCompletion stepCompletion() {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        protected StepSelection getStepSelection() {
            return StepSelection.ADD1;
        }

        @Override
        protected void updateView() {
            checkButton.setEnabled(true);
            hintButton.setEnabled(true);
            if (failing) {
                throw failure;
            }
        }
    }
}
