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

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JOptionPane;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import edu.regis.shatu.err.IllegalArgException;
import edu.regis.shatu.model.Account;
import edu.regis.shatu.model.Hint;
import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.aol.PendingStep;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.steps.Step;
import edu.regis.shatu.svc.ClientRequest;
import edu.regis.shatu.svc.ServerRequestType;
import edu.regis.shatu.svc.SvcFacade;
import edu.regis.shatu.svc.TutorReply;
import edu.regis.shatu.view.GuiController;
import edu.regis.shatu.view.MainFrame;
import edu.regis.shatu.view.UserRequestView;
import edu.regis.shatu.view.EncodeView;

/**
 * An (MVC) controller handling a GUI gesture representing a user's request to
 * receive a hint.
 * 
 * If successful, the appropriate view will be updated with the tutor's reply.
 * 
 * @author Chandon Hamel
 */
public class HintAction extends ShaTuGuiAction {

    /**
     * Exceptions occurring in this class are also logged to this logger.
     */
    private static final Logger LOGGER = Logger.getLogger(HintAction.class.getName());

    /**
     * The single instance of this hint action.
     */
    private static final HintAction SINGLETON;

    /**
     * Create the singleton for this action, which occurs when this class is
     * loaded by the Java class loaded, as a result of the class being
     * referenced by executing HintAction.instance().
     */
    static {
        SINGLETON = new HintAction();
    }

    /**
     * Return the singleton instance of this hint action.
     *
     * @return
     */
    public static HintAction instance() {
        return SINGLETON;
    }

    /**
     * Initialize action with the "Sign In" text and set its text.
     */
    private HintAction() {
        super("Hint");
        this.setEnabled(false);

        putValue(SHORT_DESCRIPTION, "Hint");

        putValue(MNEMONIC_KEY, KeyEvent.VK_H);
        // putValue(ACCELERATOR_KEY, getAcceleratorKeyStroke());
    }

    /**
     * Handle the user's request for a hint by sending it to the tutor.
     *
     * If successful, the current view is updated with the contents of the hint.
     *
     * @param evt ignored
     */
    @Override
    public void actionPerformed(ActionEvent evt) {
        Gson gson = getGsonPretty();

        Account account = MainFrame.instance().getAccount();

        try {
            // Get the current view that initiated the StepCompletionRequest
            UserRequestView exView = GuiController.instance().getStepView().getUserRequestView();

            // Call the overridden newRequest() method to generate an appropriate
            // request to the tutor based on the current view
            StepCompletion ex = exView.stepCompletion();

            // Construct the request with the users data and NewExampleRequest
            // returned by the newRequest() method
            ClientRequest request = new ClientRequest(ServerRequestType.REQUEST_HINT);
            request.setUserId(account.getUserId());
            request.setSecurityToken(MainFrame.instance().getModel().getSecurityToken());
            request.setData(gson.toJson(ex));

            // Send the request to the tutor and save the reply
            TutorReply reply = SvcFacade.instance().tutorRequest(request);

            switch (reply.getStatus()) {
                case ":ERR":
                    MainFrame.instance().displayError(reply.getErrorMessage());
                    break;

                default:
                    PendingStep pendingStep = gson.fromJson(reply.getData(), PendingStep.class);
                    Step step = pendingStep.getStep();
                    if (step.getSubType() == StepSubType.REQUEST_HINT) {
                        Hint hint = nextHint(exView.getModel().currentTask().currentStep(),
                                pendingStep);
                        String prompt = hint.getText();
                        if (exView instanceof EncodeView) {
                            ((EncodeView) exView).showAsciiHint(prompt);
                        } else {
                            JOptionPane.showMessageDialog(MainFrame.instance(),
                                    prompt, "Tutor Reply", JOptionPane.INFORMATION_MESSAGE);
                        }
                        HintReminder.instance().hintAsked();
                    }
            }
        } catch (IllegalArgException e) {
            LOGGER.log(Level.WARNING, "Could not complete the hint request.", e);
        }
    }

    /**
     * Return the hint to show for this press of the Hint button and move the
     * client's step on to the next hint.
     *
     * The tutor never sees the client's hint index (the request only carries
     * a StepCompletion), so every reply comes back with an index of 0. The
     * client's own index picks the hint out of the reply's list instead.
     * After the last hint, getCurrentHint() starts over at the first one.
     *
     * @param clientStep the current pending step in the client's model
     * @param replyStep the pending step in the tutor's reply, with the hints
     * @return the hint to display
     */
    static Hint nextHint(PendingStep clientStep, PendingStep replyStep) {
        replyStep.setCurrentHintIndex(clientStep.getCurrentHintIndex());
        Hint hint = replyStep.getCurrentHint();
        clientStep.setCurrentHintIndex(replyStep.getCurrentHintIndex() + 1);
        return hint;
    }
}