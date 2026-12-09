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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.ActionListener;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JLabel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

import edu.regis.shatu.model.Account;
import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.Student;
import edu.regis.shatu.model.Task;
import edu.regis.shatu.model.TutoringSession;
import edu.regis.shatu.model.aol.NewExampleRequest;
import edu.regis.shatu.model.aol.NumberBase;
import edu.regis.shatu.model.aol.NumberConvertStep;
import edu.regis.shatu.model.aol.PendingTask;
import edu.regis.shatu.model.aol.ProblemType;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.aol.TutoringMode;
import edu.regis.shatu.model.steps.EncodeAsciiStep;
import edu.regis.shatu.model.steps.Step;

/**
 * Unit tests for what the Convert Numbers screen shows and sends. The view is
 * built the way EncodeViewTest builds its view, on the event thread and never
 * through MainFrame, so no window, database or port is needed.
 *
 * Each test reaches the screen the two ways a step can arrive: through
 * setModel (a click in the step list, a lesson of the dashboard, a sign in) and
 * through setCurrentTask after the buttons were turned on, which is what
 * happens in the middle of a New Example request.
 *
 * @see NumberConvertView
 */
@DisplayName("NumberConvertView tests")
public class NumberConvertViewTest {

    private static final TutoringMode[] MODES = {TutoringMode.SEE_ONE, TutoringMode.DO_ONE, TutoringMode.TEACH_ONE};

    /** The directions of the six radio buttons in their order: the first three count for Encode Hex. */
    private static final NumberBase[][] RADIO_DIRECTIONS = {
        {NumberBase.DECIMAL, NumberBase.HEX}, {NumberBase.BINARY, NumberBase.HEX}, {NumberBase.HEX, NumberBase.DECIMAL},
        {NumberBase.DECIMAL, NumberBase.BINARY}, {NumberBase.HEX, NumberBase.BINARY}, {NumberBase.BINARY, NumberBase.DECIMAL}
    };

    private final Gson gson = new Gson();

    /**
     * With no step of its own the screen asks for New Example and Check and Hint are off.
     */
    @Test
    @DisplayName("with no step of its own the screen asks for New Example and Check and Hint are off")
    void noOwnStepShowsTheFirstState() throws Exception {
        for (TutoringMode mode : MODES) {
            // No task at all, a step of the Encode as ASCII screen and a step of the Add One Bit screen.
            Step[] steps = {null, otherStep(StepSubType.ENCODE_ASCII), otherStep(StepSubType.ADD_ONE_BIT),
                brokenOwnStep()};

            for (Step step : steps) {
                NumberConvertView view = newView();
                onEdt(() -> {
                    view.setModel(session(mode, step));
                    assertFirstState(view, mode + " through setModel");
                });

                // Through setCurrentTask, after the New Example listener turned the buttons on.
                NumberConvertView second = newView();
                onEdt(() -> {
                    second.setModel(session(mode, null));
                    second.checkButton.setEnabled(true);
                    second.hintButton.setEnabled(true);
                    if (step != null) {
                        second.setCurrentTask(pending(step));
                    } else {
                        second.updateView();
                    }
                    assertFirstState(second, mode + " through setCurrentTask");
                });
            }
        }
    }

    /**
     * A fresh screen is in the first state before any session arrives.
     */
    @Test
    @DisplayName("a fresh screen is in the first state before any session arrives")
    void freshScreenIsInTheFirstState() throws Exception {
        NumberConvertView view = newView();
        onEdt(() -> assertFirstState(view, "fresh"));
    }

    /**
     * In See One the question and the worked line show, the field is empty and Check and Hint are on.
     */
    @Test
    @DisplayName("in See One the question and the worked line show, the field is empty and Check and Hint are on")
    void ownStepInSeeOne() throws Exception {
        for (StepSubType subType : new StepSubType[] {StepSubType.ENCODE_HEX, StepSubType.ENCODE_BINARY}) {
            Step step = conversionStep(200, NumberBase.DECIMAL, NumberBase.HEX, subType);

            NumberConvertView viaModel = newView();
            onEdt(() -> {
                viaModel.setModel(session(TutoringMode.SEE_ONE, step));
                assertQuestionState(viaModel, "Convert 200 (decimal) to hexadecimal.", true, "through setModel");
            });

            NumberConvertView viaTask = newView();
            onEdt(() -> {
                viaTask.setModel(session(TutoringMode.SEE_ONE, null));
                assertFirstState(viaTask, "before the example");
                // The New Example button turns Check and Hint on, then the reply brings the task.
                viaTask.checkButton.setEnabled(true);
                viaTask.hintButton.setEnabled(true);
                viaTask.setCurrentTask(pending(step));
                assertQuestionState(viaTask, "Convert 200 (decimal) to hexadecimal.", true, "through setCurrentTask");
            });
        }
    }

    /**
     * In Do One and Teach One the worked line is hidden and Check and Hint are on.
     */
    @Test
    @DisplayName("in Do One and Teach One the worked line is hidden and Check and Hint are on")
    void ownStepInDoOneAndTeachOne() throws Exception {
        for (TutoringMode mode : new TutoringMode[] {TutoringMode.DO_ONE, TutoringMode.TEACH_ONE}) {
            Step step = conversionStep(175, NumberBase.BINARY, NumberBase.DECIMAL, StepSubType.ENCODE_BINARY);

            NumberConvertView viaModel = newView();
            onEdt(() -> {
                viaModel.setModel(session(mode, step));
                assertQuestionState(viaModel, "Convert 1010 1111 (binary) to decimal.", false, mode + " via setModel");
            });

            NumberConvertView viaTask = newView();
            onEdt(() -> {
                viaTask.setModel(session(mode, null));
                viaTask.checkButton.setEnabled(true);
                viaTask.hintButton.setEnabled(true);
                viaTask.setCurrentTask(pending(step));
                assertQuestionState(viaTask, "Convert 1010 1111 (binary) to decimal.", false,
                        mode + " via setCurrentTask");
            });
        }
    }

    /**
     * The answer is never put in the field, in any mode.
     */
    @Test
    @DisplayName("the answer is never put in the field, in any mode")
    void answerIsNeverFilledIn() throws Exception {
        for (TutoringMode mode : MODES) {
            for (NumberBase[] direction : new NumberBase[][] {
                {NumberBase.DECIMAL, NumberBase.HEX}, {NumberBase.HEX, NumberBase.BINARY},
                {NumberBase.BINARY, NumberBase.DECIMAL}}) {
                Step step = conversionStep(200, direction[0], direction[1], StepSubType.ENCODE_HEX);
                NumberConvertView view = newView();
                onEdt(() -> {
                    view.setModel(session(mode, step));
                    assertEquals("", answerField(view).getText(), mode + " " + direction[0] + " to " + direction[1]);
                    assertTrue(answerField(view).isEditable());
                });
            }
        }
    }

    /**
     * Another screen's step after the buttons were turned on leaves Check and Hint off.
     */
    @Test
    @DisplayName("another screen's step after the buttons were turned on leaves Check and Hint off")
    void anotherScreensStepTurnsTheButtonsOff() throws Exception {
        for (TutoringMode mode : MODES) {
            NumberConvertView view = newView();
            onEdt(() -> {
                view.setModel(session(mode, conversionStep(200, NumberBase.DECIMAL, NumberBase.HEX,
                        StepSubType.ENCODE_HEX)));
                assertTrue(view.checkButton.isEnabled());

                view.checkButton.setEnabled(true);
                view.hintButton.setEnabled(true);
                view.setCurrentTask(pending(otherStep(StepSubType.ENCODE_ASCII)));

                assertFirstState(view, mode + " after another screen's step");
            });
        }
    }

    /**
     * After New Example with an error reply and no new step, Check and Hint are off again once the request is done.
     */
    @Test
    @DisplayName("after New Example with an error reply and no new step, Check and Hint are off again once the request is done")
    void errorReplyLeavesTheButtonsOff() throws Exception {
        for (TutoringMode mode : MODES) {
            NumberConvertView view = newView();
            onEdt(() -> {
                view.setModel(session(mode, otherStep(StepSubType.ENCODE_ASCII)));
                assertFirstState(view, "before");

                // The button's own listener turns Check and Hint on, then the action sends the
                // request, which here ends in an error reply and no setCurrentTask.
                view.checkButton.setEnabled(true);
                view.hintButton.setEnabled(true);
                NewExampleRequest request = view.newRequest();

                assertEquals(ProblemType.HEX_CONVERT, request.getExampleType());
                // Still inside the click: the check has been queued and has not run yet.
                assertTrue(view.checkButton.isEnabled());
                assertTrue(view.hintButton.isEnabled());
            });

            // The queued check runs before this one, on the same thread.
            onEdt(() -> assertFirstState(view, mode + " after the request"));
        }
    }

    /**
     * After New Example with a reply, the queued check keeps Check and Hint on and shows the worked line in See One.
     */
    @Test
    @DisplayName("after New Example with a reply, the queued check keeps Check and Hint on and shows the worked line in See One")
    void successfulNewExampleKeepsTheStateOfTheStep() throws Exception {
        for (TutoringMode mode : MODES) {
            NumberConvertView view = newView();
            Step step = conversionStep(99, NumberBase.HEX, NumberBase.BINARY, StepSubType.ENCODE_BINARY);

            onEdt(() -> {
                view.setModel(session(mode, null));
                view.checkButton.setEnabled(true);
                view.hintButton.setEnabled(true);
                view.newRequest();
                view.setCurrentTask(pending(step));
            });
            onEdt(() -> assertQuestionState(view, "Convert 63 (hexadecimal) to binary.",
                    mode == TutoringMode.SEE_ONE, mode + " after the request"));
        }
    }

    /**
     * Text typed for the same step is kept, a new step empties the field.
     */
    @Test
    @DisplayName("text typed for the same step is kept, a new step empties the field")
    void typedTextIsKeptForTheSameStepOnly() throws Exception {
        NumberConvertView view = newView();
        Step step = conversionStep(200, NumberBase.DECIMAL, NumberBase.HEX, StepSubType.ENCODE_HEX);

        onEdt(() -> {
            TutoringSession session = session(TutoringMode.DO_ONE, step);
            view.setModel(session);
            answerField(view).setText("c8");

            // The screen is asked to refresh in every way, with the same step current.
            view.setModel(session);
            assertEquals("c8", answerField(view).getText());
            view.updateView();
            assertEquals("c8", answerField(view).getText());
            session.setTutoringMode(TutoringMode.SEE_ONE);
            view.setModel(session);
            assertEquals("c8", answerField(view).getText());
            assertTrue(worked(view).isVisible());
            session.setTutoringMode(TutoringMode.DO_ONE);
            view.setModel(session);
            assertEquals("c8", answerField(view).getText());
            assertFalse(worked(view).isVisible());

            // A new step, even one with the same content, is a new problem.
            Step same = conversionStep(200, NumberBase.DECIMAL, NumberBase.HEX, StepSubType.ENCODE_HEX);
            view.setCurrentTask(pending(same));
            assertEquals("", answerField(view).getText());
        });
    }

    /**
     * NewRequest carries the chosen direction and the lesson it counts for.
     */
    @Test
    @DisplayName("newRequest carries the chosen direction and the lesson it counts for")
    void newRequestCarriesTheDirection() throws Exception {
        NumberBase d = NumberBase.DECIMAL;
        NumberBase h = NumberBase.HEX;
        NumberBase b = NumberBase.BINARY;
        NumberBase[][] directions = {{d, h}, {b, h}, {h, d}, {d, b}, {h, b}, {b, d}};
        ProblemType[] types = {ProblemType.HEX_CONVERT, ProblemType.HEX_CONVERT, ProblemType.HEX_CONVERT,
            ProblemType.BINARY_CONVERT, ProblemType.BINARY_CONVERT, ProblemType.BINARY_CONVERT};

        NumberConvertView view = newView();
        onEdt(() -> {
            JRadioButton[] radios = directionButtons(view);
            assertEquals(6, radios.length);

            // The first one is selected when the screen opens.
            assertTrue(radios[0].isSelected());

            for (int i = 0; i < radios.length; i++) {
                radios[i].setSelected(true);

                NewExampleRequest request = view.newRequest();
                NumberConvertStep data = gson.fromJson(request.getData(), NumberConvertStep.class);

                assertEquals(types[i], request.getExampleType(), radios[i].getText());
                assertEquals(directions[i][0], data.getFrom(), radios[i].getText());
                assertEquals(directions[i][1], data.getTo(), radios[i].getText());
                assertNull(data.getValue());
                assertNull(data.getAnswer());
                assertNull(data.getWorked());
            }
        });
    }

    /**
     * The six radio buttons are named for their directions, three to a lesson.
     */
    @Test
    @DisplayName("the six radio buttons are named for their directions, three to a lesson")
    void radioButtonTexts() throws Exception {
        NumberConvertView view = newView();
        onEdt(() -> {
            String[] expected = {"Decimal to hex", "Binary to hex", "Hex to decimal",
                "Decimal to binary", "Hex to binary", "Binary to decimal"};
            JRadioButton[] radios = directionButtons(view);

            for (int i = 0; i < expected.length; i++) {
                assertEquals(expected[i], radios[i].getText());
                assertTrue(radios[i].isEnabled());
            }
        });
    }

    /**
     * The direction can be changed in every mode.
     */
    @Test
    @DisplayName("the direction can be changed in every mode")
    void directionButtonsStayOn() throws Exception {
        for (TutoringMode mode : MODES) {
            NumberConvertView view = newView();
            onEdt(() -> {
                view.setModel(session(mode, null));
                for (JRadioButton radio : directionButtons(view)) {
                    assertTrue(radio.isEnabled(), mode + " " + radio.getText());
                }
            });
        }
    }

    /**
     * StepCompletion sends the current step with the typed answer, and refuses with no step of its own.
     */
    @Test
    @DisplayName("stepCompletion sends the current step with the typed answer, and refuses with no step of its own")
    void stepCompletionCarriesTheTypedAnswer() throws Exception {
        NumberConvertView view = newView();
        Step step = conversionStep(200, NumberBase.DECIMAL, NumberBase.HEX, StepSubType.ENCODE_HEX);

        onEdt(() -> {
            assertThrows(IllegalArgumentException.class, view::stepCompletion);

            view.setModel(session(TutoringMode.DO_ONE, step));
            answerField(view).setText(" 0xC8 ");

            StepCompletion completion = view.stepCompletion();
            NumberConvertStep sent = gson.fromJson(completion.getData(), NumberConvertStep.class);

            assertSame(step, completion.getStep());
            assertEquals(" 0xC8 ", sent.getUserResponse());
            assertEquals(NumberBase.DECIMAL, sent.getFrom());
            assertEquals(NumberBase.HEX, sent.getTo());
            assertEquals("200", sent.getValue());

            // Another screen's step is never sent from here.
            view.setCurrentTask(pending(otherStep(StepSubType.ENCODE_ASCII)));
            assertThrows(IllegalArgumentException.class, view::stepCompletion);
        });
    }

    /**
     * Enter in the field presses Check only when Check is on and the field has text.
     */
    @Test
    @DisplayName("Enter in the field presses Check only when Check is on and the field has text")
    void enterPressesCheck() throws Exception {
        NumberConvertView view = newView();
        Step step = conversionStep(200, NumberBase.DECIMAL, NumberBase.HEX, StepSubType.ENCODE_HEX);

        onEdt(() -> {
            // Count the clicks instead of running the real Check action, which needs the main window.
            for (ActionListener listener : view.checkButton.getActionListeners()) {
                view.checkButton.removeActionListener(listener);
            }
            int[] presses = {0};
            view.checkButton.addActionListener(e -> presses[0]++);

            view.setModel(session(TutoringMode.DO_ONE, step));
            answerField(view).postActionEvent();
            assertEquals(0, presses[0], "an empty field");

            answerField(view).setText("c8");
            answerField(view).postActionEvent();
            assertEquals(1, presses[0], "a typed answer");

            view.setCurrentTask(pending(otherStep(StepSubType.ENCODE_ASCII)));
            answerField(view).postActionEvent();
            assertEquals(1, presses[0], "another screen's step");
        });
    }

    /**
     * A step that arrives through setModel selects the radio button of its direction, and the next request asks for it.
     */
    @Test
    @DisplayName("a step arriving through setModel selects the radio of its direction and newRequest carries it")
    void stepArrivingThroughSetModelSelectsItsRadio() throws Exception {
        for (TutoringMode mode : new TutoringMode[] {TutoringMode.SEE_ONE, TutoringMode.DO_ONE}) {
            for (int i = 0; i < RADIO_DIRECTIONS.length; i++) {
                int index = i;
                NumberConvertView view = newView();
                onEdt(() -> {
                    // The radio of the other lesson is the old choice.
                    directionButtons(view)[(index + 3) % 6].setSelected(true);

                    view.setModel(session(mode, stepOfDirection(index)));

                    assertRadioAndRequest(view, index, mode + " through setModel");
                });
            }
        }
    }

    /**
     * A step that arrives through setCurrentTask, after the buttons were turned on, selects the radio button of its direction.
     */
    @Test
    @DisplayName("a step arriving through setCurrentTask selects the radio of its direction and newRequest carries it")
    void stepArrivingThroughSetCurrentTaskSelectsItsRadio() throws Exception {
        for (TutoringMode mode : new TutoringMode[] {TutoringMode.SEE_ONE, TutoringMode.DO_ONE}) {
            for (int i = 0; i < RADIO_DIRECTIONS.length; i++) {
                int index = i;
                NumberConvertView view = newView();
                onEdt(() -> {
                    view.setModel(session(mode, null));
                    directionButtons(view)[(index + 3) % 6].setSelected(true);
                    view.checkButton.setEnabled(true);
                    view.hintButton.setEnabled(true);

                    view.setCurrentTask(pending(stepOfDirection(index)));

                    assertRadioAndRequest(view, index, mode + " through setCurrentTask");
                });
            }
        }
    }

    /**
     * A step of another screen, no step, or a broken step of this screen leaves the radio buttons as they were.
     */
    @Test
    @DisplayName("a step of another screen leaves the radio buttons as they were")
    void anotherScreensStepLeavesTheRadiosAlone() throws Exception {
        for (TutoringMode mode : MODES) {
            NumberConvertView view = newView();
            onEdt(() -> {
                directionButtons(view)[4].setSelected(true);

                view.setModel(session(mode, null));
                assertRadioAndRequest(view, 4, mode + " no step");

                view.setModel(session(mode, otherStep(StepSubType.ENCODE_ASCII)));
                assertRadioAndRequest(view, 4, mode + " step of another screen through setModel");

                view.setCurrentTask(pending(otherStep(StepSubType.ADD_ONE_BIT)));
                assertRadioAndRequest(view, 4, mode + " step of another screen through setCurrentTask");

                view.setCurrentTask(pending(brokenOwnStep()));
                assertRadioAndRequest(view, 4, mode + " broken step of this screen");
            });
        }
    }

    /**
     * The choice of the student is kept while the same problem stays on the screen, and a new problem selects its own radio again.
     */
    @Test
    @DisplayName("a radio chosen by the student is kept while the same problem stays, a new problem selects its own")
    void radioChoiceIsKeptForTheSameProblem() throws Exception {
        NumberConvertView view = newView();
        Step first = stepOfDirection(0);

        onEdt(() -> {
            TutoringSession session = session(TutoringMode.DO_ONE, first);
            view.setModel(session);
            assertRadioAndRequest(view, 0, "first problem");

            directionButtons(view)[3].setSelected(true);
            view.setModel(session);
            view.updateView();
            assertRadioAndRequest(view, 3, "the student chose the next direction");

            view.setCurrentTask(pending(stepOfDirection(5)));
            assertRadioAndRequest(view, 5, "a new problem");
        });
    }

    /**
     * Check that exactly one radio button is selected, that it is the one at the position, and that newRequest asks
     * for that direction and the lesson it counts for.
     */
    private void assertRadioAndRequest(NumberConvertView view, int index, String where) {
        JRadioButton[] radios = directionButtons(view);
        int selected = -1;
        int count = 0;
        for (int i = 0; i < radios.length; i++) {
            if (radios[i].isSelected()) {
                selected = i;
                count++;
            }
        }
        assertEquals(1, count, where + ": selected radio buttons");
        assertEquals(index, selected, where + ": " + radios[selected].getText());

        NewExampleRequest request = view.newRequest();
        NumberConvertStep data = gson.fromJson(request.getData(), NumberConvertStep.class);
        assertEquals(RADIO_DIRECTIONS[index][0], data.getFrom(), where);
        assertEquals(RADIO_DIRECTIONS[index][1], data.getTo(), where);
        assertEquals(index < 3 ? ProblemType.HEX_CONVERT : ProblemType.BINARY_CONVERT, request.getExampleType(), where);
    }

    /** A step of this screen for the direction of the radio button at the position, as the tutor makes it. */
    private Step stepOfDirection(int index) {
        return conversionStep(175, RADIO_DIRECTIONS[index][0], RADIO_DIRECTIONS[index][1],
                index < 3 ? StepSubType.ENCODE_HEX : StepSubType.ENCODE_BINARY);
    }

    /** The first state: no question, an empty field that cannot be typed in, Check and Hint off. */
    private static void assertFirstState(NumberConvertView view, String where) {
        assertEquals(NumberConvertView.NO_PROBLEM_TEXT, problem(view).getText(), where);
        assertEquals("", answerField(view).getText(), where);
        assertFalse(answerField(view).isEditable(), where);
        assertFalse(worked(view).isVisible(), where);
        assertEquals("", worked(view).getText(), where);
        assertFalse(view.checkButton.isEnabled(), where + ": Check");
        assertFalse(view.hintButton.isEnabled(), where + ": Hint");
    }

    /** The state with a question: an empty field to type in, Check and Hint on, the worked line only in See One. */
    private void assertQuestionState(NumberConvertView view, String question, boolean workedShows, String where) {
        assertEquals(question, problem(view).getText(), where);
        assertEquals("", answerField(view).getText(), where);
        assertTrue(answerField(view).isEditable(), where);
        assertEquals(workedShows, worked(view).isVisible(), where + ": worked line");
        assertFalse(worked(view).getText().isBlank(), where + ": worked text");
        assertTrue(view.checkButton.isEnabled(), where + ": Check");
        assertTrue(view.hintButton.isEnabled(), where + ": Hint");
    }

    /** A step of this screen, made the way the tutor makes it. */
    private Step conversionStep(int number, NumberBase from, NumberBase to, StepSubType subType) {
        Step step = new Step(1, 0, subType);
        step.setData(gson.toJson(new NumberConvertStep(number, from, to)));
        return step;
    }

    /** A step of another screen, with data that is not a conversion. */
    private Step otherStep(StepSubType subType) {
        EncodeAsciiStep ascii = new EncodeAsciiStep();
        ascii.setQuestion("A");
        ascii.setResult("01000001");

        Step step = new Step(1, 0, subType);
        step.setData(gson.toJson(ascii));
        return step;
    }

    /** A step with the sub type of this screen whose data is not a complete conversion. */
    private Step brokenOwnStep() {
        Step step = new Step(1, 0, StepSubType.ENCODE_HEX);
        step.setData("{}");
        return step;
    }

    private static PendingTask pending(Step step) {
        PendingTask pending = new PendingTask(new Task());
        pending.setCurrentStep(step);
        return pending;
    }

    /** A session in the given mode, with the step as its current step (or no task). */
    private static TutoringSession session(TutoringMode mode, Step step) {
        TutoringSession session = new TutoringSession(new Student(new Account("test@regis.edu")));
        session.setTutoringMode(mode);
        if (step != null) {
            session.addCurrentTask(pending(step));
        }
        return session;
    }

    private static NumberConvertView newView() throws Exception {
        AtomicReference<NumberConvertView> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new NumberConvertView()));
        return ref.get();
    }

    /** Run on the event thread and report a failed assertion as the test's own failure. */
    private static void onEdt(Runnable action) throws Exception {
        try {
            SwingUtilities.invokeAndWait(action);
        } catch (InvocationTargetException ex) {
            if (ex.getCause() instanceof AssertionError) {
                throw (AssertionError) ex.getCause();
            }
            throw ex;
        }
    }

    private static JLabel problem(NumberConvertView view) {
        return (JLabel) field(view, "problem");
    }

    private static JLabel worked(NumberConvertView view) {
        return (JLabel) field(view, "worked");
    }

    private static JTextField answerField(NumberConvertView view) {
        return (JTextField) field(view, "answerField");
    }

    private static JRadioButton[] directionButtons(NumberConvertView view) {
        return (JRadioButton[]) field(view, "directionButtons");
    }

    private static Object field(NumberConvertView view, String name) {
        try {
            Field field = NumberConvertView.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(view);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }
}
