package wildliferescue;

/** Invalid animal type or condition. */
public class InvalidAnimalTypeException extends RescueException {
    public InvalidAnimalTypeException(String message) { super(message); }
}
