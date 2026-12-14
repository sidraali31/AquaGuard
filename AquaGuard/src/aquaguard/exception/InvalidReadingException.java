package aquaguard.exception;

/**
 * Thrown when a request or a reading is not valid (CONCEPT: Exception Handling).
 * The code matches the error codes of the socket protocol (docs/PROTOCOL.md).
 */
public class InvalidReadingException extends Exception {
    private final String code;

    public InvalidReadingException(String message) {
        this("BAD_AMOUNT", message);
    }

    public InvalidReadingException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() { return code; }
}
