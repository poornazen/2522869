package wildliferescue;

/** Base class for all checked, application-specific exceptions. */
public class RescueException extends Exception {
    public RescueException(String message) { super(message); }
    public RescueException(String message, Throwable cause) { super(message, cause); }
}
