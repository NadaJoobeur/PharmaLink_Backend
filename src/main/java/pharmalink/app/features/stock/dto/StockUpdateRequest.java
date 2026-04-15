package pharmalink.app.features.stock.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// Requete de mise a jour d un stock limitee aux champs propres a la pharmacie.
public record StockUpdateRequest(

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
