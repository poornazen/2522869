package wildliferescue;

/** Incident location is missing. */
public class MissingLocationException extends RescueException {
    public MissingLocationException(String message) { super(message); }
}
