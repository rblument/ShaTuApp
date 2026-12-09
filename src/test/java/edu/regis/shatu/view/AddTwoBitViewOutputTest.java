package edu.regis.shatu.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

import edu.regis.shatu.model.Account;
import edu.regis.shatu.model.Student;
import edu.regis.shatu.model.Task;
import edu.regis.shatu.model.TutoringSession;
import edu.regis.shatu.model.aol.BitOpExample;
import edu.regis.shatu.model.aol.BitOpStep;
import edu.regis.shatu.model.aol.PendingTask;
import edu.regis.shatu.model.aol.StepSubType;
import edu.regis.shatu.model.aol.TutoringMode;
import edu.regis.shatu.model.steps.Step;

/**
 * Checks that AddTwoBitView does not write the answer of its example to the
 * console. The view is built without a window, the same way EncodeViewTest
 * builds EncodeView.
 */
@DisplayName("AddTwoBitView console output tests")
class AddTwoBitViewOutputTest {
    private static final long OPERAND1 = 0xB2E53C96L;
    private static final long OPERAND2 = 0x1D4A7B2FL;
    private static final int BITS = 32;

    private final Gson gson = new Gson();

    @Test
    void settingTheModelDoesNotPrintTheSum() throws Exception {
        String sum = Long.toBinaryString(OPERAND1 + OPERAND2);
        assertEquals(BITS, sum.length());

        AtomicReference<AddTwoBitView> ref = new AtomicReference<>();
        PrintStream original = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(captured, true, StandardCharsets.UTF_8));
            SwingUtilities.invokeAndWait(() -> {
                AddTwoBitView view = new AddTwoBitView();

                BitOpExample example = new BitOpExample();
                example.setPreSize(BITS);
                example.setPostSize(BITS);
                example.setOperand1Val(OPERAND1);
                example.setOperand2Val(OPERAND2);
                BitOpStep problem = new BitOpStep();
                problem.setExample(example);

                Step step = new Step(1, 0, StepSubType.ADD_BITS);
                step.setData(gson.toJson(problem));
                PendingTask pending = new PendingTask(new Task());
                pending.setCurrentStep(step);
                TutoringSession session = new TutoringSession(new Student(new Account("view.check.user@example.test")));
                session.setTutoringMode(TutoringMode.DO_ONE);
                session.addCurrentTask(pending);

                view.setModel(session);
                ref.set(view);
            });
        } finally {
            System.setOut(original);
        }

        // The view did add the two operands.
        assertEquals(sum, result(ref.get()));

        // The sum is not written to the console.
        String printed = captured.toString(StandardCharsets.UTF_8);
        assertFalse(printed.contains(sum), "The console output holds the sum: " + printed);
    }

    private static String result(AddTwoBitView view) {
        try {
            Field field = AddTwoBitView.class.getDeclaredField("result");
            field.setAccessible(true);
            return (String) field.get(view);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }
}
