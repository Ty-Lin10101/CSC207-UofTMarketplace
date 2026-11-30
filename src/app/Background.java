package app;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

import profile.use_case.edit_profile.EditProfileInputBoundary;
import profile.use_case.edit_profile.EditProfileRequest;
import profile.use_case.view_profile.ViewProfileInputBoundary;

/**
 * Runs use cases off the Swing thread, one at a time and in the order they were asked for,
 * so network calls never freeze the window. Presenters update view models, and the views
 * redraw on the Swing thread when those change.
 *
 * @author Tony Lin
 */
final class Background {
    private static final Logger LOGGER = Logger.getLogger(Background.class.getName());
    private final ExecutorService worker = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "marketplace-worker");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * Runs a task in the background.
     *
     * @param task the task
     */
    void run(Runnable task) {
        worker.execute(() -> {
            try {
                task.run();
            }
            catch (RuntimeException exception) {
                LOGGER.log(Level.SEVERE, "A background task failed.", exception);
            }
        });
    }

    /**
     * Wraps the view-profile use case so it runs in the background.
     *
     * @param inner the use case
     * @return the wrapped use case
     */
    ViewProfileInputBoundary viewProfile(ViewProfileInputBoundary inner) {
        return new ViewProfileInputBoundary() {
            @Override
            public void execute(String userId) {
                run(() -> inner.execute(userId));
            }

            @Override
            public void viewOwnProfile() {
                run(inner::viewOwnProfile);
            }
        };
    }

    /**
     * Wraps the edit-profile use case so it runs in the background.
     *
     * @param inner the use case
     * @return the wrapped use case
     */
    EditProfileInputBoundary editProfile(EditProfileInputBoundary inner) {
        return new EditProfileInputBoundary() {
            @Override
            public void begin(String userId) {
                run(() -> inner.begin(userId));
            }

            @Override
            public void save(EditProfileRequest request) {
                run(() -> inner.save(request));
            }

            @Override
            public void cancel(String userId) {
                run(() -> inner.cancel(userId));
            }
        };
    }
}
