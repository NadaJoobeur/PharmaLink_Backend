package pharmalink.app.shared.exception;

public class InvalidTotpCodeException extends RuntimeException {

    public InvalidTotpCodeException(String message) {
        super(message);
    }
}
