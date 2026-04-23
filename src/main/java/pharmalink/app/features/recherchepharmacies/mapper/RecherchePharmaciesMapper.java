package pharmalink.app.features.recherchepharmacies.mapper;

import java.util.List;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.stocks.model.Stock;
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
            List<Stock> stocks
    ) {
        String address = String.format(
                "%s %s, %s %s, %s",
                pharmacie.getNumeroBatiment(),
                pharmacie.getRue(),
                pharmacie.getCodePostal(),
                pharmacie.getVille(),
                pharmacie.getPays()
        );
        
        // Converts one pharmacy and its stock availability into the patient search response.
        List<DisponibiliteMedicamentPharmacieResponse> medications = stocks.stream()
                .map(stock -> DisponibiliteMedicamentPharmacieResponse.builder()
                        .medicationId(stock.getMedicament().getId())
                        .medicationName(stock.getMedicament().getNomCommercial())
                        .stock(stock.getQuantite())
                        .available(stock.getQuantite() != null && stock.getQuantite() > 0)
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


