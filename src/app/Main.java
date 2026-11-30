package app;

import javax.swing.SwingUtilities;

import view.components.Theme;

/** Starts UofT Marketplace. */
public final class Main {
    private Main() {
    }

    /**
     * Opens the app.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        Theme.install();
        SwingUtilities.invokeLater(() -> new AppBuilder().build().setVisible(true));
    }
}
