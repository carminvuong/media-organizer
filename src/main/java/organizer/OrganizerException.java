package organizer;

/**
 * Every expected error in the program (bad input, unknown id, duplicate, ...).
 * The main loop catches it and prints the message, so the message should say
 * exactly what went wrong, e.g. "No media with id 42".
 */
public class OrganizerException extends RuntimeException {
    public OrganizerException(String message) {
        super(message);
    }
}
