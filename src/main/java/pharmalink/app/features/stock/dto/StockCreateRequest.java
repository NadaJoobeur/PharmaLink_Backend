package pharmalink.app.features.stock.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import pharmalink.app.domain.medicaments.model.FormeMedicament;

// Requete de creation d un stock avec les informations du medicament et du stock.
public record StockCreateRequest(

        @NotBlank(message = "Le nom commercial est obligatoire")
        String nomCommercial,

        @NotBlank(message = "La DCI est obligatoire")
        String dci,

        @NotBlank(message = "Le dosage est obligatoire")
        String dosage,

        @NotBlank(message = "L unite de dosage est obligatoire")
        String dosageUnit,

        @NotNull(message = "La forme galenique est obligatoire")
        FormeMedicament forme,

        @NotBlank(message = "Le laboratoire est obligatoire")
        String laboratoire,

        @NotNull(message = "La quantite est obligatoire")
        @Min(value = 0, message = "La quantite doit etre superieure ou egale a 0")
        Integer quantite,

        @NotNull(message = "Le prix de vente est obligatoire")
        @DecimalMin(value = "0.0", message = "Le prix de vente doit etre superieur ou egal a 0")
        BigDecimal prixVente,

        @NotNull(message = "Le seuil d alerte est obligatoire")
        @Min(value = 0, message = "Le seuil d alerte doit etre superieur ou egal a 0")
        Integer seuilAlerte
) {
}
