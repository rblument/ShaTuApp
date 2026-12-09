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

import java.awt.BorderLayout;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;

/**
 * A page of text that explains one lesson. It only shows the page: it does not
 * send anything to the tutor and does not save anything.
 */
public class LessonView extends JPanel {

    private final JTextPane textPane;

    /**
     * Show the given page in a scrolling text pane that can't be edited.
     *
     * @param page the page as HTML
     */
    public LessonView(String page) {
        setLayout(new BorderLayout());

        textPane = new JTextPane();
        textPane.setContentType("text/html");
        textPane.setText(page);
        textPane.setEditable(false);
        textPane.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        // Start at the top of the page, not at the end of the text.
        textPane.setCaretPosition(0);

        add(new JScrollPane(textPane), BorderLayout.CENTER);
    }

    /**
     * Return the text pane that shows the page.
     *
     * @return the text pane, which can't be edited
     */
    public JTextPane getTextPane() {
        return textPane;
    }
}
