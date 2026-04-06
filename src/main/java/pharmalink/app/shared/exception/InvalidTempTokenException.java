package pharmalink.app.shared.exception;

public class InvalidTempTokenException extends RuntimeException {

    public InvalidTempTokenException(String message) {
        super(message);
    }
}