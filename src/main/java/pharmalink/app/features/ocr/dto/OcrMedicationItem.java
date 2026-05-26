package pharmalink.app.features.ocr.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Ce DTO represente un medicament renvoye par le microservice OCR.
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class OcrMedicationItem {

    private String name;
    private String dosage;
}