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

import java.awt.GridBagConstraints;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import com.google.gson.JsonParseException;

import edu.regis.shatu.model.KnowledgeComponentKind;
import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.aol.NewExampleRequest;
import edu.regis.shatu.model.aol.NumberBase;
import edu.regis.shatu.model.aol.NumberConvertStep;
import edu.regis.shatu.model.aol.PendingTask;
import edu.regis.shatu.model.aol.ProblemType;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.aol.TutoringMode;
import edu.regis.shatu.model.steps.Step;

/**
 * The Convert Numbers screen. The student chooses one of six directions
 * between decimal, hex and binary, presses New Example, and types the 8-bit
 * number in the other base. Three of the directions count for the Encode Hex
 * lesson and three for the Binary Hex lesson.
 *
 * What the screen shows depends on two things only: whether the current step of
 * the tutoring session is one of this screen's own steps (a hex or a binary
 * conversion), and the tutoring mode. showCurrentState() decides it, and it
 * runs every way a step can reach the screen. When the current step belongs to
 * another screen, Check and Hint stay off, so nothing of another screen is
 * ever sent from here.
 */
public class NumberConvertView extends UserRequestView {

    /**
     * Used to report step data that cannot be read.
     */
    private static final Logger LOGGER = Logger.getLogger(NumberConvertView.class.getName());

    /**
     * The line shown instead of a question when there is no problem to solve.
     */
    static final String NO_PROBLEM_TEXT = "Press New Example to get a problem.";

    /**
     * The six directions, as {from, to} pairs, in the order of the radio
     * buttons: the first three count for Encode Hex, the last three for Binary
     * Hex.
     */
    private static final NumberBase[][] DIRECTIONS = {
        {NumberBase.DECIMAL, NumberBase.HEX},
        {NumberBase.BINARY, NumberBase.HEX},
        {NumberBase.HEX, NumberBase.DECIMAL},
        {NumberBase.DECIMAL, NumberBase.BINARY},
        {NumberBase.HEX, NumberBase.BINARY},
        {NumberBase.BINARY, NumberBase.DECIMAL}
    };

    /**
     * The text of each radio button, in the same order as DIRECTIONS.
     */
    private static final String[] DIRECTION_TEXTS = {
        "Decimal to hex", "Binary to hex", "Hex to decimal",
        "Decimal to binary", "Hex to binary", "Binary to decimal"
    };

    private JLabel prompt;
    private JLabel problem;
    private JLabel worked;
    private JTextField answerField;
    private JRadioButton[] directionButtons;

    /**
     * The step this screen showed last, to tell a new problem from the same
     * problem shown again. Compared by identity, not by content.
     */
    private Step shownStep;

    /**
     * Initializes the view by creating and laying out its child components.
     */
    public NumberConvertView() {
        initializeComponents();
        initializeLayout();
        showCurrentState();
    }

    /**
     * Create the request for a new example in the direction the student chose.
     * The problem type is the lesson the direction counts for. When the
     * request is done, whatever the reply was, the screen checks again what it
     * should show: a request that fails brings no new step, and the New
     * Example button has already turned Check and Hint on.
     *
     * @return the NewExampleRequest to be sent to the tutor
     */
    @Override
    public NewExampleRequest newRequest() {
        NumberBase[] direction = DIRECTIONS[chosenDirection()];

        NumberConvertStep request = new NumberConvertStep();
        request.setFrom(direction[0]);
        request.setTo(direction[1]);

        KnowledgeComponentKind component = NumberConvertStep.knowledgeComponent(direction[0], direction[1]);

        NewExampleRequest ex = new NewExampleRequest();
        ex.setExampleType(component == KnowledgeComponentKind.HEX_CONVERSION
                ? ProblemType.HEX_CONVERT
                : ProblemType.BINARY_CONVERT);
        ex.setData(gson.toJson(request));

        SwingUtilities.invokeLater(this::showCurrentState);

        return ex;
    }

    /**
     * Create the request that asks the tutor to check the answer, or to give a
     * hint, for the current step.
     *
     * @return the StepCompletion with the current step and the typed answer
     * @throws IllegalArgumentException if the current step is not one of this
     * screen's own (Check and Hint are off then, so this does not happen from
     * the buttons)
     */
    @Override
    public StepCompletion stepCompletion() {
        Step step = currentOwnStep();
        NumberConvertStep conversion = step == null ? null : readConversion(step);

        if (conversion == null) {
            throw new IllegalArgumentException(NO_PROBLEM_TEXT);
        }

        conversion.setUserResponse(answerField.getText());
        return new StepCompletion(step, gson.toJson(conversion));
    }

    /**
     * Update the view with the current step of the session.
     */
    @Override
    protected void updateView() {
        showCurrentState();
    }

    /**
     * Apply the tutoring mode as the other screens do, then look again at what
     * this screen shows, because the mode decides whether Check and Hint are on
     * and the standard code turns them off in See One.
     */
    @Override
    protected void configureModeSpecificUI() {
        super.configureModeSpecificUI();
        showCurrentState();
    }

    /**
     * Decide what the screen shows, from the current step and the tutoring
     * mode, and nothing else.
     *
     * With no step of this screen: no question, an empty field that cannot be
     * typed in, the line that says to press New Example, and Check and Hint off.
     *
     * With a step of this screen, in any mode: the question, a field to type in
     * (emptied only when the step is a new one), and Check and Hint on. In See
     * One the worked example for the number is also shown, and in Do One and
     * Teach One it is hidden. The answer is never put in the field. When the step
     * is a new one, the radio button of its direction is selected too (see
     * selectDirectionOf).
     */
    private void showCurrentState() {
        Step step = currentOwnStep();
        NumberConvertStep conversion = step == null ? null : readConversion(step);

        if (conversion == null) {
            shownStep = null;
            problem.setText(NO_PROBLEM_TEXT);
            worked.setText("");
            worked.setVisible(false);
            answerField.setText("");
            answerField.setEditable(false);
            checkButton.setEnabled(false);
            hintButton.setEnabled(false);
            return;
        }

        if (step != shownStep) {
            answerField.setText("");
            selectDirectionOf(conversion);
            shownStep = step;
        }

        problem.setText(conversion.question());
        worked.setText(conversion.getWorked());
        worked.setVisible(model.getTutoringMode() == TutoringMode.SEE_ONE);
        answerField.setEditable(true);
        checkButton.setEnabled(true);
        hintButton.setEnabled(true);
    }

    /**
     * Return the current step of the session if it is one of this screen's own,
     * that is a step of the sub type ENCODE_HEX or ENCODE_BINARY.
     *
     * @return the step, or null if there is no current step or it belongs to
     * another screen
     */
    private Step currentOwnStep() {
        if (model == null) {
            return null;
        }

        PendingTask task = model.currentTask();
        if (task == null || task.getCurrentStep() == null) {
            return null;
        }

        Step step = task.getCurrentStep().getStep();
        if (step == null) {
            return null;
        }
        if (step.getSubType() != StepSubType.ENCODE_HEX && step.getSubType() != StepSubType.ENCODE_BINARY) {
            return null;
        }
        return step;
    }

    /**
     * Read the conversion that a step of this screen holds.
     *
     * @return the conversion, or null if the data of the step is not a
     * complete conversion
     */
    private NumberConvertStep readConversion(Step step) {
        try {
            NumberConvertStep conversion = gson.fromJson(step.getData(), NumberConvertStep.class);
            return conversion != null && conversion.isConversion() ? conversion : null;
        } catch (JsonParseException ex) {
            LOGGER.log(Level.WARNING, "Step data could not be read as a number conversion.", ex);
            return null;
        }
    }

    /**
     * Select the radio button of the direction of a conversion. A problem does
     * not always come from the radio buttons (a lesson of the dashboard gives a
     * random direction of that lesson), and the next New Example is asked for
     * with the radio buttons, so they must follow the problem on the screen.
     * Selecting a button does not send a request, and nothing listens to these
     * buttons. Only a click on New Example sends one.
     *
     * @param conversion a complete conversion, so two different bases
     */
    private void selectDirectionOf(NumberConvertStep conversion) {
        for (int i = 0; i < DIRECTIONS.length; i++) {
            if (DIRECTIONS[i][0] == conversion.getFrom() && DIRECTIONS[i][1] == conversion.getTo()) {
                directionButtons[i].setSelected(true);
                return;
            }
        }
    }

    /**
     * Return the position of the selected direction in DIRECTIONS.
     */
    private int chosenDirection() {
        for (int i = 0; i < directionButtons.length; i++) {
            if (directionButtons[i].isSelected()) {
                return i;
            }
        }
        return 0;
    }

    /**
     * Creates the child GUI components appearing in this view.
     */
    private void initializeComponents() {
        prompt = new JLabel("Convert Numbers");
        problem = new JLabel(NO_PROBLEM_TEXT);
        worked = new JLabel("");
        worked.setVisible(false);

        answerField = new JTextField(14);
        answerField.setHorizontalAlignment(JTextField.CENTER);
        answerField.setEditable(false);
        // Pressing Enter in the field is the same as pressing Check.
        answerField.addActionListener(e -> {
            if (checkButton.isEnabled() && answerField.isEditable() && !answerField.getText().isBlank()) {
                checkButton.doClick();
            }
        });

        ButtonGroup directions = new ButtonGroup();
        directionButtons = new JRadioButton[DIRECTION_TEXTS.length];
        for (int i = 0; i < directionButtons.length; i++) {
            directionButtons[i] = new JRadioButton(DIRECTION_TEXTS[i]);
            directions.add(directionButtons[i]);
        }
        directionButtons[0].setSelected(true);
    }

    /**
     * Lays out the child components in this view using GridBagConstraints.
     */
    private void initializeLayout() {
        addc(prompt, 0, 0, 2, 1, 0.2, 1.0,
                GridBagConstraints.CENTER, GridBagConstraints.NONE,
                5, 5, 5, 5);
        addc(problem, 0, 1, 2, 1, 0.2, 1.0,
                GridBagConstraints.CENTER, GridBagConstraints.NONE,
                5, 5, 5, 5);
        addc(worked, 0, 2, 2, 1, 0.2, 0.0,
                GridBagConstraints.CENTER, GridBagConstraints.NONE,
                5, 5, 5, 5);
        addc(answerField, 0, 3, 2, 1, 0.2, 0.0,
                GridBagConstraints.CENTER, GridBagConstraints.NONE,
                5, 5, 5, 5);
        addc(new JLabel("Counts for Encode Hex"), 0, 4, 1, 1, 0.0, 0.0,
                GridBagConstraints.WEST, GridBagConstraints.NONE,
                10, 5, 0, 5);
        addc(new JLabel("Counts for Binary Hex"), 1, 4, 1, 1, 0.0, 0.0,
                GridBagConstraints.WEST, GridBagConstraints.NONE,
                10, 5, 0, 5);

        // Three directions in each column.
        for (int i = 0; i < directionButtons.length; i++) {
            addc(directionButtons[i], i / 3, 5 + i % 3, 1, 1, 0.0, 0.0,
                    GridBagConstraints.WEST, GridBagConstraints.NONE,
                    5, 5, 5, 5);
        }

        addc(buttonPanel, 0, 8, 2, 1, 0.0, 0.0,
                GridBagConstraints.CENTER, GridBagConstraints.NONE,
                5, 5, 5, 5);
    }
}
