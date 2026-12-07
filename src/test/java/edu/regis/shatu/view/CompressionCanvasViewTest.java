package edu.regis.shatu.view;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import javax.swing.JTextField;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;
import edu.regis.shatu.model.Account;
import edu.regis.shatu.model.Student;
import edu.regis.shatu.model.Task;
import edu.regis.shatu.model.TutoringSession;
import edu.regis.shatu.model.aol.PendingTask;
import edu.regis.shatu.model.aol.ProblemType;
import edu.regis.shatu.model.aol.TutoringMode;
import edu.regis.shatu.model.steps.CompressRoundStep;
import edu.regis.shatu.model.steps.Step;

class CompressionCanvasViewTest {
    private final Gson gson = new Gson();

    @Test
    void checkRequestContainsTypedAnswers() {
        CompressRoundStep round = new CompressRoundStep();
        round.setRoundConstant(0x428a2f98);
        round.setScheduleWord(0x61626380);
        Step step = new Step(70, 0, round.getSubType());
        step.setData(gson.toJson(round));
        Task task = new Task(70);
        task.setType(ProblemType.COMPRESS_ROUND);
        task.addStep(step);
        PendingTask pending = new PendingTask(task);
        pending.setCurrentStep(step);
        TutoringSession session = new TutoringSession(new Student(new Account("test@regis.edu")));
        session.setTutoringMode(TutoringMode.DO_ONE);
        session.addTask(pending);

        CompressionCanvasView view = new CompressionCanvasView();
        view.setModel(session);
        JTextField[] fields = Arrays.stream(view.getComponents()).filter(JTextField.class::isInstance)
                .map(JTextField.class::cast).toArray(JTextField[]::new);
        assertEquals(2, fields.length);
        fields[0].setText("54da50e8");
        fields[1].setText("08909ae5");
        CompressRoundStep answer = gson.fromJson(view.stepCompletion().getData(), CompressRoundStep.class);
        assertEquals("54da50e8", answer.getStudentT1());
        assertEquals("08909ae5", answer.getStudentT2());
        assertEquals(ProblemType.COMPRESS_ROUND, view.newRequest().getExampleType());
    }
}
