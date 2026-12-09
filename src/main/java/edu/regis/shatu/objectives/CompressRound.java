package edu.regis.shatu.objectives;

import java.util.Random;

import edu.regis.shatu.model.KnowledgeComponentKind;
import edu.regis.shatu.model.StepCompletion;
import edu.regis.shatu.model.Student;
import edu.regis.shatu.model.TutoringSession;
import edu.regis.shatu.model.aol.ProblemType;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.steps.CompressRoundStep;
import edu.regis.shatu.svc.TutorReply;

/** Practice the two temporary words of the first SHA-256 compression round. */
public class CompressRound extends Objective {
    private final Random random;

    public CompressRound(Student student) {
        this(student, new Random());
    }

    CompressRound(Student student, Random random) {
        super(student);
        this.random = random;
    }

    @Override
    public TutorReply hint(StepCompletion completion) {
        return genericHint(completion, KnowledgeComponentKind.COMPRESS_ROUND,
                "For round 0, T1 = h + Σ1(e) + Ch(e,f,g) + K0 + W0 and "
                + "T2 = Σ0(a) + Maj(a,b,c). Keep only the low 32 bits of each sum.");
    }

    @Override
    public TutorReply example(TutoringSession session, String jsonData) {
        // The inputs and the expected T1 and T2 of round 0, for a random schedule word
        CompressRoundStep step = CompressRoundStep.firstRound(random.nextInt());
        return genericExample(step, StepSubType.COMPRESS_ROUND, ProblemType.COMPRESS_ROUND,
                KnowledgeComponentKind.COMPRESS_ROUND, "Compute T1 and T2 for the first SHA-256 compression round");
    }

    @Override
    public TutorReply completeStep(StepCompletion completion) {
        CompressRoundStep submitted;
        try {
            submitted = gson.fromJson(completion.getData(), CompressRoundStep.class);
        } catch (RuntimeException ex) {
            return createError("Request a compression round example before checking an answer.", ex);
        }
        if (submitted == null || !submitted.hasFirstRoundInputs()) {
            return createError("Request a compression round example before checking an answer.", null);
        }
        String[] expected = temporaryWords(submitted);
        String actual = normalizedHex(submitted.getStudentT1()) + ":" + normalizedHex(submitted.getStudentT2());
        return genericComplete(expected[0] + ":" + expected[1], actual,
                KnowledgeComponentKind.COMPRESS_ROUND);
    }

    /**
     * The expected T1 and T2 of the given round, which are always worked out
     * from its inputs and never read from the expected outputs in the step.
     *
     * @param step the round
     * @return T1 and T2 as 8 hex digits each
     */
    static String[] temporaryWords(CompressRoundStep step) {
        return new String[] {CompressRoundStep.toHex(step.calculateT1()), CompressRoundStep.toHex(step.calculateT2())};
    }

    private static String normalizedHex(String answer) {
        if (answer == null) return "";
        String value = answer.trim().replaceFirst("(?i)^0x", "");
        if (!value.matches("(?i)[0-9a-f]{1,8}")) return "";
        return "0".repeat(8 - value.length()) + value.toLowerCase(java.util.Locale.ROOT);
    }
}
