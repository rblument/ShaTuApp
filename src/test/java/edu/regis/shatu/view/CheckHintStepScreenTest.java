package edu.regis.shatu.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

import edu.regis.shatu.model.Account;
import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.Student;
import edu.regis.shatu.model.Task;
import edu.regis.shatu.model.TutoringSession;
import edu.regis.shatu.model.aol.BitOpExample;
import edu.regis.shatu.model.aol.BitOpStep;
import edu.regis.shatu.model.aol.NewExampleRequest;
import edu.regis.shatu.model.aol.PendingStep;
import edu.regis.shatu.model.aol.PendingTask;
import edu.regis.shatu.model.aol.RotateStep;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.aol.TutoringMode;
import edu.regis.shatu.model.steps.AddOneStep;
import edu.regis.shatu.model.steps.BitShiftStep;
import edu.regis.shatu.model.steps.ChoiceFunctionStep;
import edu.regis.shatu.model.steps.CompressRoundStep;
import edu.regis.shatu.model.steps.EncodeAsciiStep;
import edu.regis.shatu.model.steps.InitVarStep;
import edu.regis.shatu.model.steps.MajorityStep;
import edu.regis.shatu.model.steps.MessageLenStep;
import edu.regis.shatu.model.steps.Pad0Step;
import edu.regis.shatu.model.steps.PrepScheduleStep;
import edu.regis.shatu.model.steps.ShaOneStep;
import edu.regis.shatu.model.steps.ShaZeroStep;
import edu.regis.shatu.model.steps.Step;
import edu.regis.shatu.view.act.NewExampleAction;

/**
 * Check and Hint on a practice screen send the session's current step to the
 * tutor, so they have to be off whenever that step belongs to another screen.
 * These tests go through all 15 practice screens with a step of every
 * StepSubType, in each tutoring mode. The views are built without a window.
 */
class CheckHintStepScreenTest {

    private static final Gson GSON = new Gson();

    private static final TutoringMode[] PRACTICE_MODES = { TutoringMode.DO_ONE, TutoringMode.TEACH_ONE };

    /**
     * The 15 practice screens. The screen of each view and the type of the
     * step New Example gives it are written here, they are not asked of the view.
     *
     * onAfterSetModel and onAfterNewTask say whether Check and Hint are on when
     * the session's current step is the view's own step with valid data. That
     * is what the views did before the screen check existed. It is on for every
     * view except where the view's own code turns the buttons off.
     */
    private enum Practice {
        ADD1(StepSelection.ADD1, StepSubType.ADD_ONE_BIT, Add1View::new, true, true),
        ADD_TWO_BIT(StepSelection.ADD_TWO_BIT, StepSubType.ADD_BITS, AddTwoBitView::new, true, true),
        // On because the example is valid (hasExample, ChoiceFunctionView.java:483-497 and 580-581).
        CHOICE_FUNCTION(StepSelection.CHOICE_FUNCTION, StepSubType.CHOICE_FUNCTION,
                ChoiceFunctionView::new, true, true),
        // updateView calls configureModeSpecificUI (CompressionCanvasView.java:655), which turns
        // both on when the round has an example (CompressionCanvasView.java:686-688), so a new task does too.
        COMPRESS(StepSelection.COMPRESS, StepSubType.COMPRESS_ROUND, CompressionCanvasView::new, true, true),
        // setModel turns both off after the base setModel (EncodeView.java:601-603).
        ENCODE(StepSelection.ENCODE, StepSubType.ENCODE_ASCII, EncodeView::new, false, true),
        XOR(StepSelection.XOR, StepSubType.XOR_BITS, ExclusiveOrView::new, true, true),
        INIT_VARS(StepSelection.INIT_VARS, StepSubType.INITIALIZE_VARS, InitVarView::new, true, true),
        MAJ_FUNCTION(StepSelection.MAJ_FUNCTION, StepSubType.MAJORITY_FUNCTION, MajFunctionView::new, true, true),
        LENGTH(StepSelection.LENGTH, StepSubType.ADD_MSG_LENGTH, MessageLenView::new, true, true),
        PAD(StepSelection.PAD, StepSubType.PAD_ZEROS, Pad0View::new, true, true),
        PREPARE(StepSelection.PREPARE, StepSubType.PREPARE_SCHEDULE, PrepareScheduleView::new, true, true),
        ROTATE_BITS(StepSelection.ROTATE_BITS, StepSubType.ROTATE_BITS, RotateView::new, true, true),
        SHA_ONE(StepSelection.SHA_ONE, StepSubType.SHA_ONE, ShaOneView::new, true, true),
        SHA_ZERO(StepSelection.SHA_ZERO, StepSubType.SHA_ZERO, ShaZeroView::new, true, true),
        SHIFT_RIGHT(StepSelection.SHIFT_RIGHT, StepSubType.SHIFT_BITS, ShiftRightView::new, true, true);

        final StepSelection screen;
        final StepSubType newExampleType;
        final Supplier<UserRequestView> factory;
        final boolean onAfterSetModel;
        final boolean onAfterNewTask;

        Practice(StepSelection screen, StepSubType newExampleType, Supplier<UserRequestView> factory,
                boolean onAfterSetModel, boolean onAfterNewTask) {
            this.screen = screen;
            this.newExampleType = newExampleType;
            this.factory = factory;
            this.onAfterSetModel = onAfterSetModel;
            this.onAfterNewTask = onAfterNewTask;
        }
    }

    // ---- Check and Hint after setModel -------------------------------------------------

    @Test
    void anotherScreensStepTurnsCheckAndHintOff() {
        List<String> problems = new ArrayList<>();
        int[] checked = { 0 };
        onEdt(() -> {
            for (Practice practice : Practice.values()) {
                for (TutoringMode mode : PRACTICE_MODES) {
                    for (StepSubType type : StepSubType.values()) {
                        if (type.getViewName() == practice.screen) {
                            continue;
                        }
                        String where = practice + " " + mode + " current step " + type.name();
                        UserRequestView view = practice.factory.get();
                        try {
                            view.setModel(session(mode, type));
                        } catch (RuntimeException ex) {
                            problems.add(where + ": setModel threw " + ex);
                            continue;
                        }
                        checked[0]++;
                        expectBoth(problems, where, view, false);
                    }
                }
            }
        });
        System.out.println("another screen's step: " + checked[0] + " combinations checked");
        assertNoProblems(problems);
    }

    @Test
    void noCurrentTaskOrStepTurnsCheckAndHintOff() {
        List<String> problems = new ArrayList<>();
        int[] checked = { 0 };
        int[] threw = { 0 };
        onEdt(() -> {
            for (Practice practice : Practice.values()) {
                for (TutoringMode mode : PRACTICE_MODES) {
                    for (Missing missing : Missing.values()) {
                        String where = practice + " " + mode + " " + missing.text;
                        UserRequestView view = practice.factory.get();
                        try {
                            view.setModel(sessionWithout(mode, missing));
                        } catch (NullPointerException expected) {
                            // Many views read model.currentTask() or the step in updateView without a
                            // check (for example Add1View.updateView and InitVarView.updateView). The
                            // buttons still have to be off, so this is checked below. The one thing
                            // that is not expected is the check on the current step throwing. Any
                            // other exception is not caught and fails the test.
                            if (thrownByTheCheck(expected)) {
                                problems.add(where + ": the check on the current step threw " + expected);
                            }
                            threw[0]++;
                        }
                        checked[0]++;
                        expectBoth(problems, where, view, false);
                    }
                }
            }
        });
        System.out.println("no current task or step: " + checked[0] + " combinations checked, "
                + threw[0] + " of them threw a NullPointerException from updateView");
        assertNoProblems(problems);
    }

    @Test
    void ownStepKeepsCheckAndHintAsTheyWere() {
        List<String> problems = new ArrayList<>();
        int[] checked = { 0 };
        onEdt(() -> {
            for (Practice practice : Practice.values()) {
                boolean hasOwnType = false;
                for (StepSubType type : StepSubType.values()) {
                    hasOwnType |= type.getViewName() == practice.screen;
                }
                if (!hasOwnType) {
                    problems.add(practice + ": no StepSubType belongs to this screen");
                }
                for (TutoringMode mode : PRACTICE_MODES) {
                    for (StepSubType type : StepSubType.values()) {
                        if (type.getViewName() != practice.screen) {
                            continue;
                        }
                        String where = practice + " " + mode + " current step " + type.name();
                        UserRequestView view = practice.factory.get();
                        try {
                            view.setModel(session(mode, type));
                        } catch (RuntimeException ex) {
                            problems.add(where + ": setModel threw " + ex);
                            continue;
                        }
                        checked[0]++;
                        expectBoth(problems, where, view, practice.onAfterSetModel);
                    }
                }
            }
        });
        System.out.println("own step: " + checked[0] + " combinations checked");
        assertNoProblems(problems);
    }

    @Test
    void seeOneKeepsCheckAndHintOffForEveryStep() {
        List<String> problems = new ArrayList<>();
        int[] checked = { 0 };
        onEdt(() -> {
            for (Practice practice : Practice.values()) {
                for (StepSubType type : StepSubType.values()) {
                    String where = practice + " SEE_ONE current step " + type.name();
                    UserRequestView view = practice.factory.get();
                    try {
                        view.setModel(session(TutoringMode.SEE_ONE, type));
                    } catch (RuntimeException ex) {
                        problems.add(where + ": setModel threw " + ex);
                        continue;
                    }
                    checked[0]++;
                    expectBoth(problems, where, view, false);
                }
            }
        });
        System.out.println("SEE_ONE: " + checked[0] + " combinations checked");
        assertNoProblems(problems);
    }

    // ---- Check and Hint after a new task (what New Example does when it works) ---------

    @Test
    void newTaskWithOwnStepKeepsCheckAndHintAsTheyWere() {
        List<String> problems = new ArrayList<>();
        int[] checked = { 0 };
        onEdt(() -> {
            for (Practice practice : Practice.values()) {
                for (TutoringMode mode : PRACTICE_MODES) {
                    StepSubType own = practice.newExampleType;
                    String where = practice + " " + mode + " new task with step " + own.name();
                    UserRequestView view = practice.factory.get();
                    try {
                        view.setModel(session(mode, own));
                        view.setCurrentTask(task(stepOf(own)));
                    } catch (RuntimeException ex) {
                        problems.add(where + ": threw " + ex);
                        continue;
                    }
                    checked[0]++;
                    expectBoth(problems, where, view, practice.onAfterNewTask);
                }
            }
        });
        System.out.println("new task, own step: " + checked[0] + " combinations checked");
        assertNoProblems(problems);
    }

    @Test
    void newTaskWithAnotherScreensStepTurnsCheckAndHintOff() {
        List<String> problems = new ArrayList<>();
        int[] checked = { 0 };
        onEdt(() -> {
            for (Practice practice : Practice.values()) {
                for (TutoringMode mode : PRACTICE_MODES) {
                    StepSubType own = practice.newExampleType;
                    StepSubType other = anotherScreensType(practice);
                    String where = practice + " " + mode + " new task with step " + other.name();
                    UserRequestView view = practice.factory.get();
                    try {
                        view.setModel(session(mode, own));
                        view.setCurrentTask(task(stepOf(other)));
                    } catch (RuntimeException ex) {
                        problems.add(where + ": threw " + ex);
                        continue;
                    }
                    checked[0]++;
                    expectBoth(problems, where, view, false);
                }
            }
        });
        System.out.println("new task, another screen's step: " + checked[0] + " combinations checked");
        assertNoProblems(problems);
    }

    // ---- The places that turn Check and Hint on ----------------------------------------

    /**
     * A New Example that fails (an error from the tutor, or a bad message length)
     * does not give the view a new task. The listener on the New Example button
     * still turns Check and Hint on, so it has to turn them off again when the
     * current step is another screen's. NewExampleAction is taken off the button
     * first because it needs the main window.
     */
    @Test
    void newExampleListenerKeepsCheckAndHintOffForAnotherScreensStep() {
        List<String> problems = new ArrayList<>();
        int[] checked = { 0 };
        onEdt(() -> {
            for (Practice practice : Practice.values()) {
                StepSubType other = anotherScreensType(practice);
                String where = practice + " DO_ONE current step " + other.name();
                UserRequestView view = practice.factory.get();
                try {
                    view.setModel(session(TutoringMode.DO_ONE, other));
                } catch (RuntimeException ex) {
                    problems.add(where + ": setModel threw " + ex);
                    continue;
                }
                view.getCheckButton().setEnabled(false);
                view.getHintButton().setEnabled(false);

                clickNewExampleWithoutTheAction(view);

                checked[0]++;
                expectBoth(problems, where + " after the New Example listener", view, false);
            }
        });
        System.out.println("New Example listener: " + checked[0] + " views checked");
        assertNoProblems(problems);
    }

    @Test
    void newExampleListenerKeepsCheckAndHintOffWithoutAModel() {
        List<String> problems = new ArrayList<>();
        onEdt(() -> {
            for (Practice practice : Practice.values()) {
                UserRequestView view = practice.factory.get();
                clickNewExampleWithoutTheAction(view);
                expectBoth(problems, practice + " no model after the New Example listener", view, false);
            }
        });
        assertNoProblems(problems);
    }

    @Test
    void actionPerformedKeepsCheckAndHintOffForAnotherScreensStep() {
        List<String> problems = new ArrayList<>();
        onEdt(() -> {
            for (Practice practice : Practice.values()) {
                if (practice == Practice.COMPRESS) {
                    // CompressionCanvasView.actionPerformed handles its own two buttons
                    // (CompressionCanvasView.java:565) and does not use the base class one.
                    continue;
                }
                String where = practice + " DO_ONE after actionPerformed";
                UserRequestView view = practice.factory.get();
                try {
                    view.setModel(session(TutoringMode.DO_ONE, anotherScreensType(practice)));
                } catch (RuntimeException ex) {
                    problems.add(where + ": setModel threw " + ex);
                    continue;
                }
                view.actionPerformed(new ActionEvent(view, ActionEvent.ACTION_PERFORMED, ""));
                expectBoth(problems, where, view, false);
            }
        });
        assertNoProblems(problems);
    }

    @Test
    void resetButtonListenersKeepsCheckAndHintOffForAnotherScreensStep() {
        List<String> problems = new ArrayList<>();
        onEdt(() -> {
            for (Practice practice : Practice.values()) {
                String where = practice + " DO_ONE after resetButtonListeners";
                UserRequestView view = practice.factory.get();
                try {
                    view.setModel(session(TutoringMode.DO_ONE, anotherScreensType(practice)));
                } catch (RuntimeException ex) {
                    problems.add(where + ": setModel threw " + ex);
                    continue;
                }
                view.resetButtonListeners();
                expectBoth(problems, where, view, false);
            }
        });
        assertNoProblems(problems);
    }

    /**
     * A view that is not a practice screen (StepCompletionReplyView is one) has
     * no screen to compare with, so the buttons are left as the mode sets them.
     */
    @Test
    void viewWithoutAScreenIsLeftAlone() {
        List<String> problems = new ArrayList<>();
        onEdt(() -> {
            UserRequestView view = new UserRequestView() {
                @Override
                public NewExampleRequest newRequest() {
                    throw new UnsupportedOperationException("not used by this test");
                }

                @Override
                protected void updateView() {
                }

                @Override
                public StepCompletion stepCompletion() {
                    throw new UnsupportedOperationException("not used by this test");
                }
            };
            view.setModel(session(TutoringMode.DO_ONE, StepSubType.XOR_BITS));
            expectBoth(problems, "view without a screen after setModel", view, true);

            view.resetButtonListeners();
            expectBoth(problems, "view without a screen after resetButtonListeners", view, true);
        });
        assertNoProblems(problems);
    }

    // ---- The rule runs last, also when updateView fails or a view sets the buttons late ----

    /**
     * RotateView and ShaOneView have their own setCurrentTask. Nothing in their
     * updateView turns Check and Hint on for another screen's step today, so
     * the subclasses here stand for a later change that does, by turning both
     * on at the end of updateView. The check on the current step has to run
     * after that.
     */
    @Test
    void rotateAndShaOneViewsTurnCheckAndHintOffAfterUpdateViewForANewTask() {
        List<String> problems = new ArrayList<>();
        onEdt(() -> {
            for (TutoringMode mode : PRACTICE_MODES) {
                UserRequestView rotate = new RotateView() {
                    @Override
                    protected void updateView() {
                        super.updateView();
                        checkButton.setEnabled(true);
                        hintButton.setEnabled(true);
                    }
                };
                UserRequestView shaOne = new ShaOneView() {
                    @Override
                    protected void updateView() {
                        super.updateView();
                        checkButton.setEnabled(true);
                        hintButton.setEnabled(true);
                    }
                };
                rotate.setModel(session(mode, StepSubType.ROTATE_BITS));
                shaOne.setModel(session(mode, StepSubType.SHA_ONE));

                rotate.setCurrentTask(task(stepOf(StepSubType.XOR_BITS)));
                shaOne.setCurrentTask(task(stepOf(StepSubType.XOR_BITS)));

                expectBoth(problems, "RotateView " + mode + " new task with step XOR_BITS", rotate, false);
                expectBoth(problems, "ShaOneView " + mode + " new task with step XOR_BITS", shaOne, false);
            }
        });
        assertNoProblems(problems);
    }

    // ---- Helpers -------------------------------------------------------------------------

    /**
     * Run the listeners the New Example button has, except NewExampleAction.
     * This is the code of the button's own listener, as the test of the Choice
     * Function view does it.
     */
    private static void clickNewExampleWithoutTheAction(UserRequestView view) {
        JButton newExample = view.newExampleButton;
        for (ActionListener listener : newExample.getActionListeners()) {
            if (listener instanceof NewExampleAction) {
                newExample.removeActionListener(listener);
            }
        }
        AtomicInteger clicks = new AtomicInteger();
        newExample.addActionListener(event -> clicks.incrementAndGet());
        newExample.doClick();
        assertEquals(1, clicks.get(), "the click did not reach the listeners of the New Example button");
    }

    /** A step type that belongs to a screen other than the given practice view. */
    private static StepSubType anotherScreensType(Practice practice) {
        return practice.screen == StepSelection.XOR ? StepSubType.ADD_BITS : StepSubType.XOR_BITS;
    }

    static TutoringSession emptySession(TutoringMode mode) {
        TutoringSession session = new TutoringSession(new Student(new Account("test@regis.edu")));
        session.setTutoringMode(mode);
        return session;
    }

    /** The ways a session can have no usable current step. */
    enum Missing {
        NO_TASK("no current task"),
        NO_STEP("task without a current step"),
        NO_STEP_OBJECT("current step without a Step"),
        NO_SUBTYPE("Step without a StepSubType");

        final String text;

        Missing(String text) {
            this.text = text;
        }
    }

    static TutoringSession sessionWithout(TutoringMode mode, Missing missing) {
        TutoringSession session = emptySession(mode);
        switch (missing) {
            case NO_TASK:
                break;
            case NO_STEP:
                session.addCurrentTask(new PendingTask(new Task()));
                break;
            case NO_STEP_OBJECT: {
                PendingTask pending = new PendingTask(new Task());
                pending.setCurrentStep(new PendingStep((Step) null));
                session.addCurrentTask(pending);
                break;
            }
            case NO_SUBTYPE:
                session.addCurrentTask(task(new Step(1, 0, null)));
                break;
            default:
                throw new AssertionError(missing);
        }
        return session;
    }

    /** True when the exception was thrown inside the check on the current step. */
    private static boolean thrownByTheCheck(Throwable ex) {
        for (StackTraceElement frame : ex.getStackTrace()) {
            if (frame.getMethodName().equals("disableCheckAndHintForOtherStep")) {
                return true;
            }
        }
        return false;
    }

    static TutoringSession session(TutoringMode mode, StepSubType current) {
        TutoringSession session = emptySession(mode);
        session.addCurrentTask(task(stepOf(current)));
        return session;
    }

    static PendingTask task(Step step) {
        PendingTask pending = new PendingTask(new Task());
        pending.setCurrentStep(step);
        return pending;
    }

    /**
     * A step of the given type, with data the tutor would send for it (nothing
     * for a type that has no screen).
     */
    static Step stepOf(StepSubType type) {
        Step step = new Step(1, 0, type);
        step.setData(dataOf(type));
        return step;
    }

    private static String dataOf(StepSubType type) {
        switch (type) {
            case ENCODE_BINARY:
            case ENCODE_HEX:
            case ENCODE_ASCII: {
                EncodeAsciiStep data = new EncodeAsciiStep();
                data.setQuestion("A");
                data.setResult("01000001");
                return GSON.toJson(data);
            }
            case ADD_ONE_BIT: {
                AddOneStep data = new AddOneStep();
                data.setQuestion("A");
                data.setMessageLength(1);
                return GSON.toJson(data);
            }
            case PAD_ZEROS: {
                Pad0Step data = new Pad0Step();
                data.setQuestion("A");
                data.setMessageLength(1);
                return GSON.toJson(data);
            }
            case ADD_MSG_LENGTH: {
                MessageLenStep data = new MessageLenStep();
                data.setQuestion("A");
                data.setMessageLength(1);
                return GSON.toJson(data);
            }
            case PREPARE_SCHEDULE: {
                PrepScheduleStep data = new PrepScheduleStep();
                data.setQuestionNumber(1);
                return GSON.toJson(data);
            }
            case INITIALIZE_VARS:
                return GSON.toJson(new InitVarStep());
            case COMPRESS_ROUND:
                return GSON.toJson(new CompressRoundStep());
            case ROTATE_BITS: {
                RotateStep data = new RotateStep();
                data.setData("1011001110110011");
                data.setAmount(7);
                data.setLength(16);
                return GSON.toJson(data);
            }
            case SHIFT_BITS: {
                BitShiftStep data = new BitShiftStep();
                data.setOperand("10110011");
                data.setBitLength(8);
                data.setShiftLength(3);
                data.setShiftRight(true);
                return GSON.toJson(data);
            }
            case XOR_BITS:
            case ADD_BITS:
                return GSON.toJson(bitOperation());
            case MAJORITY_FUNCTION: {
                MajorityStep data = new MajorityStep();
                data.setOperandA("1010");
                data.setOperandB("1100");
                data.setOperandC("0110");
                data.setBitLength(4);
                return GSON.toJson(data);
            }
            case CHOICE_FUNCTION: {
                ChoiceFunctionStep data = new ChoiceFunctionStep();
                data.setOperand1("1010");
                data.setOperand2("1100");
                data.setOperand3("0011");
                data.setBitLength(4);
                return GSON.toJson(data);
            }
            case SHA_ZERO: {
                ShaZeroStep data = new ShaZeroStep();
                data.setOperandA("1010");
                data.setBitLength(4);
                return GSON.toJson(data);
            }
            case SHA_ONE: {
                ShaOneStep data = new ShaOneStep();
                data.setOperandA("1010");
                data.setBitLength(4);
                return GSON.toJson(data);
            }
            default:
                // INFO_MESSAGE, GUI_ACTION, STEP_COMPLETION_REPLY, REQUEST_HINT and DEFAULT
                return null;
        }
    }

    private static BitOpStep bitOperation() {
        BitOpExample example = new BitOpExample();
        example.setPreSize(4);
        example.setOperand1Val(10);
        example.setOperand2Val(6);
        example.setPostSize(4);
        BitOpStep data = new BitOpStep();
        data.setExample(example);
        return data;
    }

    static void expectBoth(List<String> problems, String where, UserRequestView view, boolean on) {
        boolean check = view.getCheckButton().isEnabled();
        boolean hint = view.getHintButton().isEnabled();
        if (check != on || hint != on) {
            problems.add(where + ": expected both " + (on ? "on" : "off") + " but Check is "
                    + (check ? "on" : "off") + " and Hint is " + (hint ? "on" : "off"));
        }
    }

    static void assertNoProblems(List<String> problems) {
        assertTrue(problems.isEmpty(),
                () -> problems.size() + " problems:\n" + String.join("\n", problems));
    }

    /** Build and use the views on the Swing event thread, as the other view tests do. */
    static void onEdt(Runnable body) {
        try {
            SwingUtilities.invokeAndWait(body);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            if (cause instanceof Error) {
                throw (Error) cause;
            }
            throw new AssertionError(cause);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }
}
