/*
 * SHATU: SHA-256 Tutor
 * 
 *  (C) Johanna & Richard Blumenthal, All rights reserved
 * 
 *  Unauthorized use, duplication or distribution without the authors'
 *  permission is strictly prohibted.
 * 
 *  Unless required by applicable law or agreed to in writing, this
 *  software is distributed on an "AS IS" basis without warranties
 *  or conditions of any kind, either expressed or implied.
 */
package edu.regis.shatu.view;

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.TutoringSession;
import edu.regis.shatu.model.aol.NewExampleRequest;
import edu.regis.shatu.model.aol.ProblemType;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.steps.EncodeAsciiStep;
import edu.regis.shatu.model.steps.Step;
import edu.regis.shatu.model.aol.TutoringMode;
import edu.regis.shatu.model.aol.PendingTask;

import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JDialog;

/**
 * A view that requests the student to add a single '1' bit to the byte prompt.
 *
 * @author rickb
 */
public class EncodeView extends UserRequestView {
    private static final String DEFAULT_INSTRUCTIONS = "Please separate your entries with spaces.";

    private TutoringSessionView view;
    private JTextPane descriptionTextPane;
    private JLabel questionLabel, instructionsLabel, messageLengthLabel, setQuestionLabel;
    private JTextField messageLengthField, setQuestionField;
    private JTextArea responseTextArea;
    private JTextArea feedbackArea;
    private JTable asciiTable;
    private JScrollPane responseScrollPane, asciiTableScrollPane, feedbackScrollPane;
    private String question;
    private boolean wasHintRequested = false;

    /**
     * Initialize this view including creating and laying out its child
     * components.
     */
    public EncodeView() {
        initializeComponents();
        initializeLayout();
    }

    /**
     * Initializes all GUI components, setting up their properties and
     * configurations.
     */
    private void initializeComponents() {
        setupDescriptionSection();
        setupQuestionLabel();
        setupInstructionLabel();
        setupMessageInputFields();
        setupResponseArea();
        setupFeedbackArea();
        setupAsciiTable();
        setupInputValidation();
    }

    /** Keep invalid questions from reaching the New Example action. */
    private void setupInputValidation() {
        DocumentListener listener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                updateNewExampleAvailability();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                updateNewExampleAvailability();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                updateNewExampleAvailability();
            }
        };
        messageLengthField.getDocument().addDocumentListener(listener);
        setQuestionField.getDocument().addDocumentListener(listener);
        updateNewExampleAvailability();
    }

    private void updateNewExampleAvailability() {
        String error = null;
        String customQuestion = setQuestionField.getText();
        if (!customQuestion.isEmpty()) {
            if (!EncodeAsciiStep.isSupportedQuestion(customQuestion)) {
                error = "Use 1 to " + EncodeAsciiStep.MAX_MESSAGE_LENGTH
                        + " printable ASCII characters for a custom question.";
            }
        } else {
            try {
                int length = Integer.parseInt(messageLengthField.getText().trim());
                if (length < 1 || length > EncodeAsciiStep.MAX_MESSAGE_LENGTH) {
                    error = "Enter a message length between 1 and " + EncodeAsciiStep.MAX_MESSAGE_LENGTH + ".";
                }
            } catch (NumberFormatException ex) {
                error = "Enter a message length between 1 and " + EncodeAsciiStep.MAX_MESSAGE_LENGTH + ".";
            }
        }

        newExampleButton.setEnabled(error == null);
        instructionsLabel.setText(error == null ? DEFAULT_INSTRUCTIONS : error);
    }

    /**
     * Lays out the initialized components on the panel using GridBagLayout
     * constraints.
     */
    private void initializeLayout() {

        JPanel messageLengthPanel = createMessageLengthPanel();

        // Add components to the layout
        addc(descriptionTextPane, 0, 0, 1, 1,
                1.0, 0.0, GridBagConstraints.CENTER,
                GridBagConstraints.HORIZONTAL, 5, 5, 5, 5);
        addc(messageLengthPanel, 0, 1, 1, 1,
                1.0, 0.0, GridBagConstraints.WEST,
                GridBagConstraints.HORIZONTAL, 5, 5, 5, 5);
        addc(questionLabel, 0, 2, 1, 1,
                1.0, 0.0, GridBagConstraints.CENTER,
                GridBagConstraints.HORIZONTAL, 5, 5, 5, 5);
        addc(instructionsLabel, 0, 3, 1, 1,
                1.0, 0.0, GridBagConstraints.CENTER,
                GridBagConstraints.HORIZONTAL, 5, 5, 5, 5);
        addc(responseScrollPane, 0, 4, 1, 1,
                1.0, 1.0, GridBagConstraints.CENTER,
                GridBagConstraints.BOTH, 5, 5, 5, 5);
        addc(buttonPanel, 0, 6, 1, 1, 0.0, 0.0,
                GridBagConstraints.CENTER, GridBagConstraints.NONE,
                5, 5, 5, 5);
    }

    /**
     * NO LONGER NEEDED KEPT FOR REFRENCE
     * Submit the student's answer to the tutor. Currently is suppose to just do
     * a error check, when the check button is clicked, its suppose to call the
     * stepCompletion method that calls to the tutor and lets the tutor handle
     * checking the answer. This method may be removed later in development.
     * public void submitAnswer() {
    
        if (this.responseTextArea.getText().equals("")) {
            this.feedbackArea.setText("Please provide an answer");
        } else {
            // Nothing, maybe needed later in development, tutor should be handling things
            // though.
    
        }
     * }
     */

    /**
     * NO LONGER NEEDED KEPT FOR REFRENCE
     * This method use to be called when the new example button is clicked, the
     * tutor is suppose to handle creating a new example/question so this method
     * may be outdated, leaving in-case a use can be found in development, but
     * may no longer be needed.
     * private void prepareNextQuestion() {
        // Do nothing, tutor should be handling things, but leaving incase a use
        // could be found later in development
        updateView();
    }
     */

    /**
     * NO LONGER NEEDED KEPT FOR REFRENCE
     * Gives the student a hint and adds the ASCII table to the view, rest
     * should be handles by the tutor, maybe all of it should? Adjust as
     * development continues.
     * public void requestHint() {

        this.feedbackArea.setText("Hint: Check the ASCII Table to the right for guidance.");

        if (!this.isAncestorOf(asciiTableScrollPane)) { // Adds the ASCII table if it doesnt exist.
            addc(asciiTableScrollPane, 3, 0, GridBagConstraints.REMAINDER,
                    7, 2.0, 1.0, GridBagConstraints.CENTER,
                    GridBagConstraints.BOTH, 5, 5, 5, 5);

            this.wasHintRequested = true; // Used in the updateView function
        }

        this.revalidate(); // Refreshes the view
        this.repaint(); // Refreshes the view
    }
     */
    /**
     * Displays a hint specific to ENCODE ASCII
     * Dynamically adds the ASCII table to the view
     * Invoked by HintAction when hint is requested
     * @param hintText 
     */
    public void showAsciiHint(String hintText) {
        if (asciiHintDialog == null) {
            asciiHintDialog = new JDialog(MainFrame.instance(), "ASCII Hint", false);
            asciiHintDialog.setLayout(new BorderLayout());

            asciiHintTextArea = new JTextArea();
            asciiHintTextArea.setWrapStyleWord(true);
            asciiHintTextArea.setLineWrap(true);
            asciiHintTextArea.setEditable(false);
            asciiHintTextArea.setOpaque(false);
            asciiHintTextArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

            JPanel topPanel = new JPanel(new BorderLayout());
            topPanel.add(asciiHintTextArea, BorderLayout.CENTER);

            JScrollPane tablePane = new JScrollPane(asciiTable);
            tablePane.setPreferredSize(new Dimension(500, 300));

            asciiHintDialog.add(topPanel, BorderLayout.NORTH);
            asciiHintDialog.add(tablePane, BorderLayout.CENTER);
            asciiHintDialog.pack();
            asciiHintDialog.setLocationRelativeTo(MainFrame.instance());
        }

        // Update the displayed hint text each time a new hint is requested.
        asciiHintTextArea.setText("Hint: " + hintText);

        // Track that the student has requested a hint.
        this.wasHintRequested = true;

        // Show the popup and bring it to the front if it is already open.
        asciiHintDialog.setVisible(true);
        asciiHintDialog.toFront();
    }
    
    private JDialog asciiHintDialog;
    private JTextArea asciiHintTextArea;
    
    /**
    * Displays a hint for the ENCODE ASCII task in a dedicated popup window.
    * 
    * This dialog presents the hint text returned from the tutor and 
    * a scroll-able ASCII table
    * 
    * 
    * This method is invoked by HintAction when the active view is EncodeView.
    * 
    * @param hintText the hint text returned from the tutor
    */
   public void showAsciiHintDialog(String hintText) {

       // Create dialog only once (reuse on subsequent hints)
       if (asciiHintDialog == null) {

           asciiHintDialog = new JDialog(MainFrame.instance(), "ASCII Hint", false);
           asciiHintDialog.setLayout(new BorderLayout());

           // Text area to display hint message
           asciiHintTextArea = new JTextArea();
           asciiHintTextArea.setWrapStyleWord(true);
           asciiHintTextArea.setLineWrap(true);
           asciiHintTextArea.setEditable(false);
           asciiHintTextArea.setOpaque(false);
           asciiHintTextArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

           // Panel for hint text (top of dialog)
           JPanel topPanel = new JPanel(new BorderLayout());
           topPanel.add(asciiHintTextArea, BorderLayout.CENTER);

           // Scrollable ASCII table (center of dialog)
           JScrollPane tablePane = new JScrollPane(asciiTable);
           tablePane.setPreferredSize(new Dimension(500, 300));

           // Add components to dialog
           asciiHintDialog.add(topPanel, BorderLayout.NORTH);
           asciiHintDialog.add(tablePane, BorderLayout.CENTER);

           asciiHintDialog.pack();
           asciiHintDialog.setLocationRelativeTo(MainFrame.instance());
       }

       // Update hint text each time the method is called
       asciiHintTextArea.setText(hintText);

       // Show dialog and bring it to front if already open
       asciiHintDialog.setVisible(true);
       asciiHintDialog.toFront();
   }
    
    /**
     * Sets up the description section of the view, explaining the purpose of
     * the encoding exercise.
     */
    private void setupDescriptionSection() {
        descriptionTextPane = new JTextPane();
        descriptionTextPane.setContentType("text/html");

        // TEMPORARY UNTIL WE LOAD THE MODEL DATA DESCRIPTION
        descriptionTextPane.setText(
                "<html>"
                        + "<body>"
                        + "<h2>ENCODE ASCII</h2>"
                        + "<p>This is the first operation of the pre-processing phase of the SHA256 algorithm.  "
                        + "During this operation, you will convert a string of characters to binary.  "
                        + "As this is the first operation, your given the ability to set your own question, "
                        + "or to choose a question (message) length and then let a question randomly be generated. "
                        + "<br>1: Set your own question or set the message length. <br>2: Click the New Example button. "
                        + "<br>3: Convert the question to binary, click the hint button to see a conversion table if needed. "
                        + "<br>Note: If you type anything into the set question field and click the New Example button, "
                        + "your question will always be what you typed in that field. Ensure that field is empty to create a random question. "
                        + "Custom questions must use printable ASCII characters (including spaces) so each character is 8 bits.</p>"
                        + "</body>"
                        + "</html>");

        descriptionTextPane.setEditable(false);
        descriptionTextPane.setBackground(null);
        descriptionTextPane.setBorder(null);
    }

    /**
     * Initializes the question label
     */
    private void setupQuestionLabel() {
        question = "";
        questionLabel = new JLabel("");
    }

    /**
     * Initializes the response area and its scroll pane
     */
    private void setupResponseArea() {
        responseTextArea = new JTextArea(3, 20);
        responseTextArea.setLineWrap(true); // Enable line wrapping
        responseTextArea.setWrapStyleWord(true); // Wrap lines at word boundaries

        responseTextArea.setEnabled(false); // Text area disabled at initialization
        responseScrollPane = new JScrollPane(responseTextArea);
        responseScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED); // Enable vertical
                                                                                                 // scrolling
    }

    /**
     * Initializes the feedback area and its scroll pane
     */
    private void setupFeedbackArea() {
        feedbackArea = new JTextArea(3, 20);
        feedbackArea.setEditable(false);
        feedbackArea.setBackground(null);
        feedbackArea.setLineWrap(true); // Enable line wrapping
        feedbackArea.setWrapStyleWord(true); // Wrap lines at word boundaries
        feedbackScrollPane = new JScrollPane(feedbackArea);
        feedbackScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED); // Enable vertical
                                                                                                 // scrolling
    }

    /**
     * Initializes the components for inputting the message length and custom
     * questions. This method creates and configures two JLabel's and two
     * JTextField's where users can specify the length of the message they want
     * to encode and/or set their own custom question.
     */
    private void setupMessageInputFields() {
        messageLengthLabel = new JLabel("Choose A Message Length:");
        messageLengthField = new JTextField("1", 5); // Default length 1, adjust size as needed
        messageLengthField.setHorizontalAlignment(JTextField.CENTER);

        setQuestionLabel = new JLabel("Or Set Your Own Question:");
        setQuestionField = new JTextField("", 20); // Default empty.
        setQuestionField.setHorizontalAlignment(JTextField.LEFT);
    }

    /**
     * Creates and returns a JPanel dedicated to setting the message length and
     * custom question.
     *
     * @return A JPanel containing components for message length input, custom
     *         questions, arranged vertically.
     */
    private JPanel createMessageLengthPanel() {
        JPanel inputPanel = new JPanel();
        inputPanel.setLayout(new FlowLayout(FlowLayout.LEFT));
        inputPanel.add(messageLengthLabel);
        inputPanel.add(messageLengthField);

        inputPanel.add(setQuestionLabel);
        inputPanel.add(setQuestionField);

        return inputPanel;
    }

    /**
     * Creates a label to tell the user what to do, like a extra
     * hint/description.
     */
    private void setupInstructionLabel() {
        instructionsLabel = new JLabel(DEFAULT_INSTRUCTIONS);
        instructionsLabel.setHorizontalAlignment(JLabel.CENTER);
    }

    /**
     * Initializes the ASCII table and its scroll pane
     */
    private void setupAsciiTable() {
        DefaultTableModel tableModel = new DefaultTableModel(new Object[] { "Decimal", "Binary", "Symbol" }, 0);
        fillAsciiTable(tableModel); // Method to fill table data
        asciiTable = new JTable(tableModel);
        configureAsciiTable(); // Method to configure table appearance
        asciiTableScrollPane = new JScrollPane(asciiTable);
        asciiTableScrollPane.setPreferredSize(new Dimension(350, 400));
    }

    /**
     * Fills the ASCII table with the decimal, binary, hexadecimal and symbol
     * representation of printable ASCII characters
     *
     * @param tableModel the filled ASCII table
     */
    private void fillAsciiTable(DefaultTableModel tableModel) {
        for (char i = 32; i < 127; i++) {
            tableModel.addRow(new Object[] {
                    Integer.toString(i), // Decimal representation
                    String.format("%8s", Integer.toBinaryString(i)).replaceAll(" ", "0"), // Binary representation
                    i == 32 ? "<SPACE>" : String.valueOf(i) // Symbol representation, with special handling for the
                                                            // space character
            });
        }
    }

    /**
     * Configures the appearance of the ASCII table
     */
    private void configureAsciiTable() {
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for (int columnIndex = 0; columnIndex < asciiTable.getColumnCount(); columnIndex++) {
            asciiTable.getColumnModel().getColumn(columnIndex).setCellRenderer(centerRenderer);
        }
    }

    /**
     * Display the current tutoring session model in this view. Is called when
     * the step button is clicked automatically, and is called again from the
     * tutor when a new example is created or a step has been completed.
     */
    @Override
    protected void updateView() {
        if (this.model == null) { // Currently in development, Encode Ascii starts first when loaded, which model
                                  // can be null initially.
            questionLabel.setText("Please click new example button to get started");

        } else {

            /*
             * When switching between steps, the current step will be the previous enum
             * that a example was created for. If that enums related stepobject has
             * similar variables, their may be a conflict causing a error.
             */
            StepSubType type = StepSubType.ENCODE_ASCII;

            System.out.println("Encode ASCII update display called"); // Error checking

            PendingTask pTask = model.currentTask();
            if (pTask == null || pTask.getCurrentStep() == null || pTask.getCurrentStep().getStep() == null) {
                questionLabel.setText("Please click new example button to get started");
                feedbackArea.setText("");
                responseTextArea.setText("");
                //checkButton.setEnabled(false);
                responseTextArea.setEnabled(false);
                hintButton.setEnabled(false);

                System.out.println("No current task/step loaded yet (currentTask was null).");
                System.out.println("UpdateView logic continues...");
                configureModeSpecificUI();
                return;
            }
            Step step = pTask.getCurrentStep().getStep();
            // created for or empty

            System.out.println("Encode Ascii substep from current step: " + step.getSubType()); // Error checking
            System.out.println("Encode Ascii type: " + type); // Error checking

            // ToDo: Do we need to handle ENCODE_HEX, ENCODE_BINARY?
            if (step.getSubType() == StepSubType.ENCODE_ASCII) {

                String stepData = step.getData();
                System.out.println("[EncodeView.java] - [updateView] - raw step data=" + stepData);

                EncodeAsciiStep newEncodeAscii = null;

                if (stepData != null && !stepData.trim().isEmpty()) {
                    newEncodeAscii = gson.fromJson(stepData, EncodeAsciiStep.class);
                }

                if (newEncodeAscii == null) {
                    System.out.println("[EncodeView.java] - [updateView] - ENCODE_ASCII step data was null or empty on resume");

                    questionLabel.setText("ASCII step resumed, but question data was not stored. Click New Example to continue.");
                    feedbackArea.setText("");
                    responseTextArea.setText("");
                    checkButton.setEnabled(false);
                    responseTextArea.setEnabled(false);
                    hintButton.setEnabled(false);

                    System.out.println("UpdateView logic continues...");
                    configureModeSpecificUI();
                    return;
                }

                // Clear any existing feedback and response from the previous question.
                feedbackArea.setText("");
                responseTextArea.setText("");

                if ((step.getSubType() == type)) { // Subtype was correct
                    System.out.println("If branch was taken, subtype was a encode ascii"); // Error checking.

                    this.question = newEncodeAscii.getQuestion();

                    if (this.question == null) { // new example hasnt been created yet
                        questionLabel.setText("Please click new example button to get started");
                        checkButton.setEnabled(false);

                        responseTextArea.setEnabled(false);
                        hintButton.setEnabled(false);
                    } else { // example has been created.
                        questionLabel.setText(String.format("Convert the following "
                                + "string to binary: %s", question));
                        
                        // SEE_ONE MODE: Automatically display the answer for demonstration
                        if (model != null && model.getTutoringMode() == TutoringMode.SEE_ONE) {
                            String correctAnswer = newEncodeAscii.getResult();
                            if (correctAnswer != null && !correctAnswer.isEmpty()) {
                                responseTextArea.setText(correctAnswer);
                                feedbackArea.setText("This is the correct binary representation of the message.");
                            }
                        }
                        
                        checkButton.setEnabled(true);
                        responseTextArea.setEnabled(true);
                        hintButton.setEnabled(true);
                    }
                } else { // subtype didnt match, new example needs to be created.
                    System.out.println("Else branch was taken, subtype not Encode Ascii"); // Error checking.

                    questionLabel.setText("Please click new example button to get started");
                    checkButton.setEnabled(false);
                    responseTextArea.setEnabled(false);
                    hintButton.setEnabled(false);
                }

                if (this.wasHintRequested) { // If ASCII table exists, remove it from the view.
                    this.remove(this.asciiTableScrollPane);
                    this.revalidate();
                    this.repaint();
                }
            }

        }

        // Other update logic here
        System.out.println("UpdateView logic continues...");
        // Ensures that SEE_ONE mode restrictions are enforced even after the updateView logic has enabled fields
        configureModeSpecificUI();
    }

    @Override
    public void setModel(TutoringSession model) {
        super.setModel(model);

        // Reset Encode view state when a new session model is loaded
        this.question = null;
        this.wasHintRequested = false;

        messageLengthField.setText("1");
        setQuestionField.setText("");

        feedbackArea.setText("");
        responseTextArea.setText("");

        questionLabel.setText("Please click new example button to get started");

        checkButton.setEnabled(false);
        responseTextArea.setEnabled(false);
        hintButton.setEnabled(false);
        updateNewExampleAvailability();
    }
    
    /**
     * Configure UI components based on the current tutoring mode
     * Disables fields not available for SEE_ONE mode for passive viewing.
     */
    @Override
    protected void configureModeSpecificUI() {
        super.configureModeSpecificUI(); // Call parent to handle buttons
        
        // Check if model exists
        if (model == null) {
            return;
        }

        TutoringMode mode = model.getTutoringMode();
        messageLengthField.setEnabled(true);
        setQuestionField.setEnabled(true);
        responseTextArea.setEnabled(true);
        if (mode == TutoringMode.SEE_ONE) {
            hintButton.setEnabled(true);
        }
        if (mode == TutoringMode.SEE_ONE) {
            hintButton.setEnabled(true);
            messageLengthField.setEnabled(true);
            setQuestionField.setEnabled(true);
            responseTextArea.setEnabled(true);
            checkButton.setEnabled(true);
        } else {
            // DO_ONE and TEACH_ONE both have enabled the fields
            messageLengthField.setEnabled(true);
            setQuestionField.setEnabled(true);
            responseTextArea.setEnabled(true);
        }
        updateNewExampleAvailability();
    }

    /**
     * This method is suppose to be called when the new example button is
     * clicked, it will assign related data pertaining to this step to the
     * related class, then send that class to the tutor to handle generating a
     * question and answer. Once the example is created by the tutor, the update
     * view for this step is called by the tutor.
     *
     * @return
     */
    @Override
    public NewExampleRequest newRequest() {

        NewExampleRequest ex = new NewExampleRequest();

        ex.setExampleType(ProblemType.ASCII_ENCODE);

        EncodeAsciiStep encodeAsciiStep = new EncodeAsciiStep(); // New class object.

        String customQuestion = setQuestionField.getText();
        if (customQuestion.isEmpty()) { // User wants a random question
            int length;
            try {
                length = Integer.parseInt(messageLengthField.getText().trim());
            } catch (NumberFormatException exn) {
                throw new IllegalArgumentException("Enter a message length between 1 and "
                        + EncodeAsciiStep.MAX_MESSAGE_LENGTH + ".", exn);
            }
            if (length < 1 || length > EncodeAsciiStep.MAX_MESSAGE_LENGTH) {
                throw new IllegalArgumentException("Enter a message length between 1 and "
                        + EncodeAsciiStep.MAX_MESSAGE_LENGTH + ".");
            }
            encodeAsciiStep.setMessageLength(length);
        } else { // User set their own question
            if (!EncodeAsciiStep.isSupportedQuestion(customQuestion)) {
                throw new IllegalArgumentException("Use 1 to " + EncodeAsciiStep.MAX_MESSAGE_LENGTH
                        + " printable ASCII characters for a custom question.");
            }
            encodeAsciiStep.setQuestion(customQuestion);
        }

        System.out.println(encodeAsciiStep); // Error Checking

        ex.setData(gson.toJson(encodeAsciiStep));

        return ex;
    }

    /**
     * This method is suppose to be called when the check button is clicked, it
     * should take the users answer, assign it to the related class, then send
     * it to the tutor to handle checking the answer and then will handle a new
     * GUI for the user to view.
     *
     * @return
     */
    @Override
    public StepCompletion stepCompletion() {

        Step currentStep = model.currentTask().currentStep().getStep(); // step created from the new example.

        EncodeAsciiStep completedStep = gson.fromJson(currentStep.getData(), EncodeAsciiStep.class); 

        String userResponse = this.responseTextArea.getText().replaceAll("\\s", ""); // Get the user's answer.
        
        if (userResponse.isEmpty()) {
            System.out.println("EncodeView.stepCompletion: user response was empty");
        }
        
        completedStep.setAscii(userResponse);

        StepCompletion step = new StepCompletion(currentStep, gson.toJson(completedStep));

        step.setStep(currentStep); // Will be sent to the tutor.
        
        //added print statements for better checking
        System.out.println("EncodeView.stepCompletion called");
        System.out.println("currentStep subtype=" + currentStep.getSubType());
        System.out.println("question=" + completedStep.getQuestion());
        System.out.println("result=" + completedStep.getResult());
        System.out.println("ascii userResponse=" + userResponse);
        
        return step;
    }

    @Override
    protected StepSelection getStepSelection() {
        return StepSelection.ENCODE;
    }
}
