package wildliferescue;

/** Invalid or duplicate rescue team information. */
public class InvalidTeamException extends RescueException {
    public InvalidTeamException(String message) { super(message); }
}
