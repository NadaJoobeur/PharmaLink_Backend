package pharmalink.app.features.ocr.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Ce DTO represente la reponse publique minimale du microservice OCR.
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class OcrExtractResponse {

    private List<OcrMedicationItem> medications = new ArrayList<>();
}