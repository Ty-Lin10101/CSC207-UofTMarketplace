package view;

import Entities.Review;
import interface_adapter.add_review.AddReviewController;
import use_case.add_review.ReviewStatus;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;

import static view.MarketplaceStyle.ButtonKind.PRIMARY;
import static view.MarketplaceStyle.ButtonKind.SECONDARY;

/** Stays with the selected conversation until the signed-in user submits their review. */
final class ConversationReviewPanel extends JPanel {
    private final AddReviewController controller;
    private final JLabel prompt = MarketplaceStyle.label("", 13, Font.BOLD, MarketplaceStyle.NAVY);
    private final JButton rate = MarketplaceStyle.button("Rate", SECONDARY);
    private final JPanel form = MarketplaceStyle.clear(new BorderLayout(0, 6));
    private final JComboBox<Integer> stars = new JComboBox<>();
    private final JTextArea comment = new JTextArea(2, 20);
    private final JButton submit = MarketplaceStyle.button("Submit review", PRIMARY);
    private final JLabel feedback = MarketplaceStyle.label(" ", 13, Font.PLAIN, MarketplaceStyle.ERROR);
    private long conversationId;
    private boolean busy;
    private boolean submitting;
    private boolean submitted;

    ConversationReviewPanel(AddReviewController controller) {
        super(new BorderLayout(0, 6));
        this.controller = controller;
        setBackground(MarketplaceStyle.TINT);
        setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        prompt.putClientProperty("html.disable", true);
        JPanel actions = MarketplaceStyle.clear(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.add(prompt);
        actions.add(rate);
        add(actions, BorderLayout.NORTH);

        for (int value = Review.MIN_STARS; value <= Review.MAX_STARS; value++) {
            stars.addItem(value);
        }
        MarketplaceStyle.field(stars);
        Dimension starSize = stars.getPreferredSize();
        stars.setPreferredSize(new Dimension(Math.max(76, starSize.width), starSize.height));
        stars.setSelectedIndex(-1);
        JLabel starsLabel = new JLabel("Stars");
        starsLabel.setLabelFor(stars);
        JPanel rating = MarketplaceStyle.clear(new FlowLayout(FlowLayout.LEFT, 8, 0));
        rating.add(starsLabel);
        rating.add(stars);
        rating.add(submit);
        MarketplaceStyle.field(comment);
        comment.setLineWrap(true);
        comment.setWrapStyleWord(true);
        JLabel commentLabel = new JLabel("Optional public comment");
        commentLabel.setLabelFor(comment);
        JPanel description = MarketplaceStyle.clear(new BorderLayout(0, 4));
        description.add(commentLabel, BorderLayout.NORTH);
        JPanel commentSurface = MarketplaceStyle.panel(new BorderLayout(), MarketplaceStyle.SURFACE, null, 0);
        commentSurface.add(MarketplaceStyle.scroll(comment), BorderLayout.CENTER);
        description.add(commentSurface, BorderLayout.CENTER);
        form.add(rating, BorderLayout.NORTH);
        form.add(description, BorderLayout.CENTER);
        form.add(feedback, BorderLayout.SOUTH);
        add(form, BorderLayout.CENTER);

        rate.addActionListener(event -> form.setVisible(!form.isVisible()));
        submit.addActionListener(event -> submit());
        form.setVisible(false);
        setVisible(false);
    }

    void selectConversation(long id, String participant) {
        if (conversationId == id) {
            return;
        }
        conversationId = id;
        submitted = false;
        setVisible(false);
        form.setVisible(false);
        stars.setSelectedIndex(-1);
        comment.setText("");
        feedback.setText(" ");
        prompt.setText("Rate " + participant);
        refresh();
    }

    void refresh() {
        if (conversationId > 0 && !busy && !submitted) {
            long id = conversationId;
            fetch(id, () -> controller.getStatus(id), false);
        }
    }

    private void submit() {
        if (busy || conversationId <= 0 || submitted) {
            return;
        }
        long id = conversationId;
        Integer selected = (Integer) stars.getSelectedItem();
        String text = comment.getText();
        feedback.setText("Posting review...");
        fetch(id, () -> controller.submit(id, selected, text), true);
    }

    private void fetch(long id, Callable<ReviewStatus> operation, boolean isSubmission) {
        busy = true;
        submitting = isSubmission;
        updateControls();
        new SwingWorker<ReviewStatus, Void>() {
            @Override
            protected ReviewStatus doInBackground() throws Exception {
                return operation.call();
            }

            @Override
            protected void done() {
                busy = false;
                submitting = false;
                updateControls();
                if (conversationId != id) {
                    refresh();
                    return;
                }
                try {
                    ReviewStatus status = get();
                    if (status == ReviewStatus.SUBMITTED) {
                        submitted = true;
                        setVisible(false);
                    } else if (status == ReviewStatus.AVAILABLE) {
                        setVisible(true);
                    } else if (isSubmission) {
                        feedback.setText("This conversation isn't ready for a review.");
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    if (isSubmission) {
                        feedback.setText("Review submission was interrupted.");
                    }
                } catch (ExecutionException exception) {
                    if (isSubmission) {
                        Throwable cause = exception.getCause();
                        feedback.setText(cause instanceof IllegalArgumentException ? cause.getMessage()
                                : "Couldn't confirm your review. Try again.");
                    }
                }
            }
        }.execute();
    }

    private void updateControls() {
        submit.setEnabled(!busy);
        stars.setEnabled(!submitting);
        comment.setEditable(!submitting);
    }
}
