package pharmalink.app.features.ocr.client;

// Cette exception represente un echec de communication avec le service OCR.
public class OcrClientException extends RuntimeException {

    public OcrClientException(String message) {
        super(message);
    }

    public OcrClientException(String message, Throwable cause) {
        super(message, cause);
    }
}