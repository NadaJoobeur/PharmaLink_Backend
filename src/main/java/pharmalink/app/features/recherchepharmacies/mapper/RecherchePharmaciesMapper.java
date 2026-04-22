package pharmalink.app.features.recherchepharmacies.mapper;

import java.util.List;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.medicaments.model.StockMedicamentPharmacie;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.features.recherchepharmacies.dto.DisponibiliteMedicamentPharmacieResponse;
import pharmalink.app.features.recherchepharmacies.dto.RecherchePharmaciesResponse;

@Component
// Maps pharmacy entities and stock details to search response DTOs.
public class RecherchePharmaciesMapper {

// Converts one pharmacy and computed metadata into API response shape.
    public RecherchePharmaciesResponse toResponse(
            Pharmacie pharmacie,
            double distanceKm,
            List<StockMedicamentPharmacie> stocks
    ) {
        String address = String.format(
                "%s %s, %s %s, %s",
                pharmacie.getNumeroBatiment(),
                pharmacie.getRue(),
                pharmacie.getCodePostal(),
                pharmacie.getVille(),
                pharmacie.getPays()
        );

        List<DisponibiliteMedicamentPharmacieResponse> medications = stocks.stream()
                .map(stock -> DisponibiliteMedicamentPharmacieResponse.builder()
                        .medicationId(stock.getMedicament().getId())
                        .medicationName(stock.getMedicament().getNomCommercial())
                        .stock(stock.getAvailableQuantity())
                        .available(stock.getAvailableQuantity() != null && stock.getAvailableQuantity() > 0)
                        .build())
                .toList();

        return RecherchePharmaciesResponse.builder()
                .pharmacyId(pharmacie.getId())
                .name(pharmacie.getNom())
                .phone(pharmacie.getTelephone())
                .city(pharmacie.getVille())
                .address(address)
                .latitude(pharmacie.getLatitude())
                .longitude(pharmacie.getLongitude())
                .open(pharmacie.getEstOuvert())
                .hours(pharmacie.getHoraires())
                .distanceKm(distanceKm)
                .medications(medications)
                .build();
    }
}


