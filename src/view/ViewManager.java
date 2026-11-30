package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.util.HashMap;
import java.util.Map;

import javax.swing.JComponent;
import javax.swing.JPanel;

import interface_adapter.ViewManagerModel;
import interface_adapter.ViewNames;
import view.components.Theme;
import view.components.Ui;

/**
 * Shows whichever screen the {@link ViewManagerModel} names. Log in and sign up fill the
 * window; every other screen sits under the navigation bar.
 *
 * @author Tony Lin
 */
public class ViewManager extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String AUTH = "auth";
    private static final String APP = "app";

    private final CardLayout rootLayout = new CardLayout();
    private final CardLayout authLayout = new CardLayout();
    private final CardLayout pageLayout = new CardLayout();
    private final JPanel authScreens = new JPanel(authLayout);
    private final JPanel pages = new JPanel(pageLayout);
    private final Map<String, Runnable> onShow = new HashMap<>();
    private final NavBar navBar;

    /**
     * Creates the view manager.
     *
     * @param viewManagerModel which screen is showing
     * @param navBar the navigation bar
     */
    public ViewManager(ViewManagerModel viewManagerModel, NavBar navBar) {
        setLayout(rootLayout);
        this.navBar = navBar;
        authScreens.setBackground(Theme.PAPER);
        pages.setBackground(Theme.PAPER);
        final JPanel app = new JPanel(new BorderLayout());
        app.add(navBar, BorderLayout.NORTH);
        app.add(pages, BorderLayout.CENTER);
        add(authScreens, AUTH);
        add(app, APP);
        viewManagerModel.addPropertyChangeListener(event -> Ui.onEdt(() -> show(viewManagerModel.getActiveView())));
    }

    /**
     * Adds a screen.
     *
     * @param name the screen's name from {@link ViewNames}
     * @param screen the screen
     */
    public void addScreen(String name, JComponent screen) {
        if (isAuthScreen(name)) {
            authScreens.add(screen, name);
        }
        else {
            pages.add(screen, name);
        }
    }

    /**
     * Runs something each time a screen is shown, such as refreshing its data.
     *
     * @param name the screen's name
     * @param action what to run
     */
    public void onShow(String name, Runnable action) {
        onShow.put(name, action);
    }

    private void show(String name) {
        if (isAuthScreen(name)) {
            authLayout.show(authScreens, name);
            rootLayout.show(this, AUTH);
        }
        else {
            pageLayout.show(pages, name);
            navBar.setActive(name);
            rootLayout.show(this, APP);
        }
        final Runnable action = onShow.get(name);
        if (action != null) {
            action.run();
        }
    }

    private static boolean isAuthScreen(String name) {
        return ViewNames.LOGIN.equals(name) || ViewNames.SIGNUP.equals(name);
    }
}
