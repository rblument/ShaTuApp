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
package edu.regis.shatu.objectives;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.google.gson.JsonParseException;

import edu.regis.shatu.model.KnowledgeComponentKind;
import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.Student;
import edu.regis.shatu.model.TutoringSession;
import edu.regis.shatu.model.aol.NumberBase;
import edu.regis.shatu.model.aol.NumberConvertStep;
import edu.regis.shatu.model.aol.ProblemType;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.svc.TutorReply;

/**
 * The practice problem that converts an 8-bit number between decimal, hex and
 * binary. There is one objective for each of the two lessons it counts for:
 * HEX_CONVERT (Encode Hex) and BINARY_CONVERT (Binary Hex). Which of the two
 * progress rows a problem counts for depends on its direction, see
 * {@link NumberConvertStep#knowledgeComponent}.
 */
public class NumberConvert extends Objective {

    /**
     * Used to report step data that cannot be read.
     */
    private static final Logger LOGGER = Logger.getLogger(NumberConvert.class.getName());

    /**
     * Sent as the error message when the step is not a number conversion.
     */
    private static final String NOT_A_CONVERSION = "This step is not a number conversion problem. "
            + "Press New Example on the Convert Numbers screen.";

    /**
     * HEX_CONVERT or BINARY_CONVERT: the kind of new example this objective
     * makes.
     */
    private final ProblemType problemType;

    /**
     * The progress row that goes with the problem type.
     */
    private final KnowledgeComponentKind component;

    /**
     * Picks the direction and the number of a new example.
     */
    private final Random random;

    /**
     * Create the objective for one of the two conversion lessons.
     *
     * @param student the student being tutored
     * @param problemType HEX_CONVERT or BINARY_CONVERT
     * @throws IllegalArgumentException for any other problem type
     */
    public NumberConvert(Student student, ProblemType problemType) {
        this(student, problemType, new Random());
    }

    /**
     * Create the objective with the given source of random numbers, so that a
     * test can make the same examples every time.
     *
     * @param student the student being tutored
     * @param problemType HEX_CONVERT or BINARY_CONVERT
     * @param random where the direction and the number of a new example come
     * from
     * @throws IllegalArgumentException for any other problem type
     */
    NumberConvert(Student student, ProblemType problemType, Random random) {
        super(student);

        if (problemType == ProblemType.HEX_CONVERT) {
            this.component = KnowledgeComponentKind.HEX_CONVERSION;
        } else if (problemType == ProblemType.BINARY_CONVERT) {
            this.component = KnowledgeComponentKind.BINARY_CONVERSION;
        } else {
            throw new IllegalArgumentException("Number conversion problems are Encode Hex or Binary Hex, not "
                    + problemType + ".");
        }
        this.problemType = problemType;
        this.random = random;
    }

    /**
     * Give the hint for the direction of the step the student is working on.
     * The hint names the number to convert and nothing that depends on the
     * answer.
     *
     * @param completion the step, with the step data in its data
     * @return a TutorReply with the hint, or an error reply if the step is not
     * a number conversion
     * @throws IllegalArgumentException if the account has no progress record
     * for the step's component
     */
    @Override
    public TutorReply hint(StepCompletion completion) {
        NumberConvertStep step = readStep(completion);
        if (step == null || completion.getStep() == null) {
            return createError(NOT_A_CONVERSION, null);
        }

        // The progress row depends on the direction of the step, so the step is read
        // before the row is checked (in example() the row is known first).
        KnowledgeComponentKind kind = NumberConvertStep.knowledgeComponent(step.getFrom(), step.getTo());
        requireAssessment(kind);

        return genericHint(completion, kind, NumberConvertStep.hint(step.number(), step.getFrom(), step.getTo()));
    }

    /**
     * Handles client requests for a new conversion problem. The data of the
     * request may name the direction (the two bases). If it does not, which is
     * what a click on a lesson of the dashboard sends, a direction that counts
     * for this objective's lesson is picked at random. The number is a random
     * one from 16 to 255.
     *
     * @param session the tutoring session (not used)
     * @param jsonData JSon of a NumberConvertStep with only the bases set, or
     * nothing
     * @return a TutorReply with the new task, or an error reply if the data
     * cannot be read
     * @throws IllegalArgumentException if the account has no progress record
     * for this lesson, if only one base is named or both are the same, or if
     * the direction does not count for this lesson
     */
    @Override
    public TutorReply example(TutoringSession session, String jsonData) {
        requireAssessment(component);

        NumberConvertStep request = null;
        if (jsonData != null && !jsonData.isBlank()) {
            try {
                request = gson.fromJson(jsonData, NumberConvertStep.class);
            } catch (JsonParseException ex) {
                return createError("Choose how to convert the number, then press New Example.", ex);
            }
        }

        NumberBase from = request == null ? null : request.getFrom();
        NumberBase to = request == null ? null : request.getTo();

        if (from == null && to == null) {
            NumberBase[] direction = randomDirection();
            from = direction[0];
            to = direction[1];
        } else if (from == null || to == null || from == to) {
            throw new IllegalArgumentException("Choose two different bases to convert between.");
        } else if (NumberConvertStep.knowledgeComponent(from, to) != component) {
            throw new IllegalArgumentException("Converting from " + from.getName() + " to " + to.getName()
                    + " does not count for " + component.title() + ".");
        }

        int number = NumberConvertStep.MIN_VALUE
                + random.nextInt(NumberConvertStep.MAX_VALUE - NumberConvertStep.MIN_VALUE + 1);
        NumberConvertStep step = new NumberConvertStep(number, from, to);

        StepSubType subType = problemType == ProblemType.HEX_CONVERT
                ? StepSubType.ENCODE_HEX
                : StepSubType.ENCODE_BINARY;

        return genericExample(step, subType, problemType, component, "Convert a number from one base to another");
    }

    /**
     * Grade the student's answer. The answer is worked out again from the
     * number to convert (the answer stored in the step is not used). The
     * response is right if it is a valid number in the answer's base and equals
     * that number, so a hex answer may be written c8, 0xC8 or 0x00c8, and a
     * binary one 11001000 or 1100 1000. Progress is counted on the row of the
     * step's direction.
     *
     * @param completion the step, with the step data and the response in its
     * data
     * @return a TutorReply, or an error reply if the step is not a number
     * conversion
     * @throws IllegalArgumentException if the account has no progress record
     * for the step's component
     */
    @Override
    public TutorReply completeStep(StepCompletion completion) {
        NumberConvertStep step = readStep(completion);
        if (step == null) {
            return createError(NOT_A_CONVERSION, null);
        }

        // The progress row depends on the direction of the step, so the step is read
        // before the row is checked (in example() the row is known first).
        KnowledgeComponentKind kind = NumberConvertStep.knowledgeComponent(step.getFrom(), step.getTo());
        requireAssessment(kind);

        int number = step.number();
        String answer = NumberConvertStep.toText(number, step.getTo());
        String response = step.getUserResponse() == null ? "" : step.getUserResponse().trim();
        boolean isRight = NumberConvertStep.parse(response, step.getTo()) == number;

        // A right answer, in whatever form, is handed on as the standard form
        // because the generic grading compares the two texts letter for letter.
        return genericComplete(answer, isRight ? answer : response, kind);
    }

    /**
     * Read the step data of a completion.
     *
     * @return the step, or null if the completion has no data or the data is
     * not a complete number conversion (for example, the step of another
     * screen)
     */
    private NumberConvertStep readStep(StepCompletion completion) {
        if (completion == null || completion.getData() == null || completion.getData().isBlank()) {
            return null;
        }

        try {
            NumberConvertStep step = gson.fromJson(completion.getData(), NumberConvertStep.class);
            return step != null && step.isConversion() ? step : null;
        } catch (JsonParseException ex) {
            LOGGER.log(Level.WARNING, "Step data could not be read as a number conversion.", ex);
            return null;
        }
    }

    /**
     * Pick at random one of the three directions that count for this
     * objective's lesson.
     *
     * @return a pair: the base the number is given in and the base of the
     * answer
     */
    private NumberBase[] randomDirection() {
        List<NumberBase[]> directions = new ArrayList<>();

        for (NumberBase from : NumberBase.values()) {
            for (NumberBase to : NumberBase.values()) {
                if (from != to && NumberConvertStep.knowledgeComponent(from, to) == component) {
                    directions.add(new NumberBase[] {from, to});
                }
            }
        }
        return directions.get(random.nextInt(directions.size()));
    }

    /**
     * Stop with a plain sentence if the account has no progress row for the
     * component. Accounts made before the rows for Encode Hex and Binary Hex
     * existed would otherwise fail inside the generic methods.
     */
    private void requireAssessment(KnowledgeComponentKind kind) {
        if (studentModel == null || studentModel.findAssessment(kind.dbId()) == null) {
            throw new IllegalArgumentException("No progress record for " + kind.title() + " on this account.");
        }
    }
}
