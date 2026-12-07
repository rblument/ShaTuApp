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

import java.util.Random;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.TutoringSession;
import edu.regis.shatu.model.aol.NewExampleRequest;
import edu.regis.shatu.model.aol.PendingTask;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.view.act.HintAction;
import edu.regis.shatu.view.act.NewExampleAction;
import edu.regis.shatu.view.act.StepCompletionAction;
import edu.regis.shatu.model.aol.TutoringMode;
import java.awt.GridBagConstraints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.AbstractAction;

/**
 * A abstract view that supports various user gestures that results in a request
 * being made to the tutor.
 *
 * The implementation of the abstract methods in this class allows the various
 * Java actions, such NewExampleAction, to obtain the data to be used in
 * constructing the request being sent to the tutor.
 *
 * @author Oskar Thiede
 */
public abstract class UserRequestView extends GPanel {

    /**
     * The current task and step in this tutoring session are displayed in this
     * view.
     */
    protected TutoringSession model;

    /**
     * Universal 'Check', 'New Example', 'Hint' buttons.
     */
    protected JButton checkButton, newExampleButton, hintButton;

    protected boolean checkHintEnabled = false;

    /**
     * The Panel for each view's buttons to sit in
     */
    protected GPanel buttonPanel;

    /**
     * Convenience utility for converting between Java and JSon objects.
     */
    protected Gson gson = new GsonBuilder().setPrettyPrinting().create();
    ;
    
    /**
     * Convenience utility for generating pseudo-random numbers.
     */
    protected Random random;

    /**
     * Create and return a new example request associated with the tutoring
     * topic presented to the student in this view.
     *
     * This new example request can be sent to the tutor, which will reply with
     * a task containing the new example problem to be presented to the student.
     *
     * @return NewExampleRequest
     */
    public abstract NewExampleRequest newRequest();

    /**
     * Update this (subclass) view to display the current tutoring session
     * model.
     */
    protected abstract void updateView();

    /**
     * Create and return a new step completion request, which indicates the
     * student is asking the tutor to check their work.
     *
     * @return StepCompletion
     */
    public abstract StepCompletion stepCompletion();

    /**
     * Return the screen this view is, so the view can tell whether the current
     * step of the tutoring session belongs to it. A view that is not one of
     * the practice screens keeps this default and returns null.
     *
     * @return the StepSelection of this view, or null
     */
    protected StepSelection getStepSelection() {
        return null;
    }

    public UserRequestView() {
        initializePracticeButtons();
        createButtonPanel();
    }

    public TutoringSession getModel() {
        return this.model;
    }

    public void setModel(TutoringSession model) {
        if (model == null) {
            return;
        }
        random = new Random();
        this.model = model;

        try {
            updateView();
            configureModeSpecificUI();
        } finally {
            disableCheckAndHintForOtherStep();
        }
    }

    /**
     * Configure UI components based on the current tutoring mode. Disables
     * fields not available for SEE_ONE mode for passive viewing.
     */
    protected void configureModeSpecificUI() {
        if (model == null) {
            return;
        }

        TutoringMode mode = model.getTutoringMode();

        if (mode == TutoringMode.SEE_ONE) {
            checkButton.setEnabled(false);
            hintButton.setEnabled(false);
            newExampleButton.setEnabled(true);
        } else if (mode == TutoringMode.DO_ONE) {
            checkButton.setEnabled(true);
            hintButton.setEnabled(true);
            newExampleButton.setEnabled(true);
        } else if (mode == TutoringMode.TEACH_ONE) {
            checkButton.setEnabled(true);
            hintButton.setEnabled(true);
            newExampleButton.setEnabled(true);
        }

    }

    /**
     * Turn the Check and Hint buttons off when the current step of the
     * tutoring session does not belong to this view, or when there is no
     * current step, so that nothing is sent to the tutor for another screen's
     * step. This only turns the buttons off, it never turns them on.
     */
    protected void disableCheckAndHintForOtherStep() {
        StepSelection screen = getStepSelection();
        if (screen == null) {
            return;
        }

        StepSubType subType = null;
        if (model != null && model.currentTask() != null
                && model.currentTask().getCurrentStep() != null
                && model.currentTask().getCurrentStep().getStep() != null) {
            subType = model.currentTask().getCurrentStep().getStep().getSubType();
        }

        if (subType == null || subType.getViewName() != screen) {
            checkButton.setEnabled(false);
            hintButton.setEnabled(false);
        }
    }

    /**
     * Assign the given task as the current task in our tutoring session model
     * and display this task and associated step(s) in the view.
     *
     * @param task
     */
    public void setCurrentTask(PendingTask task) {
        if (model == null) {
            model = MainFrame.instance().getModel();
        }
        model.addCurrentTask(task);
        try {
            updateView();
        } finally {
            disableCheckAndHintForOtherStep();
        }
    }

    /**
     * Create the child GUI components appearing in this frame.
     */
    private void initializePracticeButtons() {
        checkButton = new JButton(StepCompletionAction.instance());
        hintButton = new JButton(HintAction.instance());
        newExampleButton = new JButton(NewExampleAction.instance());

        // Provide keyboard access to the Hint action from any focused component.
        hintButton.setMnemonic(KeyEvent.VK_H);
        hintButton.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_H, 0), "hint-click");
        hintButton.getActionMap().put("hint-click", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (hintButton.isEnabled()) {
                    hintButton.doClick();
                }
            }
        });

        newExampleButton.addActionListener(e -> {
            checkButton.setEnabled(true);
            hintButton.setEnabled(true);
            disableCheckAndHintForOtherStep();
        });
    }

    private void createButtonPanel() {
        buttonPanel = new GPanel();
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10)); // Add padding

        buttonPanel.addc(newExampleButton, 0, 0, 1, 1, 1.0, 1.0,
                GridBagConstraints.NORTHWEST, GridBagConstraints.NONE,
                5, 5, 5, 5);

        buttonPanel.addc(checkButton, 1, 0, 1, 1, 1.0, 1.0,
                GridBagConstraints.NORTHWEST, GridBagConstraints.NONE,
                5, 5, 5, 5);

        buttonPanel.addc(hintButton, 2, 0, 1, 1, 1.0, 1.0,
                GridBagConstraints.NORTHWEST, GridBagConstraints.NONE,
                5, 5, 5, 5);
    }

    /**
     * These buttons are used universally by each view Each view attaches its
     * own listeners, and must be cleaned up before interacting with a new view.
     *
     * Failure to clean up the additional listeners will result in unnecessary,
     * or redundant, operations executed.
     */
    public void resetButtonListeners() {
        // Keep track of the known initial listeners
        ActionListener hintAction = HintAction.instance();
        ActionListener checkAction = StepCompletionAction.instance();
        ActionListener newExampleAction = NewExampleAction.instance();

        // Clear all listeners for the check button and re-add the known listener
        for (ActionListener listener : checkButton.getActionListeners()) {
            checkButton.removeActionListener(listener);
        }
        checkButton.addActionListener(checkAction);

        // Clear all listeners for the hint button and re-add the known listener
        for (ActionListener listener : hintButton.getActionListeners()) {
            hintButton.removeActionListener(listener);
        }
        hintButton.addActionListener(hintAction);

        // Clear all listeners for the new example button and re-add the known listeners
        for (ActionListener listener : newExampleButton.getActionListeners()) {
            newExampleButton.removeActionListener(listener);
        }
        newExampleButton.addActionListener(newExampleAction);
        newExampleButton.addActionListener(e -> {
            checkButton.setEnabled(true);
            hintButton.setEnabled(true);
            disableCheckAndHintForOtherStep();
        }); // Re-add the lambda listener

        // Set the default button states
        // Set the default button states
        checkButton.setEnabled(true);
        hintButton.setEnabled(true);
        newExampleButton.setEnabled(true);

        // Reset button text
        checkButton.setText("Check");
        hintButton.setText("Hint");
        newExampleButton.setText("New Example");

        disableCheckAndHintForOtherStep();
    }

    public void actionPerformed(ActionEvent e) {
        checkButton.setEnabled(true);
        hintButton.setEnabled(true);
        disableCheckAndHintForOtherStep();
    }

    public JButton getCheckButton() {
        return checkButton;
    }

    public JButton getNewExampleButton() {
        newExampleButton.setEnabled(true);
        return newExampleButton;
    }

    public JButton getHintButton() {
        return hintButton;
    }

}
