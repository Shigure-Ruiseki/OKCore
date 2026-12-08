package ruiseki.okcore.helper;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Arrays;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import lombok.Getter;

/**
 * Logger that will be used in this mod.
 *
 * @author rubensworks
 *
 */
public class LoggerHelpers {

    @Getter
    private final Logger logger;

    /**
     * Initialize the logger.
     *
     * @param modName The mod name.
     */
    public LoggerHelpers(String modName) {
        logger = LogManager.getLogger(modName);
    }

    /**
     * Log a new message with support for placeholders {}.
     *
     * @param logLevel The level to log at.
     * @param message  The message to log.
     */
    public void log(Level logLevel, String message) {
        logger.log(logLevel, message);
    }

    /**
     * Log a new message with support for placeholders {}.
     *
     * @param logLevel The level to log at.
     * @param message  The message to log (can contain {}).
     * @param params   Parameters to replace in the message.
     */
    public void log(Level logLevel, String message, Object... params) {
        if (params.length > 0 && params[params.length - 1] instanceof Throwable) {
            Throwable throwable = (Throwable) params[params.length - 1];
            Object[] logParams = Arrays.copyOf(params, params.length);

            StringWriter stackTrace = new StringWriter();
            throwable.printStackTrace(new PrintWriter(stackTrace));

            // Log the stack trace as text to avoid Log4j creating a ThrowableProxy.
            logParams[logParams.length - 1] = stackTrace.toString();
            logger.log(logLevel, message + "\n{}", logParams);
            return;
        }

        logger.log(logLevel, message, params);
    }
}
