package edu.regis.shatu.svc;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;

import edu.regis.shatu.model.Task;
import edu.regis.shatu.model.aol.Problem;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.steps.Step;

class LessonSequenceTest {
    private Task task(int id, int sequence, boolean hasStep) {
        Task task = new Task(id);
        task.setSequenceIndex(sequence);
        if (hasStep) task.addStep(new Step(id + 100, 0, StepSubType.INFO_MESSAGE));
        return task;
    }

    @Test
    void followsSequenceEvenWhenIdsAndListOrderDiffer() {
        Task welcome = task(300, 0, true);
        Task ascii = task(20, 1, true);
        Task next = task(5, 2, true);
        Problem problem = new Problem(1);
        problem.setTasks(new ArrayList<>(java.util.List.of(next, welcome, ascii)));
        assertSame(ascii, LessonSequence.next(problem, welcome));
        assertSame(next, LessonSequence.next(problem, ascii));
        assertNull(LessonSequence.next(problem, next));
    }

    @Test
    void skipsTasksWithoutStepsAndHandlesMissingProblem() {
        Task first = task(1, 0, true);
        Task noStep = task(2, 1, false);
        Task last = task(3, 2, true);
        Problem problem = new Problem(1);
        problem.setTasks(new ArrayList<>(java.util.List.of(first, noStep, last)));
        assertSame(last, LessonSequence.next(problem, first));
        assertNull(LessonSequence.next(null, first));
    }
}
