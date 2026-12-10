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
package edu.regis.shatu.view.act;

import java.awt.Dialog;
import java.awt.Window;

import javax.swing.JOptionPane;
import javax.swing.Timer;

import edu.regis.shatu.err.IllegalArgException;
import edu.regis.shatu.model.TutoringSession;
import edu.regis.shatu.model.aol.PendingStep;
import edu.regis.shatu.model.aol.PendingTask;
import edu.regis.shatu.model.aol.Timeout;
import edu.regis.shatu.model.aol.TutoringMode;
import edu.regis.shatu.model.steps.Step;
import edu.regis.shatu.view.GuiController;
import edu.regis.shatu.view.MainFrame;
import edu.regis.shatu.view.StepSelection;
import edu.regis.shatu.view.StepView;
import edu.regis.shatu.view.UserRequestView;

/**
 * Reminds a student in Do One that they can ask for a hint.
 *
 * Once a second, while a user is signed in, this class looks at the step on
 * the practice screen. When the student has had the step on screen for about
 * as many seconds as the step's timeout, a dialog says they can ask for a
 * hint. The reminder is shown once for a step, and not at all if the student
 * already asked for a hint on it.
 *
 * Seconds count only while the main window is in front and no dialog is open,
 * the practice screen is showing, the Hint button is enabled and the tutoring
 * mode is Do One. Seconds that are not counted are not lost either, the count
 * just waits.
 *
 * The clock runs from sign-in (see SignInAction) until the user is logged out
 * (see SignOutAction and BackToLogin), the same as InactivityManager. It also
 * stops itself when the window is closed.
 */
public class HintReminder {

    /** The sentence shown in the reminder dialog. */
    static final String MESSAGE
            = "You have been on this step for a while. You can ask for a hint.";

    /** The time between two looks at the step: one second in milliseconds. */
    private static final int TICK = 1000;

    /** The single reminder shared by the sign-in, hint and check actions. */
    private static final HintReminder SINGLETON = new HintReminder();

    /**
     * Return the single hint reminder.
     *
     * @return the shared HintReminder
     */
    public static HintReminder instance() {
        return SINGLETON;
    }

    /**
     * Return whether the given step belongs on the given practice screen.
     *
     * A step belongs to the screen named by its sub type. Every practice screen
     * shares one tutoring session, so after a new example on one screen the
     * other screens see the same step, but it is only worked on where it
     * belongs.
     *
     * @param step the step, or null
     * @param screen the practice screen that is showing, or null
     * @return true, if the step, its sub type and the screen are not null and
     *         the sub type's screen is the given one
     */
    static boolean isStepOfScreen(Step step, StepSelection screen) {
        return step != null
                && step.getSubType() != null
                && screen != null
                && step.getSubType().getViewName() == screen;
    }

    /**
     * Return whether the current second may count towards a reminder.
     *
     * @param windowActive true, if the main window is in front and no dialog
     *                     is open
     * @param viewShowing true, if the practice view is showing
     * @param hintEnabled true, if the Hint button of the view is enabled
     * @param mode the tutoring mode of the session
     * @return true, only if all three flags are true and the mode is Do One
     */
    static boolean mayRemind(boolean windowActive, boolean viewShowing,
            boolean hintEnabled, TutoringMode mode) {
        return windowActive && viewShowing && hintEnabled
                && mode == TutoringMode.DO_ONE;
    }

    /** Fires once a second from start() until stop(). */
    private Timer timer;

    /** The step that is being timed, or null before the first one. */
    private Step watched;

    /** The seconds that have counted for the watched step. */
    private int seconds;

    /** True once the reminder has been shown for the watched step. */
    private boolean shown;

    /** True once the student has asked for a hint on the watched step. */
    private boolean hintAsked;

    /**
     * Create a reminder that has not started (the constructor is not private
     * so that tests can make one).
     */
    HintReminder() {
    }

    /**
     * Start the clock for a user who has just signed in.
     */
    public void start() {
        if (timer == null) {
            timer = new Timer(TICK, e -> tick());
        }

        clear();
        timer.start();
    }

    /**
     * Stop the clock. Called whenever the user is logged out.
     */
    public void stop() {
        if (timer != null) {
            timer.stop();
        }

        clear();
    }

    /**
     * Return whether the reminder has been shown for the step that is on the
     * practice screen now. The Check button sends this to the tutor.
     *
     * @return true, if it was shown. False if it was not, or if the screen has
     *         no step of its own.
     */
    public boolean isShown() {
        return isShown(stepOnScreen());
    }

    /**
     * Return whether the reminder has been shown for the given step.
     *
     * @param onScreen the step that is on the practice screen, or null
     * @return true, if it was shown. False if it was not, or if onScreen is null.
     */
    boolean isShown(Step onScreen) {
        if (onScreen == null) {
            return false;
        }

        watch(onScreen);
        return shown;
    }

    /**
     * Note that the student asked for a hint on the step that is on the
     * practice screen now, so they are not reminded about it.
     */
    public void hintAsked() {
        hintAsked(stepOnScreen());
    }

    /**
     * Note that the student asked for a hint on the given step.
     *
     * The step is watched first, so the hint is noted for the step that is on
     * the screen now and not for the step of the last second.
     *
     * @param onScreen the step that is on the practice screen, or null
     */
    void hintAsked(Step onScreen) {
        watch(onScreen);
        hintAsked = true;
    }

    /**
     * Start timing the given step, if it is not the one already being timed.
     * A step that is another object starts at 0 seconds, with no reminder shown
     * and no hint asked. A null step changes nothing: the student just looked
     * at another page, so the count is paused and not reset.
     *
     * @param current the step that is on the practice screen, or null
     * @return true, if this call started timing a step that was not being
     *         timed before, otherwise false
     */
    boolean watch(Step current) {
        if (current == null || current == watched) {
            return false;
        }

        watched = current;
        seconds = 0;
        shown = false;
        hintAsked = false;
        return true;
    }

    /**
     * Handle one second. Shows the reminder once, on the second the count
     * reaches the step's timeout, if that timeout is a reminder.
     *
     * The second in which a step is first seen is not counted, because the
     * step may have appeared at any moment within it. So the reminder comes
     * after about the timeout. It can still be early by less than a second,
     * when a request that took time delayed a tick. Every second after that
     * counts.
     *
     * @param current the step that is on the practice screen, or null
     * @param mayRemind true, if this second may count (see mayRemind(...))
     */
    void count(Step current, boolean mayRemind) {
        if (watch(current)) {
            return;
        }

        if (current == null || shown || hintAsked || !mayRemind) {
            return;
        }

        seconds++;

        Timeout timeout = current.getTimeout();
        if (timeout != null
                && Timeout.REMINDER_EVENT.equals(timeout.getEvent())
                && timeout.getSeconds() > 0
                && seconds >= timeout.getSeconds()) {
            // Set first, so the reminder can never be shown twice for a step.
            shown = true;
            showReminder();
        }
    }

    /**
     * Tell the student that they can ask for a hint. A test replaces this so
     * that no dialog opens.
     */
    void showReminder() {
        JOptionPane.showMessageDialog(
            MainFrame.instance(),
            MESSAGE,
            "Reminder",
            JOptionPane.INFORMATION_MESSAGE
        );
    }

    /**
     * Forget the step that was being timed.
     */
    private void clear() {
        watched = null;
        seconds = 0;
        shown = false;
        hintAsked = false;
    }

    /**
     * One second has passed.
     */
    private void tick() {
        // Closing the window only disposes the frame. A timer that keeps
        // firing would keep the program from ending, so stop it here.
        if (!MainFrame.instance().isDisplayable()) {
            stop();
            return;
        }

        count(stepOnScreen(), mayRemindNow());
    }

    /**
     * Return the view of the practice screen that is showing.
     *
     * @return the view, or null if the screen is not a practice screen (the
     *         lessons, for example) or the screens are not built yet
     */
    private UserRequestView practiceView() {
        StepView stepView = GuiController.instance().getStepView();

        if (stepView == null || stepView.getSelectedPanel() == null) {
            return null;
        }

        try {
            return stepView.getUserRequestView();
        } catch (IllegalArgException e) {
            return null;
        }
    }

    /**
     * Return the step of the practice screen that is showing.
     *
     * @return the current step of the session, or null if there is no
     *         practice screen, no current step, or the step belongs to another
     *         screen
     */
    private Step stepOnScreen() {
        UserRequestView view = practiceView();

        if (view == null || view.getModel() == null) {
            return null;
        }

        PendingTask task = view.getModel().currentTask();
        if (task == null) {
            return null;
        }

        PendingStep pendingStep = task.currentStep();
        if (pendingStep == null) {
            return null;
        }

        Step step = pendingStep.getStep();
        StepSelection screen = GuiController.instance().getStepView().getSelectedPanel();

        return isStepOfScreen(step, screen) ? step : null;
    }

    /**
     * Return whether this second may count, for the practice screen showing.
     * It may only while the main window is in front and no dialog is open, the
     * practice screen is showing, its Hint button is enabled and the tutoring
     * mode is Do One.
     */
    private boolean mayRemindNow() {
        UserRequestView view = practiceView();

        if (view == null) {
            return false;
        }

        TutoringSession model = view.getModel();
        TutoringMode mode = (model == null) ? null : model.getTutoringMode();

        // The main window can still be the active one for a moment after a
        // dialog opens, and a dialog may not be modal (the ASCII hint window).
        // So look for an open dialog as well.
        return mayRemind(MainFrame.instance().isActive() && !anyDialogShowing(),
                view.isShowing(), view.getHintButton().isEnabled(), mode);
    }

    /**
     * Return whether any dialog of the program is open on the screen.
     *
     * @return true, if one of the program's windows is a dialog and is showing
     */
    private static boolean anyDialogShowing() {
        for (Window window : Window.getWindows()) {
            if (window instanceof Dialog && window.isShowing()) {
                return true;
            }
        }

        return false;
    }
}
