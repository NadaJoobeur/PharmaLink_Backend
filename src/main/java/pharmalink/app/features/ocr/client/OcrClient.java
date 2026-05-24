package pharmalink.app.features.ocr.client;

import pharmalink.app.features.ocr.dto.OcrExtractResponse;

// Cette interface encapsule l'appel au microservice OCR.
public interface OcrClient {

    OcrExtractResponse extractPrescription(byte[] imageBytes, String filename, String contentType);
}