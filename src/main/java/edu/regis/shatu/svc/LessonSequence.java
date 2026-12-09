package edu.regis.shatu.svc;

import edu.regis.shatu.model.Task;
import edu.regis.shatu.model.aol.Problem;
import edu.regis.shatu.model.steps.Step;

/**
 * Locates the next place in the course by sequence rather than by a database
 * id: the next step of a task, or when it is the last step, the first step of
 * the next task.
 */
final class LessonSequence {
    private LessonSequence() {}

    /** A place in the course: one step of one task. */
    record Position(Task task, Step step) {}

    /** The next task with steps, in sequence after the given task, or null at the end of the course. */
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

    /** The step a task starts with, or null if the task has no steps. */
    static Step firstStep(Task task) {
        Step first = null;
        if (task == null || task.getSteps() == null) return null;
        for (Step step : task.getSteps()) {
            if (first == null || step.getSequenceIndex() < first.getSequenceIndex()) {
                first = step;
            }
        }
        return first;
    }

    /** The step of the task that follows the given one, or null if it is the last step of the task. */
    static Step nextStep(Task task, Step current) {
        Step next = null;
        if (task == null || task.getSteps() == null || current == null) return null;
        for (Step step : task.getSteps()) {
            if (step.getSequenceIndex() > current.getSequenceIndex()
                    && (next == null || step.getSequenceIndex() < next.getSequenceIndex())) {
                next = step;
            }
        }
        return next;
    }

    /**
     * The place that follows the given step of the given task: its next step if
     * the task has more steps, otherwise the first step of the next task. A task
     * is only left behind once all its steps are done.
     *
     * @return the next place, or null if the step is the last one of the course
     */
    static Position next(Problem problem, Task task, Step step) {
        Step following = nextStep(task, step);
        if (following != null) return new Position(task, following);

        Task nextTask = next(problem, task);
        Step first = firstStep(nextTask);
        return first == null ? null : new Position(nextTask, first);
    }
}
