package pharmalink.app.features.recherchepharmacies.mapper;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.stocks.model.Stock;
import pharmalink.app.features.recherchepharmacies.dto.DisponibiliteMedicamentPharmacieResponse;
import pharmalink.app.features.recherchepharmacies.dto.RecherchePharmaciesResponse;
import pharmalink.app.shared.pharmacy.PharmacyOpeningStatusResolver;

@Component
@RequiredArgsConstructor
// Ce mapper transforme une pharmacie et ses stocks filtres en reponse patient.
public class RecherchePharmaciesMapper {

    private final PharmacyOpeningStatusResolver pharmacyOpeningStatusResolver;

    // Cette methode convertit une pharmacie en resultat exploitable par le front.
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

        boolean openNow = pharmacyOpeningStatusResolver.isOpenNow(pharmacie.getHoraires());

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
                .open(openNow)
                .hours(pharmacie.getHoraires())
                .distanceKm(distanceKm)
                .medications(medications)
                .build();
    }
}
