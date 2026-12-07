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
    private static final int K0 = 0x428a2f98;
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
        CompressRoundStep step = new CompressRoundStep();
        step.setRound(0);
        step.setWorkingVariables(0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
                0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19);
        step.setRoundConstant(K0);
        step.setScheduleWord(random.nextInt());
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
        if (submitted == null || submitted.getRound() != 0 || submitted.getRoundConstant() != K0
                || submitted.getA() != 0x6a09e667 || submitted.getB() != 0xbb67ae85
                || submitted.getC() != 0x3c6ef372 || submitted.getD() != 0xa54ff53a
                || submitted.getE() != 0x510e527f || submitted.getF() != 0x9b05688c
                || submitted.getG() != 0x1f83d9ab || submitted.getH() != 0x5be0cd19) {
            return createError("Request a compression round example before checking an answer.", null);
        }
        String[] expected = temporaryWords(submitted);
        String actual = normalizedHex(submitted.getStudentT1()) + ":" + normalizedHex(submitted.getStudentT2());
        return genericComplete(expected[0] + ":" + expected[1], actual,
                KnowledgeComponentKind.COMPRESS_ROUND);
    }

    /** The SHA-256 round functions and Java's 32-bit wraparound produce T1 and T2. */
    static String[] temporaryWords(CompressRoundStep step) {
        int a = step.getA(), b = step.getB(), c = step.getC();
        int e = step.getE(), f = step.getF(), g = step.getG();
        int sigma1 = Integer.rotateRight(e, 6) ^ Integer.rotateRight(e, 11) ^ Integer.rotateRight(e, 25);
        int choice = (e & f) ^ (~e & g);
        int sigma0 = Integer.rotateRight(a, 2) ^ Integer.rotateRight(a, 13) ^ Integer.rotateRight(a, 22);
        int majority = (a & b) ^ (a & c) ^ (b & c);
        int t1 = step.getH() + sigma1 + choice + step.getRoundConstant() + step.getScheduleWord();
        int t2 = sigma0 + majority;
        return new String[] {String.format("%08x", t1), String.format("%08x", t2)};
    }

    private static String normalizedHex(String answer) {
        if (answer == null) return "";
        String value = answer.trim().replaceFirst("(?i)^0x", "");
        if (!value.matches("(?i)[0-9a-f]{1,8}")) return "";
        return "0".repeat(8 - value.length()) + value.toLowerCase(java.util.Locale.ROOT);
    }
}
