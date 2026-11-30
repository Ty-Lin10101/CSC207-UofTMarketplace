package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import view.components.BrandMark;
import view.components.Card;
import view.components.Icons;
import view.components.ScrollPage;
import view.components.Stack;
import view.components.Theme;
import view.components.Ui;

/**
 * The shared layout of the log-in and sign-up screens: a navy welcome panel beside the form.
 *
 * @author Tony Lin
 */
final class AuthLayout {
    private static final int BRAND_WIDTH = 440;
    private static final int FORM_WIDTH = 430;
    private static final int CARD_PADDING = 32;

    private AuthLayout() {
    }

    /**
     * Places a form beside the welcome panel.
     *
     * @param form the form content
     * @return the full screen
     */
    static JPanel wrap(JComponent form) {
        final JPanel screen = new JPanel(new BorderLayout());
        screen.setBackground(Theme.PAPER);
        screen.add(new BrandPanel(), BorderLayout.WEST);

        final Card card = new Card(new BorderLayout(), CARD_PADDING);
        card.add(form, BorderLayout.CENTER);
        final JPanel padding = new JPanel(new BorderLayout());
        padding.setOpaque(false);
        padding.setBorder(BorderFactory.createEmptyBorder(32, 0, 32, 0));
        padding.add(card, BorderLayout.CENTER);
        screen.add(ScrollPage.centered(padding, FORM_WIDTH), BorderLayout.CENTER);
        return screen;
    }

    /** The navy panel with the app name and what it's for. */
    private static final class BrandPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int PAD = 48;

        BrandPanel() {
            super(new GridBagLayout());
            setPreferredSize(new Dimension(BRAND_WIDTH, 0));
            setBorder(BorderFactory.createEmptyBorder(PAD, PAD, PAD, PAD));

            final JLabel kicker = Ui.label("FOR UOFT STUDENTS", Theme.sans(Font.BOLD, 12),
                    new Color(0xA9BDE3));
            final JComponent headline = Ui.paragraph("Buy and sell\nwith students\non your campus.",
                    Theme.serif(40), Theme.WHITE);
            final JComponent subtitle = Ui.paragraph(
                    "Textbooks, furniture, bikes and more, from people at St. George, "
                            + "Mississauga and Scarborough.",
                    Theme.sans(Font.PLAIN, 15), new Color(0xC9D5EC));
            final Stack points = Stack.vertical()
                    .add(point("Sign up with your UofT email"), 0)
                    .add(point("Post an item in under a minute"), 12)
                    .add(point("Save listings to come back to"), 12)
                    .add(point("Message sellers right in the app"), 12);

            final Stack content = Stack.vertical()
                    .addCentered(new BrandMark(true), 0)
                    .addSpring()
                    .add(kicker, 0)
                    .add(headline, 12)
                    .add(subtitle, 16)
                    .add(points, 30)
                    .addSpring()
                    .add(Ui.label("UI design and chat by Tony Lin", Theme.sans(Font.BOLD, 12.5f),
                            new Color(0xC9D5EC)), 0)
                    .add(Ui.label("A CSC207 project \u00b7 University of Toronto", Theme.sans(Font.PLAIN, 12),
                            new Color(0x8FA3C7)), 4);
            final GridBagConstraints fill = new GridBagConstraints();
            fill.fill = GridBagConstraints.BOTH;
            fill.weightx = 1;
            fill.weighty = 1;
            add(content, fill);
        }

        private static JComponent point(String text) {
            final JLabel label = Ui.label(text, Theme.sans(Font.BOLD, 14), Theme.WHITE);
            label.setIcon(Icons.of(Icons.Glyph.CHECK, 18, new Color(0x9FD3B0)));
            label.setIconTextGap(10);
            return label;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            final Graphics2D g = (Graphics2D) graphics.create();
            Theme.smooth(g);
            g.setPaint(new GradientPaint(0, 0, Theme.NAVY, getWidth(), getHeight(), new Color(0x1A3A70)));
            g.fillRect(0, 0, getWidth(), getHeight());
            // Two soft circles add depth without needing an image.
            g.setColor(new Color(255, 255, 255, 12));
            final int big = getWidth();
            g.fillOval(getWidth() - big / 2, -big / 3, big, big);
            g.fillOval(-big / 3, getHeight() - big / 2, (int) (big * 0.8), (int) (big * 0.8));
            g.dispose();
        }
    }
}
