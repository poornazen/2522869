package wildliferescue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/** Central logger: INFO and above go to logs/app.log, warnings still show on the console. */
public final class AppLogger {
    private static final Logger LOGGER = Logger.getLogger("wildliferescue");

    static {
        LOGGER.setUseParentHandlers(true);
        try {
            Files.createDirectories(Paths.get("logs"));
            Handler file = new FileHandler("logs/app.log", true);
            file.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(file);
            LOGGER.setUseParentHandlers(false);
            Handler console = new java.util.logging.ConsoleHandler();
            console.setLevel(Level.WARNING);
            LOGGER.addHandler(console);
        } catch (IOException | SecurityException e) {
            System.err.println("Logging to file unavailable: " + e.getMessage());
        }
        LOGGER.setLevel(Level.INFO);
    }

    private AppLogger() { }

    public static Logger get() { return LOGGER; }
}
