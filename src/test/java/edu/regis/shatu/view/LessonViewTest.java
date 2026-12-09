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
package edu.regis.shatu.view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;

import org.junit.jupiter.api.Test;

/**
 * Checks which selections are lesson pages and that a LessonView shows its page
 * in a text pane the student can't edit. It never builds a StepView or the main
 * window, so it needs no display and no database.
 */
class LessonViewTest {

    /** What a LessonView holds once it is built. */
    private record Shown(boolean editable, boolean inScrollPane, String text) {
    }

    @Test
    void onlyTheTwoLessonSelectionsAreLessons() {
        assertTrue(StepView.isLesson(StepSelection.MESSAGE_PREPROCESSING));
        assertTrue(StepView.isLesson(StepSelection.HASH_COMPUTATION));
        for (StepSelection selection : StepSelection.values()) {
            if (selection != StepSelection.MESSAGE_PREPROCESSING
                    && selection != StepSelection.HASH_COMPUTATION) {
                assertFalse(StepView.isLesson(selection), selection.name());
            }
        }
        assertFalse(StepView.isLesson(null));
    }

    @Test
    void preprocessingPageIsShownInATextPaneThatIsNotEditable() throws Exception {
        Shown shown = show(LessonContent.preprocessingPage());

        assertFalse(shown.editable());
        assertTrue(shown.inScrollPane());
        assertTitlesInOrder(shown.text(), LessonContent.PREPROCESSING_TITLES);
    }

    @Test
    void hashPageIsShownInATextPaneThatIsNotEditable() throws Exception {
        Shown shown = show(LessonContent.hashPage());

        assertFalse(shown.editable());
        assertTrue(shown.inScrollPane());
        assertTitlesInOrder(shown.text(), LessonContent.HASH_TITLES);
    }

    @Test
    void viewShowsTheHtmlItWasGiven() throws Exception {
        Shown shown = show("<html><body><h2>Only this heading</h2></body></html>");

        assertTrue(shown.text().contains("Only this heading"));
        assertFalse(shown.text().contains(LessonContent.PREPROCESSING_TITLES.get(0)));
        assertFalse(shown.editable());
    }

    private static Shown show(String page) throws Exception {
        AtomicReference<Shown> result = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            LessonView view = new LessonView(page);
            JTextPane pane = view.getTextPane();
            try {
                String text = pane.getDocument().getText(0, pane.getDocument().getLength());
                boolean scrolls = SwingUtilities.getAncestorOfClass(JScrollPane.class, pane) != null;
                result.set(new Shown(pane.isEditable(), scrolls, text));
            } catch (BadLocationException e) {
                throw new IllegalStateException(e);
            }
        });
        return result.get();
    }

    private static void assertTitlesInOrder(String text, List<String> titles) {
        int from = 0;
        for (String title : titles) {
            int at = text.indexOf(title, from);
            assertTrue(at >= 0, "missing or out of order: " + title);
            from = at + title.length();
        }
    }
}
