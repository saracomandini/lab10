package it.unibo.mvc;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Application entry point for DrawNumber game.
 */
public final class DrawNumberApp implements DrawNumberViewObserver {
    private static final String CONFIG_FILE = "config.yml";

    private final DrawNumber model;
    private final List<DrawNumberView> views;

    /**
     * Constructor.
     *
     * @param views
     *            the views to attach
     * @throws IOException if an I/O error occurs
     */
    public DrawNumberApp(final DrawNumberView... views) throws IOException {
        /*
         * Side-effect proof
         */
        this.views = Arrays.asList(Arrays.copyOf(views, views.length));
        for (final DrawNumberView view: views) {
            view.setObserver(this);
            view.start();
        }
        this.model = createModelFromConfig();
    }

    private DrawNumber createModelFromConfig() {
        int min = 0;
        int max = 0;
        int attempts = 0;

        final InputStream in = Objects.requireNonNull(
            ClassLoader.getSystemResourceAsStream(CONFIG_FILE)
        );

        try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
        String line = br.readLine();
        while (line != null) {
            final String[] parts = line.split(":");
            if (parts.length >= 2) {
                final String key = parts[0].trim();
                final int value = Integer.parseInt(parts[1].trim());
                if ("minimum".equals(key)) {
                    min = value;
                } else if ("maximum".equals(key)) {
                    max = value;
                } else if ("attempts".equals(key)) {
                    attempts = value;
                }
            }
            line = br.readLine();
        }
    } catch (final IOException | NumberFormatException e) {
        for (final DrawNumberView view : this.views) {
            view.displayError(e.getMessage());
        }
    }

    return new DrawNumberImpl(min, max, attempts);
}

    @Override
    public void newAttempt(final int n) {
        try {
            final DrawResult result = model.attempt(n);
            for (final DrawNumberView view: views) {
                view.result(result);
            }
        } catch (final IllegalArgumentException e) {
            for (final DrawNumberView view: views) {
                view.numberIncorrect();
            }
        }
    }

    @Override
    public void resetGame() {
        this.model.reset();
    }

    @Override
    @SuppressFBWarnings(
        value = "DM_EXIT",
        justification = "Acceptable for exercising purposes."
    )
    public void quit() {
        /*
         * A bit harsh. A good application should configure the graphics to exit by
         * natural termination when closing is hit. To do things more cleanly, attention
         * should be paid to alive threads, as the application would continue to persist
         * until the last thread terminates.
         */
        System.exit(0);
    }

    /**
     * Application entry point.
     * 
     * @throws IOException if an I/O error occurs
     */
    public static void main() throws IOException {
        new DrawNumberApp(
            new DrawNumberViewImpl(),
            new DrawNumberViewImpl(),
            new PrintStreamView(System.getProperty("user.home")
                + System.getProperty("file.separator")
                + "drawnumber.log"),
            new PrintStreamView(System.out)
        );
    }

}
