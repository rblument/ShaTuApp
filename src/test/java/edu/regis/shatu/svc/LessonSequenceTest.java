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

    private Task taskWithSteps(int id, int sequence, int... stepSequences) {
        Task task = new Task(id);
        task.setSequenceIndex(sequence);
        for (int i = 0; i < stepSequences.length; i++) {
            task.addStep(new Step(id * 10 + i, stepSequences[i], StepSubType.CHOICE_FUNCTION));
        }
        return task;
    }

    @Test
    void movesThroughTheStepsOfATaskBeforeTheNextTask() {
        Task choice = taskWithSteps(110, 1, 0, 1, 2);
        Task next = taskWithSteps(120, 2, 0);
        Problem problem = new Problem(1);
        problem.setTasks(new ArrayList<>(java.util.List.of(choice, next)));

        LessonSequence.Position second = LessonSequence.next(problem, choice, choice.getSteps().get(0));
        assertSame(choice, second.task());
        assertSame(choice.getSteps().get(1), second.step());

        LessonSequence.Position third = LessonSequence.next(problem, choice, second.step());
        assertSame(choice, third.task());
        assertSame(choice.getSteps().get(2), third.step());

        // Only the last step leaves the task
        LessonSequence.Position after = LessonSequence.next(problem, choice, third.step());
        assertSame(next, after.task());
        assertSame(next.getSteps().get(0), after.step());
    }

    @Test
    void stepsAreFoundBySequenceNotListOrderOrId() {
        Task task = new Task(5);
        Step last = new Step(1, 7, StepSubType.CHOICE_FUNCTION);
        Step first = new Step(99, 2, StepSubType.CHOICE_FUNCTION);
        task.addStep(last);
        task.addStep(first);

        assertSame(first, LessonSequence.firstStep(task));
        assertSame(last, LessonSequence.nextStep(task, first));
        assertNull(LessonSequence.nextStep(task, last));
    }

    @Test
    void theEndOfTheCourseHasNoNextPlace() {
        Task only = taskWithSteps(1, 0, 0);
        Problem problem = new Problem(1);
        problem.setTasks(new ArrayList<>(java.util.List.of(only)));

        assertNull(LessonSequence.next(problem, only, only.getSteps().get(0)));
        assertNull(LessonSequence.next(null, only, only.getSteps().get(0)));
        assertNull(LessonSequence.nextStep(null, null));
        assertNull(LessonSequence.firstStep(new Task(2)));
    }

    @Test
    void aTaskWhoseStepsDoNotStartAtZeroStillHasAFirstStep() {
        Task first = taskWithSteps(1, 0, 0);
        Task odd = taskWithSteps(2, 1, 3, 4);
        Problem problem = new Problem(1);
        problem.setTasks(new ArrayList<>(java.util.List.of(first, odd)));

        LessonSequence.Position position = LessonSequence.next(problem, first, first.getSteps().get(0));

        assertSame(odd, position.task());
        assertSame(odd.getSteps().get(0), position.step());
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
