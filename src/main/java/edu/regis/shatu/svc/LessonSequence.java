package edu.regis.shatu.svc;

import edu.regis.shatu.model.Task;
import edu.regis.shatu.model.aol.Problem;

/** Locate the next seeded task by sequence rather than by a database id. */
final class LessonSequence {
    private LessonSequence() {}

    static Task next(Problem problem, Task current) {
        if (problem == null || problem.getTasks() == null || current == null) return null;
        Task next = null;
        for (Task candidate : problem.getTasks()) {
            if (candidate.getSequenceIndex() > current.getSequenceIndex()
                    && candidate.getSteps() != null && !candidate.getSteps().isEmpty()
                    && (next == null || candidate.getSequenceIndex() < next.getSequenceIndex())) {
                next = candidate;
            }
        }
        return next;
    }
}
