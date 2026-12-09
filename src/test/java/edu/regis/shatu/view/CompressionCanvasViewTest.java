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

    private TutoringSession session(CompressRoundStep round, TutoringMode mode) {
        Step step = new Step(70, 0, round.getSubType());
        step.setData(gson.toJson(round));
        Task task = new Task(70);
        task.setType(ProblemType.COMPRESS_ROUND);
        task.addStep(step);
        PendingTask pending = new PendingTask(task);
        pending.setCurrentStep(step);
        TutoringSession session = new TutoringSession(new Student(new Account("test@regis.edu")));
        session.setTutoringMode(mode);
        session.addTask(pending);
        return session;
    }

    private JTextField[] answerFields(CompressionCanvasView view) {
        return Arrays.stream(view.getComponents()).filter(JTextField.class::isInstance)
                .map(JTextField.class::cast).toArray(JTextField[]::new);
    }

    private String questionText(CompressionCanvasView view) {
        return Arrays.stream(view.getComponents()).filter(javax.swing.JLabel.class::isInstance)
                .map(c -> ((javax.swing.JLabel) c).getText()).filter(t -> t.contains("Round 0"))
                .findFirst().orElse("");
    }

    @Test
    void theRoundsInputsAreShown() {
        CompressionCanvasView view = new CompressionCanvasView();
        view.setModel(session(CompressRoundStep.firstRound(0x61626380), TutoringMode.DO_ONE));

        String question = questionText(view);
        assertTrue(question.contains("a=6a09e667"), question);
        assertTrue(question.contains("e=510e527f"), question);
        assertTrue(question.contains("h=5be0cd19"), question);
        assertTrue(question.contains("K=428a2f98"), question);
        assertTrue(question.contains("W=61626380"), question);
        assertTrue(question.contains("d=a54ff53a"), question);
        assertTrue(question.contains("f=9b05688c"), question);
        assertTrue(question.contains("g=1f83d9ab"), question);
        assertTrue(question.contains("b=bb67ae85"), question);
        assertTrue(question.contains("c=3c6ef372"), question);
    }

    @Test
    void theInputsAreOnSeveralLinesSoNoneIsCutOff() {
        CompressionCanvasView view = new CompressionCanvasView();
        view.setModel(session(CompressRoundStep.firstRound(0x61626380), TutoringMode.DO_ONE));

        String question = questionText(view);
        for (String line : question.split("<br>")) {
            // Each line has to fit next to the diagram, about 70 characters of this font
            assertTrue(line.replaceAll("<[^>]+>|&nbsp;", " ").trim().length() <= 70, "too long: " + line);
        }
        assertTrue(question.split("<br>").length >= 3, question);
    }

    @Test
    void aStepOfAnotherTaskIsNotShownAsARound() {
        // A student who comes from Add One Bit: its data must not be read as a round of all zeros
        edu.regis.shatu.model.steps.AddOneStep other = new edu.regis.shatu.model.steps.AddOneStep();
        other.setQuestion("abc");
        Step step = new Step(2, 0, other.getSubType());
        step.setData(gson.toJson(other));
        Task task = new Task(20);
        task.setType(ProblemType.ADD_ONE_BIT);
        task.addStep(step);
        PendingTask pending = new PendingTask(task);
        pending.setCurrentStep(step);
        TutoringSession session = new TutoringSession(new Student(new Account("test@regis.edu")));
        session.setTutoringMode(TutoringMode.DO_ONE);
        session.addTask(pending);

        CompressionCanvasView view = new CompressionCanvasView();
        view.setModel(session);

        assertEquals("", questionText(view));
        assertTrue(Arrays.stream(view.getComponents()).filter(javax.swing.JLabel.class::isInstance)
                .map(c -> ((javax.swing.JLabel) c).getText())
                .anyMatch(t -> t.startsWith("Request a compression round example")));
        for (JTextField field : answerFields(view)) {
            assertEquals("", field.getText());
        }
        assertFalse(view.getCheckButton().isEnabled());
        assertFalse(view.getHintButton().isEnabled());
    }

    @Test
    void practiceStartsWithEmptyAnswersTheStudentCanType() {
        CompressionCanvasView view = new CompressionCanvasView();
        view.setModel(session(CompressRoundStep.firstRound(0x61626380), TutoringMode.DO_ONE));

        for (JTextField field : answerFields(view)) {
            assertEquals("", field.getText());
            assertTrue(field.isEditable());
        }
        assertTrue(view.getCheckButton().isEnabled());
    }

    @Test
    void watchingARoundShowsItsAnswerAndCannotBeSubmitted() {
        CompressionCanvasView view = new CompressionCanvasView();
        view.setModel(session(CompressRoundStep.firstRound(0x61626380), TutoringMode.SEE_ONE));

        JTextField[] fields = answerFields(view);
        assertEquals("54da50e8", fields[0].getText());
        assertEquals("08909ae5", fields[1].getText());
        assertFalse(fields[0].isEditable());
        assertFalse(fields[1].isEditable());
        assertFalse(view.getCheckButton().isEnabled());
    }

    @Test
    void theAnswerSentIsWhatTheStudentTypedAndTheInputsAreUnchanged() {
        CompressRoundStep round = CompressRoundStep.firstRound(0x61626380);
        CompressionCanvasView view = new CompressionCanvasView();
        view.setModel(session(round, TutoringMode.DO_ONE));

        answerFields(view)[0].setText("  54DA50E8 ");
        answerFields(view)[1].setText("0x08909ae5");
        CompressRoundStep sent = gson.fromJson(view.stepCompletion().getData(), CompressRoundStep.class);

        assertEquals("  54DA50E8 ", sent.getStudentT1());
        assertEquals("0x08909ae5", sent.getStudentT2());
        assertEquals(round.getScheduleWord(), sent.getScheduleWord());
        assertEquals(round.getA(), sent.getA());
        assertTrue(sent.hasFirstRoundInputs());
    }

    private PendingTask pendingRound(CompressRoundStep round) {
        Step step = new Step(70, 0, round.getSubType());
        step.setData(gson.toJson(round));
        Task task = new Task(70);
        task.setType(ProblemType.COMPRESS_ROUND);
        task.addStep(step);
        PendingTask pending = new PendingTask(task);
        pending.setCurrentStep(step);
        return pending;
    }

    @Test
    void aNewRoundKeepsTheRulesOfTheTutoringMode() {
        // New Example sets the new round with setCurrentTask, not setModel
        CompressionCanvasView watching = new CompressionCanvasView();
        watching.setModel(session(CompressRoundStep.firstRound(1), TutoringMode.SEE_ONE));
        watching.setCurrentTask(pendingRound(CompressRoundStep.firstRound(0x61626380)));

        assertEquals("54da50e8", answerFields(watching)[0].getText());
        assertFalse(answerFields(watching)[0].isEditable());
        assertFalse(watching.getCheckButton().isEnabled());
        assertFalse(watching.getHintButton().isEnabled());

        CompressionCanvasView practicing = new CompressionCanvasView();
        practicing.setModel(session(CompressRoundStep.firstRound(1), TutoringMode.DO_ONE));
        answerFields(practicing)[0].setText("typed for the old round");
        practicing.setCurrentTask(pendingRound(CompressRoundStep.firstRound(0x61626380)));

        assertEquals("", answerFields(practicing)[0].getText());
        assertTrue(answerFields(practicing)[0].isEditable());
        assertTrue(practicing.getCheckButton().isEnabled());
        assertTrue(practicing.getHintButton().isEnabled());
    }
}
